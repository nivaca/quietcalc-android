// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de lo que protege las pantallas de la bóveda: que no se abran desde
 * fuera, que se cierren al dejar de verse y que girar el teléfono no las
 * rehaga. Leen el manifiesto y el código, pues en la JVM no hay pantallas.
 */
package io.github.nivaca.quietcalc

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
}
