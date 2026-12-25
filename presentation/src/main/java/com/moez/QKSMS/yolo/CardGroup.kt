package dev.octoshrimpy.quik.yolo

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.dpToPx
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject

/** Rounded card that groups settings rows and clips their ripples. */
class CardGroup @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    @Inject lateinit var prefs: Preferences

    init {
        orientation = VERTICAL
        if (!isInEditMode) {
            appComponent.inject(this)
            background = YoloShapes.outlined(context,
                context.resolveThemeColor(R.attr.yoloCard), YoloShapes.radius(context, prefs))
            clipToOutline = true
            val padding = 6.dpToPx(context)
            setPadding(0, padding, 0, padding)
        }
    }

}
