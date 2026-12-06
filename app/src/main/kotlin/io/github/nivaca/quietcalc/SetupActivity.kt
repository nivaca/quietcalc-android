// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Elegir el PIN de la bóveda: la primera vez, desde la calculadora, y después
 * desde la bóveda misma (que ya pidió el PIN anterior para abrirse).
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.text.method.DigitsKeyListener
import android.text.method.PasswordTransformationMethod
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class SetupActivity : Activity() {

    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No screenshots, and nothing in the recent apps' preview
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            padForSystemBars(dp(20))
        }
        root.addView(titleView(getString(R.string.setup_title)))
        root.addView(TextView(this).apply {
            text = getString(R.string.setup_explain)
            textSize = 16f
        })
        val pin = pinField(R.string.setup_pin)
        val again = pinField(R.string.setup_again)
        root.addView(pin)
        root.addView(again)
        val save = Button(this).apply { text = getString(R.string.save) }
        root.addView(save)
        setContentView(root)

        save.setOnClickListener {
            val a = pin.text.toString()
            val b = again.text.toString()
            when {
                !Pin.isValid(a) -> pin.error = getString(R.string.setup_invalid)
                a != b -> again.error = getString(R.string.setup_mismatch)
                else -> {
                    save.isEnabled = false
                    // La derivación tarda: fuera del hilo de la ventana
                    worker.execute {
                        Pin.save(this, a)
                        runOnUiThread {
                            Toast.makeText(this, R.string.setup_saved, Toast.LENGTH_SHORT).show()
                            finish()
                        }
                    }
                }
            }
        }
    }

    private fun pinField(hint: Int) = EditText(this).apply {
        this.hint = getString(hint)
        // Solo cifras y puntos, y tantos puntos como se quiera
        keyListener = DigitsKeyListener.getInstance(Pin.ALLOWED)
        // The number keyboard, with its point; then hide what is typed
        setRawInputType(
            InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL or
                InputType.TYPE_NUMBER_VARIATION_PASSWORD
        )
        transformationMethod = PasswordTransformationMethod.getInstance()
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
