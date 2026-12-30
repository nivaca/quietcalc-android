// SPDX-License-Identifier: GPL-3.0-or-later
/* Cuándo se cierran las apps abiertas desde la bóveda. */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionTest {
    private val start = 1_000_000L

    @Test
    fun withATimeTheScreenClosesNothing() {
        val s = Session.until(10, updating = false, now = start)
        assertFalse(s.screenOff)
        assertFalse(s.expired(start + 10 * 60_000 - 1))
        assertTrue(s.expired(start + 10 * 60_000))
    }

    @Test
    fun withTheScreenThereIsNoTime() {
        val s = Session.until(Session.SCREEN_OFF, updating = false, now = start)
        assertTrue(s.screenOff)
        assertFalse(s.expired(Long.MAX_VALUE))
    }

    @Test
    fun byHandNothingElseClosesIt() {
        val s = Session.until(Session.BY_HAND, updating = false, now = start)
        assertFalse(s.screenOff)
        assertFalse(s.expired(Long.MAX_VALUE))
    }

    @Test
    fun whileUpdatingOnlyTheScreenCounts() {
        // Sea cual sea la elección, el reloj no corta una instalación a medias
        for (choice in VaultService.TIMER_CHOICES)
            assertEquals(Session(true, 0), Session.until(choice, updating = true, now = start))
    }
}
