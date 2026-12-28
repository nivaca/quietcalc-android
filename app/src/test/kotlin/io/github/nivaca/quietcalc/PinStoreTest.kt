// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de cómo se guardan el PIN y el señuelo, con un almacén en memoria:
 * que cada uno abre solo lo suyo y que quitar el señuelo no toca el PIN.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinStoreTest {
    // Las preferencias de la app, en un mapa
    private class MemoryStore : PinStore {
        val values = mutableMapOf<String, Any>()
        // Sin espacio: como Android, lo cambia en memoria y dice que no pudo
        var full = false
        override fun string(key: String) = values[key] as String?
        override fun int(key: String) = values[key] as Int?
        override fun write(strings: Map<String, String>, ints: Map<String, Int>): Boolean {
            values.putAll(strings); values.putAll(ints)
            return !full
        }
        override fun remove(keys: List<String>) { keys.forEach { values.remove(it) } }
    }

    // Few rounds, so that the tests are quick; the rules are the same
    private fun core(store: PinStore) = PinCore(store, iterations = 1_000)

    @Test
    fun theRealPin() {
        val pins = core(MemoryStore())
        assertFalse(pins.isSet())
        assertFalse(pins.check("3.1.41"))
        pins.save("3.1.41")
        assertTrue(pins.isSet())
        assertTrue(pins.check("3.1.41"))
        assertFalse(pins.check("3.1.42"))
        // Sin señuelo, el PIN de verdad no abre como señuelo
        assertFalse(pins.isSet(decoy = true))
        assertFalse(pins.check("3.1.41", decoy = true))
    }

    @Test
    fun theDecoyKeepsApart() {
        val store = MemoryStore()
        val pins = core(store)
        pins.save("3.1.41")
        pins.save("2468", decoy = true)
        assertTrue(pins.check("2468", decoy = true))
        assertFalse(pins.check("2468"))
        assertFalse(pins.check("3.1.41", decoy = true))
        // A new real PIN leaves the decoy as it was, and the other way round
        pins.save("1357")
        assertTrue(pins.check("2468", decoy = true))
        pins.save("8642", decoy = true)
        assertTrue(pins.check("1357"))
        // Los del señuelo, todos con su prefijo
        assertEquals(3, store.values.keys.count { it.startsWith(PinCore.DECOY) })
    }

    @Test
    fun removingTheDecoy() {
        val store = MemoryStore()
        val pins = core(store)
        pins.save("3.1.41")
        pins.save("2468", decoy = true)
        pins.removeDecoy()
        assertFalse(pins.isSet(decoy = true))
        assertFalse(pins.check("2468", decoy = true))
        assertTrue(pins.check("3.1.41"))
        assertEquals(setOf("salt", "hash", "iterations"), store.values.keys)
    }

    @Test
    fun whatCannotBeWrittenChangesNothing() {
        val store = MemoryStore()
        val pins = core(store)
        // Sin PIN antes, sigue sin haberlo
        store.full = true
        assertFalse(pins.save("3.1.41"))
        assertTrue(store.values.isEmpty())
        store.full = false
        assertTrue(pins.save("3.1.41"))
        // The old PIN is still the good one
        store.full = true
        assertFalse(pins.save("1357"))
        assertTrue(pins.check("3.1.41"))
        assertFalse(pins.check("1357"))
    }

    @Test
    fun storedRoundsAreUsed() {
        val store = MemoryStore()
        core(store).save("3.1.41")
        assertEquals(1_000, store.values["iterations"])
        // Read with the default rounds, it still opens: the stored ones count
        assertTrue(PinCore(store).check("3.1.41"))
    }

    @Test
    fun aNewCodeCountsOnlyOnceKept() {
        val store = MemoryStore()
        val codes = RecoveryCore(store, iterations = 1_000)
        val old = Recovery.newCode("1234567890123456", 1_000)
        assertTrue(codes.keep(old))
        // Hecho pero sin anotar: sigue sirviendo solo el de antes
        val new = Recovery.newCode("6543210987654321", 1_000)
        assertTrue(codes.check(old.code))
        assertFalse(codes.check(new.code))
        // Without space, neither
        store.full = true
        assertFalse(codes.keep(new))
        assertTrue(codes.check(old.code))
        // Guardado, el anterior deja de servir
        store.full = false
        assertTrue(codes.keep(new))
        assertTrue(codes.check(new.code))
        assertFalse(codes.check(old.code))
    }
}
