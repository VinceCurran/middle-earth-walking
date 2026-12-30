package com.vincecurran.middleearthwalking

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FellowshipCodeTest {
    @Test
    fun `a shown code reads back, however it is typed`() {
        val code = FellowshipApi.newCode()
        assertEquals(code, FellowshipApi.readCode(FellowshipApi.showCode(code)))
        assertEquals("ABCDEFGH", FellowshipApi.readCode(" abcd efgh "))
    }

    @Test
    fun `what can't be a code is turned down before it reaches the server`() {
        assertNull(FellowshipApi.readCode("ABCD"))
        assertNull(FellowshipApi.readCode("ABCD/FGH"))
        assertNull(FellowshipApi.readCode("ABCDEFG0"))
    }
}
