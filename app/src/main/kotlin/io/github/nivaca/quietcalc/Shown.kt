// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Cómo se ve una cuenta en la pantalla: las cifras agrupadas de tres en tres
 * (1,234,567), sin tocar lo que se guarda ni lo que se calcula.
 */
package io.github.nivaca.quietcalc

import java.text.DecimalFormatSymbols
import java.util.Locale

object Shown {
    // Una tira de cuatro o más cifras que no siga a un punto (ni a otra cifra)
    private val INTEGER = Regex("""(?<![.\d])\d{4,}""")

    /**
     * The separator of thousands for LOCALE. The decimal key is always a
     * point, so a language that writes a decimal comma gets a narrow space.
     */
    fun separator(locale: Locale = Locale.getDefault()): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        return if (symbols.decimalSeparator == '.') symbols.groupingSeparator.toString() else " "
    }

    /** TEXT with the integer part of every number grouped by thousands. */
    fun grouped(text: String, separator: String): String =
        INTEGER.replace(text) { match ->
            val digits = match.value
            // De derecha a izquierda, un separador cada tres cifras
            buildString {
                digits.forEachIndexed { k, c ->
                    if (k > 0 && (digits.length - k) % 3 == 0) append(separator)
                    append(c)
                }
            }
        }

    // Lo contrario: quita los separadores, para copiar el número tal cual
    fun plain(text: String, separator: String) = text.replace(separator, "")
}
