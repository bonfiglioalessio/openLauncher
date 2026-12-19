package io.github.bonfiglioalessio.openlauncher.data.notification

import android.app.Notification
import android.content.Context
import io.github.bonfiglioalessio.openlauncher.service.shouldCancelAfterOpen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class NotificationOpenLogicTest {

    @Test
    fun `NotificationPreviewStore openNotification forwards context and key to the hook`() {
        val app = RuntimeEnvironment.getApplication()
        try {
            assertFalse(NotificationPreviewStore.openNotification(app, "k1"))

            var seenContext: Context? = null
            var seenKey: String? = null
            var result = false
            NotificationPreviewStore.registerOpenHook { context, key ->
                seenContext = context
                seenKey = key
                result
            }

            assertFalse(NotificationPreviewStore.openNotification(app, "k1"))
            assertSame(app, seenContext)
            assertEquals("k1", seenKey)

            result = true
            assertTrue(NotificationPreviewStore.openNotification(app, "k2"))
            assertEquals("k2", seenKey)

            seenKey = null
            assertFalse(NotificationPreviewStore.openNotification(app, "  "))
            assertNull(seenKey)

            NotificationPreviewStore.registerOpenHook(null)
            assertFalse(NotificationPreviewStore.openNotification(app, "k1"))
        } finally {
            NotificationPreviewStore.registerOpenHook(null)
        }
    }

    @Test
    fun `shouldCancelAfterOpen dismisses only clearable auto-cancel notifications`() {
        fun notification(flags: Int) = Notification().apply { this.flags = flags }

        assertTrue(shouldCancelAfterOpen(notification(Notification.FLAG_AUTO_CANCEL)))
        assertFalse(shouldCancelAfterOpen(notification(0)))
        assertFalse(
            shouldCancelAfterOpen(
                notification(Notification.FLAG_AUTO_CANCEL or Notification.FLAG_NO_CLEAR),
            ),
        )
        assertFalse(
            shouldCancelAfterOpen(
                notification(Notification.FLAG_AUTO_CANCEL or Notification.FLAG_ONGOING_EVENT),
            ),
        )
        assertFalse(
            shouldCancelAfterOpen(
                notification(Notification.FLAG_AUTO_CANCEL or Notification.FLAG_FOREGROUND_SERVICE),
            ),
        )
    }
}
