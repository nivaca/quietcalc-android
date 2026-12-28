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

    @Test
    fun theIconHasFixedColours() {
        val colours = Regex("""<color name="([a-z_]+)">([^<]+)</color>""")
            .findAll(res("res/values/icon_colors.xml")).associate { it.groupValues[1] to it.groupValues[2] }
        // Ni la paleta del sistema ni transparencias: el color, escrito
        for ((name, value) in colours) assertTrue(name, Regex("#FF[0-9A-F]{6}").matches(value))
        val drawing = res("res/drawable/ic_launcher_foreground.xml") + res("res/mipmap-anydpi/ic_launcher.xml")
        val used = Regex("@color/([a-z_]+)").findAll(drawing).map { it.groupValues[1] }.toSet()
        assertEquals(colours.keys, used)
        // No dark version of the icon or its colours in any other folder
        val others = File("src/main/res").walk().filter { it.isFile && it.parentFile.name != "values" }
            .filter { it.name == "icon_colors.xml" || "name=\"icon_" in it.takeIf { f -> f.extension == "xml" }?.readText().orEmpty() }
        assertEquals(emptyList<File>(), others.toList())
    }

    @Test
    fun thereIsOneLauncherEntry() {
        val manifest = res("AndroidManifest.xml")
        val entry = Regex("""<activity-alias(.*?)</activity-alias>""", RegexOption.DOT_MATCHES_ALL).findAll(manifest)
            .map { it.groupValues[1] }.single()
        // El nombre de siempre, para los accesos directos ya puestos
        assertTrue("android:name=\"${LauncherIcon.ENTRY}\"" in entry)
        assertTrue("android:targetActivity=\".MainActivity\"" in entry)
        assertTrue("android.intent.category.LAUNCHER" in entry)
        assertTrue("android:icon=\"@mipmap/ic_launcher\"" in entry)
        assertTrue("android:enabled" !in entry)
        // App turns it on again after 1.7 and 1.8: it has to be in the manifest
        assertTrue(Regex("""<application\s+android:name="\.App"""").containsMatchIn(manifest))
        // La calculadora misma no es una entrada del lanzador
        val main = Regex("""<activity\s+android:name="\.MainActivity"[^>]*>""").find(manifest)!!.value
        assertTrue(main.endsWith("/>"))
    }

    @Test
    fun theNameSaysOnlyCalculator() {
        // En el lanzador, en la notificación y sobre la huella
        for ((folder, name) in listOf("values" to "Calculator", "values-es" to "Calculadora")) {
            val strings = res("res/$folder/strings.xml")
            for (key in listOf("app_name", "notif_channel", "fingerprint_title"))
                assertTrue("$folder: $key", "<string name=\"$key\">$name</string>" in strings)
        }
    }
}
