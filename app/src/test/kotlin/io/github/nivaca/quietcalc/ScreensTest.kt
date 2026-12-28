// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de lo que protege las pantallas de la bóveda: que no se abran desde
 * fuera, que se cierren al dejar de verse y que girar el teléfono no las
 * rehaga. Leen el manifiesto y el código, pues en la JVM no hay pantallas.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScreensTest {
    private val sources = File("src/main/kotlin/io/github/nivaca/quietcalc")
    private fun source(name: String) = File(sources, "$name.kt").readText()

    // Las dos pantallas que se abren con el PIN
    private val behindThePin = listOf("VaultActivity", "SetupActivity")

    @Test
    fun notExportedAndKeptWhenThePhoneTurns() {
        val manifest = File("src/main/AndroidManifest.xml").readText()
        for (name in behindThePin) {
            val entry = Regex("""<activity\s+android:name="\.$name"[^>]*>""").find(manifest)!!.value
            assertTrue(name, "android:exported=\"false\"" in entry)
            assertTrue(name, "orientation|screenSize" in entry)
        }
    }

    @Test
    fun closedWhenNoLongerShown() {
        for (name in behindThePin) {
            val onStop = source(name).substringAfter("override fun onStop()").substringBefore("\n    }")
            // One finishes directly, the other through its own rule
            assertTrue(name, "finish()" in onStop || "closeIfLeft()" in onStop)
        }
    }

    @Test
    fun pastingOpensNothing() {
        // El portapapeles puede traer la dirección de un archivo: no se abre
        assertTrue("coerceToText(" !in source("MainActivity"))
    }

    @Test
    fun outOfScreenshots() {
        for (name in behindThePin) assertTrue(name, "FLAG_SECURE" in source(name))
        // Cada diálogo es otra ventana, y también debe protegerse
        for (name in behindThePin + listOf("Recovery", "Help")) {
            val dialogs = source(name).split("AlertDialog.Builder(").drop(1)
            assertTrue(name, dialogs.isNotEmpty())
            for (dialog in dialogs) {
                // The first call that shows it, after its builder
                val shown = Regex("""\n +\.show\w*\(\)""").find(dialog)!!.value.trim()
                assertEquals(name, ".showSecure()", shown)
            }
        }
    }
}
