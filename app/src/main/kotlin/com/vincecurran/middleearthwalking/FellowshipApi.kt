package com.vincecurran.middleearthwalking

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.SecureRandom
import java.time.Instant

/** A real person walking in the group. [km] is their distance along their own route, on day [day] of their walk. */
data class Walker(
    val id: String,
    val name: String,
    val routeId: String,
    val km: Double,
    val day: Int,
    val updatedAt: Instant,
)

/** What this phone tells the group. */
data class Report(val name: String, val routeId: String, val km: Double, val day: Int)

class NoSuchFellowship : Exception("No fellowship has that code")

class ApiException(val status: Int, body: String) : IOException("HTTP $status: $body")

/** The phone got no answer from [host]. */
class Unreachable(val host: String, cause: Exception) : IOException("No answer from $host", cause)

/** Where the group's data lives. The key names the Firebase project and is not a secret: firestore.rules guards the data. */
data class Backend(
    val projectId: String,
    val apiKey: String,
    val signUp: String = "https://identitytoolkit.googleapis.com",
    val token: String = "https://securetoken.googleapis.com",
    val firestore: String = "https://firestore.googleapis.com",
)

/** Keeps the anonymous sign-in between runs, so a walker stays the same person in the group. */
interface Identity {
    suspend fun refreshToken(): String?
    suspend fun saveRefreshToken(token: String)
}

/**
 * Talks to Firebase over its REST interface: anonymous sign-in, then one Firestore document for each fellowship
 * and one for each of its walkers.
 */
class FellowshipApi(private val backend: Backend, private val identity: Identity) {
    private class Session(val userId: String, val idToken: String, val expires: Instant)

    private var session: Session? = null
    private val signingIn = Mutex()
    private val documents = "projects/${backend.projectId}/databases/(default)/documents"

    /** Creates a fellowship with this walker in it and returns its code. */
    suspend fun create(name: String, report: Report): String {
        val code = newCode()
        val me = session()
        val fellowship = JSONObject()
            .put("update", document("fellowships/$code", JSONObject().put("name", text(name))))
            .put("updateTransforms", serverTime("createdAt"))
            .put("currentDocument", JSONObject().put("exists", false))
        commit(me, fellowship, walkerWrite(code, me, report))
        return code
    }

    /** Joins the fellowship with this [code] and returns its name. */
    suspend fun join(code: String, report: Report): String {
        val me = session()
        val found = try {
            get(me, "fellowships/$code")
        } catch (e: ApiException) {
            if (e.status == 404) throw NoSuchFellowship() else throw e
        }
        commit(me, walkerWrite(code, me, report))
        return found.getJSONObject("fields").getJSONObject("name").getString("stringValue")
    }

    suspend fun report(code: String, report: Report) {
        val me = session()
        commit(me, walkerWrite(code, me, report))
    }

    suspend fun leave(code: String) {
        val me = session()
        commit(me, JSONObject().put("delete", "$documents/fellowships/$code/walkers/${me.userId}"))
    }

    /** Everyone else in the fellowship. */
    suspend fun others(code: String): List<Walker> {
        val me = session()
        val found = get(me, "fellowships/$code/walkers?pageSize=100").optJSONArray("documents") ?: JSONArray()
        return (0 until found.length()).map { walker(found.getJSONObject(it)) }.filter { it.id != me.userId }
    }

    private fun walker(document: JSONObject): Walker {
        val fields = document.getJSONObject("fields")
        return Walker(
            id = document.getString("name").substringAfterLast('/'),
            name = fields.getJSONObject("name").getString("stringValue"),
            routeId = fields.getJSONObject("route").getString("stringValue"),
            km = fields.getJSONObject("km").getDouble("doubleValue"),
            day = fields.getJSONObject("day").getString("integerValue").toInt(),
            updatedAt = Instant.parse(fields.getJSONObject("updatedAt").getString("timestampValue")),
        )
    }

    private fun walkerWrite(code: String, me: Session, report: Report): JSONObject {
        val fields = JSONObject()
            .put("name", text(report.name))
            .put("route", text(report.routeId))
            .put("km", JSONObject().put("doubleValue", report.km))
            .put("day", JSONObject().put("integerValue", report.day.toString()))
        return JSONObject()
            .put("update", document("fellowships/$code/walkers/${me.userId}", fields))
            .put("updateTransforms", serverTime("updatedAt"))
    }

    private fun text(value: String) = JSONObject().put("stringValue", value)

    private fun document(path: String, fields: JSONObject) =
        JSONObject().put("name", "$documents/$path").put("fields", fields)

    private fun serverTime(field: String) =
        JSONArray().put(JSONObject().put("fieldPath", field).put("setToServerValue", "REQUEST_TIME"))

    private suspend fun commit(me: Session, vararg writes: JSONObject) {
        val body = JSONObject().put("writes", JSONArray().apply { writes.forEach(::put) })
        call("${backend.firestore}/v1/$documents:commit", "application/json", body.toString(), me.idToken)
    }

    private suspend fun get(me: Session, path: String) =
        call("${backend.firestore}/v1/$documents/$path", idToken = me.idToken)

    private suspend fun session(): Session = signingIn.withLock {
        session?.takeIf { Instant.now().isBefore(it.expires) } ?: signIn().also { session = it }
    }

    private suspend fun signIn(): Session {
        val saved = identity.refreshToken()
        if (saved != null) {
            try {
                return resume(saved)
            } catch (e: ApiException) {
                // 400 means this sign-in no longer exists, so start a new one. Anything else may pass.
                if (e.status != 400) throw e
            }
        }
        val answer = call(
            "${backend.signUp}/v1/accounts:signUp?key=${backend.apiKey}",
            "application/json",
            JSONObject().put("returnSecureToken", true).toString(),
        )
        identity.saveRefreshToken(answer.getString("refreshToken"))
        return Session(answer.getString("localId"), answer.getString("idToken"), expiry(answer.getString("expiresIn")))
    }

    private suspend fun resume(refreshToken: String): Session {
        val answer = call(
            "${backend.token}/v1/token?key=${backend.apiKey}",
            "application/x-www-form-urlencoded",
            "grant_type=refresh_token&refresh_token=" + URLEncoder.encode(refreshToken, "UTF-8"),
        )
        identity.saveRefreshToken(answer.getString("refresh_token"))
        return Session(answer.getString("user_id"), answer.getString("id_token"), expiry(answer.getString("expires_in")))
    }

    /** A minute early, so a token never runs out on its way to the server. */
    private fun expiry(seconds: String) = Instant.now().plusSeconds(seconds.toLong() - 60)

    /** Posts [body] if there is one, and reads otherwise. */
    private suspend fun call(
        url: String,
        contentType: String? = null,
        body: String? = null,
        idToken: String? = null,
    ): JSONObject = withContext(Dispatchers.IO) {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            idToken?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", contentType)
                connection.outputStream.use { it.write(body.toByteArray()) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                throw ApiException(status, connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty())
            }
            JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw Unreachable(connection.url.host, e)
        } catch (e: SecurityException) {
            // Android's answer when the app isn't allowed to use the network.
            throw Unreachable(connection.url.host, e)
        } finally {
            connection.disconnect()
        }
    }

    companion object {
        const val CODE_LENGTH = 8

        /** Without 0, O, 1, I and L, which are easy to misread. */
        private const val CODE_LETTERS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
        private val random = SecureRandom()

        fun newCode(): String =
            String(CharArray(CODE_LENGTH) { CODE_LETTERS[random.nextInt(CODE_LETTERS.length)] })

        /** Accepts a code however it was typed, or returns null if it can't be one. */
        fun readCode(typed: String): String? =
            typed.uppercase().filter { it != '-' && !it.isWhitespace() }
                .takeIf { code -> code.length == CODE_LENGTH && code.all { it in CODE_LETTERS } }

        fun showCode(code: String): String = code.chunked(4).joinToString("-")
    }
}
