package dev.octoshrimpy.quik.yolo

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable

/** Chat background drawn from the current palette, so it costs no bitmap memory. */
class ChatBackdrop(
    private val style: Int,
    private val surface: Int,
    private val tint: Int,
    private val density: Float
) : Drawable() {

    companion object {
        const val PLAIN = 0
        const val GRADIENT = 1
        const val DOTS = 2
    }

    private val fill = Paint()
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tint; alpha = 0x80 }

    override fun onBoundsChange(bounds: Rect) {
        fill.shader = null
        fill.color = surface
        if (style == GRADIENT) {
            val soft = (tint and 0xFFFFFF) or 0x66000000
            fill.shader = LinearGradient(
                0f, 0f, bounds.width().toFloat(), bounds.height().toFloat(),
                intArrayOf(soft, 0x00FFFFFF and surface, soft), null, Shader.TileMode.CLAMP
            )
        }
    }

    override fun draw(canvas: Canvas) {
        canvas.drawColor(surface)
        if (style == GRADIENT) canvas.drawRect(bounds, fill)
        if (style == DOTS) {
            val step = 22 * density
            var y = step / 2
            var odd = false
            while (y < bounds.bottom) {
                var x = if (odd) step else step / 2
                while (x < bounds.right) {
                    canvas.drawCircle(x, y, 1.6f * density, dot)
                    x += step
                }
                y += step
                odd = !odd
            }
        }
    }

    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(filter: ColorFilter?) = Unit
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.OPAQUE

}
