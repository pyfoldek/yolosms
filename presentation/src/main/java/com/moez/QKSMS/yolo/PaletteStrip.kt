package dev.octoshrimpy.quik.yolo

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject

/** Row of colour schemes; a tap applies one. */
class PaletteStrip @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : HorizontalScrollView(context, attrs) {

    @Inject lateinit var prefs: Preferences
    @Inject lateinit var colors: Colors

    init {
        isHorizontalScrollBarEnabled = false
        clipToPadding = false
        if (!isInEditMode) {
            appComponent.inject(this)
            build()
        }
    }

    private fun build() {
        val row = LinearLayout(context)
        val names = resources.getStringArray(R.array.yolo_palettes)
        val first = if (Build.VERSION.SDK_INT >= 31) Palettes.SYSTEM else Palettes.SYSTEM + 1
        val selected = prefs.palette.get().coerceAtLeast(first).takeUnless { prefs.customAccent.get() }

        for (id in first until Palettes.count) {
            val (primary, container) = colors.palette(id)
            val swatch = FrameLayout(context).apply {
                contentDescription = names[id]
                background = YoloShapes.rounded(container, dp(20f)).apply {
                    if (id == selected) setStroke(3.dpToPx(context), context.resolveThemeColor(R.attr.yoloOnSurface))
                }
                isSelected = id == selected
                setOnClickListener {
                    prefs.customAccent.set(false)
                    prefs.palette.set(id)
                }
            }
            swatch.addView(
                View(context).apply { background = YoloShapes.rounded(primary, dp(16f)) },
                FrameLayout.LayoutParams(dp(30f).toInt(), dp(30f).toInt(), Gravity.CENTER)
            )
            if (id == Palettes.SYSTEM) swatch.addView(
                ImageView(context).apply {
                    setImageDrawable(ContextCompat.getDrawable(context, R.drawable.ic_color_lens_black_24dp))
                    setColorFilter(container)
                },
                FrameLayout.LayoutParams(dp(18f).toInt(), dp(18f).toInt(), Gravity.CENTER)
            )
            row.addView(swatch, LinearLayout.LayoutParams(dp(56f).toInt(), dp(56f).toInt()).apply {
                marginEnd = 8.dpToPx(context)
            })
        }
        addView(row)
    }

    private fun dp(value: Float) = value * resources.displayMetrics.density

}
