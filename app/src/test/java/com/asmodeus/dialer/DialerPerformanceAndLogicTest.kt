package com.asmodeus.dialer

import com.asmodeus.dialer.data.CallLogEntry
import com.asmodeus.dialer.data.CallNote
import com.asmodeus.dialer.data.CallNotesStore
import com.asmodeus.dialer.data.ContactEntry
import com.asmodeus.dialer.data.DialerRepository
import com.asmodeus.dialer.data.NoteChecklistItem
import com.asmodeus.dialer.ui.components.ContactPhotoCache
import com.asmodeus.dialer.ui.components.extractInitials
import com.asmodeus.dialer.ui.components.isMmiOrUssdCode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DialerPerformanceAndLogicTest {

    @Test
    fun phoneNormalization_handlesE164ShortcodesAndUssd() {
        assertTrue(DialerRepository.sameNumber("+20 100 123 4567", "01001234567"))
        assertTrue(DialerRepository.sameNumber("010", "010"))
        assertFalse(DialerRepository.sameNumber("010", "911"))
        assertEquals("*123#", DialerRepository.normalizeNumber("*123#"))
        assertFalse(DialerRepository.sameNumber("", ""))
    }

    @Test
    fun groupConsecutiveLogs_collapsesRepeatedCallsAndStaysFast() {
        val sample = listOf(
            CallLogEntry(1L, "01001234567", "MOM", 2, 5000L, 10L, "SIM 2"),
            CallLogEntry(2L, "+201001234567", "MOM", 2, 4000L, 0L, "SIM 2"),
            CallLogEntry(3L, "01001234567", "MOM", 2, 3000L, 5L, "SIM 2"),
            CallLogEntry(4L, "010", "010", 2, 2000L, 12L, "SIM 1"),
            CallLogEntry(5L, "01001234567", "MOM", 1, 1000L, 30L, "SIM 2"),
        )
        val grouped = DialerRepository.groupConsecutiveLogs(sample)
        assertEquals(3, grouped.size)
        assertEquals(3, grouped[0].groupCount)
        assertEquals("MOM", grouped[0].name)
        assertEquals(1, grouped[1].groupCount)
        assertEquals("010", grouped[1].number)
        assertEquals(1, grouped[2].groupCount)
    }

    @Test
    fun t9PrecomputedSearch_filters2000ContactsWellUnder200ms() {
        val contacts = (1..2000).map { i ->
            val name = if (i == 1777) "Mohamed Ali" else "Contact Person $i"
            val num = "+20100${100000 + i}"
            ContactEntry(
                id = i.toLong(),
                lookupKey = "k$i",
                name = name,
                numbers = listOf(num),
                starred = i <= 10,
                photoUri = null,
                t9NameDigits = DialerRepository.buildT9Key(name),
                sortKey = DialerRepository.buildSortKey(name),
                normalizedNumbers = listOf(DialerRepository.normalizeNumber(num)),
            )
        }
        val startNs = System.nanoTime()
        val matches = contacts.filter { DialerRepository.matchesT9(it, "6642633") }.take(5)
        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000L

        assertTrue("Expected Mohamed Ali in T9 matches", matches.any { it.name == "Mohamed Ali" })
        assertTrue("Expected T9 filter < 50ms, was ${elapsedMs}ms", elapsedMs < 50L)
    }

    @Test
    fun photoCache_downsamplesLargeBitmapsAndBoundsMemory() {
        assertEquals(8, ContactPhotoCache.computeInSampleSize(2048, 2048, 144))
        assertEquals(4, ContactPhotoCache.computeInSampleSize(1024, 1024, 144))
        assertEquals(1, ContactPhotoCache.computeInSampleSize(128, 128, 144))
        assertTrue(ContactPhotoCache.maxSizeBytes() in (4 * 1024 * 1024)..(24 * 1024 * 1024))
    }

    @Test
    fun extractInitials_handlesEmojiAndRtlArabicWithoutSplittingSurrogates() {
        assertEquals("🔥A", extractInitials("🔥 Ahmed", 2))
        assertEquals("ع", extractInitials("عم عماد", 1))
        assertEquals("?", extractInitials("   ", 1))
    }

    @Test
    fun mmiUssdDetection_matchesValidCodesAndIgnoresNormalNumbers() {
        assertTrue(isMmiOrUssdCode("*#06#"))
        assertTrue(isMmiOrUssdCode("*123#"))
        assertTrue(isMmiOrUssdCode("*100*1#"))
        assertTrue(isMmiOrUssdCode("#888#"))
        assertFalse(isMmiOrUssdCode("+201001234567"))
        assertFalse(isMmiOrUssdCode("010"))
        assertFalse(isMmiOrUssdCode("*1"))
    }

    @Test
    fun callNotes_groupsByDateAndFormatsDurationAndReminder() {
        val now = 1_766_150_400_000L
        val dayMs = 86_400_000L
        val pinned = CallNote(
            id = "n1",
            contactName = "MOM",
            number = "+201001234567",
            callDurationSec = 95L,
            takenAtMillis = now - 5 * dayMs,
            noteText = "Buy groceries",
            pinned = true,
            tags = listOf("PERSONAL", "FOLLOW-UP"),
            checklist = listOf(NoteChecklistItem(id = "c1", text = "Milk", done = true)),
            reminderAtMillis = now + 3_600_000L,
        )
        val today = pinned.copy(id = "n2", pinned = false, takenAtMillis = now)
        val yesterday = pinned.copy(id = "n3", pinned = false, takenAtMillis = now - dayMs)
        val earlier = pinned.copy(id = "n4", pinned = false, takenAtMillis = now - 14 * dayMs)

        assertEquals("PINNED", CallNotesStore.computeGroupLabel(pinned, now))
        assertEquals("TODAY", CallNotesStore.computeGroupLabel(today, now))
        assertEquals("YESTERDAY", CallNotesStore.computeGroupLabel(yesterday, now))
        assertEquals("EARLIER", CallNotesStore.computeGroupLabel(earlier, now))
        assertEquals("1:35", CallNotesStore.formatDuration(95L))
        assertEquals("0s", CallNotesStore.formatDuration(0L))
        assertTrue(CallNotesStore.formatShortReminder(now + 3_600_000L).isNotBlank())
        assertEquals("", CallNotesStore.formatShortReminder(0L))
    }
}
