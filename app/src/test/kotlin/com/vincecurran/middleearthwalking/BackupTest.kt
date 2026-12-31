package com.vincecurran.middleearthwalking

import com.vincecurran.middleearthwalking.journey.Routes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant

class BackupTest {
    private val now = Instant.parse("2026-12-31T12:00:00Z")
    private val backup = Backup(Routes.all.last(), Instant.parse("2026-11-01T00:00:00Z"), 123.456, 2_100, Instant.parse("2026-12-30T09:30:15.123Z"))

    @Test
    fun `a backup reads back as it was saved`() {
        assertEquals(backup, Backup.read(backup.write(), now))
    }

    @Test
    fun `other files are turned down`() {
        for (text in listOf("", "hello", "{}", "[]", backup.write().dropLast(3))) assertNull(text, Backup.read(text, now))
    }

    @Test
    fun `a backup that can't be right is turned down`() {
        fun changed(from: String, to: String): Backup? {
            val text = backup.write()
            check(from in text)
            return Backup.read(text.replace(from, to), now)
        }
        assertNotNull(changed("123.456", "0"))
        assertNull(changed("123.456", "-1"))
        assertNull(changed("123.456", "99999"))
        assertNull(changed("\"version\": 1", "\"version\": 2"))
        assertNull(changed("middle-earth-walking-backup", "something-else"))
        assertNull(changed(backup.route.id, "eagles"))
        assertNull(changed("2100", "0"))
        assertNull("set out after it was saved", changed("2026-11-01", "2027-11-01"))
        assertNull("saved in the future", changed("2026-12-30", "2027-12-30"))
    }
}
