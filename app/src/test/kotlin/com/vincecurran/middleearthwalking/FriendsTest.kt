package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.Progress
import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class FriendsTest {
    @Test
    fun `friends on another route are compared from Bag End, not from where their route starts`() {
        val me = Progress(Routes.byId("frodo"), 100.0)
        val later = Routes.all.first { it.kmFromBagEnd > 0 }
        val friend = Walker("a", "Rosie", later.id, 10.0, 1, Instant.EPOCH)
        assertEquals(later.kmFromBagEnd + 10.0 - 100.0, friend.kmAheadOf(me), 1e-9)
        assertEquals(-60.0, Walker("b", "Ted", "frodo", 40.0, 1, Instant.EPOCH).kmAheadOf(me), 1e-9)
    }
}
