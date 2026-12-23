package dev.octoshrimpy.quik.yolo

import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.PersistableBundle
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.makeToast

/** Copies a one-time code from its notification. */
class CopyCodeReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        intent.getStringExtra("code")?.let { copyCode(context, it) }
    }

}

fun copyCode(context: Context, code: String) {
    val clip = ClipData.newPlainText(context.getString(R.string.app_name), code)
    if (Build.VERSION.SDK_INT >= 24) {
        // keeps the code out of the clipboard preview on Android 13+
        clip.description.extras = PersistableBundle().apply {
            putBoolean("android.content.extra.IS_SENSITIVE", true)
        }
    }
    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
    if (Build.VERSION.SDK_INT < 33) context.makeToast(R.string.yolo_code_copied)
}
