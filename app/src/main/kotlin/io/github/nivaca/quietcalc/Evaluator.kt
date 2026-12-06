// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La calculadora de verdad: evalúa una expresión con las cuatro operaciones,
 * el porcentaje y los paréntesis, por descenso recursivo, sin bibliotecas.
 */
package io.github.nivaca.quietcalc

import java.math.BigDecimal
import java.math.MathContext

object Evaluator {
    /** Thrown for any expression that cannot be computed. */
    class Error(message: String) : Exception(message)

    fun evaluate(text: String): Double {
        val parser = Parser(text.replace(" ", ""))
        val value = parser.expression()
        // Lo que sobre al final (un paréntesis suelto, dos números seguidos) es un error
        if (!parser.atEnd()) throw Error("unexpected '${parser.peek()}'")
        if (value.isNaN() || value.isInfinite()) throw Error("no result")
        return value
    }

    // Diez cifras significativas, sin ceros de sobra.
    fun format(value: Double): String {
        if (value == 0.0) return "0"
        val rounded = BigDecimal(value).round(MathContext(10)).stripTrailingZeros()
        val plain = rounded.toPlainString()
        // Very large or very small numbers: in scientific notation, which is shorter
        return if (plain.length > 16) rounded.toString() else plain
    }

    private class Parser(val s: String) {
        var i = 0
        fun atEnd() = i >= s.length
        fun peek() = if (atEnd()) '\u0000' else s[i]

        // expression := term (('+' | '−') term)*
        fun expression(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { i++; v += term() }
                    '-', '−' -> { i++; v -= term() }
                    else -> return v
                }
            }
        }

        // term := factor (('×' | '÷') factor)*
        fun term(): Double {
            var v = factor()
            while (true) {
                when (peek()) {
                    '×', '*' -> { i++; v *= factor() }
                    '÷', '/' -> {
                        i++
                        val d = factor()
                        if (d == 0.0) throw Error("division by zero")
                        v /= d
                    }
                    else -> return v
                }
            }
        }

        // Un signo delante, luego un número o un paréntesis, y los % detrás.
        fun factor(): Double {
            if (peek() == '-' || peek() == '−') { i++; return -factor() }
            if (peek() == '+') { i++; return factor() }
            var v = if (peek() == '(') {
                i++
                val inner = expression()
                if (peek() != ')') throw Error("missing ')'")
                i++
                inner
            } else {
                number()
            }
            // Each % divides by a hundred
            while (peek() == '%') { i++; v /= 100 }
            return v
        }

        fun number(): Double {
            val start = i
            while (!atEnd() && (s[i].isDigit() || s[i] == '.')) i++
            val digits = s.substring(start, i)
            if (digits.isEmpty() || digits == ".") throw Error("number expected")
            return digits.toDoubleOrNull() ?: throw Error("bad number '$digits'")
        }
    }
}
