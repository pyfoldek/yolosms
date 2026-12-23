package dev.octoshrimpy.quik.yolo

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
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

    /** Card with a ripple, highlighted while its row is selected (activated). */
    fun card(context: Context, prefs: Preferences): Drawable {
        val radius = radius(context, prefs)
        val content = StateListDrawable().apply {
            addState(
                intArrayOf(android.R.attr.state_activated),
                rounded(context.resolveThemeColor(R.attr.yoloPrimaryContainer), radius)
            )
            addState(intArrayOf(), rounded(context.resolveThemeColor(R.attr.yoloCard), radius))
        }
        return RippleDrawable(
            ColorStateList.valueOf(context.resolveThemeColor(R.attr.colorControlHighlight)),
            content,
            rounded(Color.WHITE, radius)
        )
    }

}
