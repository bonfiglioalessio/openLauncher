package io.github.bonfiglioalessio.openlauncher.data.media

import io.github.bonfiglioalessio.openlauncher.util.MediaWidgetStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExpandedMediaLogicTest {

    @Test
    fun `interpolatedMediaPositionMs advances while playing using speed and elapsed time`() {
        // 10 s in, updated 2 s ago, normal speed -> 12 s.
        assertEquals(
            12_000L,
            interpolatedMediaPositionMs(
                positionMs = 10_000L,
                positionUpdateTimeMs = 100_000L,
                playbackSpeed = 1f,
                isPlaying = true,
                durationMs = 200_000L,
                nowMs = 102_000L,
            ),
        )
        // Double speed advances twice as fast.
        assertEquals(
            14_000L,
            interpolatedMediaPositionMs(
                positionMs = 10_000L,
                positionUpdateTimeMs = 100_000L,
                playbackSpeed = 2f,
                isPlaying = true,
                durationMs = 200_000L,
                nowMs = 102_000L,
            ),
        )
    }

    @Test
    fun `interpolatedMediaPositionMs holds the reported position while paused and clamps to duration`() {
        assertEquals(
            10_000L,
            interpolatedMediaPositionMs(
                positionMs = 10_000L,
                positionUpdateTimeMs = 100_000L,
                playbackSpeed = 1f,
                isPlaying = false,
                durationMs = 200_000L,
                nowMs = 150_000L,
            ),
        )
        // Unknown update time: no extrapolation.
        assertEquals(
            10_000L,
            interpolatedMediaPositionMs(
                positionMs = 10_000L,
                positionUpdateTimeMs = 0L,
                playbackSpeed = 1f,
                isPlaying = true,
                durationMs = 200_000L,
                nowMs = 150_000L,
            ),
        )
        // Never runs past the end or before the start.
        assertEquals(
            200_000L,
            interpolatedMediaPositionMs(
                positionMs = 199_000L,
                positionUpdateTimeMs = 100_000L,
                playbackSpeed = 1f,
                isPlaying = true,
                durationMs = 200_000L,
                nowMs = 160_000L,
            ),
        )
        assertEquals(
            0L,
            interpolatedMediaPositionMs(
                positionMs = -5L,
                positionUpdateTimeMs = 0L,
                playbackSpeed = 1f,
                isPlaying = false,
                durationMs = 200_000L,
                nowMs = 0L,
            ),
        )
    }

    @Test
    fun `seek bar shows only for known duration with seek support`() {
        assertTrue(shouldShowMediaSeekBar(durationMs = 180_000L, canSeek = true))
        assertFalse(shouldShowMediaSeekBar(durationMs = 180_000L, canSeek = false))
        // Live streams report no duration.
        assertFalse(shouldShowMediaSeekBar(durationMs = 0L, canSeek = true))
        assertFalse(shouldShowMediaSeekBar(durationMs = -1L, canSeek = true))
    }

    @Test
    fun `seekPositionForFraction maps and clamps the drag position`() {
        assertEquals(0L, seekPositionForFraction(0f, 100_000L))
        assertEquals(50_000L, seekPositionForFraction(0.5f, 100_000L))
        assertEquals(100_000L, seekPositionForFraction(1f, 100_000L))
        assertEquals(0L, seekPositionForFraction(-0.2f, 100_000L))
        assertEquals(100_000L, seekPositionForFraction(1.4f, 100_000L))
        assertEquals(0L, seekPositionForFraction(0.5f, 0L))
    }

    @Test
    fun `selectMediaCustomActions drops blanks and duplicates and caps at three`() {
        val favorite = MediaCustomAction("favorite", "Favorite")
        val repeat = MediaCustomAction("repeat", "Repeat")
        val shuffle = MediaCustomAction("shuffle", "Shuffle")
        val extra = MediaCustomAction("extra", "Extra")
        val blank = MediaCustomAction("", "Blank")

        assertEquals(
            listOf(favorite, repeat, shuffle),
            selectMediaCustomActions(listOf(favorite, blank, repeat, favorite, shuffle, extra)),
        )
        assertEquals(emptyList<MediaCustomAction>(), selectMediaCustomActions(emptyList()))
        assertEquals(listOf(favorite, repeat), selectMediaCustomActions(listOf(favorite, repeat, shuffle), max = 2))
    }

    @Test
    fun `custom actions are only read for the expanded style`() {
        assertFalse(shouldReadCustomActions(MediaWidgetStyle.DEFAULT))
        assertTrue(shouldReadCustomActions(MediaWidgetStyle.EXPANDED))
    }

    @Test
    fun `artwork size and refresh follow the selected widget style`() {
        assertEquals(COMPACT_ARTWORK_MAX_PX, artworkMaxSizeForStyle(MediaWidgetStyle.DEFAULT))
        assertEquals(EXPANDED_ARTWORK_MAX_PX, artworkMaxSizeForStyle(MediaWidgetStyle.EXPANDED))
        assertFalse(styleChangeNeedsRefresh(MediaWidgetStyle.DEFAULT, MediaWidgetStyle.DEFAULT))
        assertFalse(styleChangeNeedsRefresh(MediaWidgetStyle.EXPANDED, MediaWidgetStyle.EXPANDED))
        assertTrue(styleChangeNeedsRefresh(MediaWidgetStyle.DEFAULT, MediaWidgetStyle.EXPANDED))
        assertTrue(styleChangeNeedsRefresh(MediaWidgetStyle.EXPANDED, MediaWidgetStyle.DEFAULT))
    }

    @Test
    fun `custom actions cache key distinguishes package and action order`() {
        val k1 = CustomActionsCacheKey("com.android.chrome", listOf("favorite|Favorite|1", "repeat|Repeat|2"))
        val same = CustomActionsCacheKey("com.android.chrome", listOf("favorite|Favorite|1", "repeat|Repeat|2"))
        val otherPkg = CustomActionsCacheKey("com.spotify.music", listOf("favorite|Favorite|1", "repeat|Repeat|2"))
        val reordered = CustomActionsCacheKey("com.android.chrome", listOf("repeat|Repeat|2", "favorite|Favorite|1"))
        assertEquals(k1, same)
        assertNotEquals(k1, otherPkg)
        assertNotEquals(k1, reordered)
    }

    @Test
    fun `isLocalArtworkUri allows only local offline schemes`() {
        assertTrue(isLocalArtworkUri("content://com.example.music/cover/1"))
        assertTrue(isLocalArtworkUri("file:///storage/emulated/0/cover.jpg"))
        assertTrue(isLocalArtworkUri("android.resource://com.example.music/drawable/cover"))
        assertTrue(isLocalArtworkUri("CONTENT://com.example.music/cover/1"))
        assertFalse(isLocalArtworkUri("https://i.scdn.co/image/abc"))
        assertFalse(isLocalArtworkUri("http://example.com/cover.jpg"))
        assertFalse(isLocalArtworkUri(""))
        assertFalse(isLocalArtworkUri("   "))
        assertFalse(isLocalArtworkUri(null))
    }

    @Test
    fun `shouldReplaceArtwork only upgrades to strictly larger valid bitmaps`() {
        assertTrue(shouldReplaceArtwork(currentWidth = 0, currentHeight = 0, candidateWidth = 300, candidateHeight = 300))
        assertTrue(shouldReplaceArtwork(currentWidth = 200, currentHeight = 200, candidateWidth = 640, candidateHeight = 640))
        assertFalse(shouldReplaceArtwork(currentWidth = 640, currentHeight = 640, candidateWidth = 640, candidateHeight = 640))
        assertFalse(shouldReplaceArtwork(currentWidth = 640, currentHeight = 640, candidateWidth = 300, candidateHeight = 300))
        assertFalse(shouldReplaceArtwork(currentWidth = 200, currentHeight = 200, candidateWidth = 0, candidateHeight = 640))
    }
}
