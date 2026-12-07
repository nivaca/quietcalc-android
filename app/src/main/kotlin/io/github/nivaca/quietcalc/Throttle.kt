// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Un límite callado a los PIN equivocados. Tras cinco seguidos, la calculadora
 * deja de comprobar lo que se escribe durante cinco minutos desde el último
 * error: hasta el PIN bueno se calcula como un número más, sin aviso. Pasado
 * ese tiempo hay un intento más, y otro error vuelve a esperar. Quien prueba
 * PIN al azar solo ve una calculadora que calcula.
 */
package io.github.nivaca.quietcalc

import android.content.Context

object Throttle {
    /** Wrong PINs allowed before the wait. */
    const val FREE = 5
    /** The wait after them, from the last wrong PIN. */
    const val WAIT_MS = 5 * 60_000L
    private const val PREFS = "pin"

    // La regla, sin Android, para las pruebas. Un reloj que va hacia atrás
    // (NOW antes del último error) también bloquea.
    fun blocked(failures: Int, lastFailure: Long, now: Long) =
        failures >= FREE && (now < lastFailure || now - lastFailure < WAIT_MS)

    /** Whether a PIN typed now must be left unchecked. */
    fun isBlocked(context: Context, now: Long = System.currentTimeMillis()): Boolean {
        val p = prefs(context)
        return blocked(p.getInt("failures", 0), p.getLong("last_failure", 0), now)
    }

    fun failed(context: Context, now: Long = System.currentTimeMillis()) {
        val p = prefs(context)
        p.edit().putInt("failures", p.getInt("failures", 0) + 1).putLong("last_failure", now).commit()
    }

    // The right PIN: the count starts again
    fun succeeded(context: Context) {
        prefs(context).edit().remove("failures").remove("last_failure").commit()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
