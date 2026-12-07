// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El historial de la calculadora: las últimas cuentas hechas con =, cada una
 * con su resultado. Solo guarda cuentas con alguna operación: un número solo
 * (como un PIN, acertado o no) nunca entra.
 */
package io.github.nivaca.quietcalc

import android.content.Context

object History {
    private const val PREFS = "history"
    private const val MAX = 100

    /** One calculation: what was typed, and what it gave. */
    data class Entry(val expression: String, val result: String)

    fun entries(context: Context): List<Entry> =
        prefs(context).getString("entries", "").orEmpty()
            .split('\n').filter { '\t' in it }
            .map { it.split('\t', limit = 2).let { (e, r) -> Entry(e, r) } }

    fun add(context: Context, expression: String, result: String) {
        // Nothing that is only a number: that could be the PIN
        if (!Evaluator.hasOperation(expression)) return
        val all = (entries(context) + Entry(expression, result)).takeLast(MAX)
        prefs(context).edit()
            .putString("entries", all.joinToString("\n") { "${it.expression}\t${it.result}" })
            .apply()
    }

    fun clear(context: Context) = prefs(context).edit().clear().apply()

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
