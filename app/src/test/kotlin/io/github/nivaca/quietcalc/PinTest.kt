// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas del PIN: qué cadenas valen como PIN (cifras y puntos) y que la
 * derivación PBKDF2 dependa del PIN y de la sal, y de nada más.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinTest {
    @Test
    fun validity() {
        assertTrue(Pin.isValid("1234"))
        assertTrue(Pin.isValid("1234567890123456"))
        assertTrue(Pin.isValid("12.4"))
        assertTrue(Pin.isValid("3.1.4159"))
        assertTrue(Pin.isValid(".5.."))
        assertFalse(Pin.isValid("123"))
        assertFalse(Pin.isValid("12345678901234567"))
        assertFalse(Pin.isValid("...."))
        assertFalse(Pin.isValid("12a4"))
        assertFalse(Pin.isValid("12+4"))
        assertFalse(Pin.isValid(""))
    }

    // Few iterations: the tests check the logic, not the speed
    @Test
    fun derivation() {
        val salt = ByteArray(16) { it.toByte() }
        val other = ByteArray(16) { (it + 1).toByte() }
        val a = Pin.derive("2468", salt, 1000)
        assertEquals(32, a.size)
        assertArrayEquals(a, Pin.derive("2468", salt, 1000))
        assertFalse(a.contentEquals(Pin.derive("2469", salt, 1000)))
        assertFalse(a.contentEquals(Pin.derive("2468", other, 1000)))
    }
}
