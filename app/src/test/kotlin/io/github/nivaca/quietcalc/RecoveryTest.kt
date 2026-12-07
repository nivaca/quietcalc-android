// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas del código de recuperación: su forma, su azar y cómo se muestra.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom

class RecoveryTest {
    @Test
    fun shape() {
        assertTrue(Recovery.looksLike("1234567890123456"))
        // Ni más corto, ni con puntos, ni con espacios
        assertFalse(Recovery.looksLike("123456789012345"))
        assertFalse(Recovery.looksLike("12345678901234567"))
        assertFalse(Recovery.looksLike("1234.67890123456"))
        assertFalse(Recovery.looksLike("1234 5678 9012 3456"))
    }

    @Test
    fun randomCodes() {
        val random = SecureRandom()
        val codes = (1..50).map { Recovery.random(random) }
        // Every one has the right form, and they are not repeated
        codes.forEach { assertTrue(it, Recovery.looksLike(it)) }
        assertEquals(codes.size, codes.toSet().size)
        assertNotEquals(Recovery.random(), Recovery.random())
    }

    @Test
    fun grouped() {
        assertEquals("1234 5678 9012 3456", Recovery.grouped("1234567890123456"))
    }
}
