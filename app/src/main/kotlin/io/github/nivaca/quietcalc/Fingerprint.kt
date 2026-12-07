// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La huella después del PIN, si se pidió: un segundo paso antes de abrir la
 * bóveda. Si la huella no se puede usar (demasiados intentos, el dedo
 * mojado), Android ofrece en su lugar el bloqueo de pantalla del teléfono.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG
import android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.CancellationSignal

object Fingerprint {
    private const val PREFS = "pin"
    private const val KEY = "fingerprint"
    // Fingerprint first; the phone's own screen lock if it cannot be used
    private const val ALLOWED = BIOMETRIC_STRONG or DEVICE_CREDENTIAL

    fun isOn(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY, false)

    fun set(context: Context, on: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY, on).apply()
    }

    /** Whether the phone has a fingerprint enrolled. */
    fun enrolled(context: Context) =
        context.getSystemService(BiometricManager::class.java)
            .canAuthenticate(BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS

    // Con la huella pedida pero sin manera de darla (ni huella ni bloqueo de
    // pantalla), el PIN basta: si no, la bóveda quedaría cerrada para siempre.
    fun needed(context: Context) = isOn(context) &&
        context.getSystemService(BiometricManager::class.java)
            .canAuthenticate(ALLOWED) == BiometricManager.BIOMETRIC_SUCCESS

    /** Ask for the fingerprint; ON_DONE gets whether it was given. */
    fun ask(activity: Activity, onDone: (Boolean) -> Unit) {
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle(activity.getString(R.string.fingerprint_title))
            .setAllowedAuthenticators(ALLOWED)
            .build()
        prompt.authenticate(CancellationSignal(), activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) =
                    onDone(true)

                // Cancelled, or too many failures: the vault stays closed
                override fun onAuthenticationError(code: Int, message: CharSequence) = onDone(false)
            })
    }
}
