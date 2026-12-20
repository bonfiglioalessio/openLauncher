package io.github.bonfiglioalessio.openlauncher.data.media

import android.graphics.Bitmap
import android.media.session.PlaybackState
import io.github.bonfiglioalessio.openlauncher.ui.components.mediaDismissKey
import io.github.bonfiglioalessio.openlauncher.ui.components.shouldDismissMediaCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MediaPlaybackLogicTest {

    @Test
    fun `isActiveMediaState returns true only for playing, buffering, and paused`() {
        assertTrue(isActiveMediaState(PlaybackState.STATE_PLAYING))
        assertTrue(isActiveMediaState(PlaybackState.STATE_BUFFERING))
        assertTrue(isActiveMediaState(PlaybackState.STATE_PAUSED))

        assertFalse(isActiveMediaState(PlaybackState.STATE_STOPPED))
        assertFalse(isActiveMediaState(PlaybackState.STATE_NONE))
        assertFalse(isActiveMediaState(PlaybackState.STATE_ERROR))
    }

    @Test
    fun `selectActiveSessionIndex prioritizes playing over paused and skips blank titles`() {
        val candidates = listOf(
            SessionCandidate(state = PlaybackState.STATE_STOPPED, hasTitle = true),
            SessionCandidate(state = PlaybackState.STATE_PAUSED, hasTitle = true),
            SessionCandidate(state = PlaybackState.STATE_PLAYING, hasTitle = false),
            SessionCandidate(state = PlaybackState.STATE_PLAYING, hasTitle = true),
        )
        assertEquals(3, selectActiveSessionIndex(candidates))

        val pausedOnly = listOf(
            SessionCandidate(state = PlaybackState.STATE_NONE, hasTitle = true),
            SessionCandidate(state = PlaybackState.STATE_PAUSED, hasTitle = true),
        )
        assertEquals(1, selectActiveSessionIndex(pausedOnly))

        val noneActive = listOf(
            SessionCandidate(state = PlaybackState.STATE_STOPPED, hasTitle = true),
            SessionCandidate(state = PlaybackState.STATE_PLAYING, hasTitle = false),
        )
        assertEquals(-1, selectActiveSessionIndex(noneActive))
    }

    @Test
    fun `downscaleArtwork scales oversized bitmaps to maxSizePx and leaves small bitmaps within bounds`() {
        val large = Bitmap.createBitmap(1000, 800, Bitmap.Config.ARGB_8888)
        val scaledLarge = downscaleArtwork(large, maxSizePx = 160)
        assertTrue(scaledLarge.width <= 160)
        assertTrue(scaledLarge.height <= 160)
        assertEquals(160, maxOf(scaledLarge.width, scaledLarge.height))

        val small = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val scaledSmall = downscaleArtwork(small, maxSizePx = 160)
        assertEquals(96, scaledSmall.width)
        assertEquals(96, scaledSmall.height)
    }

    @Test
    fun `shouldReuseCachedArtwork reuses only on matching track without forceRefresh`() {
        val trackA = ArtworkCacheKey("com.spotify.music", "Track A", "Artist 1")
        val trackB = ArtworkCacheKey("com.spotify.music", "Track B", "Artist 1")

        assertTrue(
            shouldReuseCachedArtwork(
                forceRefresh = false,
                previousKey = trackA,
                currentKey = trackA,
                hasCachedArtwork = true,
            ),
        )
        assertFalse(
            shouldReuseCachedArtwork(
                forceRefresh = true,
                previousKey = trackA,
                currentKey = trackA,
                hasCachedArtwork = true,
            ),
        )
        assertFalse(
            shouldReuseCachedArtwork(
                forceRefresh = false,
                previousKey = trackA,
                currentKey = trackA,
                hasCachedArtwork = false,
            ),
        )
        assertFalse(
            shouldReuseCachedArtwork(
                forceRefresh = false,
                previousKey = trackA,
                currentKey = trackB,
                hasCachedArtwork = true,
            ),
        )
    }

    @Test
    fun `mediaDismissKey ignores play-pause changes and changes when track or package changes`() {
        val playing = MediaPlaybackState("com.spotify.music", "Song A", "Artist", isPlaying = true)
        val paused = playing.copy(isPlaying = false)
        val nextTrack = playing.copy(title = "Song B")

        assertEquals(mediaDismissKey(playing), mediaDismissKey(paused))
        assertNotEquals(mediaDismissKey(playing), mediaDismissKey(nextTrack))
    }

    @Test
    fun `shouldDismissMediaCard triggers on distance threshold or matching-direction fling`() {
        assertFalse(shouldDismissMediaCard(offsetPx = 200f, velocityPx = 0f, widthPx = 0))
        assertFalse(shouldDismissMediaCard(offsetPx = 100f, velocityPx = 200f, widthPx = 500))
        assertTrue(shouldDismissMediaCard(offsetPx = 175f, velocityPx = 0f, widthPx = 500))
        assertTrue(shouldDismissMediaCard(offsetPx = -180f, velocityPx = 0f, widthPx = 500))
        assertTrue(shouldDismissMediaCard(offsetPx = 30f, velocityPx = 1300f, widthPx = 500))
        assertTrue(shouldDismissMediaCard(offsetPx = -30f, velocityPx = -1300f, widthPx = 500))
        // Fling velocity in opposite direction to current offset does not dismiss.
        assertFalse(shouldDismissMediaCard(offsetPx = 30f, velocityPx = -1500f, widthPx = 500))
        assertFalse(shouldDismissMediaCard(offsetPx = 10f, velocityPx = 1500f, widthPx = 500))
    }
}
