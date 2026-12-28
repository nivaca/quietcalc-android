// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El PIN que abre la bóveda. Solo se guarda su derivación PBKDF2, con una sal
 * propia y muchas vueltas; el PIN mismo nunca se escribe. La comparación tarda
 * lo mismo acierte o no. Puede haber además un PIN señuelo, guardado igual
 * con claves propias, que abre una bóveda vacía. Las reglas de guardar y
 * comprobar están en PinCore, aparte de Android, para poder probarlas.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import android.content.SharedPreferences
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

    /** Whether the PIN (or, with DECOY, the decoy PIN) has been chosen. */
    fun isSet(context: Context, decoy: Boolean = false) = core(context).isSet(decoy)

    /** Whether it was saved: false if the phone could not write it (no space left). */
    fun save(context: Context, pin: String, decoy: Boolean = false) = core(context).save(pin, decoy)

    // Slow on purpose (PBKDF2): call it off the main thread.
    fun check(context: Context, pin: String, decoy: Boolean = false) = core(context).check(pin, decoy)

    fun removeDecoy(context: Context) = core(context).removeDecoy()

    private fun core(context: Context) =
        PinCore(AndroidPinStore(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)))
}

/** Where the hashes are kept: Android's preferences, or a map in the tests. */
interface PinStore {
    fun string(key: String): String?
    fun int(key: String): Int?
    /** Writes all of them at once, and on disk before returning; whether it could. */
    fun write(strings: Map<String, String>, ints: Map<String, Int>): Boolean
    fun remove(keys: List<String>)
}

/**
 * Writes, and if it cannot, puts back what there was. Android's preferences
 * keep a failed write in memory, where it would be good only until a restart.
 */
fun PinStore.writeOrRestore(strings: Map<String, String>, ints: Map<String, Int> = emptyMap()): Boolean {
    val oldStrings = strings.keys.associateWith { string(it) }
    val oldInts = ints.keys.associateWith { int(it) }
    if (write(strings, ints)) return true
    // Lo que no estaba se quita; lo demás vuelve a su valor
    remove((oldStrings.filterValues { it == null }.keys + oldInts.filterValues { it == null }.keys).toList())
    write(oldStrings.filterValues { it != null }.mapValues { it.value!! },
        oldInts.filterValues { it != null }.mapValues { it.value!! })
    return false
}

// Las reglas del PIN y del señuelo, sin Android: solo un almacén de claves.
class PinCore(private val store: PinStore, private val iterations: Int = Pin.ITERATIONS) {
    companion object {
        // Las claves del señuelo llevan este prefijo; las del PIN de verdad, ninguno
        const val DECOY = "decoy."
        private val NAMES = listOf("salt", "hash", "iterations")
    }

    private fun prefix(decoy: Boolean) = if (decoy) DECOY else ""

    fun isSet(decoy: Boolean = false) = store.string(prefix(decoy) + "hash") != null

    fun save(pin: String, decoy: Boolean = false): Boolean {
        require(Pin.isValid(pin))
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val b64 = Base64.getEncoder()
        val k = prefix(decoy)
        return store.writeOrRestore(
            mapOf(k + "salt" to b64.encodeToString(salt),
                  k + "hash" to b64.encodeToString(Pin.derive(pin, salt, iterations))),
            mapOf(k + "iterations" to iterations),
        )
    }

    fun check(pin: String, decoy: Boolean = false): Boolean {
        if (!Pin.isValid(pin)) return false
        val b64 = Base64.getDecoder()
        val k = prefix(decoy)
        val salt = store.string(k + "salt")?.let(b64::decode) ?: return false
        val hash = store.string(k + "hash")?.let(b64::decode) ?: return false
        // Las vueltas con que se guardó, por si un día cambian
        val rounds = store.int(k + "iterations") ?: Pin.ITERATIONS
        return MessageDigest.isEqual(hash, Pin.derive(pin, salt, rounds))
    }

    // Quita el PIN señuelo; el de verdad no se quita nunca
    fun removeDecoy() = store.remove(NAMES.map { DECOY + it })
}

class AndroidPinStore(private val prefs: SharedPreferences) : PinStore {
    override fun string(key: String) = prefs.getString(key, null)
    override fun int(key: String) = if (prefs.contains(key)) prefs.getInt(key, 0) else null

    // commit, not apply: the PIN must be on disk before going on
    override fun write(strings: Map<String, String>, ints: Map<String, Int>): Boolean {
        val edit = prefs.edit()
        strings.forEach { (k, v) -> edit.putString(k, v) }
        ints.forEach { (k, v) -> edit.putInt(k, v) }
        return edit.commit()
    }

    override fun remove(keys: List<String>) {
        val edit = prefs.edit()
        keys.forEach { edit.remove(it) }
        edit.commit()
    }
}
