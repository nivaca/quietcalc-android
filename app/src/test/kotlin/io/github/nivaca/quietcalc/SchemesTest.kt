// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de los esquemas fijos de colores: que existan en claro y en oscuro,
 * que todo texto se lea sobre su fondo y que un nombre desconocido deje la
 * paleta del sistema. También, que cada esquema tenga su icono, con los mismos
 * colores, y su entrada en el manifiesto.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import java.io.File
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

    // Los archivos de la app, desde la carpeta del módulo (donde Gradle corre las pruebas)
    private fun res(path: String) = File("src/main/$path").readText()

    // name="icon_holo_equals" -> "#FF007EA7", of one colours file
    private fun iconColours(path: String): Map<String, String> =
        Regex("""<color name="([a-z_]+)">([^<]+)</color>""").findAll(res(path))
            .associate { it.groupValues[1] to it.groupValues[2] }

    @Test
    fun theIconsHaveTheColoursOfTheKeys() {
        for ((path, dark) in listOf("res/values/icon_colors.xml" to false, "res/values-night/icon_colors.xml" to true)) {
            val colours = iconColours(path)
            for (name in Schemes.NAMES.drop(1)) {
                val s = Schemes.fixed(name, dark)!!
                val expected = mapOf("background" to s.background, "operation" to s.operation,
                    "on_operation" to s.onOperation, "equals" to s.equals, "on_equals" to s.onEquals)
                for ((role, colour) in expected) {
                    val written = colours.getValue("icon_${name}_$role")
                    assertEquals("$path: icon_${name}_$role", String.format("#%08X", colour), written.uppercase())
                }
            }
            // Los del sistema salen de la paleta de Android, como las teclas
            for (role in listOf("background", "operation", "on_operation", "equals", "on_equals"))
                assertTrue("$path: icon_system_$role", colours.getValue("icon_system_$role").startsWith("@android:color/system_"))
        }
    }

    @Test
    fun everySchemeHasItsLauncherEntry() {
        assertEquals(Schemes.NAMES.toSet(), Schemes.LAUNCHERS.keys)
        val manifest = res("AndroidManifest.xml")
        val aliases = Regex("""<activity-alias(.*?)</activity-alias>""", RegexOption.DOT_MATCHES_ALL).findAll(manifest)
            .map { it.groupValues[1] }.toList()
        assertEquals(Schemes.LAUNCHERS.size, aliases.size)
        for ((name, alias) in Schemes.LAUNCHERS) {
            val entry = aliases.single { "android:name=\"$alias\"" in it }
            // Each one opens the calculator from the launcher, with the icon of its colours
            assertTrue(alias, "android:targetActivity=\".MainActivity\"" in entry)
            assertTrue(alias, "android.intent.category.LAUNCHER" in entry)
            val icon = if (name == "system") "@mipmap/ic_launcher" else "@mipmap/ic_launcher_$name"
            assertTrue(alias, "android:icon=\"$icon\"" in entry)
            // Solo la del sistema está activa al instalar
            assertEquals(alias, name != "system", "android:enabled=\"false\"" in entry)
            assertTrue(alias, "ic_launcher_foreground_$name" in res("res/mipmap-anydpi/${icon.removePrefix("@mipmap/")}.xml"))
        }
        // El cambio de entrada lo hace App al salir de la app: debe estar en el manifiesto
        assertTrue(Regex("""<application\s+android:name="\.App"""").containsMatchIn(manifest))
        // The calculator itself is no longer a launcher entry
        val main = Regex("""<activity\s+android:name="\.MainActivity"[^>]*>""").find(manifest)!!.value
        assertTrue(main.endsWith("/>"))
    }
}
