/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package com.example

/**
 * Pintu masuk utama app yang langsung aktifin edge-to-edge, jaga kunci biometrik kalau user nyalain, dan nge-host seluruh UI Compose Unimal One.
 */

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import id.ac.unimal.unimalone.feature.UnimalViewModel
import id.ac.unimal.unimalone.navigation.UnimalOneApp
import id.ac.unimal.unimalone.security.configureAppCheck
import kotlinx.coroutines.launch

class MainActivity : FragmentActivity() {

    private lateinit var viewModel: UnimalViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        // Splash berlabel: wajib sebelum super.onCreate agar tema splash terpasang.
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure Firebase App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        viewModel = ViewModelProvider(this)[UnimalViewModel::class.java]

        // Apply FLAG_SECURE dynamically when enabled by user
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.settings.collect { settings ->
                    if (settings.flagSecureEnabled) {
                        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    } else {
                        window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                    }
                }
            }
        }

        setContent {
            UnimalOneApp(
                viewModel = viewModel,
                onRequestBiometricUnlock = { onUnlocked, onFailed ->
                    promptBiometricUnlock(onUnlocked, onFailed)
                }
            )
        }
        window.decorView.post {
            runCatching { reportFullyDrawn() }
        }
    }

    private fun promptBiometricUnlock(onUnlocked: () -> Unit, onFailed: (String) -> Unit) {
        if (isFinishing || isDestroyed) return
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        // Fail-closed: an unavailable authenticator must NEVER silently unlock.
        // The lock screen stays up and explains what to set up instead.
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onFailed(getString(R.string.settings_lock_unavailable))
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onUnlocked()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    val message = if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON ||
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED ||
                        errorCode == BiometricPrompt.ERROR_CANCELED
                    ) {
                        getString(R.string.settings_lock_cancelled)
                    } else {
                        getString(R.string.settings_lock_failed)
                    }
                    onFailed(message)
                }
                // onAuthenticationFailed (single mismatch) is transient: the system
                // prompt stays visible and shows its own hint — no callback needed.
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle(getString(R.string.settings_lock_title))
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }
}
