// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de la calculadora: las operaciones, su precedencia, los paréntesis,
 * el porcentaje, las teclas científicas, los errores y el formato del
 * resultado.
 */
package io.github.nivaca.quietcalc

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EvaluatorTest {
    private fun calc(text: String) = Evaluator.format(Evaluator.evaluate(text))

    @Test
    fun arithmetic() {
        assertEquals("7", calc("3+4"))
        assertEquals("6", calc("2×3"))
        assertEquals("2.5", calc("5÷2"))
        assertEquals("-1", calc("3−4"))
    }

    @Test
    fun precedenceAndParentheses() {
        assertEquals("14", calc("2+3×4"))
        assertEquals("20", calc("(2+3)×4"))
        assertEquals("-5", calc("−(2+3)"))
    }

    @Test
    fun percent() {
        assertEquals("0.5", calc("50%"))
        assertEquals("25", calc("50%×50"))
        // After + or −, a percentage of what comes before
        assertEquals("55", calc("50+10%"))
        assertEquals("45", calc("50−10%"))
        assertEquals("33", calc("20+10+10%"))
        // Con × o ÷ es un número más
        assertEquals("5", calc("50×10%"))
        assertEquals("50.2", calc("50+10%×2"))
        assertEquals("60", calc("(50+10%)+5"))
        assertEquals("50.01", calc("50+10%^2"))
    }

    // 0.1 + 0.2 is not exactly 0.3 in binary; fifteen digits hide that
    @Test
    fun formatting() {
        assertEquals("0.3", calc("0.1+0.2"))
        // Quince cifras: un producto grande sale exacto
        assertEquals("123456789123000", calc("123456789123×1000"))
        assertEquals("0.333333333333333", calc("1÷3"))
        assertEquals("1E20", calc("100000000000×1000000000"))
        // A result in that notation can be used again
        assertEquals("2E20", calc("1E20×2"))
    }

    @Test
    fun errors() {
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1÷0") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("(1+2))") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1+") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1..2") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("") }
    }

    // Un paréntesis abierto al final se cierra solo, y se multiplica sin ×
    @Test
    fun openBracketsAndImplicitProduct() {
        assertEquals("3", calc("(1+2"))
        assertEquals("10", calc("2(3+2)"))
        assertEquals("12", calc("(1+2)(2+2)"))
        assertEquals("6.28318530717959", calc("2π"))
    }

    @Test
    fun scientific() {
        assertEquals("3", calc("√9"))
        assertEquals("5", calc("√(9+16)"))
        assertEquals("512", calc("2^3^2"))
        assertEquals("-4", calc("−2^2"))
        assertEquals("0.5", calc("2^−1"))
        assertEquals("120", calc("5!"))
        assertEquals("1", calc("ln(e)"))
        assertEquals("3", calc("log(1000)"))
        assertEquals("3.14159265358979", calc("π"))
    }

    // Trigonometry in radians by default, and in degrees when asked
    @Test
    fun trigonometry() {
        assertEquals("0", calc("sin(π)"))
        assertEquals("1", calc("cos(0)"))
        assertEquals("0.5", Evaluator.format(Evaluator.evaluate("sin(30)", degrees = true)))
        assertEquals("1", Evaluator.format(Evaluator.evaluate("tan(45)", degrees = true)))
        assertEquals("90", Evaluator.format(Evaluator.evaluate("sin⁻¹(1)", degrees = true)))
        assertEquals("1.5707963267949", calc("sin⁻¹(1)"))
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("tan(90)", degrees = true) }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("sin⁻¹(2)") }
    }

    @Test
    fun scientificErrors() {
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("√−4") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("2.5!") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("171!") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("ln(0)") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("log(−1)") }
    }

    // What decides whether the live result is shown
    @Test
    fun operations() {
        assertEquals(false, Evaluator.hasOperation("1234"))
        assertEquals(false, Evaluator.hasOperation("3.1.41"))
        assertEquals(false, Evaluator.hasOperation("1E20"))
        assertEquals(true, Evaluator.hasOperation("1+2"))
        assertEquals(true, Evaluator.hasOperation("2π"))
        assertEquals(true, Evaluator.hasOperation("sin(1"))
        assertEquals(true, Evaluator.hasOperation("2e"))
    }
}
