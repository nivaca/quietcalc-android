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
    fun separatorByLanguage() {
        assertEquals(",", Shown.separator(Locale.US))
        // Con coma decimal, un espacio estrecho, pues la tecla decimal es un punto
        assertEquals(" ", Shown.separator(Locale.forLanguageTag("es-CO")))
        assertEquals(" ", Shown.separator(Locale.GERMANY))
    }
}
