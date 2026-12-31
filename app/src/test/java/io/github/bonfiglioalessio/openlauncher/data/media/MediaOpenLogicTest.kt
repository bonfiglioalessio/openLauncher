package io.github.bonfiglioalessio.openlauncher.data.media

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Binder
import android.os.Parcel
import android.provider.Settings
import io.github.bonfiglioalessio.openlauncher.service.MediaNotificationListener
import io.github.bonfiglioalessio.openlauncher.service.findMediaContentIntent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MediaOpenLogicTest {

    private val app = RuntimeEnvironment.getApplication()
    private val token = sessionToken()
    private val otherToken = sessionToken()

    @After
    fun tearDown() {
        MediaNotificationListener.mediaNotificationOpener = null
    }

    @Test
    fun `findMediaContentIntent returns the intent of the notification with the same session token`() {
        val other = activityIntent("other")
        val playing = activityIntent("playing")

        val found = findMediaContentIntent(
            listOf(
                notification(session = null, contentIntent = activityIntent("message")),
                notification(session = otherToken, contentIntent = other),
                notification(session = token, contentIntent = playing),
            ),
            token,
        )

        assertSame(playing, found)
    }

    @Test
    fun `findMediaContentIntent ignores other sessions, missing intents and foreign extras`() {
        val foreign = notification(session = null, contentIntent = activityIntent("foreign")).apply {
            extras.putString(Notification.EXTRA_MEDIA_SESSION, "not a token")
        }

        assertNull(findMediaContentIntent(emptyList(), token))
        assertNull(
            findMediaContentIntent(
                listOf(
                    foreign,
                    notification(session = otherToken, contentIntent = activityIntent("other")),
                    notification(session = token, contentIntent = null),
                ),
                token,
            ),
        )
    }

    @Test
    fun `openMediaNotification returns false while the listener is disconnected`() {
        assertFalse(MediaNotificationListener.openMediaNotification(app, token))
    }

    @Test
    fun `openMediaApp prefers the media notification of the active session`() {
        var seenToken: MediaSession.Token? = null
        MediaNotificationListener.mediaNotificationOpener = { _, sessionToken ->
            seenToken = sessionToken
            true
        }

        monitorPlaying(sessionActivity = activityIntent("session")).openMediaApp(app)

        assertSame(token, seenToken)
        assertNull(Shadows.shadowOf(app).nextStartedActivity)
    }

    @Test
    fun `openMediaApp falls back to the session activity without a notification to open`() {
        MediaNotificationListener.mediaNotificationOpener = { _, _ -> false }

        monitorPlaying(sessionActivity = activityIntent("session")).openMediaApp(app)

        assertEquals("session", Shadows.shadowOf(app).nextStartedActivity.action)
    }

    private fun activityIntent(action: String): PendingIntent =
        PendingIntent.getActivity(app, 0, Intent(action), PendingIntent.FLAG_IMMUTABLE)

    private fun notification(session: MediaSession.Token?, contentIntent: PendingIntent?) =
        Notification().apply {
            this.contentIntent = contentIntent
            extras.putParcelable(Notification.EXTRA_MEDIA_SESSION, session)
        }

    private fun monitorPlaying(sessionActivity: PendingIntent?): MediaPlaybackMonitor {
        Settings.Secure.putString(
            app.contentResolver,
            "enabled_notification_listeners",
            MediaNotificationListener.componentName(app).flattenToString(),
        )
        val controller = MediaController(app, token)
        Shadows.shadowOf(controller).apply {
            setPackageName("com.example.music")
            setSessionActivity(sessionActivity)
            setMetadata(
                MediaMetadata.Builder()
                    .putString(MediaMetadata.METADATA_KEY_TITLE, "Song")
                    .build(),
            )
            setPlaybackState(
                PlaybackState.Builder().setState(PlaybackState.STATE_PLAYING, 0L, 1f).build(),
            )
        }
        val manager = app.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
        Shadows.shadowOf(manager).addController(controller)
        return MediaPlaybackMonitor(app).apply { start() }
    }

    /** A distinct, real token: the framework class is final and has no public constructor. */
    private fun sessionToken(): MediaSession.Token {
        val parcel = Parcel.obtain()
        return try {
            parcel.writeInt(1)
            parcel.writeStrongBinder(Binder())
            parcel.setDataPosition(0)
            MediaSession.Token.CREATOR.createFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
