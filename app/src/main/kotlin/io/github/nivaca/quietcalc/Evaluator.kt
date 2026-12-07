// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La calculadora de verdad: evalúa una expresión por descenso recursivo, sin
 * bibliotecas. Tiene las cuatro operaciones, el porcentaje (tras + o −, de lo
 * anterior) y los paréntesis,
 * y las teclas científicas: potencias, raíz, factorial, π y e, logaritmos y
 * funciones trigonométricas (en radianes o en grados).
 */
package io.github.nivaca.quietcalc

import java.math.BigDecimal
import java.math.MathContext
import kotlin.math.PI
import kotlin.math.E

object Evaluator {
    /** Thrown for any expression that cannot be computed. */
    class Error(message: String) : Exception(message)

    // Las funciones que se escriben con su nombre y un paréntesis, como en las teclas
    private val FUNCTIONS = listOf("sin⁻¹", "cos⁻¹", "tan⁻¹", "sin", "cos", "tan", "ln", "log")

    // Un paréntesis sin cerrar al final se da por cerrado, como al escribir
    fun evaluate(text: String, degrees: Boolean = false): Double {
        val parser = Parser(text.replace(" ", ""), degrees)
        val value = parser.expression()
        // Lo que sobre al final (un paréntesis suelto, dos operadores) es un error
        if (!parser.atEnd()) throw Error("unexpected '${parser.peek()}'")
        if (value.isNaN() || value.isInfinite()) throw Error("no result")
        return value
    }

    // Quince cifras significativas (lo que un double guarda con certeza), sin ceros de sobra.
    fun format(value: Double): String {
        if (value == 0.0) return "0"
        val rounded = BigDecimal(value).round(MathContext(15)).stripTrailingZeros()
        val plain = rounded.toPlainString()
        // Very large or very small numbers: in scientific notation, which is shorter
        return if (plain.length > 16) rounded.toString().replace("E+", "E") else plain
    }

    /** Whether TEXT has something to compute, and is not just a number. */
    fun hasOperation(text: String) =
        text.any { it in "+−-×÷*/%^!√π()" } || FUNCTIONS.any { it in text } ||
            text.replace("E", "").contains('e')

    private class Parser(val s: String, val degrees: Boolean) {
        var i = 0
        // Si el último término leído era solo un porcentaje, como el 10% de 50+10%
        var percentTerm = false
        // Whether the last postfix() ended with %
        var endedInPercent = false
        fun atEnd() = i >= s.length
        fun peek() = if (atEnd()) '\u0000' else s[i]

        // expression := term (('+' | '−') term)*
        // Tras + o −, un porcentaje solo es de lo anterior: 50+10% = 55, 50−10% = 45.
        fun expression(): Double {
            var v = term()
            while (true) {
                when (peek()) {
                    '+' -> { i++; val t = term(); v += if (percentTerm) v * t else t }
                    '-', '−' -> { i++; val t = term(); v -= if (percentTerm) v * t else t }
                    else -> return v
                }
            }
        }

        // term := unary (('×' | '÷') unary | unary)*, the last one a product
        // without sign, as in 2π or 3(4+1)
        fun term(): Double {
            var v = unary()
            // A single factor ending in %; any × or ÷ after it makes it plain
            percentTerm = endedInPercent
            while (true) {
                if (peek() == '×' || peek() == '*' || peek() == '÷' || peek() == '/' || startsPrimary()) {
                    percentTerm = false
                }
                when {
                    peek() == '×' || peek() == '*' -> { i++; v *= unary() }
                    peek() == '÷' || peek() == '/' -> {
                        i++
                        val d = unary()
                        if (d == 0.0) throw Error("division by zero")
                        v /= d
                    }
                    startsPrimary() -> v *= power()
                    else -> return v
                }
            }
        }

        // Un signo delante; −2^2 es −(2^2), como en papel.
        fun unary(): Double = when (peek()) {
            '-', '−' -> { i++; -unary() }
            '+' -> { i++; unary() }
            else -> power()
        }

        // power := postfix ('^' unary)?, right-associative: 2^3^2 = 2^9
        fun power(): Double {
            val base = postfix()
            if (peek() != '^') return base
            i++
            val v = Math.pow(base, unary())
            // 10%^2 ya no es un porcentaje suelto
            endedInPercent = false
            return v
        }

        // Los % y los ! detrás de un número o de un paréntesis.
        fun postfix(): Double {
            var v = primary()
            endedInPercent = false
            while (true) {
                when (peek()) {
                    '%' -> { i++; v /= 100; endedInPercent = true }
                    '!' -> { i++; v = factorial(v); endedInPercent = false }
                    else -> return v
                }
            }
        }

        fun startsPrimary(): Boolean {
            val c = peek()
            return c.isDigit() || c == '.' || c == '(' || c == '√' || c == 'π' ||
                c == 'e' || FUNCTIONS.any { s.startsWith(it, i) }
        }

        fun primary(): Double {
            val c = peek()
            // La raíz toma lo que sigue: √9, √(9+7), √2^2 = √(2^2)
            if (c == '√') {
                i++
                val v = power()
                if (v < 0) throw Error("square root of a negative number")
                return Math.sqrt(v)
            }
            if (c == 'π') { i++; return PI }
            if (c == '(') { i++; return group() }
            FUNCTIONS.firstOrNull { s.startsWith(it, i) }?.let { name ->
                i += name.length
                // The bracket after the name, written by the key
                if (peek() != '(') throw Error("'(' expected after $name")
                i++
                return apply(name, group())
            }
            // e alone is the constant; the E of 1E20 belongs to a number
            if (c == 'e') { i++; return E }
            return number()
        }

        // Lo de dentro de un paréntesis ya abierto, y su cierre (que puede faltar al final).
        fun group(): Double {
            val inner = expression()
            when {
                peek() == ')' -> i++
                !atEnd() -> throw Error("missing ')'")
            }
            return inner
        }

        fun apply(name: String, x: Double): Double {
            // Grados o radianes, según la tecla Rad/Deg
            val toRad = if (degrees) PI / 180 else 1.0
            val fromRad = if (degrees) 180 / PI else 1.0
            return when (name) {
                "sin" -> exactTrig(Math.sin(x * toRad))
                "cos" -> exactTrig(Math.cos(x * toRad))
                "tan" -> {
                    val c = exactTrig(Math.cos(x * toRad))
                    if (c == 0.0) throw Error("tan of a right angle")
                    exactTrig(Math.sin(x * toRad)) / c
                }
                "sin⁻¹" -> { inRange(x); Math.asin(x) * fromRad }
                "cos⁻¹" -> { inRange(x); Math.acos(x) * fromRad }
                "tan⁻¹" -> Math.atan(x) * fromRad
                "ln" -> { positive(x); Math.log(x) }
                "log" -> { positive(x); Math.log10(x) }
                else -> throw Error("unknown function $name")
            }
        }

        // sin(π) da 1.2E−16 en coma flotante: tan cerca de cero, es cero.
        fun exactTrig(v: Double) = if (Math.abs(v) < 1e-12) 0.0 else v

        fun inRange(x: Double) { if (x < -1 || x > 1) throw Error("out of range") }
        fun positive(x: Double) { if (x <= 0) throw Error("logarithm of $x") }

        fun factorial(x: Double): Double {
            // Only whole numbers, and up to 170! (171! no longer fits a Double)
            if (x < 0 || x != Math.floor(x) || x > 170) throw Error("factorial of $x")
            var r = 1.0
            for (k in 2..x.toInt()) r *= k
            return r
        }

        // Cifras y un punto; detrás, quizá un exponente como el de 1E20 o 3E-7.
        fun number(): Double {
            val start = i
            while (!atEnd() && (s[i].isDigit() || s[i] == '.')) i++
            if (peek() == 'E') {
                var j = i + 1
                if (j < s.length && (s[j] == '-' || s[j] == '−' || s[j] == '+')) j++
                if (j < s.length && s[j].isDigit()) {
                    i = j
                    while (!atEnd() && s[i].isDigit()) i++
                }
            }
            val digits = s.substring(start, i).replace('−', '-')
            if (digits.isEmpty() || digits == ".") throw Error("number expected")
            return digits.toDoubleOrNull() ?: throw Error("bad number '$digits'")
        }
    }
}
