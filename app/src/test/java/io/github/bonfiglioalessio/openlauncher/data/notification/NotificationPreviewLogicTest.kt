package io.github.bonfiglioalessio.openlauncher.data.notification

import android.app.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationPreviewLogicTest {

    @Test
    fun `buildNotificationPreviews filters system ongoing summaries and formats single-line previews`() {
        val raw = listOf(
            RawNotificationInfo(
                packageName = "io.github.bonfiglioalessio.openlauncher",
                userSerialNumber = 0L,
                title = "Self",
                text = "Ignored",
                flags = 0,
                category = null,
                postTime = 100L,
            ),
            RawNotificationInfo(
                packageName = "com.spotify.music",
                userSerialNumber = 0L,
                title = "Track",
                text = "Artist",
                flags = Notification.FLAG_ONGOING_EVENT,
                category = Notification.CATEGORY_TRANSPORT,
                postTime = 200L,
            ),
            RawNotificationInfo(
                packageName = "com.whatsapp",
                userSerialNumber = 0L,
                title = "WhatsApp",
                text = "3 messaggi",
                flags = Notification.FLAG_GROUP_SUMMARY,
                category = null,
                postTime = 300L,
            ),
            RawNotificationInfo(
                packageName = "com.whatsapp",
                userSerialNumber = 0L,
                title = "Mario",
                text = "Ciao,\nci vediamo\nstasera?",
                flags = 0,
                category = Notification.CATEGORY_MESSAGE,
                postTime = 400L,
            ),
            RawNotificationInfo(
                packageName = "com.whatsapp",
                userSerialNumber = 0L,
                title = "Luigi",
                text = "Perfetto!",
                flags = 0,
                category = Notification.CATEGORY_MESSAGE,
                postTime = 500L,
            ),
        )

        val previews = buildNotificationPreviews(raw, "io.github.bonfiglioalessio.openlauncher")

        assertNull(previews["io.github.bonfiglioalessio.openlauncher|0"])
        assertNull(previews["com.spotify.music|0"])
        val wa = previews.getValue("com.whatsapp|0")
        assertEquals(2, wa.count)
        assertEquals("Luigi: Perfetto! · +1", wa.summary)
    }

    @Test
    fun `buildNotificationPreviews isolates work profile and handles blank or long notifications`() {
        val longText = "a".repeat(120)
        val raw = listOf(
            RawNotificationInfo(
                packageName = "com.slack",
                userSerialNumber = 0L,
                title = null,
                text = null,
                flags = 0,
                category = null,
                postTime = 100L,
            ),
            RawNotificationInfo(
                packageName = "com.slack",
                userSerialNumber = 10L,
                title = "Work",
                text = longText,
                flags = 0,
                category = null,
                postTime = 200L,
            ),
        )

        val previews = buildNotificationPreviews(raw, "io.github.bonfiglioalessio.openlauncher")

        assertEquals("Nuova notifica", previews.getValue("com.slack|0").summary)
        val work = previews.getValue("com.slack|10")
        assertEquals(1, work.count)
        assertEquals(80, work.summary.length)
        assertEquals(true, work.summary.endsWith("…"))
    }

    @Test
    fun `NotificationPreviewStore gates live sync on enabled and active home without flicker`() {
        var refreshCalls = 0
        try {
            NotificationPreviewStore.setHomeActive(false)
            NotificationPreviewStore.setEnabled(false)
            NotificationPreviewStore.registerRefreshHook { refreshCalls++ }

            NotificationPreviewStore.setEnabled(true)
            assertFalse(NotificationPreviewStore.shouldSyncLive)
            assertEquals(0, refreshCalls)

            NotificationPreviewStore.setHomeActive(true)
            assertTrue(NotificationPreviewStore.shouldSyncLive)
            assertEquals(1, refreshCalls)

            val sample = mapOf(
                "com.whatsapp|0" to AppNotificationPreview(
                    appKey = "com.whatsapp|0",
                    summary = "Ciao",
                    count = 1,
                ),
            )
            NotificationPreviewStore.update(sample)
            assertEquals(sample, NotificationPreviewStore.previews.value)

            NotificationPreviewStore.setHomeActive(false)
            assertFalse(NotificationPreviewStore.shouldSyncLive)
            assertEquals(sample, NotificationPreviewStore.previews.value)

            NotificationPreviewStore.setEnabled(false)
            assertTrue(NotificationPreviewStore.previews.value.isEmpty())
        } finally {
            NotificationPreviewStore.registerRefreshHook(null)
            NotificationPreviewStore.setHomeActive(false)
            NotificationPreviewStore.setEnabled(false)
        }
    }

    @Test
    fun `formatNotificationBadge formats counts and caps over 99`() {
        assertNull(formatNotificationBadge(-1))
        assertNull(formatNotificationBadge(0))
        assertEquals("1", formatNotificationBadge(1))
        assertEquals("9", formatNotificationBadge(9))
        assertEquals("99", formatNotificationBadge(99))
        assertEquals("99+", formatNotificationBadge(100))
        assertEquals("99+", formatNotificationBadge(250))
    }
}
