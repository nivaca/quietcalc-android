// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas del límite a los PIN equivocados.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThrottleTest {
    private val wait = Throttle.WAIT_MS
    // Una hora después de arrancar por séptima vez
    private val t0 = Throttle.Moment(7, 3_600_000)
    private fun after(ms: Long) = t0.copy(elapsed = t0.elapsed + ms)

    @Test
    fun freeTries() {
        // Up to four wrong PINs, nothing changes
        for (n in 0 until Throttle.FREE) assertFalse(Throttle.blocked(n, t0, after(1)))
    }

    @Test
    fun waitAfterFive() {
        val n = Throttle.FREE
        assertTrue(Throttle.blocked(n, t0, t0))
        assertTrue(Throttle.blocked(n, t0, after(wait - 1)))
        // Pasado el tiempo, un intento más
        assertFalse(Throttle.blocked(n, t0, after(wait)))
        // Another wrong one later waits again, from that one
        val t1 = after(wait + 10)
        assertTrue(Throttle.blocked(n + 1, t1, after(wait + 1010)))
    }

    @Test
    fun aRestartWaitsAgainAndNoLonger() {
        val n = Throttle.FREE
        // Reiniciar no ahorra la espera, ni la alarga más allá de cinco minutos
        assertTrue(Throttle.blocked(n, t0, Throttle.Moment(8, 40_000)))
        assertFalse(Throttle.blocked(n, t0, Throttle.Moment(8, wait)))
        // The same if Android did not count the starts
        assertTrue(Throttle.blocked(n, t0, Throttle.Moment(7, 40_000)))
        assertFalse(Throttle.blocked(n, t0, Throttle.Moment(7, wait)))
    }

    @Test
    fun theDecoyLeavesTheCount() {
        assertEquals(5, Throttle.countAfter(4, real = false, decoy = false))
        assertEquals(0, Throttle.countAfter(4, real = true, decoy = false))
        // Ni acierto ni error
        assertEquals(4, Throttle.countAfter(4, real = false, decoy = true))
        assertEquals(0, Throttle.countAfter(0, real = false, decoy = true))
    }

    @Test
    fun theClockIsNotUsed() {
        // La hora se cambia en Ajustes: con ella se podría saltar la espera o alargarla años
        val code = File("src/main/kotlin/io/github/nivaca/quietcalc/Throttle.kt").readText()
        assertFalse("currentTimeMillis" in code)
    }
}
