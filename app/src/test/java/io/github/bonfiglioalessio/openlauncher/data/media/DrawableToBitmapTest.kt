package io.github.bonfiglioalessio.openlauncher.data.media

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class DrawableToBitmapTest {

    private val resources get() = RuntimeEnvironment.getApplication().resources

    @Test
    fun `default max is 96 px and oversized bitmaps are copied down proportionally`() {
        val source = Bitmap.createBitmap(400, 200, Bitmap.Config.ARGB_8888)
        val result = drawableToBitmap(BitmapDrawable(resources, source))

        assertNotNull(result)
        // Largest edge is bounded by the default 96 px and the aspect ratio is kept (400x200 -> 96x48).
        assertEquals(96, maxOf(result!!.width, result.height))
        assertEquals(48, result.height)
        // The drawable's own bitmap is never returned or recycled.
        assertNotSame(source, result)
        assertTrue(!source.isRecycled)
    }

    @Test
    fun `explicit max bounds BitmapDrawable and small sources are not upscaled`() {
        val large = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val bounded = drawableToBitmap(BitmapDrawable(resources, large), maxSizePx = 72)
        assertNotNull(bounded)
        assertEquals(72, bounded!!.width)
        assertEquals(72, bounded.height)
        assertNotSame(large, bounded)

        val smallSource = Bitmap.createBitmap(20, 10, Bitmap.Config.ARGB_8888)
        val small = drawableToBitmap(BitmapDrawable(resources, smallSource), maxSizePx = 72)
        assertNotNull(small)
        assertEquals(20, small!!.width)
        assertEquals(10, small.height)
        assertNotSame(smallSource, small)
    }

    @Test
    fun `vector drawables with an intrinsic size are scaled proportionally`() {
        val large = RecordingDrawable(intrinsicWidth = 1000, intrinsicHeight = 500)
        val scaled = drawableToBitmap(large, maxSizePx = 96)
        assertNotNull(scaled)
        assertEquals(96, scaled!!.width)
        assertEquals(48, scaled.height)
        // The drawable was given the bounded bounds.
        assertEquals(96, large.drawnWidth)
        assertEquals(48, large.drawnHeight)

        val medium = drawableToBitmap(RecordingDrawable(intrinsicWidth = 40, intrinsicHeight = 20), maxSizePx = 96)
        assertNotNull(medium)
        assertEquals(40, medium!!.width)
        assertEquals(20, medium.height)
    }

    @Test
    fun `drawables without an intrinsic size fall back to a bounded square`() {
        val intrinsicLess = RecordingDrawable(intrinsicWidth = -1, intrinsicHeight = -1)
        val bitmap = drawableToBitmap(intrinsicLess, maxSizePx = 64)
        assertNotNull(bitmap)
        assertEquals(64, bitmap!!.width)
        assertEquals(64, bitmap.height)
        assertEquals(64, intrinsicLess.drawnWidth)
        assertEquals(64, intrinsicLess.drawnHeight)

        val noIntrinsicDefault = drawableToBitmap(intrinsicLess)
        assertNotNull(noIntrinsicDefault)
        assertEquals(DEFAULT_DRAWABLE_BITMAP_MAX_PX, noIntrinsicDefault!!.width)
        assertEquals(DEFAULT_DRAWABLE_BITMAP_MAX_PX, noIntrinsicDefault.height)
    }

    @Test
    fun `non positive max falls back to the default bound and color drawable draws its color`() {
        val color = drawableToBitmap(ColorDrawable(Color.RED), maxSizePx = 0)
        assertNotNull(color)
        assertEquals(DEFAULT_DRAWABLE_BITMAP_MAX_PX, color!!.width)
        assertEquals(DEFAULT_DRAWABLE_BITMAP_MAX_PX, color.height)
        assertEquals(Color.RED, color.getPixel(0, 0))
    }

    @Test
    fun `drawing failures return null instead of throwing`() {
        val throwing = object : Drawable() {
            override fun draw(canvas: Canvas) = throw IllegalStateException("boom")
            override fun setAlpha(alpha: Int) = Unit
            override fun setColorFilter(colorFilter: ColorFilter?) = Unit
            @Deprecated("Deprecated in Java")
            override fun getOpacity(): Int = PixelFormat.OPAQUE
        }
        assertNull(drawableToBitmap(throwing, maxSizePx = 32))
    }

    private class RecordingDrawable(
        private val intrinsicWidth: Int,
        private val intrinsicHeight: Int,
    ) : Drawable() {
        var drawnWidth = 0
        var drawnHeight = 0

        override fun getIntrinsicWidth(): Int = intrinsicWidth

        override fun getIntrinsicHeight(): Int = intrinsicHeight

        override fun draw(canvas: Canvas) {
            drawnWidth = bounds.width()
            drawnHeight = bounds.height()
            canvas.drawColor(Color.BLUE)
        }

        override fun setAlpha(alpha: Int) = Unit

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.OPAQUE
    }
}
