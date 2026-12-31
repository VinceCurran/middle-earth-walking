package com.vincecurran.middleearthwalking

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NoStepsTest {
    @Test
    fun `the Owner fix comes first, and only outside Owner`() {
        assertTrue("Owner" in noStepsAdvice(ownerProfile = false, sdk = 36).first())
        assertFalse(noStepsAdvice(ownerProfile = true, sdk = 36).any { "Owner" in it })
    }

    @Test
    fun `older phones need a fitness app to count`() {
        assertTrue(noStepsAdvice(ownerProfile = true, sdk = 33).any { "fitness app" in it })
        assertFalse(noStepsAdvice(ownerProfile = true, sdk = 34).any { "fitness app" in it })
    }
}
