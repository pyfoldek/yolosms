package dev.octoshrimpy.quik.yolo

import android.app.Activity
import android.app.Application
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.core.view.children
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.extensions.resolveThemeColor
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the app and hidden chats behind the device lock (fingerprint, face, PIN).
 *
 * Works for every activity through lifecycle callbacks. While something is locked, its content is
 * covered before the first frame and [UnlockActivity] is shown on top.
 */
@Singleton
class AppLock @Inject constructor(
    private val context: Context,
    private val prefs: Preferences
) : Application.ActivityLifecycleCallbacks {

    companion object {
        private const val VAULT_GRACE_MS = 30_000L
    }

    private var started = 0
    private var leftAt = 0L
    private var appOpen = false

    var vaultOpen = false
        private set

    /** Without a screen lock on the device there is nothing to check against. */
    val isDeviceSecure: Boolean
        get() = (context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager).isDeviceSecure

    fun unlock(vault: Boolean) {
        appOpen = true
        leftAt = 0L
        if (vault) vaultOpen = true
    }

    /** Called when a screen learns which chat it shows, which can happen after it was opened. */
    fun showsThread(activity: Activity, threadId: Long) {
        val decor = activity.window.decorView
        if (decor.getTag(R.id.yolo_thread) == threadId) return
        decor.setTag(R.id.yolo_thread, threadId)
        if (isHidden(activity)) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            cover(activity)
            if (needsVault(activity)) prompt(activity)
        }
    }

    fun isHidden(activity: Activity): Boolean {
        val threadId = activity.window.decorView.getTag(R.id.yolo_thread) as? Long
            ?: activity.intent?.getLongExtra("threadId", 0L)
            ?: 0L
        return threadId != 0L && prefs.isHidden(threadId)
    }

    private fun needsVault(activity: Activity) =
        activity !is UnlockActivity && isDeviceSecure && !vaultOpen && isHidden(activity)

    private fun needsUnlock(activity: Activity) =
        activity !is UnlockActivity && isDeviceSecure && prefs.appLock.get() && !appOpen

    private fun prompt(activity: Activity) = activity.startActivity(
        Intent(activity, UnlockActivity::class.java)
            .putExtra(UnlockActivity.EXTRA_VAULT, needsVault(activity))
            .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION)
    )

    private fun cover(activity: Activity) {
        val content = activity.findViewById<ViewGroup>(android.R.id.content) ?: return
        val cover = content.findViewById<View>(R.id.yolo_cover)
        val locked = needsUnlock(activity) || needsVault(activity)

        if (locked == (cover != null)) return
        if (locked) {
            content.children.forEach { it.visibility = View.INVISIBLE }
            content.addView(View(activity).apply {
                id = R.id.yolo_cover
                isClickable = true
                setBackgroundColor(activity.resolveThemeColor(R.attr.yoloSurface))
            })
        } else {
            content.removeView(cover)
            content.children.forEach { it.visibility = View.VISIBLE }
        }
    }

    override fun onActivityStarted(activity: Activity) {
        if (started++ == 0 && leftAt != 0L) {
            val away = SystemClock.elapsedRealtime() - leftAt
            // a second of slack, so that switching between our own screens never locks
            if (away > maxOf(prefs.appLockTimeout.get() * 1000L, 1000L)) appOpen = false
            if (away > VAULT_GRACE_MS) vaultOpen = false
            leftAt = 0L
        }
        cover(activity)
    }

    override fun onActivityResumed(activity: Activity) {
        cover(activity)
        if (needsUnlock(activity) || needsVault(activity)) prompt(activity)
    }

    override fun onActivityStopped(activity: Activity) {
        if (--started == 0 && !activity.isChangingConfigurations) leftAt = SystemClock.elapsedRealtime()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

}
