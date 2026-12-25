package dev.octoshrimpy.quik.yolo

import androidx.core.graphics.ColorUtils
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.util.TypedValue
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.graphics.drawable.StateListDrawable
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.util.Preferences

/** Shapes that follow the corner and density settings. */
object YoloShapes {

    fun radius(context: Context, prefs: Preferences): Float = when (prefs.corners.get()) {
        0 -> 14
        2 -> 36
        else -> 26
    }.dpToPx(context).toFloat()

    fun rounded(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius
    }

    /** Flat paint inside a line. */
    fun outlined(context: Context, color: Int, radius: Float) = rounded(color, radius).apply {
        val width = TypedValue()
        context.theme.resolveAttribute(R.attr.yoloLineWidth, width, true)
        val pixels = width.getDimension(context.resources.displayMetrics).toInt()
        if (pixels > 0) setStroke(pixels, context.resolveThemeColor(R.attr.yoloLine))
    }

    /** Card with a ripple, highlighted while its row is selected (activated). */
    fun card(context: Context, prefs: Preferences): Drawable {
        val radius = radius(context, prefs)
        // the paint is bright in both themes, white text would vanish on it
        val darkText = ColorUtils.calculateLuminance(context.resolveThemeColor(R.attr.yoloOnSurface)) < .5
        val selected = if (darkText || prefs.material.get()) R.attr.yoloPrimaryContainer else R.attr.yoloCardHighest
        val content = StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_activated),
                outlined(context, context.resolveThemeColor(selected), radius)
            )
            addState(intArrayOf(), outlined(context, context.resolveThemeColor(R.attr.yoloCard), radius))
        }
        return RippleDrawable(
            ColorStateList.valueOf(context.resolveThemeColor(R.attr.colorControlHighlight)),
            content,
            rounded(Color.WHITE, radius)
        )
    }

}
