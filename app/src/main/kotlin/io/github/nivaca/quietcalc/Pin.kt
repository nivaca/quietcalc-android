// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El PIN que abre la bóveda. Solo se guarda su derivación PBKDF2, con una sal
 * propia y muchas vueltas; el PIN mismo nunca se escribe. La comparación tarda
 * lo mismo acierte o no.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object Pin {
    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 16
    /** The keys a PIN may use: those of the calculator that are not operations. */
    const val ALLOWED = "0123456789."
    // Unos 150 ms en un teléfono de gama media: lento para adivinar, rápido para el usuario
    const val ITERATIONS = 120_000
    private const val PREFS = "pin"

    // Cifras y puntos, de MIN_LENGTH a MAX_LENGTH, con al menos una cifra.
    fun isValid(pin: String) =
        pin.length in MIN_LENGTH..MAX_LENGTH && pin.all { it in ALLOWED } && pin.any { it.isDigit() }

    fun derive(pin: String, salt: ByteArray, iterations: Int = ITERATIONS): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, 256)
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            // Borra la copia del PIN que guarda la especificación
            spec.clearPassword()
        }
    }

    fun isSet(context: Context) = prefs(context).contains("hash")

    fun save(context: Context, pin: String) {
        require(isValid(pin))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        // commit, not apply: the PIN must be on disk before going on
        prefs(context).edit()
            .putString("salt", b64.encodeToString(salt))
            .putString("hash", b64.encodeToString(derive(pin, salt)))
            .putInt("iterations", ITERATIONS)
            .commit()
    }

    // Slow on purpose (PBKDF2): call it off the main thread.
    fun check(context: Context, pin: String): Boolean {
        if (!isValid(pin)) return false
        val p = prefs(context)
        val b64 = Base64.getDecoder()
        val salt = p.getString("salt", null)?.let(b64::decode) ?: return false
        val hash = p.getString("hash", null)?.let(b64::decode) ?: return false
        val iterations = p.getInt("iterations", ITERATIONS)
        return MessageDigest.isEqual(hash, derive(pin, salt, iterations))
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
