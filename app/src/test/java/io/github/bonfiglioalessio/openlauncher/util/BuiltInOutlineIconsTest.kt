package io.github.bonfiglioalessio.openlauncher.util

import android.graphics.Bitmap
import android.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
class BuiltInOutlineIconsTest {

    @Test
    fun `resolveOutlineGlyph matches popular apps by package and label keywords`() {
        assertEquals(OutlineGlyph.WHATSAPP, resolveOutlineGlyph("com.whatsapp", "WhatsApp"))
        assertEquals(OutlineGlyph.INSTAGRAM, resolveOutlineGlyph("com.instagram.android", "Instagram"))
        assertEquals(OutlineGlyph.SPOTIFY, resolveOutlineGlyph("com.spotify.music", "Spotify"))
        assertEquals(OutlineGlyph.REDDIT, resolveOutlineGlyph("com.reddit.frontpage", "Reddit"))
        assertEquals(OutlineGlyph.FOOD_FORK_KNIFE, resolveOutlineGlyph("com.example.tracker", "Foody Tracker"))
        assertEquals(OutlineGlyph.BROWSER_GLOBE, resolveOutlineGlyph("com.android.chrome", "Chrome"))
        assertEquals(OutlineGlyph.MAIL, resolveOutlineGlyph("com.google.android.gm", "Gmail"))
        assertEquals(OutlineGlyph.MAPS_PIN, resolveOutlineGlyph("com.google.android.apps.maps", "Maps"))
        assertNull(resolveOutlineGlyph("com.acme.randomtool", "Widget XYZ"))
    }

    @Test
    fun `resolveOutlineGlyph maps Steam to gamepad and Subaru to generic car`() {
        assertEquals(OutlineGlyph.GAME_DISCORD, resolveOutlineGlyph("com.valvesoftware.android.steam.community", "Steam"))
        assertEquals(OutlineGlyph.CAR, resolveOutlineGlyph("ca.subaru.telematics.remote", "MySubaru"))
        assertEquals(OutlineGlyph.CAR, resolveOutlineGlyph("com.subaru.oneapp", "Subaru Connect"))
        assertEquals(OutlineGlyph.CAR, resolveOutlineGlyph("com.example.other", "Subaru Starlink"))
    }

    @Test
    fun `resolveOutlineGlyph uses sparkle for Gemini and synthesized fallback for other AI apps`() {
        assertEquals(OutlineGlyph.AI_SPARKLE, resolveOutlineGlyph("com.google.android.apps.bard", "Gemini"))
        assertNull(resolveOutlineGlyph("com.openai.chatgpt", "ChatGPT"))
        assertNull(resolveOutlineGlyph("com.anthropic.claude", "Claude"))
        assertNull(resolveOutlineGlyph("ai.perplexity.app.android", "Perplexity"))
    }

    @Test
    fun `extractAlphaOutline hollows solid interiors and preserves thin strokes`() {
        // 9x9 filled square [2..6, 2..6] -> center pixel (4, 4) becomes 0 while border stays 255
        val w = 9
        val h = 9
        val square = IntArray(w * h)
        for (y in 2..6) {
            for (x in 2..6) {
                square[y * w + x] = 255
            }
        }
        val outline = extractAlphaOutline(square, w, h, radius = 1)
        assertEquals(0, outline[0])
        assertEquals(255, outline[2 * w + 2])
        assertEquals(0, outline[4 * w + 4])

        // 1px horizontal line stays completely solid
        val line = IntArray(w * h)
        for (x in 2..6) line[4 * w + x] = 255
        val lineOutline = extractAlphaOutline(line, w, h, radius = 1)
        for (x in 2..6) {
            assertEquals(255, lineOutline[4 * w + x])
        }
    }

    @Test
    fun `renderOutlineGlyphBitmap draws visible white outline for every glyph entry`() {
        val size = 96
        for (glyph in OutlineGlyph.entries) {
            val bmp = renderOutlineGlyphBitmap(glyph, size)
            assertEquals(size, bmp.width)
            assertEquals(size, bmp.height)
            val pixels = IntArray(size * size)
            bmp.getPixels(pixels, 0, size, 0, 0, size, size)
            val visibleWhitePixels = pixels.count { Color.alpha(it) > 200 && Color.red(it) > 200 }
            assertTrue("Glyph $glyph rendered too few pixels ($visibleWhitePixels)", visibleWhitePixels > 20)
            bmp.recycle()
        }
    }

    @Test
    fun `AppIconCache switches cleanly to built-in outline mode and evicts stale bitmaps`() {
        try {
            AppIconCache.setActiveIconPack(null)
            val stubBmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888).asImageBitmap()
            AppIconCache.putForTest("com.whatsapp", 0L, 96, stubBmp)
            assertTrue(AppIconCache.sizeKb() > 0)

            AppIconCache.setBuiltInOutlineMode()

            assertEquals(BUILTIN_OUTLINE_ICON_PACK, AppIconCache.activeIconPackPackage())
            assertNull(AppIconCache.getIfCached("com.whatsapp", 0L, 96))
        } finally {
            AppIconCache.setActiveIconPack(null)
        }
    }
}
