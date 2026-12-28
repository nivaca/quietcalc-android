// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Un límite callado a los PIN equivocados. Tras cinco seguidos, la calculadora
 * deja de comprobar lo que se escribe durante cinco minutos desde el último
 * error: hasta el PIN bueno se calcula como un número más, sin aviso. Pasado
 * ese tiempo hay un intento más, y otro error vuelve a esperar. Quien prueba
 * PIN al azar solo ve una calculadora que calcula.
 *
 * El tiempo se mide desde que arrancó el teléfono, no con la hora, que
 * cualquiera puede cambiar en Ajustes. Si se reinicia, la espera empieza otra
 * vez, de modo que nunca pasa de cinco minutos.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import android.os.SystemClock
import android.provider.Settings

object Throttle {
    /** Wrong PINs allowed before the wait. */
    const val FREE = 5
    /** The wait after them, from the last wrong PIN. */
    const val WAIT_MS = 5 * 60_000L
    private const val PREFS = "pin"

    /** A moment: the start of the phone it belongs to, and the time since then. */
    data class Moment(val boot: Int, val elapsed: Long)

    // La regla, sin Android, para las pruebas
    fun blocked(failures: Int, last: Moment, now: Moment): Boolean {
        if (failures < FREE) return false
        // Restarted since the last error: the wait counts from the restart
        val restarted = now.boot != last.boot || now.elapsed < last.elapsed
        return (if (restarted) now.elapsed else now.elapsed - last.elapsed) < WAIT_MS
    }

    private fun now(context: Context) = Moment(
        Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, 0),
        SystemClock.elapsedRealtime(),
    )

    /** Whether a PIN typed now must be left unchecked. */
    fun isBlocked(context: Context): Boolean {
        val p = prefs(context)
        // Sin arranque anotado (un error de la 1.7), cuenta como reiniciado
        val last = Moment(p.getInt("failure_boot", -1), p.getLong("failure_elapsed", 0))
        return blocked(p.getInt("failures", 0), last, now(context))
    }

    // El PIN de verdad (o el código) borra la cuenta y uno equivocado la
    // aumenta; el señuelo la deja igual, o serviría para probar sin límite
    fun countAfter(failures: Int, real: Boolean, decoy: Boolean) = when {
        real -> 0
        decoy -> failures
        else -> failures + 1
    }

    /** Notes what was typed: the REAL PIN or code, the DECOY, or neither. */
    fun note(context: Context, real: Boolean, decoy: Boolean) {
        val p = prefs(context)
        val before = p.getInt("failures", 0)
        val count = countAfter(before, real, decoy)
        when {
            count == 0 -> if (before != 0) forget(context)
            count > before -> failed(context, count)
        }
    }

    private fun failed(context: Context, count: Int) {
        val p = prefs(context)
        val now = now(context)
        p.edit().putInt("failures", count)
            .putInt("failure_boot", now.boot).putLong("failure_elapsed", now.elapsed)
            // The clock time that 1.7 and earlier kept
            .remove("last_failure").commit()
    }

    // The count starts again
    private fun forget(context: Context) {
        prefs(context).edit().remove("failures").remove("failure_boot").remove("failure_elapsed").remove("last_failure").commit()
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
