// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El código de recuperación: dieciséis cifras al azar que abren la bóveda
 * cuando se olvida el PIN. Se muestra una sola vez, al elegir el PIN (o al
 * pedir uno nuevo desde la bóveda), y solo se guarda su derivación PBKDF2,
 * como la del PIN. Se escribe en la calculadora y se pulsa =, como el PIN.
 * Uno nuevo solo vale cuando se dice que ya se anotó; hasta entonces sirve el
 * anterior, por si la pantalla se cierra antes de tiempo.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
import android.view.WindowManager
import android.widget.TextView
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

object Recovery {
    const val LENGTH = 16
    private const val PREFS = "pin"

    /** Whether TEXT has the form of a recovery code: sixteen digits. */
    fun looksLike(text: String) = text.length == LENGTH && text.all { it.isDigit() }

    // 1234 5678 9012 3456: en grupos de cuatro, para copiarlo a mano sin errores
    fun grouped(code: String) = code.chunked(4).joinToString(" ")

    /** A random code of sixteen digits. */
    fun random(random: SecureRandom = SecureRandom()) =
        (1..LENGTH).map { '0' + random.nextInt(10) }.joinToString("")

    fun isSet(context: Context) = core(context).isSet()

    /** A new code with its hash, not kept yet. Slow: off the main thread. */
    fun create(): NewCode = newCode(random(), Pin.ITERATIONS)

    /** Keeps NEW, which replaces the old one at once; whether it could. */
    fun keep(context: Context, new: NewCode) = core(context).keep(new)

    // Slow on purpose (PBKDF2): call it off the main thread.
    fun check(context: Context, text: String) = core(context).check(text)

    fun newCode(code: String, iterations: Int): NewCode {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return NewCode(code, salt, Pin.derive(code, salt, iterations))
    }

    private fun core(context: Context) =
        RecoveryCore(AndroidPinStore(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)))
}

/** A code just made: its digits, to be shown once, and what is kept of it. */
class NewCode(val code: String, val salt: ByteArray, val hash: ByteArray)

// Guardar y comprobar el código, sin Android, como PinCore
class RecoveryCore(private val store: PinStore, private val iterations: Int = Pin.ITERATIONS) {
    fun isSet() = store.string("rhash") != null

    fun keep(new: NewCode): Boolean {
        val b64 = Base64.getEncoder()
        return store.writeOrRestore(
            mapOf("rsalt" to b64.encodeToString(new.salt), "rhash" to b64.encodeToString(new.hash)))
    }

    fun check(text: String): Boolean {
        if (!Recovery.looksLike(text)) return false
        val b64 = Base64.getDecoder()
        val salt = store.string("rsalt")?.let(b64::decode) ?: return false
        val hash = store.string("rhash")?.let(b64::decode) ?: return false
        return MessageDigest.isEqual(hash, Pin.derive(text, salt, iterations))
    }
}

/** Shows a new recovery code, once; THEN runs when it is said to be written down. */
fun Activity.showRecoveryCode(code: String, then: () -> Unit = {}) {
    val box = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(24), dp(8), dp(24), 0)
    }
    box.addView(TextView(this).apply {
        text = getString(R.string.recovery_text)
        textSize = 15f
    })
    // El código, grande y en letra de ancho fijo, para no confundir cifras
    box.addView(TextView(this).apply {
        text = Recovery.grouped(code)
        textSize = 26f
        typeface = Typeface.MONOSPACE
        gravity = Gravity.CENTER
        setPadding(0, dp(20), 0, dp(8))
    })
    AlertDialog.Builder(this)
        .setTitle(R.string.recovery_title)
        .setView(box)
        .setCancelable(false)
        .setPositiveButton(R.string.recovery_written) { _, _ -> then() }
        .showSecure()
        // La pantalla no se apaga mientras se copia: apagarse cerraría la bóveda
        .window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
}
