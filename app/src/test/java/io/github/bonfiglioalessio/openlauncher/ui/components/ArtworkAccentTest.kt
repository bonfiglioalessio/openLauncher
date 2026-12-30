package io.github.bonfiglioalessio.openlauncher.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ArtworkAccentTest {

    private fun luminance(c: Color) = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

    @Test
    fun `artworkPastelAccent turns a dark vibrant color into a light pastel`() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AndroidColor.rgb(20, 40, 140))
        val accent = artworkPastelAccent(bitmap)
        assertNotNull(accent)
        // Light enough for a dark play/pause icon.
        assertTrue(luminance(accent!!) > 0.6f)
        // Keeps the artwork's blue hue.
        assertTrue(accent.blue > accent.red && accent.blue > accent.green)
        // The caller's artwork is never recycled; it is still owned by the media state.
        assertFalse(bitmap.isRecycled)
    }

    @Test
    fun `artworkPastelAccent handles gray art and ignores fully transparent art`() {
        val gray = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        gray.eraseColor(AndroidColor.rgb(60, 60, 60))
        val accent = artworkPastelAccent(gray)
        assertNotNull(accent)
        assertTrue(luminance(accent!!) > 0.6f)
        assertFalse(gray.isRecycled)

        val transparent = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        transparent.eraseColor(AndroidColor.TRANSPARENT)
        assertNull(artworkPastelAccent(transparent))
        assertFalse(transparent.isRecycled)
    }

    @Test
    fun `artworkPastelAccent handles input already at the sample size without recycling it`() {
        // createScaledBitmap returns the source itself at 12x12; the input must survive and be usable.
        val exact = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        exact.eraseColor(AndroidColor.rgb(10, 30, 150))
        val accent = artworkPastelAccent(exact)
        assertNotNull(accent)
        assertTrue(accent!!.blue > accent.red)
        assertFalse(exact.isRecycled)
        // Still readable after the call (not double-recycled or resized in place).
        assertNotNull(exact.getPixel(0, 0))

        // Fully transparent 12x12 input exercises the early return path's cleanup too.
        val transparentExact = Bitmap.createBitmap(12, 12, Bitmap.Config.ARGB_8888)
        transparentExact.eraseColor(AndroidColor.TRANSPARENT)
        assertNull(artworkPastelAccent(transparentExact))
        assertFalse(transparentExact.isRecycled)
    }

    @Test
    fun `artworkPalette returns opaque light pastel container and dark matching foreground`() {
        val bitmap = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        bitmap.eraseColor(AndroidColor.rgb(160, 28, 36))
        val palette = artworkPalette(bitmap)
        assertNotNull(palette)
        palette!!
        assertTrue(palette.container.alpha == 1f)
        assertTrue(palette.onContainer.alpha == 1f)
        assertTrue(luminance(palette.container) > 0.7f)
        assertTrue(luminance(palette.onContainer) < 0.2f)
        assertTrue(palette.container.red > palette.container.green)
        assertTrue(palette.onContainer.red > palette.onContainer.green)
        assertFalse(bitmap.isRecycled)
    }
}
