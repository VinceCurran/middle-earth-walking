package com.vincecurran.middleearthwalking

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Routes
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// firestore.rules holds the same limits.
private const val MAX_WALKER_NAME = 30
private const val MAX_FELLOWSHIP_NAME = 40

@Composable
fun FellowshipScreen(
    state: FellowshipState,
    me: UiState.Walking,
    onCreate: (fellowship: String, name: String) -> Unit,
    onJoin: (code: String, name: String) -> Unit,
    onRefresh: () -> Unit,
    onLeave: () -> Unit,
) {
    LazyColumn(
        Modifier.fillMaxSize().imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        state.problem?.let { item { ProblemNote(it) } }
        val membership = state.membership
        if (membership == null) {
            // The key holds on to what was typed when the items above come and go.
            item(key = "set out") { SetOutTogether(state.busy, onCreate, onJoin) }
        } else {
            item { Invitation(membership) }
            items(everyone(membership, me, state.walkers.orEmpty()), key = { it.id }) { WalkerRow(it, me.progress, me.settings.units) }
            if (state.walkers?.isEmpty() == true) {
                item { Text("Nobody else is here yet. Send your friends the code.") }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onRefresh, enabled = !state.busy) { Text("Refresh") }
                    Leave(state.busy, onLeave)
                }
            }
        }
    }
}

@Composable
private fun ProblemNote(problem: Problem) {
    val context = LocalContext.current
    Column {
        Text(problem.text, color = MaterialTheme.colorScheme.error)
        problem.detail?.let {
            Text("Details: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (problem.blocked) {
            TextButton({
                val app = Uri.fromParts("package", context.packageName, null)
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, app))
            }) { Text("Open this app's phone settings") }
        }
    }
}

/** The player among the others, from the furthest along. */
private fun everyone(membership: Membership, me: UiState.Walking, others: List<Walker>): List<Walker> {
    val player = Walker(PLAYER, membership.me, me.settings.route.id, me.progress.km, me.daysWalking, Instant.now())
    return (others + player).sortedByDescending { it.kmFromBagEnd }
}

private const val PLAYER = "player"

val Walker.progress: Progress get() = Progress(Routes.byId(routeId), km)

/** The day they began, going by this phone's calendar. */
val Walker.setOut: LocalDate get() = updatedAt.atZone(ZoneId.systemDefault()).toLocalDate().minusDays(day.toLong())

private val Progress.kmFromBagEnd: Double get() = route.kmFromBagEnd + km

/** How far they are along their own road from Bag End. */
val Walker.kmFromBagEnd: Double get() = progress.kmFromBagEnd

/** How far ahead of [me] they are along their own road from Bag End. Negative if they are behind. */
fun Walker.kmAheadOf(me: Progress): Double = kmFromBagEnd - me.kmFromBagEnd

/** Where a friend is, and how old that news is, since it only changes when they open the app. */
fun news(friend: Walker): String = "${place(friend.progress)}, updated ${ago(friend)}"

@Composable
private fun SetOutTogether(
    busy: Boolean,
    onCreate: (String, String) -> Unit,
    onJoin: (String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var fellowship by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    val named = name.isNotBlank() && !busy
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Walk with friends", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text(
            "Start a fellowship or join one. Its members see your name, your route, how far you have walked " +
                "and how many days you have been walking.",
        )
        Field(name, "Your name", KeyboardCapitalization.Words) { name = it.take(MAX_WALKER_NAME) }

        Title("Start a fellowship")
        Field(fellowship, "Fellowship name", KeyboardCapitalization.Words) { fellowship = it.take(MAX_FELLOWSHIP_NAME) }
        Button({ onCreate(fellowship.trim(), name.trim()) }, enabled = named && fellowship.isNotBlank()) { Text("Start") }

        Title("Join a friend's")
        Field(code, "Code", KeyboardCapitalization.Characters) { code = it }
        Button({ onJoin(code, name.trim()) }, enabled = named && code.isNotBlank()) { Text("Join") }
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text,
        Modifier.padding(top = 12.dp),
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.SemiBold,
    )
}

@Composable
private fun Field(value: String, label: String, capitals: KeyboardCapitalization, onChange: (String) -> Unit) {
    OutlinedTextField(
        value,
        onChange,
        Modifier.fillMaxWidth(),
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(capitalization = capitals, autoCorrectEnabled = false),
    )
}

@Composable
private fun Invitation(membership: Membership) {
    val context = LocalContext.current
    val code = FellowshipApi.showCode(membership.code)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(membership.fellowship, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Text("Code: $code", style = MaterialTheme.typography.titleMedium)
        Button({
            val invitation = "Join my fellowship \"${membership.fellowship}\" in Middle-earth Walking. " +
                "Open the Fellowship tab and enter the code $code."
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, invitation)
            context.startActivity(Intent.createChooser(send, null))
        }) { Text("Invite friends") }
    }
}

@Composable
private fun WalkerRow(walker: Walker, me: Progress, units: Units) {
    val progress = walker.progress
    val isPlayer = walker.id == PLAYER
    val quiet = MaterialTheme.colorScheme.onSurfaceVariant
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f)) {
            Text(if (isPlayer) "${walker.name} (you)" else walker.name, style = MaterialTheme.typography.titleMedium)
            Text(place(progress), style = MaterialTheme.typography.bodyMedium, color = quiet)
            // Enough for a friend to carry on by hand if they lose their phone.
            Text("Day ${walker.day}, ${units.mark(progress.km)}", style = MaterialTheme.typography.bodySmall, color = quiet)
            if (!isPlayer) {
                Text(
                    "Set out on ${mediumDate(walker.setOut)}, updated ${ago(walker)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = quiet,
                )
            }
        }
        if (!isPlayer) Text(gap(walker.kmAheadOf(me), units), fontWeight = FontWeight.Medium)
    }
}

private fun place(progress: Progress): String {
    val next = progress.next ?: return "At ${progress.last.name}"
    return "Between ${progress.last.name} and ${next.name}"
}

/** The server's clock can run ahead of the phone's, so never say it was in the future. */
private fun ago(walker: Walker): String {
    val now = System.currentTimeMillis()
    val then = walker.updatedAt.toEpochMilli()
    if (now - then < DateUtils.MINUTE_IN_MILLIS) return "just now"
    return DateUtils.getRelativeTimeSpanString(then, now, DateUtils.MINUTE_IN_MILLIS).toString()
}

@Composable
private fun Leave(busy: Boolean, onLeave: () -> Unit) {
    var confirming by remember { mutableStateOf(false) }
    TextButton({ confirming = true }, enabled = !busy) { Text("Leave") }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Leave this fellowship?") },
            text = { Text("Your name and progress are deleted from it. Your own journey carries on.") },
            confirmButton = {
                TextButton({
                    confirming = false
                    onLeave()
                }) { Text("Leave") }
            },
            dismissButton = { TextButton({ confirming = false }) { Text("Stay") } },
        )
    }
}
