// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de cómo se muestran los números: la agrupación de las cifras y el
 * separador según el idioma.
 */
package io.github.nivaca.quietcalc

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class ShownTest {
    @Test
    fun grouping() {
        assertEquals("1,234,567", Shown.grouped("1234567", ","))
        assertEquals("123", Shown.grouped("123", ","))
        // Decimals and exponents are left alone
        assertEquals("1,234.56789", Shown.grouped("1234.56789", ","))
        assertEquals("1E20", Shown.grouped("1E20", ","))
        assertEquals("12,345+6,789×2", Shown.grouped("12345+6789×2", ","))
        // Un PIN con puntos se agrupa como cualquier número
        assertEquals("3.1.41", Shown.grouped("3.1.41", ","))
        assertEquals("1234567", Shown.plain("1,234,567", ","))
    }

    @Test
    fun spacing() {
        val t = Shown.THIN
        assertEquals("12${t}+${t}5", Shown.spaced("12+5"))
        assertEquals("2${t}×${t}(3${t}−${t}1)", Shown.spaced("2×(3−1)"))
        // A minus that begins a number is a sign, and keeps close to it
        assertEquals("−5${t}×${t}−2", Shown.spaced("−5×−2"))
        assertEquals("(−1)", Shown.spaced("(−1)"))
        assertEquals("10%${t}÷${t}2", Shown.spaced("10%÷2"))
    }

    @Test
    fun separatorByLanguage() {
        assertEquals(",", Shown.separator(Locale.US))
        // Con coma decimal, un espacio estrecho, pues la tecla decimal es un punto
        assertEquals(" ", Shown.separator(Locale.forLanguageTag("es-CO")))
        assertEquals(" ", Shown.separator(Locale.GERMANY))
    }
}
