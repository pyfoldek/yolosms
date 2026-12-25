package dev.octoshrimpy.quik.yolo

import android.app.Activity
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.util.Preferences

/** Fills in the colour roles of the activity theme. Has to run before super.onCreate(). */
fun Activity.applyPalette(prefs: Preferences) {
    theme.applyStyle(Palettes.style(prefs.palette.get(), prefs.material.get()), true)
    if (prefs.black.get()) theme.applyStyle(R.style.Amoled, true)
}
