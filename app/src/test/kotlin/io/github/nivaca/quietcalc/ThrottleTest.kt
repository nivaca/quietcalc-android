// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas del límite a los PIN equivocados.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThrottleTest {
    private val t0 = 1_800_000_000_000L

    @Test
    fun freeTries() {
        // Up to four wrong PINs, nothing changes
        for (n in 0 until Throttle.FREE) assertFalse(Throttle.blocked(n, t0, t0 + 1))
    }

    @Test
    fun waitAfterFive() {
        val n = Throttle.FREE
        assertTrue(Throttle.blocked(n, t0, t0))
        assertTrue(Throttle.blocked(n, t0, t0 + Throttle.WAIT_MS - 1))
        // Pasado el tiempo, un intento más
        assertFalse(Throttle.blocked(n, t0, t0 + Throttle.WAIT_MS))
        // Another wrong one later waits again, from that one
        val t1 = t0 + Throttle.WAIT_MS + 10
        assertTrue(Throttle.blocked(n + 1, t1, t1 + 1000))
    }

    @Test
    fun clockBackwards() {
        // Un reloj atrasado a mano no abre el paso
        assertTrue(Throttle.blocked(Throttle.FREE, t0, t0 - Throttle.WAIT_MS * 10))
    }
}
