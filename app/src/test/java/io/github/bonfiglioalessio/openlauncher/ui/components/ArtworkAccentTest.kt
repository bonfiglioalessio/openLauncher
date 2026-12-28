package io.github.bonfiglioalessio.openlauncher.ui.components

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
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
    }

    @Test
    fun `artworkPastelAccent handles gray art and ignores fully transparent art`() {
        val gray = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        gray.eraseColor(AndroidColor.rgb(60, 60, 60))
        val accent = artworkPastelAccent(gray)
        assertNotNull(accent)
        assertTrue(luminance(accent!!) > 0.6f)

        val transparent = Bitmap.createBitmap(8, 8, Bitmap.Config.ARGB_8888)
        transparent.eraseColor(AndroidColor.TRANSPARENT)
        assertNull(artworkPastelAccent(transparent))
    }
}
