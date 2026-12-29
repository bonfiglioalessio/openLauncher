package io.github.bonfiglioalessio.openlauncher.ui.components

import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import io.github.bonfiglioalessio.openlauncher.R
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipAction
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsAlignment
import io.github.bonfiglioalessio.openlauncher.data.model.QuickChipsShape
import io.github.bonfiglioalessio.openlauncher.data.notification.AppNotificationPreview
import io.github.bonfiglioalessio.openlauncher.data.notification.NotificationBadgeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickChipsBadgeTest {

    @Test
    fun `resolveQuickChipAppNotificationCount respects badge flag and profile keys`() {
        val previews = mapOf(
            "com.whatsapp|0" to AppNotificationPreview(appKey = "com.whatsapp|0", summary = "", count = 3),
            "com.whatsapp|10" to AppNotificationPreview(appKey = "com.whatsapp|10", summary = "", count = 7),
            "com.zero|0" to AppNotificationPreview(appKey = "com.zero|0", summary = "", count = 0),
        )

        assertEquals(0, resolveQuickChipAppNotificationCount("com.whatsapp|0", previews, showBadges = false))
        assertEquals(3, resolveQuickChipAppNotificationCount("com.whatsapp|0", previews, showBadges = true))
        assertEquals(7, resolveQuickChipAppNotificationCount("com.whatsapp|10", previews, showBadges = true))
        assertEquals(0, resolveQuickChipAppNotificationCount("com.zero|0", previews, showBadges = true))
        assertEquals(0, resolveQuickChipAppNotificationCount("com.missing|0", previews, showBadges = true))
    }

    @Test
    fun `formatQuickChipAppLabel appends inline count or 99 plus when unread`() {
        assertEquals("WhatsApp", formatQuickChipAppLabel("WhatsApp", 0))
        assertEquals("WhatsApp", formatQuickChipAppLabel("WhatsApp", -1))
        assertEquals("WhatsApp · 3", formatQuickChipAppLabel("WhatsApp", 3))
        assertEquals("WhatsApp · 99", formatQuickChipAppLabel("WhatsApp", 99))
        assertEquals("WhatsApp · 99+", formatQuickChipAppLabel("WhatsApp", 142))
        assertEquals("WhatsApp", formatQuickChipAppLabel("WhatsApp", 3, NotificationBadgeStyle.DOT))
        assertEquals("WhatsApp", formatQuickChipAppLabel("WhatsApp", 142, NotificationBadgeStyle.DOT))
    }

    @Test
    fun `shouldShowQuickChipDot and shouldShowQuickChipCount match badge style and unread state`() {
        assertFalse(shouldShowQuickChipDot(hasUnread = false, badgeStyle = NotificationBadgeStyle.COUNT))
        assertFalse(shouldShowQuickChipDot(hasUnread = false, badgeStyle = NotificationBadgeStyle.DOT))
        assertFalse(shouldShowQuickChipDot(hasUnread = true, badgeStyle = NotificationBadgeStyle.COUNT))
        assertTrue(shouldShowQuickChipDot(hasUnread = true, badgeStyle = NotificationBadgeStyle.DOT))

        assertFalse(shouldShowQuickChipCount(hasUnread = false, badgeStyle = NotificationBadgeStyle.COUNT))
        assertFalse(shouldShowQuickChipCount(hasUnread = false, badgeStyle = NotificationBadgeStyle.DOT))
        assertTrue(shouldShowQuickChipCount(hasUnread = true, badgeStyle = NotificationBadgeStyle.COUNT))
        assertFalse(shouldShowQuickChipCount(hasUnread = true, badgeStyle = NotificationBadgeStyle.DOT))
    }

    @Test
    fun `resolveQuickChipCornerShape maps each shape preset`() {
        assertEquals(RoundedCornerShape(6.dp), resolveQuickChipCornerShape(QuickChipsShape.SQUARE))
        assertEquals(RoundedCornerShape(16.dp), resolveQuickChipCornerShape(QuickChipsShape.ROUNDED))
        assertEquals(CircleShape, resolveQuickChipCornerShape(QuickChipsShape.PILL))
    }

    @Test
    fun `resolveQuickChipsSnapPosition matches horizontal alignment`() {
        assertEquals(SnapPosition.Start, resolveQuickChipsSnapPosition(QuickChipsAlignment.START))
        assertEquals(SnapPosition.Center, resolveQuickChipsSnapPosition(QuickChipsAlignment.CENTER))
    }

    @Test
    fun `resolveQuickChipActionIconRes gives ADD_TODO an icon only when text is hidden`() {
        assertNull(resolveQuickChipActionIconRes(QuickChipAction.ADD_TODO, showText = true))
        assertEquals(
            R.drawable.ic_checklist,
            resolveQuickChipActionIconRes(QuickChipAction.ADD_TODO, showText = false),
        )
        assertEquals(
            R.drawable.ic_apps,
            resolveQuickChipActionIconRes(QuickChipAction.ALL_APPS, showText = true),
        )
        assertEquals(
            R.drawable.ic_apps,
            resolveQuickChipActionIconRes(QuickChipAction.ALL_APPS, showText = false),
        )
    }
}
