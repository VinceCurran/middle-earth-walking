package com.vincecurran.middleearthwalking

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Whether this build was given a Firebase project, and so has fellowships. */
val FELLOWSHIPS = BuildConfig.FIREBASE_PROJECT_ID.isNotEmpty() && BuildConfig.FIREBASE_API_KEY.isNotEmpty()

private val Context.fellowshipStore by preferencesDataStore("fellowship")

/** The group this phone is in. [me] is the name the others see. */
data class Membership(val code: String, val fellowship: String, val me: String)

private class FellowshipStore(private val context: Context) : Identity {
    val membership: Flow<Membership?> = context.fellowshipStore.data.map { prefs ->
        Membership(
            code = prefs[CODE] ?: return@map null,
            fellowship = prefs[FELLOWSHIP].orEmpty(),
            me = prefs[ME].orEmpty(),
        )
    }

    suspend fun setMembership(membership: Membership?) {
        context.fellowshipStore.edit {
            if (membership == null) {
                it.remove(CODE)
                it.remove(FELLOWSHIP)
                it.remove(ME)
            } else {
                it[CODE] = membership.code
                it[FELLOWSHIP] = membership.fellowship
                it[ME] = membership.me
            }
        }
    }

    override suspend fun refreshToken(): String? = context.fellowshipStore.data.first()[REFRESH_TOKEN]

    override suspend fun saveRefreshToken(token: String) {
        context.fellowshipStore.edit { it[REFRESH_TOKEN] = token }
    }

    private companion object {
        val CODE = stringPreferencesKey("code")
        val FELLOWSHIP = stringPreferencesKey("fellowship")
        val ME = stringPreferencesKey("me")
        val REFRESH_TOKEN = stringPreferencesKey("refresh_token")
    }
}

/** [walkers] is null until they have been fetched. */
data class FellowshipState(
    val membership: Membership? = null,
    val walkers: List<Walker>? = null,
    val busy: Boolean = false,
    val problem: Problem? = null,
)

/** What to tell the walker. [detail] says what failed, for a screenshot. [blocked] is whether the phone's settings may be why. */
data class Problem(val text: String, val detail: String? = null, val blocked: Boolean = false)

fun describe(e: Exception): Problem = when (e) {
    is NoSuchFellowship -> Problem("No fellowship has that code. Check it and try again.")
    is ApiException -> Problem("The fellowship's server turned that down. Try again later.", "HTTP ${e.status}")
    is Unreachable -> Problem(
        "This app couldn't get online. If your other apps can, check that this one is allowed to use the network, " +
            "and that a VPN, ad blocker or private DNS isn't blocking it.",
        "${e.cause?.javaClass?.simpleName}, ${e.host}",
        blocked = true,
    )
    else -> Problem("Something went wrong in the app. Try again.", e.javaClass.simpleName)
}

class FellowshipViewModel(app: Application) : AndroidViewModel(app) {
    /** False in a build with no Firebase project, which leaves fellowships out of the app. */
    val available = FELLOWSHIPS

    private val store = FellowshipStore(app)
    private val api = FellowshipApi(Backend(BuildConfig.FIREBASE_PROJECT_ID, BuildConfig.FIREBASE_API_KEY), store)
    private val status = MutableStateFlow(FellowshipState())
    private val oneAtATime = Mutex()

    val state: StateFlow<FellowshipState> = combine(store.membership, status) { membership, o ->
        o.copy(membership = membership, walkers = o.walkers.takeIf { membership != null })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), FellowshipState())

    fun create(fellowship: String, me: String, walking: UiState.Walking) = online {
        val code = api.create(fellowship, walking.report(me))
        store.setMembership(Membership(code, fellowship, me))
        emptyList()
    }

    fun join(typedCode: String, me: String, walking: UiState.Walking) = online {
        val code = FellowshipApi.readCode(typedCode) ?: throw NoSuchFellowship()
        val fellowship = api.join(code, walking.report(me))
        store.setMembership(Membership(code, fellowship, me))
        api.others(code)
    }

    /** Tells the group where the player is and fetches everyone else. Does nothing outside a group. */
    fun sync(walking: UiState.Walking) {
        if (!available) return
        viewModelScope.launch {
            if (store.membership.first() == null) return@launch
            online {
                // Read again: the walker may have left while this was waiting its turn.
                val membership = store.membership.first() ?: return@online null
                api.report(membership.code, walking.report(membership.me))
                api.others(membership.code)
            }
        }
    }

    fun leave() = online {
        store.membership.first()?.let { api.leave(it.code) }
        store.setMembership(null)
        null
    }

    private fun UiState.Walking.report(name: String) = Report(name, settings.route.id, progress.km, daysWalking)

    /** Runs [work], which returns the walkers to show, and turns a failure into words for the screen. */
    private fun online(work: suspend () -> List<Walker>?) {
        viewModelScope.launch {
            oneAtATime.withLock {
                status.value = status.value.copy(busy = true, problem = null)
                status.value = try {
                    FellowshipState(walkers = work())
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w("FellowshipViewModel", "Could not reach the fellowship", e)
                    status.value.copy(busy = false, problem = describe(e))
                }
            }
        }
    }
}
