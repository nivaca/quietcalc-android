// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El PIN que abre la bóveda. Solo se guarda su derivación PBKDF2, con una sal
 * propia y muchas vueltas; el PIN mismo nunca se escribe. La comparación tarda
 * lo mismo acierte o no. Puede haber además un PIN señuelo, guardado igual
 * con claves propias, que abre una bóveda vacía.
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
    // Las claves del señuelo llevan este prefijo; las del PIN de verdad, ninguno
    private const val DECOY = "decoy."
    private fun prefix(decoy: Boolean) = if (decoy) DECOY else ""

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

    /** Whether the PIN (or, with DECOY, the decoy PIN) has been chosen. */
    fun isSet(context: Context, decoy: Boolean = false) = prefs(context).contains(prefix(decoy) + "hash")

    fun save(context: Context, pin: String, decoy: Boolean = false) {
        require(isValid(pin))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        val k = prefix(decoy)
        // commit, not apply: the PIN must be on disk before going on
        prefs(context).edit()
            .putString(k + "salt", b64.encodeToString(salt))
            .putString(k + "hash", b64.encodeToString(derive(pin, salt)))
            .putInt(k + "iterations", ITERATIONS)
            .commit()
    }

    // Slow on purpose (PBKDF2): call it off the main thread.
    fun check(context: Context, pin: String, decoy: Boolean = false): Boolean {
        if (!isValid(pin)) return false
        val p = prefs(context)
        val b64 = Base64.getDecoder()
        val k = prefix(decoy)
        val salt = p.getString(k + "salt", null)?.let(b64::decode) ?: return false
        val hash = p.getString(k + "hash", null)?.let(b64::decode) ?: return false
        val iterations = p.getInt(k + "iterations", ITERATIONS)
        return MessageDigest.isEqual(hash, derive(pin, salt, iterations))
    }

    // Quita el PIN señuelo; el de verdad no se quita nunca
    fun removeDecoy(context: Context) {
        prefs(context).edit()
            .remove(DECOY + "salt").remove(DECOY + "hash").remove(DECOY + "iterations")
            .commit()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
