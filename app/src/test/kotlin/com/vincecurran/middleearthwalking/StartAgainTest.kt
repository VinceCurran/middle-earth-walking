package com.vincecurran.middleearthwalking

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StartAgainTest {
    @Test
    fun `only the whole word starts the journey again`() {
        for (typed in listOf("", " ", "ACCEP", "ACCEPTED", "AC CEPT", "yes")) assertFalse(typed, confirmsStartAgain(typed))
    }

    @Test
    fun `capitals and spaces around the word don't matter`() {
        for (typed in listOf("ACCEPT", "accept", "Accept ")) assertTrue(typed, confirmsStartAgain(typed))
    }
}
