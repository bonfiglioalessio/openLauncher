package io.github.bonfiglioalessio.openlauncher.ui.home

import io.github.bonfiglioalessio.openlauncher.data.notification.HubNotificationItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationHubGroupingTest {

    private fun item(
        key: String,
        pkg: String,
        userSerial: Long = 0L,
        label: String = pkg,
        title: String = "Title $key",
        postTime: Long = 1_000L,
    ) = HubNotificationItem(
        key = key,
        packageName = pkg,
        userSerialNumber = userSerial,
        appLabel = label,
        title = title,
        text = "Body $key",
        postTime = postTime,
    )

    @Test
    fun emptyInputReturnsEmptyList() {
        assertTrue(groupHubNotifications(emptyList()).isEmpty())
    }

    @Test
    fun groupsSameAppAndPreservesNewestFirstOrder() {
        val list = listOf(
            item(key = "a1", pkg = "com.msg", label = "Messages", postTime = 400L),
            item(key = "b1", pkg = "com.mail", label = "Gmail", postTime = 300L),
            item(key = "a2", pkg = "com.msg", label = "Messages", postTime = 200L),
            item(key = "c1", pkg = "com.sys", label = "System", postTime = 100L),
        )

        val groups = groupHubNotifications(list)

        assertEquals(listOf("com.msg|0", "com.mail|0", "com.sys|0"), groups.map { it.appKey })
        assertEquals(listOf("a1", "a2"), groups[0].items.map { it.key })
        assertEquals("Messages", groups[0].appLabel)
        assertEquals(listOf("b1"), groups[1].items.map { it.key })
        assertEquals(listOf("c1"), groups[2].items.map { it.key })
    }

    @Test
    fun isolatesWorkProfileFromPersonalProfile() {
        val list = listOf(
            item(key = "p1", pkg = "com.slack", userSerial = 0L, label = "Slack", postTime = 500L),
            item(key = "w1", pkg = "com.slack", userSerial = 10L, label = "Slack", postTime = 400L),
            item(key = "p2", pkg = "com.slack", userSerial = 0L, label = "Slack", postTime = 300L),
        )

        val groups = groupHubNotifications(list)

        assertEquals(2, groups.size)
        assertEquals("com.slack|0", groups[0].appKey)
        assertEquals(listOf("p1", "p2"), groups[0].items.map { it.key })
        assertEquals("com.slack|10", groups[1].appKey)
        assertEquals(listOf("w1"), groups[1].items.map { it.key })
    }

    @Test
    fun swipeDirectionDismissesPastThresholdInBothDirections() {
        assertEquals(1, resolveHubCardSwipeDirection(offsetX = 100f, thresholdPx = 100f, cancelled = false))
        assertEquals(1, resolveHubCardSwipeDirection(offsetX = 180f, thresholdPx = 100f, cancelled = false))
        assertEquals(-1, resolveHubCardSwipeDirection(offsetX = -100f, thresholdPx = 100f, cancelled = false))
        assertEquals(-1, resolveHubCardSwipeDirection(offsetX = -180f, thresholdPx = 100f, cancelled = false))
    }

    @Test
    fun swipeDirectionReturnsZeroBelowThresholdOrWhenCancelled() {
        assertEquals(0, resolveHubCardSwipeDirection(offsetX = 99f, thresholdPx = 100f, cancelled = false))
        assertEquals(0, resolveHubCardSwipeDirection(offsetX = -99f, thresholdPx = 100f, cancelled = false))
        assertEquals(0, resolveHubCardSwipeDirection(offsetX = 0f, thresholdPx = 100f, cancelled = false))
        assertEquals(0, resolveHubCardSwipeDirection(offsetX = 200f, thresholdPx = 100f, cancelled = true))
        assertEquals(0, resolveHubCardSwipeDirection(offsetX = -200f, thresholdPx = 100f, cancelled = true))
    }
}
