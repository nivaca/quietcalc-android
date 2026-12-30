// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Hasta cuándo siguen a la vista las apps abiertas desde la bóveda. Se anota
 * en las preferencias, para que el servicio siga donde iba si Android lo
 * reinicia, y no cierre las apps por eso. Las reglas (until, expired) no
 * saben de Android, para poder probarlas en la JVM.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import android.os.SystemClock

/**
 * When the open apps are hidden again: with the screen (SCREENOFF), or at
 * DEADLINE, on the clock that counts from the start of the phone; 0 is never.
 */
data class Session(val screenOff: Boolean, val deadline: Long) {

    /** Whether the time has passed, at NOW. */
    fun expired(now: Long) = deadline != 0L && now >= deadline

    companion object {
        /** The two choices of the lock timer that are not minutes. */
        const val SCREEN_OFF = 0
        const val BY_HAND = -1

        /**
         * The session that begins at NOW with the choice MINUTES. While a store
         * updates the apps (UPDATING) only the screen counts: hiding one in the
         * middle of its installation would spoil it.
         */
        fun until(minutes: Int, updating: Boolean, now: Long) = when {
            updating || minutes == SCREEN_OFF -> Session(true, 0)
            // Con un tiempo elegido, la pantalla ya no cierra nada
            minutes > 0 -> Session(false, now + minutes * 60_000L)
            else -> Session(false, 0)
        }

        /** The clock of the deadlines: it goes on while the phone sleeps. */
        fun now() = SystemClock.elapsedRealtime()

        private fun prefs(context: Context) = context.getSharedPreferences("session", Context.MODE_PRIVATE)

        fun save(context: Context, session: Session) {
            // commit: it must be there if the process dies right after
            prefs(context).edit().putBoolean("open", true).putBoolean("screen_off", session.screenOff)
                .putLong("deadline", session.deadline).commit()
        }

        /** The session under way; null if there is none, or its time has passed. */
        fun current(context: Context): Session? {
            val p = prefs(context)
            if (!p.getBoolean("open", false)) return null
            return Session(p.getBoolean("screen_off", true), p.getLong("deadline", 0)).takeIf { !it.expired(now()) }
        }

        fun clear(context: Context) { prefs(context).edit().clear().commit() }
    }
}
