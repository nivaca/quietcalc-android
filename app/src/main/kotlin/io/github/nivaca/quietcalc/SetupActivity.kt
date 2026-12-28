// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Elegir el PIN de la bóveda: la primera vez, desde la calculadora, y después
 * desde la bóveda misma (que ya pidió el PIN anterior para abrirse). El PIN
 * se escribe dos veces con un teclado propio, como el de la calculadora: el
 * del sistema no siempre tiene el punto. Al final se muestra el código de
 * recuperación nuevo y, si el teléfono tiene una huella, se ofrece pedirla.
 * Con EXTRA_DECOY se elige en cambio el PIN señuelo, sin código ni huella.
 * Ninguno de los dos puede ser igual al otro. Antes del primer PIN se
 * muestran los riesgos. Con EXTRA_PRETEND (desde la
 * bóveda del señuelo) todo se ve igual, pero no se guarda nada.
 * Una vez que hay PIN, se cierra en cuanto deja de verse, como la bóveda: si
 * no, se podría volver a ella desde las apps recientes, sin el PIN.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import android.app.Activity
import android.app.AlertDialog
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class SetupActivity : Activity() {

    // En Android 12, el idioma elegido en el menú; después lo pone el sistema
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Language.wrap(newBase))

    companion object {
        /** Choose the decoy PIN instead of the vault's. */
        const val EXTRA_DECOY = "decoy"
        /** Opened from the decoy's vault: it looks the same, but saves nothing. */
        const val EXTRA_PRETEND = "pretend"
    }

    private val decoy by lazy { intent.getBooleanExtra(EXTRA_DECOY, false) }
    private val pretend by lazy { intent.getBooleanExtra(EXTRA_PRETEND, false) }

    private val worker = Executors.newSingleThreadExecutor()
    private lateinit var palette: Palette
    private lateinit var prompt: TextView
    private lateinit var dots: TextView
    private lateinit var message: TextView
    private lateinit var done: Key

    private var typed = ""
    // The first PIN, while it is typed again; null before that
    private var first: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // No screenshots, and nothing in the recent apps' preview
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        palette = Palette(this)
        window.setBackgroundDrawable(ColorDrawable(palette.background))
        darkBarIcons(!palette.dark)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            padForSystemBars(dp(16))
        }
        root.addView(text(getString(if (decoy) R.string.decoy_title else R.string.setup_title), 26f, palette.text))
        root.addView(text(getString(if (decoy) R.string.decoy_explain else R.string.setup_explain), 16f, palette.icon).apply {
            setPadding(0, dp(8), 0, 0)
        })
        // El paso, los puntos del PIN y los avisos, en el espacio de arriba
        val middle = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        prompt = text(getString(R.string.setup_pin), 20f, palette.text).apply { gravity = Gravity.CENTER }
        dots = text("", 36f, palette.text).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.3f
            setPadding(0, dp(12), 0, dp(12))
        }
        message = text("", 16f, palette.result).apply { gravity = Gravity.CENTER }
        middle.addView(prompt)
        middle.addView(dots)
        middle.addView(message)
        root.addView(middle, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // Cifras, el punto y el borrado, en tres filas de teclas redondas
        val grid = KeyGrid(this).apply { rows = 3; tallAs = 3 }
        for (label in listOf("7", "8", "9", "⌫", "4", "5", "6", ".", "1", "2", "3", "0")) {
            val key = if (label == "⌫") Key(this, label, getDrawable(R.drawable.ic_backspace)!!.mutate())
            else Key(this, label)
            key.colours(if (label == ".") palette.operation else palette.digit,
                if (label == ".") palette.onOperation else palette.onDigit)
            key.textSp = 36f
            if (label == "⌫") key.contentDescription = getString(R.string.backspace)
            key.setOnClickListener { press(label) }
            grid.addView(key)
        }
        root.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT))
        done = Key(this, getString(R.string.next)).apply {
            textSp = 22f
            colours(palette.equals, palette.onEquals)
            setOnClickListener { next() }
        }
        root.addView(done, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64))
            .apply { setMargins(dp(4), dp(8), dp(4), 0) })
        setContentView(root)
        // Antes del primer PIN, una vez por apertura: lo que no tiene vuelta atrás
        if (savedInstanceState == null && !decoy && !Pin.isSet(this)) {
            showLongText(R.string.risks_title, R.string.risks_text, R.string.risks_understood)
        }
    }

    private fun text(value: String, sp: Float, colour: Int) = TextView(this).apply {
        text = value
        textSize = sp
        useFont(sp)
        setTextColor(colour)
    }

    private fun press(key: String) {
        message.text = ""
        typed = when (key) {
            "⌫" -> typed.dropLast(1)
            else -> if (typed.length < Pin.MAX_LENGTH) typed + key else typed
        }
        // One dot per character: the PIN itself is never shown
        dots.text = "●".repeat(typed.length)
    }

    // El primer PIN, comprobado; luego el segundo, que debe ser igual.
    private fun next() {
        val before = first
        when {
            before == null && !Pin.isValid(typed) -> message.text = getString(R.string.setup_invalid)
            before == null -> {
                first = typed
                typed = ""
                dots.text = ""
                prompt.text = getString(R.string.setup_again)
                done.label = getString(R.string.save)
            }
            typed != before -> restart(getString(R.string.setup_mismatch))
            else -> save(typed)
        }
    }

    // Start again from the first PIN, with WHY shown
    private fun restart(why: String) {
        message.text = why
        first = null
        typed = ""
        dots.text = ""
        prompt.text = getString(R.string.setup_pin)
        done.label = getString(R.string.next)
        done.isEnabled = true
    }

    private fun save(pin: String) {
        done.isEnabled = false
        // La derivación tarda: fuera del hilo de la ventana. Cada PIN nuevo
        // trae un código de recuperación nuevo, que se muestra una vez y vale
        // desde que se dice que está anotado.
        // Fingido: los mismos avisos, y un código al azar, sin guardar nada ni
        // comparar con el otro PIN, que delataría que existe
        if (pretend) {
            Toast.makeText(this, if (decoy) R.string.decoy_saved else R.string.setup_saved, Toast.LENGTH_SHORT).show()
            if (decoy) finish() else showRecoveryCode(Recovery.random()) { finish() }
            return
        }
        worker.execute {
            // El otro PIN, si lo hay, no puede ser este: se abriría la bóveda equivocada
            if (Pin.check(this, pin, decoy = !decoy)) {
                val why = getString(if (decoy) R.string.setup_is_vault_pin else R.string.setup_is_decoy)
                runOnUiThread { restart(why) }
                return@execute
            }
            if (decoy) {
                if (!Pin.save(this, pin, decoy = true)) { notSaved(); return@execute }
                runOnUiThread {
                    Toast.makeText(this, R.string.decoy_saved, Toast.LENGTH_SHORT).show()
                    finish()
                }
                return@execute
            }
            if (!Pin.save(this, pin)) { notSaved(); return@execute }
            val new = Recovery.create()
            runOnUiThread {
                Toast.makeText(this, R.string.setup_saved, Toast.LENGTH_SHORT).show()
                // Se salió mientras se guardaba: el código no se enseña a quien vuelva
                if (closeIfLeft()) return@runOnUiThread
                showAndKeep(new) { offerFingerprint() }
            }
        }
    }

    // Sin espacio en el teléfono: sigue valiendo el PIN que había
    private fun notSaved() = runOnUiThread { restart(getString(R.string.setup_not_saved)) }

    // Con una huella en el teléfono y sin pedirla aún: se ofrece.
    private fun offerFingerprint() {
        if (Fingerprint.isOn(this) || !Fingerprint.enrolled(this)) { finish(); return }
        AlertDialog.Builder(this)
            .setMessage(R.string.fingerprint_offer)
            .setPositiveButton(R.string.yes) { _, _ ->
                // Asked once now, so that it is known to work
                Fingerprint.ask(this) { given ->
                    if (given) {
                        Fingerprint.set(this, true)
                        Toast.makeText(this, R.string.fingerprint_on, Toast.LENGTH_SHORT).show()
                    }
                    finish()
                }
            }
            .setNegativeButton(R.string.no) { _, _ -> finish() }
            .setOnCancelListener { finish() }
            .showSecure()
    }

    // Whether the screen is shown (between onStart and onStop)
    private var shown = false

    override fun onStart() {
        super.onStart()
        shown = true
    }

    override fun onStop() {
        super.onStop()
        shown = false
        if (!isChangingConfigurations) closeIfLeft()
    }

    // Cierra la pantalla si ya no se ve y hay un PIN; antes del primero no
    // hay nada que proteger, y al volver se sigue eligiendo
    private fun closeIfLeft(): Boolean {
        if (shown || !Pin.isSet(this)) return false
        finish()
        return true
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
