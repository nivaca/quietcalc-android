// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de los esquemas fijos de colores: que existan en claro y en oscuro,
 * que todo texto se lea sobre su fondo y que un nombre desconocido deje la
 * paleta del sistema.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchemesTest {
    // Los esquemas fijos, en sus dos versiones
    private val fixed = Schemes.NAMES.filter { it != "system" }
        .flatMap { name -> listOf(false, true).map { dark -> Triple(name, dark, Schemes.fixed(name, dark)) } }

    @Test
    fun everyNameHasBothVersions() {
        assertEquals("system", Schemes.NAMES.first())
        for ((name, dark, scheme) in fixed) assertNotNull("$name dark=$dark", scheme)
        // Light and dark are not the same colours
        for (name in Schemes.NAMES.drop(1)) assertTrue(Schemes.fixed(name, false) != Schemes.fixed(name, true))
    }

    @Test
    fun systemAndUnknownNamesHaveNoFixedScheme() {
        assertNull(Schemes.fixed("system", false))
        assertNull(Schemes.fixed("system", true))
        // Un nombre de una versión futura, o estropeado, vuelve a la paleta del teléfono
        assertNull(Schemes.fixed("gingerbread", true))
        assertNull(Schemes.fixed("", false))
    }

    @Test
    fun everyTextCanBeRead() {
        for ((name, dark, scheme) in fixed) {
            val s = scheme!!
            // Lo que se escribe sobre cada tecla y sobre los fondos, al menos 4.5:1
            val pairs = mapOf(
                "text on background" to (s.text to s.background),
                "icon on background" to (s.icon to s.background),
                "result on background" to (s.result to s.background),
                "text on panel" to (s.text to s.panel),
                "icon on panel" to (s.icon to s.panel),
                "digit key" to (s.onDigit to s.digit),
                "operation key" to (s.onOperation to s.operation),
                "AC key" to (s.onStrong to s.strong),
                "= key" to (s.onEquals to s.equals),
            )
            for ((what, pair) in pairs) {
                val ratio = Schemes.contrast(pair.first, pair.second)
                assertTrue("$name dark=$dark: $what is $ratio:1", ratio >= 4.5)
            }
        }
    }

    @Test
    fun contrastIsAsWcagCountsIt() {
        assertEquals(21.0, Schemes.contrast(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        assertEquals(1.0, Schemes.contrast(0xFF33B5E5.toInt(), 0xFF33B5E5.toInt()), 0.001)
        // El orden de los dos colores no importa
        assertEquals(Schemes.contrast(0xFF00796B.toInt(), 0xFFFFFFFF.toInt()),
            Schemes.contrast(0xFFFFFFFF.toInt(), 0xFF00796B.toInt()), 0.0)
    }

    @Test
    fun everyColourIsOpaque() {
        for ((name, dark, scheme) in fixed) {
            val s = scheme!!
            val colours = listOf(s.background, s.panel, s.text, s.icon, s.result, s.cursor, s.digit, s.onDigit,
                s.operation, s.onOperation, s.strong, s.onStrong, s.equals, s.onEquals)
            for (c in colours) assertEquals("$name dark=$dark", 0xFF, c ushr 24)
        }
    }
}
