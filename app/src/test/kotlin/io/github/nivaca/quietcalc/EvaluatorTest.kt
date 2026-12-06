// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Pruebas de la calculadora: las operaciones, su precedencia, los paréntesis,
 * el porcentaje, los errores y el formato del resultado.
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
    }

    // 0.1 + 0.2 is not exactly 0.3 in binary; ten digits hide that
    @Test
    fun formatting() {
        assertEquals("0.3", calc("0.1+0.2"))
        assertEquals("0.3333333333", calc("1÷3"))
        assertEquals("1E+20", calc("100000000000×1000000000"))
    }

    @Test
    fun errors() {
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1÷0") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("(1+2") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1+") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("1..2") }
        assertThrows(Evaluator.Error::class.java) { Evaluator.evaluate("") }
    }
}
