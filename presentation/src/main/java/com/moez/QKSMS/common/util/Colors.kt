/*
 * Copyright (C) 2017 Moez Bhatti <moez.bhatti@gmail.com>
 *
 * This file is part of QKSMS.
 *
 * QKSMS is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * QKSMS is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with QKSMS.  If not, see <http://www.gnu.org/licenses/>.
 */
package dev.octoshrimpy.quik.common.util

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Build
import androidx.core.content.res.getColorOrThrow
import dev.octoshrimpy.quik.R
import androidx.core.graphics.ColorUtils
import dev.octoshrimpy.quik.common.util.extensions.withAlpha
import dev.octoshrimpy.quik.model.Recipient
import dev.octoshrimpy.quik.util.Preferences
import dev.octoshrimpy.quik.yolo.Palettes
import io.reactivex.Observable
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.absoluteValue
import kotlin.math.min

@Singleton
class Colors @Inject constructor(
    private val context: Context,
    private val prefs: Preferences
) {

    data class Theme(val theme: Int, private val colors: Colors) {
        val highlight by lazy { colors.highlightColorForTheme(theme) }
        val textPrimary by lazy { colors.textPrimaryOnThemeForColor(theme) }
        val textSecondary by lazy { colors.textSecondaryOnThemeForColor(theme) }
        val textTertiary by lazy { colors.textTertiaryOnThemeForColor(theme) }
    }

    val materialColors: List<List<Int>> = listOf(
        R.array.material_red,
        R.array.material_pink,
        R.array.material_purple,
        R.array.material_deep_purple,
        R.array.material_indigo,
        R.array.material_blue,
        R.array.material_light_blue,
        R.array.material_cyan,
        R.array.material_teal,
        R.array.material_green,
        R.array.material_light_green,
        R.array.material_lime,
        R.array.material_yellow,
        R.array.material_amber,
        R.array.material_orange,
        R.array.material_deep_orange,
        R.array.material_brown,
        R.array.material_gray,
        R.array.material_blue_gray)
            .map { res -> context.resources.obtainTypedArray(res) }
            .map { typedArray -> (0 until typedArray.length()).map(typedArray::getColorOrThrow) }

    private val randomColors: List<Int> = context.resources.obtainTypedArray(R.array.random_colors)
            .let { typedArray -> (0 until typedArray.length()).map(typedArray::getColorOrThrow) }

    private val isNight: Boolean
        get() = when (prefs.nightMode.get()) {
            Preferences.NIGHT_MODE_ON -> true
            Preferences.NIGHT_MODE_OFF -> false
            Preferences.NIGHT_MODE_AUTO -> prefs.night.get()
            else -> Resources.getSystem().configuration.uiMode and
                    Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }

    /** Primary and container colour of a palette for the current day or night mode */
    fun palette(id: Int): Pair<Int, Int> {
        val night = isNight
        if (id == Palettes.SYSTEM && Build.VERSION.SDK_INT >= 31) {
            return if (night) {
                context.getColor(android.R.color.system_accent1_200) to context.getColor(android.R.color.system_accent1_700)
            } else {
                context.getColor(android.R.color.system_accent1_600) to context.getColor(android.R.color.system_accent1_100)
            }
        }
        val palette = Palettes.get(id, prefs.material.get())
        return if (night) palette.primaryDark to palette.containerDark else palette.primaryLight to palette.containerLight
    }

    private fun accent(): Int =
        if (prefs.customAccent.get()) prefs.theme().get() else palette(prefs.palette.get()).first

    /** Colour of the app, or of a contact: the one picked for them, else one derived from the number */
    fun theme(recipient: Recipient? = null): Theme {
        val pref = recipient?.let { prefs.theme(it.id) }
        val color = when {
            recipient == null || pref == null -> accent()
            pref.isSet -> pref.get()
            prefs.autoColor.get() -> generateColor(recipient)
            else -> accent()
        }
        return Theme(color, this)
    }

    /** Accent for a screen: contacts only change it when a colour was picked for them */
    fun themeObservable(recipient: Recipient? = null): Observable<Theme> {
        val pref = recipient?.let { prefs.theme(it.id) }
        val changes = listOfNotNull(
            prefs.palette.asObservable(),
            prefs.material.asObservable(),
            prefs.customAccent.asObservable(),
            prefs.nightMode.asObservable(),
            prefs.night.asObservable(),
            prefs.theme().asObservable(),
            pref?.asObservable()
        )
        return Observable.merge(changes)
                .map { if (pref?.isSet == true) pref.get() else accent() }
                .distinctUntilChanged()
                .map { color -> Theme(color, this) }
    }

    fun highlightColorForTheme(theme: Int): Int = FloatArray(3)
            .apply { Color.colorToHSV(theme, this) }
            .let { hsv -> hsv.apply { set(2, 0.75f) } } // 75% value
            .let { hsv -> Color.HSVToColor(85, hsv) } // 33% alpha

    fun textPrimaryOnThemeForColor(color: Int): Int {
        val opaque = ColorUtils.setAlphaComponent(color, 0xFF)
        if (ColorUtils.calculateContrast(Color.WHITE, opaque) >= 2.6) return Color.WHITE
        // a very dark shade of the same hue reads better on pastels than plain black
        return FloatArray(3)
            .apply { ColorUtils.colorToHSL(opaque, this) }
            .apply { set(1, min(get(1), 0.5f)); set(2, 0.14f) }
            .let(ColorUtils::HSLToColor)
    }

    fun textSecondaryOnThemeForColor(color: Int): Int = textPrimaryOnThemeForColor(color).withAlpha(0xCC)

    fun textTertiaryOnThemeForColor(color: Int): Int = textPrimaryOnThemeForColor(color).withAlpha(0x99)

    private fun generateColor(recipient: Recipient): Int {
        val index = recipient.address.hashCode().absoluteValue % randomColors.size
        return randomColors[index]
    }
}
