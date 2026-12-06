// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La cara visible de la app: una calculadora corriente. Si lo que se escribe
 * antes de = es el PIN, abre la bóveda en lugar de calcular; si no, calcula.
 * La primera vez, sin PIN, pide elegirlo.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import java.util.concurrent.Executors

class CalculatorActivity : Activity() {

    companion object {
        // The keys, row by row; "=" takes the whole last row
        private val KEYS = listOf(
            "C", "(", ")", "÷",
            "7", "8", "9", "×",
            "4", "5", "6", "−",
            "1", "2", "3", "+",
            "%", "0", ".", "⌫",
        )

        // Puesto por la calculadora tras el PIN y gastado por la bóveda: solo
        // se abre una vez por PIN, aunque algo intente lanzarla de nuevo
        @Volatile
        var unlocked = false
    }

    private lateinit var display: TextView
    private lateinit var preview: TextView
    private var expression = ""
    // PBKDF2 is slow on purpose: the PIN is checked off the main thread
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(buildUi())
        // Sin PIN todavía: lo primero es elegirlo
        if (!Pin.isSet(this)) startActivity(Intent(this, SetupActivity::class.java))
    }

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            padForSystemBars(dp(16))
        }
        display = TextView(this).apply {
            textSize = 40f
            gravity = Gravity.END
            maxLines = 2
            text = "0"
        }
        preview = TextView(this).apply {
            textSize = 22f
            gravity = Gravity.END
            alpha = 0.6f
        }
        root.addView(display, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        root.addView(preview, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Cuatro columnas iguales; las filas reparten el alto
        val grid = GridLayout(this).apply { columnCount = 4 }
        val rows = KEYS.size / 4 + 1
        KEYS.forEachIndexed { index, key ->
            grid.addView(key(key), cell(index / 4, index % 4, 1))
        }
        grid.addView(key("="), cell(rows - 1, 0, 4))
        root.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 2f))
        return root
    }

    private fun cell(row: Int, column: Int, span: Int) = GridLayout.LayoutParams(
        GridLayout.spec(row, 1f),
        GridLayout.spec(column, span, 1f),
    ).apply {
        width = 0
        height = 0
    }

    private fun key(label: String) = Button(this).apply {
        text = label
        textSize = 24f
        isAllCaps = false
        if (label == "=") setTypeface(typeface, Typeface.BOLD)
        setOnClickListener { press(label) }
    }

    private fun press(key: String) {
        when (key) {
            "C" -> expression = ""
            "⌫" -> expression = expression.dropLast(1)
            "=" -> { equals(); return }
            else -> expression += key
        }
        update()
    }

    private fun update() {
        display.text = expression.ifEmpty { "0" }
        // The running result, only once there is an operation to show
        preview.text = if (expression.any { it in "+−×÷%" }) {
            try { Evaluator.format(Evaluator.evaluate(expression)) } catch (_: Evaluator.Error) { "" }
        } else ""
    }

    private fun equals() {
        val typed = expression
        // Solo cifras y puntos pueden ser el PIN; lo demás se calcula sin más
        if (!Pin.isValid(typed)) { compute(typed); return }
        worker.execute {
            val ok = Pin.check(this, typed)
            runOnUiThread {
                if (ok) {
                    expression = ""
                    update()
                    unlocked = true
                    startActivity(Intent(this, VaultActivity::class.java))
                } else {
                    compute(typed)
                }
            }
        }
    }

    private fun compute(text: String) {
        if (text.isEmpty()) return
        try {
            expression = Evaluator.format(Evaluator.evaluate(text))
            update()
            preview.text = ""
        } catch (_: Evaluator.Error) {
            preview.text = getString(R.string.error)
        }
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
