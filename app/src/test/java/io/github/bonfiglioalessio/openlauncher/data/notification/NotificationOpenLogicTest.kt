package io.github.bonfiglioalessio.openlauncher.data.notification

import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import io.github.bonfiglioalessio.openlauncher.service.buildReplyFillInIntent
import io.github.bonfiglioalessio.openlauncher.service.extractRawNotificationActions
import io.github.bonfiglioalessio.openlauncher.service.findReplyRemoteInput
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
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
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

    @Test
    fun `NotificationPreviewStore invokeAction and sendReply guard inputs and forward to hooks`() {
        val app = RuntimeEnvironment.getApplication()
        try {
            assertFalse(NotificationPreviewStore.invokeAction(app, "k1", 0))
            assertFalse(NotificationPreviewStore.sendReply(app, "k1", 0, "hello"))

            var seenAction: Triple<Context, String, Int>? = null
            var seenReply: List<Any>? = null
            NotificationPreviewStore.registerActionHook { ctx, key, index ->
                seenAction = Triple(ctx, key, index)
                true
            }
            NotificationPreviewStore.registerReplyHook { ctx, key, index, text, fromChoice ->
                seenReply = listOf(ctx, key, index, text, fromChoice)
                true
            }

            assertFalse(NotificationPreviewStore.invokeAction(app, "  ", 0))
            assertFalse(NotificationPreviewStore.invokeAction(app, "k1", -1))
            assertNull(seenAction)

            assertTrue(NotificationPreviewStore.invokeAction(app, "k1", 2))
            assertEquals(Triple(app, "k1", 2), seenAction)

            assertFalse(NotificationPreviewStore.sendReply(app, " ", 0, "hi"))
            assertFalse(NotificationPreviewStore.sendReply(app, "k1", -1, "hi"))
            assertFalse(NotificationPreviewStore.sendReply(app, "k1", 0, "   "))
            assertNull(seenReply)

            assertTrue(NotificationPreviewStore.sendReply(app, "k2", 1, "  On my way  ", fromChoice = true))
            assertEquals(listOf(app, "k2", 1, "On my way", true), seenReply)

            NotificationPreviewStore.registerActionHook(null)
            NotificationPreviewStore.registerReplyHook(null)
            assertFalse(NotificationPreviewStore.invokeAction(app, "k1", 0))
            assertFalse(NotificationPreviewStore.sendReply(app, "k1", 0, "hi"))
        } finally {
            NotificationPreviewStore.registerActionHook(null)
            NotificationPreviewStore.registerReplyHook(null)
        }
    }

    @Test
    fun `extractRawNotificationActions and findReplyRemoteInput prefer free-form reply`() {
        val app = RuntimeEnvironment.getApplication()
        val pi = PendingIntent.getBroadcast(
            app,
            0,
            Intent("test.action"),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val choicesOnly = RemoteInput.Builder("choice_key")
            .setAllowFreeFormInput(false)
            .setChoices(arrayOf("Yes", "No"))
            .build()
        val freeForm = RemoteInput.Builder("reply_key")
            .setLabel("Reply to Alex")
            .setAllowFreeFormInput(true)
            .setChoices(arrayOf("Sure", "Later"))
            .build()
        val replyAction = Notification.Action.Builder(null, "Reply", pi)
            .addRemoteInput(choicesOnly)
            .addRemoteInput(freeForm)
            .build()
        val markReadAction = Notification.Action.Builder(null, "Mark read", pi).build()
        val notification = Notification.Builder(app, "ch")
            .setContentTitle("Alex")
            .setContentText("Ping")
            .addAction(markReadAction)
            .addAction(replyAction)
            .build()

        val chosen = findReplyRemoteInput(replyAction.remoteInputs)
        assertEquals("reply_key", chosen?.resultKey)

        val extracted = extractRawNotificationActions(notification)
        assertEquals(2, extracted.size)
        assertEquals(0, extracted[0].index)
        assertEquals("Mark read", extracted[0].title)
        assertTrue(extracted[0].hasIntent)
        assertFalse(extracted[0].supportsFreeFormReply)

        assertEquals(1, extracted[1].index)
        assertEquals("Reply", extracted[1].title)
        assertTrue(extracted[1].hasIntent)
        assertTrue(extracted[1].supportsFreeFormReply)
        assertEquals("Reply to Alex", extracted[1].replyLabel)
        assertEquals(listOf("Sure", "Later"), extracted[1].choices)
    }

    @Test
    fun `buildReplyFillInIntent attaches RemoteInput text and source`() {
        val input = RemoteInput.Builder("reply_key")
            .setLabel("Reply")
            .build()

        val freeFormIntent = buildReplyFillInIntent(input, "Hello there", fromChoice = false)
        assertEquals(
            "Hello there",
            RemoteInput.getResultsFromIntent(freeFormIntent)?.getCharSequence("reply_key")?.toString(),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            assertEquals(RemoteInput.SOURCE_FREE_FORM_INPUT, RemoteInput.getResultsSource(freeFormIntent))
        }

        val choiceIntent = buildReplyFillInIntent(input, "Sounds good", fromChoice = true)
        assertEquals(
            "Sounds good",
            RemoteInput.getResultsFromIntent(choiceIntent)?.getCharSequence("reply_key")?.toString(),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            assertEquals(RemoteInput.SOURCE_CHOICE, RemoteInput.getResultsSource(choiceIntent))
        }
    }
}
