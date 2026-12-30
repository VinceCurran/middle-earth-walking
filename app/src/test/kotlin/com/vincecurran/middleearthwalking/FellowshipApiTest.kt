package com.vincecurran.middleearthwalking

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test

/** Runs against the Firebase emulators, with the real rules. Skipped when they aren't running: see the README. */
class FellowshipApiTest {
    private class Phone : Identity {
        var token: String? = null
        override suspend fun refreshToken() = token
        override suspend fun saveRefreshToken(token: String) {
            this.token = token
        }
    }

    private val firestore = System.getenv("FIRESTORE_EMULATOR_HOST")
    private val auth = System.getenv("FIREBASE_AUTH_EMULATOR_HOST")

    private fun api(phone: Phone = Phone()) = FellowshipApi(
        Backend(
            projectId = System.getenv("GCLOUD_PROJECT") ?: "demo-walkers",
            apiKey = "any",
            signUp = "http://$auth/identitytoolkit.googleapis.com",
            token = "http://$auth/securetoken.googleapis.com",
            firestore = "http://$firestore",
        ),
        phone,
    )

    private val sam = Report("Sam", "frodo", 12.5, 3)
    private val rosie = Report("Rosie \"Cotton\" 🌻", "aragorn", 40.0, 9)

    private fun refused(block: suspend () -> Unit) {
        val e = assertThrows(ApiException::class.java) { runBlocking { block() } }
        assertEquals(403, e.status)
    }

    @Before
    fun needsEmulators() = assumeTrue(firestore != null && auth != null)

    @Test
    fun `friends join by code and see each other move`() = runBlocking {
        val first = api()
        val second = api()
        val code = first.create("The Gaffer's Lot", sam)
        assertEquals(emptyList<Walker>(), first.others(code))

        assertEquals("The Gaffer's Lot", second.join(code, rosie))
        val seen = first.others(code).single()
        assertEquals(rosie, Report(seen.name, seen.routeId, seen.km, seen.day))

        first.report(code, sam.copy(km = 20.0, day = 4))
        val moved = second.others(code).single()
        assertEquals(20.0, moved.km, 0.0)
        assertEquals(4, moved.day)
    }

    @Test
    fun `a restarted app is still the same walker`() = runBlocking {
        val phone = Phone()
        val code = api(phone).create("Walkers", sam)
        val friend = api().also { it.join(code, rosie) }
        api(phone).report(code, sam.copy(km = 13.0))
        assertEquals(13.0, friend.others(code).single().km, 0.0)
    }

    @Test
    fun `leaving removes the walker and closes the group to them`() = runBlocking {
        val first = api()
        val second = api()
        val code = first.create("Walkers", sam)
        second.join(code, rosie)
        second.leave(code)
        assertEquals(emptyList<Walker>(), first.others(code))
        refused { second.others(code) }
    }

    @Test
    fun `a wrong code finds nothing`() {
        assertThrows(NoSuchFellowship::class.java) { runBlocking { api().join("ZZZZZZZZ", sam) } }
        refused { api().report("ZZZZZZZZ", sam) }
    }

    @Test
    fun `outsiders can't read a group, and bad data is refused`() = runBlocking {
        val first = api()
        val code = first.create("Walkers", sam)
        refused { api().others(code) }
        refused { first.report(code, sam.copy(km = -1.0)) }
        refused { first.report(code, sam.copy(name = "x".repeat(31))) }
        refused { api().create("", sam) }
    }
}
