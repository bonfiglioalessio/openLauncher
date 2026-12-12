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

        val previews = buildNotificationPreviews(
            raw,
            "io.github.bonfiglioalessio.openlauncher",
            emptyMessage = { count -> if (count > 1) "$count notifications" else "New notification" },
        )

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

        val previews = buildNotificationPreviews(
            raw,
            "io.github.bonfiglioalessio.openlauncher",
            emptyMessage = { count -> if (count > 1) "$count notifications" else "New notification" },
        )

        assertEquals("New notification", previews.getValue("com.slack|0").summary)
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

    @Test
    fun `buildHubNotifications filters ignored or blank entries and sorts newest first`() {
        val raw = listOf(
            RawNotificationInfo(
                packageName = "io.github.bonfiglioalessio.openlauncher",
                userSerialNumber = 0L,
                title = "Self",
                text = "Body",
                flags = 0,
                category = null,
                postTime = 999L,
                key = "k0",
                appLabel = "OpenLauncher",
            ),
            RawNotificationInfo(
                packageName = "com.blank",
                userSerialNumber = 0L,
                title = "   ",
                text = "",
                flags = 0,
                category = null,
                postTime = 950L,
                key = "k_blank",
                appLabel = "Blank",
            ),
            RawNotificationInfo(
                packageName = "com.whatsapp",
                userSerialNumber = 0L,
                title = "Mario",
                text = "Ciao!",
                flags = 0,
                category = Notification.CATEGORY_MESSAGE,
                postTime = 200L,
                key = "k1",
                appLabel = "WhatsApp",
            ),
            RawNotificationInfo(
                packageName = "com.gmail",
                userSerialNumber = 10L,
                title = "Audit",
                text = "Due at 21:00",
                flags = 0,
                category = Notification.CATEGORY_EMAIL,
                postTime = 500L,
                key = "k2",
                appLabel = "Gmail",
            ),
        )

        val hub = buildHubNotifications(raw, "io.github.bonfiglioalessio.openlauncher")
        assertEquals(2, hub.size)
        assertEquals("k2", hub[0].key)
        assertEquals("Gmail", hub[0].appLabel)
        assertEquals("k1", hub[1].key)
    }

    @Test
    fun `NotificationPreviewStore dismissNotification removes item in RAM and invokes hook`() {
        val dismissed = mutableListOf<String>()
        try {
            NotificationPreviewStore.setHomeActive(true)
            NotificationPreviewStore.setHubEnabled(true)
            NotificationPreviewStore.registerDismissHook { dismissed.add(it) }

            val item = HubNotificationItem(
                key = "k1",
                packageName = "com.whatsapp",
                userSerialNumber = 0L,
                appLabel = "WhatsApp",
                title = "Mario",
                text = "Hey",
                postTime = 100L,
            )
            NotificationPreviewStore.updateHub(listOf(item))
            assertEquals(1, NotificationPreviewStore.hubItems.value.size)

            NotificationPreviewStore.dismissNotification("k1")
            assertTrue(NotificationPreviewStore.hubItems.value.isEmpty())
            assertEquals(listOf("k1"), dismissed)
        } finally {
            NotificationPreviewStore.registerDismissHook(null)
            NotificationPreviewStore.setHubEnabled(false)
            NotificationPreviewStore.setHomeActive(false)
        }
    }

    @Test
    fun `groupNotificationsByApp keeps profiles apart and orders each app newest first`() {
        fun item(key: String, pkg: String, serial: Long, time: Long) = HubNotificationItem(
            key = key,
            packageName = pkg,
            userSerialNumber = serial,
            appLabel = pkg,
            title = "t$key",
            text = "",
            postTime = time,
        )
        val grouped = groupNotificationsByApp(
            listOf(
                item("a1", "com.whatsapp", 0L, 100L),
                item("w1", "com.whatsapp", 10L, 300L),
                item("a2", "com.whatsapp", 0L, 400L),
                item("b1", "org.signal", 0L, 200L),
            ),
        )

        assertEquals(setOf("com.whatsapp|0", "com.whatsapp|10", "org.signal|0"), grouped.keys)
        assertEquals(listOf("a2", "a1"), grouped.getValue("com.whatsapp|0").map { it.key })
        assertEquals(listOf("w1"), grouped.getValue("com.whatsapp|10").map { it.key })
        assertTrue(groupNotificationsByApp(emptyList()).isEmpty())
    }

    @Test
    fun `NotificationPreviewStore reads details for inline lists even with the Hub off`() {
        var refreshCalls = 0
        val item = HubNotificationItem(
            key = "k1",
            packageName = "com.whatsapp",
            userSerialNumber = 0L,
            appLabel = "WhatsApp",
            title = "Mario",
            text = "Hey",
            postTime = 100L,
        )
        try {
            NotificationPreviewStore.setHomeActive(true)
            NotificationPreviewStore.setEnabled(false)
            NotificationPreviewStore.setHubEnabled(false)
            NotificationPreviewStore.registerRefreshHook { refreshCalls++ }
            assertFalse(NotificationPreviewStore.needsDetails)
            assertFalse(NotificationPreviewStore.shouldSyncLive)

            NotificationPreviewStore.updateHub(listOf(item))
            assertTrue(NotificationPreviewStore.hubItems.value.isEmpty())

            NotificationPreviewStore.setInlineEnabled(true)
            assertTrue(NotificationPreviewStore.needsDetails)
            assertTrue(NotificationPreviewStore.shouldSyncLive)
            assertEquals(1, refreshCalls)
            NotificationPreviewStore.updateHub(listOf(item))
            assertEquals(listOf(item), NotificationPreviewStore.hubItems.value)

            // Turning the Hub off keeps the texts while an inline surface still needs them.
            NotificationPreviewStore.setHubEnabled(true)
            NotificationPreviewStore.setHubEnabled(false)
            assertEquals(listOf(item), NotificationPreviewStore.hubItems.value)

            NotificationPreviewStore.setInlineEnabled(false)
            assertTrue(NotificationPreviewStore.hubItems.value.isEmpty())
            assertFalse(NotificationPreviewStore.shouldSyncLive)
        } finally {
            NotificationPreviewStore.registerRefreshHook(null)
            NotificationPreviewStore.setInlineEnabled(false)
            NotificationPreviewStore.setHubEnabled(false)
            NotificationPreviewStore.setHomeActive(false)
        }
    }

    @Test
    fun `dismissAll removes only the given app keys in RAM`() {
        val dismissed = mutableListOf<String>()
        fun item(key: String, pkg: String) = HubNotificationItem(
            key = key,
            packageName = pkg,
            userSerialNumber = 0L,
            appLabel = pkg,
            title = key,
            text = "",
            postTime = 1L,
        )
        try {
            NotificationPreviewStore.setHomeActive(true)
            NotificationPreviewStore.setInlineEnabled(true)
            NotificationPreviewStore.registerDismissHook { dismissed.add(it) }
            NotificationPreviewStore.updateHub(
                listOf(item("a1", "com.a"), item("a2", "com.a"), item("b1", "com.b")),
            )

            NotificationPreviewStore.dismissAll(listOf("a1", "a2"))

            assertEquals(listOf("b1"), NotificationPreviewStore.hubItems.value.map { it.key })
            assertEquals(listOf("a1", "a2"), dismissed)
        } finally {
            NotificationPreviewStore.registerDismissHook(null)
            NotificationPreviewStore.setInlineEnabled(false)
            NotificationPreviewStore.setHomeActive(false)
        }
    }
}
