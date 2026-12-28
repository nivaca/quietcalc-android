// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El código de recuperación: dieciséis cifras al azar que abren la bóveda
 * cuando se olvida el PIN. Se muestra una sola vez, al elegir el PIN (o al
 * pedir uno nuevo desde la bóveda), y solo se guarda su derivación PBKDF2,
 * como la del PIN. Se escribe en la calculadora y se pulsa =, como el PIN.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Typeface
import android.view.Gravity
import android.widget.LinearLayout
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

    fun isSet(context: Context) = prefs(context).contains("rhash")

    // Hace uno nuevo, guarda su derivación y lo devuelve. Lento: fuera del hilo de la ventana.
    fun create(context: Context): String {
        val code = random()
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        // The old code stops working at once
        prefs(context).edit()
            .putString("rsalt", b64.encodeToString(salt))
            .putString("rhash", b64.encodeToString(Pin.derive(code, salt)))
            .commit()
        return code
    }

    // Slow on purpose (PBKDF2): call it off the main thread.
    fun check(context: Context, text: String): Boolean {
        if (!looksLike(text)) return false
        val p = prefs(context)
        val b64 = Base64.getDecoder()
        val salt = p.getString("rsalt", null)?.let(b64::decode) ?: return false
        val hash = p.getString("rhash", null)?.let(b64::decode) ?: return false
        return MessageDigest.isEqual(hash, Pin.derive(text, salt))
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}

/** Shows a new recovery code, once; THEN runs when the dialog is closed. */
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
}
