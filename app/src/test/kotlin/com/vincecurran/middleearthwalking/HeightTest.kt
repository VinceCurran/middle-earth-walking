package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.HEIGHT_CM_RANGE
import com.vincecurran.middleearthwalking.journey.STEPS_PER_MILE_RANGE
import com.vincecurran.middleearthwalking.journey.stepsPerMile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HeightTest {
    @Test
    fun `taller walkers take fewer steps, always within what the app allows`() {
        assertEquals(2_221, stepsPerMile(175.0))
        assertTrue(stepsPerMile(190.0) < stepsPerMile(160.0))
        assertTrue(stepsPerMile(HEIGHT_CM_RANGE.start) in STEPS_PER_MILE_RANGE)
        assertTrue(stepsPerMile(HEIGHT_CM_RANGE.endInclusive) in STEPS_PER_MILE_RANGE)
    }

    @Test
    fun `reads either unit and shows it the same way`() {
        assertEquals("175 cm", readCm(" 175 ").toString())
        assertEquals("5 ft 9 in", readFeet("5", "9").toString())
        assertEquals(175.26, readFeet("5", "9")!!.cm, 1e-9)
        assertEquals("6 ft 0 in", readFeet("6", "").toString())
        assertEquals("6 ft 0 in", Height(182.5, inFeet = true).toString())
    }

    @Test
    fun `turns down what can't be a height`() {
        for (typed in listOf("", "tall", "17", "1750", "-175", "NaN")) assertNull(typed, readCm(typed))
        for ((feet, inches) in listOf("" to "9", "5" to "12", "5" to "-1", "5" to "x", "2" to "0", "9" to "0")) {
            assertNull("$feet ft $inches in", readFeet(feet, inches))
        }
    }

    @Test
    fun `the lowest and highest heights the form names are accepted`() {
        for (height in listOf(readFeet("3", "4"), readFeet("8", "2"), readCm("100"), readCm("250"))) assertTrue(height != null)
        assertNull(readFeet("3", "3"))
        assertNull(readFeet("8", "3"))
    }
}
