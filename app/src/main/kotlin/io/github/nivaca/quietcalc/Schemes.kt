// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los esquemas de colores fijos de la calculadora, para quien prefiera el
 * aspecto de las calculadoras de otras versiones de Android al de la paleta
 * del sistema: Material (de Android 5 a 11) y Holo (Android 4). Cada uno tiene
 * su versión clara y su versión oscura. Son solo colores, elegidos aquí; la
 * forma de las teclas no cambia. Sin Context, para poder probarlos en la JVM.
 */
package io.github.nivaca.quietcalc

/** Every colour the calculator draws with, as 0xAARRGGBB. */
data class Scheme(
    val background: Int, val panel: Int, val text: Int, val icon: Int,
    val result: Int, val cursor: Int,
    val digit: Int, val onDigit: Int,
    val operation: Int, val onOperation: Int,
    val strong: Int, val onStrong: Int,
    val equals: Int, val onEquals: Int,
)

object Schemes {
    /** The names kept in the preferences, in the order of the menu; "system" is the phone's palette. */
    val NAMES = listOf("system", "material", "holo")

    // La entrada del lanzador (activity-alias del manifiesto) de cada esquema,
    // con su icono; la primera conserva el nombre de antes de la 1.7
    val LAUNCHERS = mapOf("system" to ".CalculatorActivity", "material" to ".IconMaterial", "holo" to ".IconHolo")

    // Material: teclas grises, operaciones en verde azulado, AC en naranja
    private val MATERIAL_LIGHT = Scheme(
        background = rgb(0xFAFAFA), panel = rgb(0xEEEEEE), text = rgb(0x212121), icon = rgb(0x616161),
        result = rgb(0x00796B), cursor = rgb(0x009688),
        digit = rgb(0xE0E0E0), onDigit = rgb(0x212121),
        operation = rgb(0xB2DFDB), onOperation = rgb(0x004D40),
        strong = rgb(0xFFCCBC), onStrong = rgb(0xA6300B),
        equals = rgb(0x00796B), onEquals = rgb(0xFFFFFF),
    )
    private val MATERIAL_DARK = Scheme(
        background = rgb(0x212121), panel = rgb(0x303030), text = rgb(0xFFFFFF), icon = rgb(0xBDBDBD),
        result = rgb(0x64FFDA), cursor = rgb(0x1DE9B6),
        digit = rgb(0x424242), onDigit = rgb(0xFFFFFF),
        operation = rgb(0x00574B), onOperation = rgb(0xE0F2F1),
        strong = rgb(0x5D4037), onStrong = rgb(0xFFCCBC),
        equals = rgb(0x1DE9B6), onEquals = rgb(0x00251A),
    )

    // Holo: negro y cian, o gris claro y un cian más oscuro, que se lea
    private val HOLO_LIGHT = Scheme(
        background = rgb(0xF3F3F3), panel = rgb(0xE6E6E6), text = rgb(0x000000), icon = rgb(0x5A5A5A),
        result = rgb(0x00749A), cursor = rgb(0x33B5E5),
        digit = rgb(0xFFFFFF), onDigit = rgb(0x222222),
        operation = rgb(0xE0E0E0), onOperation = rgb(0x00658A),
        strong = rgb(0xB3E5FC), onStrong = rgb(0x01579B),
        equals = rgb(0x007EA7), onEquals = rgb(0xFFFFFF),
    )
    private val HOLO_DARK = Scheme(
        background = rgb(0x000000), panel = rgb(0x1B1B1B), text = rgb(0xFFFFFF), icon = rgb(0x9E9E9E),
        result = rgb(0x33B5E5), cursor = rgb(0x33B5E5),
        digit = rgb(0x2B2B2B), onDigit = rgb(0xFFFFFF),
        operation = rgb(0x1B1B1B), onOperation = rgb(0x33B5E5),
        strong = rgb(0x0099CC), onStrong = rgb(0x000000),
        equals = rgb(0x33B5E5), onEquals = rgb(0x000000),
    )

    /** The fixed scheme of NAME, light or DARK; null for "system" or a name not known. */
    fun fixed(name: String, dark: Boolean): Scheme? = when (name) {
        "material" -> if (dark) MATERIAL_DARK else MATERIAL_LIGHT
        "holo" -> if (dark) HOLO_DARK else HOLO_LIGHT
        else -> null
    }

    /** The contrast ratio of two colours, from 1 to 21 (as WCAG counts it). */
    fun contrast(a: Int, b: Int): Double {
        val (high, low) = listOf(luminance(a), luminance(b)).sortedDescending()
        return (high + 0.05) / (low + 0.05)
    }

    // La luminancia relativa: cada canal, de sRGB a lineal
    private fun luminance(colour: Int): Double {
        fun linear(shift: Int): Double {
            val c = (colour shr shift and 0xFF) / 255.0
            return if (c <= 0.03928) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * linear(16) + 0.7152 * linear(8) + 0.0722 * linear(0)
    }

    // Opaque, always
    private fun rgb(value: Int) = (0xFF shl 24) or value
}
