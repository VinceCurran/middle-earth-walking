package com.vincecurran.middleearthwalking

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class FellowshipProblemTest {
    private object NewPhone : Identity {
        override suspend fun refreshToken(): String? = null
        override suspend fun saveRefreshToken(token: String) = Unit
    }

    @Test
    fun `no connection is told apart from a refusal, without giving the key away`() {
        // Nothing listens on port 1.
        val api = FellowshipApi(Backend("project", "the-key", signUp = "http://127.0.0.1:1"), NewPhone)
        val e = assertThrows(Unreachable::class.java) { runBlocking { api.create("Walkers", Report("Sam", "frodo", 1.0, 0)) } }
        val problem = describe(e)
        assertEquals("ConnectException, 127.0.0.1", problem.detail)
        assertTrue(problem.blocked)
        assertFalse("the-key" in problem.toString())
    }

    @Test
    fun `only a missing connection points at the phone's settings`() {
        assertFalse(describe(ApiException(403, "")).blocked)
        assertFalse(describe(NoSuchFellowship()).blocked)
        assertFalse(describe(IllegalStateException()).blocked)
    }
}
