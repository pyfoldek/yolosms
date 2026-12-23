package dev.octoshrimpy.quik.yolo

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.biometrics.BiometricManager.Authenticators
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatActivity
import dev.octoshrimpy.quik.R
import dev.octoshrimpy.quik.common.util.Colors
import dev.octoshrimpy.quik.common.util.extensions.setBackgroundTint
import dev.octoshrimpy.quik.databinding.UnlockActivityBinding
import dev.octoshrimpy.quik.injection.appComponent
import dev.octoshrimpy.quik.util.Preferences
import javax.inject.Inject

/** Asks for the device lock. Finishes with RESULT_OK once it is confirmed. */
class UnlockActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_VAULT = "vault"
        private const val REQUEST_CREDENTIAL = 1
    }

    @Inject lateinit var appLock: AppLock
    @Inject lateinit var colors: Colors
    @Inject lateinit var prefs: Preferences

    private val vault by lazy { intent.getBooleanExtra(EXTRA_VAULT, false) }
    private var cancel: CancellationSignal? = null
    private var asked = false

    override fun onCreate(savedInstanceState: Bundle?) {
        appComponent.inject(this)
        setTheme(R.style.AppTheme)
        applyPalette(prefs)
        super.onCreate(savedInstanceState)
        asked = savedInstanceState != null

        val binding = UnlockActivityBinding.inflate(layoutInflater)
        setContentView(binding.root)
        val theme = colors.theme()
        binding.unlock.setBackgroundTint(theme.theme)
        binding.unlock.setTextColor(theme.textPrimary)
        binding.unlock.setOnClickListener { ask() }
        binding.title.setText(if (vault) R.string.yolo_vault_locked else R.string.yolo_app_locked)
    }

    override fun onResume() {
        super.onResume()
        if (!asked) ask()
    }

    override fun onDestroy() {
        cancel?.cancel()
        super.onDestroy()
    }

    private fun ask() {
        asked = true
        if (!appLock.isDeviceSecure) return done()

        if (Build.VERSION.SDK_INT >= 29) {
            askBiometric()
        } else {
            val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            @Suppress("DEPRECATION")
            keyguard.createConfirmDeviceCredentialIntent(getString(R.string.app_name), null)
                ?.let { startActivityForResult(it, REQUEST_CREDENTIAL) }
        }
    }

    @RequiresApi(29)
    private fun askBiometric() {
        cancel?.cancel()
        val signal = CancellationSignal().also { cancel = it }
        val builder = BiometricPrompt.Builder(this)
            .setTitle(getString(if (vault) R.string.yolo_vault_locked else R.string.yolo_app_locked))
        if (Build.VERSION.SDK_INT >= 30) {
            builder.setAllowedAuthenticators(Authenticators.BIOMETRIC_WEAK or Authenticators.DEVICE_CREDENTIAL)
        } else {
            @Suppress("DEPRECATION")
            builder.setDeviceCredentialAllowed(true)
        }
        builder.build().authenticate(signal, mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = done()
        })
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CREDENTIAL && resultCode == Activity.RESULT_OK) done()
    }

    private fun done() {
        appLock.unlock(vault)
        setResult(Activity.RESULT_OK)
        finish()
        overridePendingTransition(0, 0)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        // asked for from the chat list: go back there. Otherwise a locked screen is underneath
        if (callingActivity != null) super.onBackPressed() else moveTaskToBack(true)
    }

}
