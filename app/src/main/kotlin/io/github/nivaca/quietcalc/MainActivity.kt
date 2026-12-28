// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La cara visible de la app: una calculadora corriente, con el aspecto de la
 * del sistema. Si lo que se escribe antes de = es el PIN, abre la bóveda (tras
 * la huella, si se pidió) en lugar de calcular; si no, calcula. La primera
 * vez, sin PIN, pide elegirlo.
 */
package io.github.nivaca.quietcalc

import android.content.Context
import android.annotation.SuppressLint
import android.app.Activity
import android.app.UiModeManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.graphics.Paint
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.util.TypedValue
import android.view.GestureDetector
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executors

class MainActivity : Activity() {

    // En Android 12, el idioma elegido en el menú; después lo pone el sistema
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Language.wrap(newBase))

    companion object {
        // Puesto por la calculadora tras el PIN y gastado por la bóveda: solo
        // se abre una vez por PIN, aunque algo intente lanzarla de nuevo
        @Volatile
        var unlocked = false

        // The keys, row by row; ⌫ is drawn with an icon
        private val BASIC = listOf(
            "AC", "( )", "%", "÷",
            "7", "8", "9", "×",
            "4", "5", "6", "−",
            "1", "2", "3", "+",
            "0", ".", "⌫", "=",
        )
        private val SCIENTIFIC = listOf(
            "√", "π", "^", "!",
            "Rad", "sin", "cos", "tan",
            "Inv", "e", "ln", "log",
        )
        // De lado, las mismas en filas de tres
        private val SCIENTIFIC_LANDSCAPE = listOf(
            "Inv", "Rad", "√",
            "sin", "cos", "tan",
            "ln", "log", "e",
            "π", "^", "!",
        )
        // Con Inv, estas teclas hacen lo contrario
        private val INVERSE = mapOf(
            "√" to "x²", "sin" to "sin⁻¹", "cos" to "cos⁻¹", "tan" to "tan⁻¹",
            "ln" to "eˣ", "log" to "10ˣ",
        )
        private const val OPERATORS = "+−×÷^"
        // De lado, las teclas son bajas: sus signos, más pequeños
        private const val LANDSCAPE_LABELS = 0.55f
        // Lo que se puede pegar: lo que escriben las teclas
        private const val PASTABLE = "0123456789.+−×÷%()^!√πe"
    }

    // De lado, la pantalla es baja: la cuenta, más pequeña, y las teclas
    // científicas siempre a la vista, a la izquierda
    private val landscape by lazy {
        resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    }
    // Expression text sizes, in sp: the largest, and the smallest before scrolling
    private val big by lazy { if (landscape) 44f else 72f }
    private val small by lazy { if (landscape) 28f else 40f }

    private lateinit var palette: Palette
    private lateinit var display: EditText
    private lateinit var preview: TextView
    private lateinit var grid: KeyGrid
    private lateinit var expand: ImageButton
    private lateinit var historyPanel: ScrollView
    private val keys = mutableMapOf<String, Key>()
    private val scientific = mutableListOf<Key>()

    private var expression = ""
    // El separador de miles, solo para mostrar: el del idioma de esta pantalla, pues
    // el del proceso se queda atrás si el idioma se cambia en Ajustes
    private val separator by lazy { Shown.separator(resources.configuration.locales[0]) }
    // After =, the display shows a result: a digit starts a new calculation
    private var showingResult = false
    private var degrees = true
    private var inverse = false
    // Whether the scientific rows were open in portrait, kept across a turn
    private var scientificWanted = false
    // PBKDF2 is slow on purpose: the PIN is checked off the main thread
    private val worker = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        palette = Palette(this)
        window.setBackgroundDrawable(ColorDrawable(palette.background))
        darkBarIcons(!palette.dark)
        setContentView(buildUi())
        // Lo escrito sobrevive al giro del teléfono
        savedInstanceState?.let {
            expression = it.getString("expression", "")
            showingResult = it.getBoolean("result")
            degrees = it.getBoolean("degrees", true)
            scientificWanted = it.getBoolean("scientific")
            showScientific(scientificWanted)
        }
        update()
        // Sin PIN todavía: lo primero es elegirlo
        if (!Pin.isSet(this)) startActivity(Intent(this, SetupActivity::class.java))
    }

    override fun onSaveInstanceState(state: Bundle) {
        super.onSaveInstanceState(state)
        state.putString("expression", expression)
        state.putBoolean("result", showingResult)
        state.putBoolean("degrees", degrees)
        // De lado siempre se ven: lo que cuenta es cómo estaban en vertical
        state.putBoolean("scientific", if (landscape) scientificWanted else scientific.first().visibility == View.VISIBLE)
    }

    // La ventana -----------------------------------------------------------

    private fun buildUi(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.background)
            padForSystemBars(0)
        }

        // Arriba, el historial a la izquierda y el menú a la derecha
        val bar = FrameLayout(this)
        bar.addView(iconButton(R.drawable.ic_history, R.string.history) { toggleHistory() },
            FrameLayout.LayoutParams(dp(56), dp(56), Gravity.START or Gravity.CENTER_VERTICAL)
                .apply { marginStart = dp(4) })
        val more = iconButton(R.drawable.ic_more, R.string.more_options) {}
        more.setOnClickListener { showMenu(it) }
        bar.addView(more, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.END or Gravity.CENTER_VERTICAL)
            .apply { marginEnd = dp(4) })
        root.addView(bar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(if (landscape) 48 else 64)))

        // The display: the expression, the live result, the key to expand
        val screen = FrameLayout(this)
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(if (landscape) 0 else 8), dp(24), 0)
            // De lado, la cuenta y el resultado van abajo, junto a las teclas
            if (landscape) gravity = Gravity.BOTTOM
        }
        display = expressionField()
        column.addView(display, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT))
        preview = TextView(this).apply {
            // Holding the live result copies it
            setOnLongClickListener { copy(Shown.plain(text.toString(), separator)); true }
            textSize = if (landscape) 26f else 36f
            useFont(if (landscape) 26f else 36f)
            gravity = Gravity.END
            setTextColor(palette.result)
            setPadding(0, dp(if (landscape) 0 else 8), 0, 0)
        }
        column.addView(preview, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT))
        screen.addView(column, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT))
        expand = iconButton(R.drawable.ic_unfold_more, R.string.expand) {
            showScientific(scientific.first().visibility != View.VISIBLE)
        }
        screen.addView(expand, FrameLayout.LayoutParams(dp(56), dp(56), Gravity.START or Gravity.BOTTOM)
            .apply { marginStart = dp(8) })
        // De lado, las teclas científicas no se pliegan
        if (landscape) expand.visibility = View.GONE
        historyPanel = ScrollView(this).apply {
            visibility = View.GONE
            setBackgroundColor(palette.panel)
        }
        screen.addView(historyPanel, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT))
        root.addView(screen, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        // El teclado: las filas científicas, ocultas, y las de siempre. De
        // lado, las científicas van en una cuadrícula propia, a la izquierda
        grid = KeyGrid(this)
        val sciGrid = if (landscape) KeyGrid(this).apply { columns = 3; rows = 4 } else grid
        for (label in if (landscape) SCIENTIFIC_LANDSCAPE else SCIENTIFIC) {
            val key = makeKey(label)
            key.textSp = if (landscape) 20f else 26f
            if (!landscape) key.visibility = View.GONE
            scientific += key
            sciGrid.addView(key)
        }
        for (label in BASIC) grid.addView(makeKey(label).apply {
            textSp = labelSize(label) * if (landscape) LANDSCAPE_LABELS else 1f
            // The signs of the operations, thin as on the system's calculator
            if (label in "×÷−+=") weight = 300
        })
        if (landscape) {
            // Las dos cuadrículas llenan juntas la parte de abajo
            val pad = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pad.addView(sciGrid, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 3f))
            pad.addView(grid, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 4f))
            sciGrid.tallAs = 99
            grid.tallAs = 99
            root.addView(pad, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.3f)
                .apply { bottomMargin = dp(2) })
        } else {
            root.addView(grid, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dp(2) })
        }
        paintKeys()
        return root
    }

    // El campo de la expresión: un cursor que parpadea al final, sin teclado del sistema.
    @SuppressLint("ClickableViewAccessibility")
    private fun expressionField() = EditText(this).apply {
        background = null
        // The optical size of its largest letters
        useFont(big)
        gravity = Gravity.END or Gravity.CENTER_VERTICAL
        setTextColor(palette.text)
        isSingleLine = true
        inputType = InputType.TYPE_NULL or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
        showSoftInputOnFocus = false
        textCursorDrawable = GradientDrawable().apply {
            setColor(palette.cursor)
            setSize(dp(2), 1)
        }
        // Tocar el texto no mueve el cursor, que queda al final; mantenerlo
        // pulsado ofrece copiar y pegar
        val gestures = GestureDetector(this@MainActivity, object : GestureDetector.SimpleOnGestureListener() {
            override fun onDown(e: MotionEvent) = true
            override fun onLongPress(e: MotionEvent) {
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                copyMenu(this@apply)
            }
        })
        setOnTouchListener { _, event -> gestures.onTouchEvent(event); true }
        setTextSize(TypedValue.COMPLEX_UNIT_SP, big)
        requestFocus()
    }

    private fun iconButton(icon: Int, description: Int, action: () -> Unit) = ImageButton(this).apply {
        setImageResource(icon)
        imageTintList = android.content.res.ColorStateList.valueOf(palette.icon)
        contentDescription = getString(description)
        // A round ripple, as on the system's icon buttons
        val attrs = obtainStyledAttributes(intArrayOf(android.R.attr.selectableItemBackgroundBorderless))
        background = attrs.getDrawable(0)
        attrs.recycle()
        setOnClickListener { action() }
    }

    private fun makeKey(label: String): Key {
        val key = if (label == "⌫") Key(this, label, getDrawable(R.drawable.ic_backspace)!!.mutate())
        else Key(this, label)
        if (label == "⌫") {
            key.contentDescription = getString(R.string.backspace)
            // Holding it down clears everything
            key.setOnLongClickListener { clearAll(); true }
        }
        key.setOnClickListener { press(key.label) }
        keys[label] = key
        return key
    }

    // Los colores de cada tecla, según su papel (Inv, encendida, va como AC).
    private fun paintKeys() {
        for ((label, key) in keys) {
            when {
                label == "AC" || (label == "Inv" && inverse) -> key.colours(palette.strong, palette.onStrong)
                label == "=" -> key.colours(palette.equals, palette.onEquals)
                label.length == 1 && (label[0].isDigit() || label == "." || label == "⌫") ->
                    key.colours(palette.digit, palette.onDigit)
                else -> key.colours(palette.operation, palette.onOperation)
            }
        }
    }

    private fun showScientific(on: Boolean) {
        // Landscape: always there, beside the keypad
        if (landscape) return
        for (key in scientific) key.visibility = if (on) View.VISIBLE else View.GONE
        grid.rows = if (on) 8 else 5
        // Flatter keys take a smaller label
        for (label in BASIC) keys[label]?.textSp = labelSize(label) * if (on) 0.72f else 1f
        expand.setImageResource(if (on) R.drawable.ic_unfold_less else R.drawable.ic_unfold_more)
    }

    // Los signos de las operaciones, finos en esta letra, van más grandes.
    private fun labelSize(label: String) = when (label) {
        "×", "÷", "−", "+", "=" -> 58f
        "AC", "( )" -> 40f
        else -> 46f
    }

    // Las teclas -------------------------------------------------------------

    private fun press(key: String) {
        historyPanel.visibility = View.GONE
        when (key) {
            "AC" -> { clearAll(); return }
            "⌫" -> backspace()
            "=" -> { equals(); return }
            "( )" -> append(bracket())
            "Rad", "Deg" -> {
                degrees = !degrees
                keys["Rad"]?.label = if (degrees) "Rad" else "Deg"
            }
            "Inv" -> {
                inverse = !inverse
                for ((plain, inv) in INVERSE) keys[plain]?.label = if (inverse) inv else plain
                paintKeys()
            }
            "sin", "cos", "tan", "ln", "log", "sin⁻¹", "cos⁻¹", "tan⁻¹" -> start("$key(")
            "eˣ" -> start("e^")
            "10ˣ" -> start("10^")
            "x²" -> append("^2")
            "√", "π", "e" -> start(key)
            else -> if (key[0].isDigit() || key == ".") start(key) else operator(key)
        }
        update()
    }

    // What begins a number or a term: after a result, a new calculation.
    private fun start(text: String) {
        if (showingResult) { expression = ""; showingResult = false }
        expression += text
    }

    private fun append(text: String) {
        showingResult = false
        expression += text
    }

    // An operator after another replaces it; a minus may follow × ÷ and ^.
    private fun operator(op: String) {
        showingResult = false
        val last = expression.lastOrNull()
        when {
            expression.isEmpty() && op != "−" -> return
            last != null && last in OPERATORS && !(op == "−" && last in "×÷^") ->
                expression = expression.dropLast(1) + op
            else -> expression += op
        }
    }

    // ( ) abre un paréntesis, o cierra uno abierto si ya hay algo que cerrar.
    private fun bracket(): String {
        val open = expression.count { it == '(' } - expression.count { it == ')' }
        val last = expression.lastOrNull()
        val closes = open > 0 && last != null && (last.isDigit() || last in ")%!πe.")
        return if (closes) ")" else "("
    }

    private fun backspace() {
        showingResult = false
        // A function goes whole, with its bracket: sin⁻¹( is one key
        val name = listOf("sin⁻¹(", "cos⁻¹(", "tan⁻¹(", "sin(", "cos(", "tan(", "ln(", "log(")
            .firstOrNull { expression.endsWith(it) }
        expression = if (name != null) expression.dropLast(name.length) else expression.dropLast(1)
    }

    private fun clearAll() {
        expression = ""
        showingResult = false
        historyPanel.visibility = View.GONE
        update()
    }

    // La pantalla ------------------------------------------------------------

    // The text as shown: numbers grouped by thousands, operators spaced
    private fun shown(text: String) = Shown.spaced(Shown.grouped(text, separator))

    private fun update() {
        val text = shown(expression)
        display.setText(text)
        display.setTextColor(if (showingResult) palette.result else palette.text)
        fit(text)
        display.setSelection(text.length)
        // The live result, once there is an operation to show
        preview.text = if (!showingResult && Evaluator.hasOperation(expression)) {
            try {
                shown(Evaluator.format(Evaluator.evaluate(expression, degrees))
                    .takeIf { it != expression }.orEmpty())
            } catch (_: Evaluator.Error) { "" }
        } else ""
    }

    // El tamaño mayor que quepa en una línea; más largo, el campo se desplaza.
    private fun fit(text: String) {
        val room = display.width - display.paddingLeft - display.paddingRight
        if (room <= 0) { display.post { fit(text) }; return }
        val paint = Paint(display.paint)
        var sp = big
        while (sp > small) {
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)
            if (paint.measureText(text) <= room) break
            sp -= 2f
        }
        display.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
    }

    private fun equals() {
        val typed = expression
        // Solo cifras y puntos pueden ser el PIN (o el código de recuperación);
        // lo demás se calcula sin más
        if (!Pin.isValid(typed) && !Recovery.looksLike(typed)) { compute(typed); return }
        worker.execute {
            // Tras muchos errores, ni se comprueba: se calcula, sin aviso
            if (Throttle.isBlocked(this)) { runOnUiThread { compute(typed) }; return@execute }
            val pin = Pin.check(this, typed)
            val recovered = !pin && Recovery.check(this, typed)
            // El señuelo abre la bóveda vacía; no cuenta ni como acierto ni como error
            val decoy = !pin && !recovered && Pin.check(this, typed, decoy = true)
            val ok = pin || recovered || decoy
            Throttle.note(this, real = pin || recovered, decoy = decoy)
            runOnUiThread { if (ok) unlock(recovered, decoy) else compute(typed) }
        }
    }

    // El PIN (o el código, o el señuelo) es bueno: la huella, si se pidió, y
    // luego la bóveda. El señuelo pide la huella igual, para no distinguirse.
    private fun unlock(recovered: Boolean, decoy: Boolean) {
        clearAll()
        if (!Fingerprint.needed(this)) { openVault(recovered, decoy); return }
        Fingerprint.ask(this) { given -> if (given) openVault(recovered, decoy) }
    }

    private fun openVault(recovered: Boolean, decoy: Boolean) {
        unlocked = true
        startActivity(
            Intent(this, VaultActivity::class.java)
                .putExtra(VaultActivity.EXTRA_RECOVERED, recovered)
                .putExtra(VaultActivity.EXTRA_DECOY, decoy)
        )
    }

    private fun compute(text: String) {
        if (text.isEmpty() || showingResult) return
        try {
            val value = Evaluator.evaluate(text, degrees)
            // Un número solo queda como se escribió, sin redondear, como en la del teléfono
            if (!Evaluator.hasOperation(text)) return
            val result = Evaluator.format(value)
            History.add(this, text, result)
            expression = result
            showingResult = true
            update()
        } catch (_: Evaluator.Error) {
            preview.text = getString(R.string.error)
        }
    }

    // Copiar y pegar ---------------------------------------------------------

    private fun copyMenu(anchor: View) {
        val popup = PopupMenu(this, anchor, Gravity.END)
        if (expression.isNotEmpty()) popup.menu.add(0, 1, 0, android.R.string.copy)
        if (pasted() != null) popup.menu.add(0, 2, 1, android.R.string.paste)
        if (popup.menu.size() == 0) return
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> copy(expression)
                2 -> { pasted()?.let { start(it) }; update() }
            }
            true
        }
        popup.show()
    }

    private fun copy(text: String) {
        if (text.isEmpty()) return
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText(getString(R.string.app_name), text))
        // From Android 13 on, the system says it itself
        if (Build.VERSION.SDK_INT < 33) Toast.makeText(this, R.string.copied, Toast.LENGTH_SHORT).show()
    }

    // El texto del portapapeles, en los signos de las teclas; null si no es una cuenta.
    private fun pasted(): String? {
        val clip = getSystemService(ClipboardManager::class.java).primaryClip ?: return null
        if (clip.itemCount == 0) return null
        // Solo el texto que trae: coerceToText abriría también un archivo de otra
        // app, que podría ser enorme o no acabar nunca
        val text = clip.getItemAt(0).text?.toString()?.trim() ?: return null
        // With points too, commas separate thousands; alone, they are the decimal point
        val decimal = if ('.' in text) text.replace(",", "") else text.replace(',', '.')
        // Spaces, also the narrow ones some languages put between thousands
        val keys = decimal.replace(" ", "").replace("\u202F", "").replace("\u00A0", "").replace('*', '×').replace('/', '÷').replace('-', '−')
            .replace('x', '×')
        return keys.takeIf { it.isNotEmpty() && it.length <= 100 && it.all { c -> c in PASTABLE } }
    }

    // El historial y el menú --------------------------------------------------

    private fun toggleHistory() {
        if (historyPanel.visibility == View.VISIBLE) { historyPanel.visibility = View.GONE; return }
        val list = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(16), dp(24), dp(16))
        }
        val entries = History.entries(this)
        if (entries.isEmpty()) {
            list.addView(TextView(this).apply {
                text = getString(R.string.no_history)
                textSize = 20f
                useFont(20f)
                setTextColor(palette.icon)
                gravity = Gravity.CENTER
                setPadding(0, dp(48), 0, 0)
            })
        }
        // Las más recientes abajo, junto a la cuenta en curso
        for (entry in entries) {
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener {
                    // The result goes into the calculation
                    start(entry.result)
                    historyPanel.visibility = View.GONE
                    update()
                }
            }
            for ((text, colour) in listOf(entry.expression to palette.icon, entry.result to palette.text)) {
                item.addView(TextView(this).apply {
                    this.text = shown(text)
                    textSize = 26f
                    useFont(26f)
                    gravity = Gravity.END
                    setTextColor(colour)
                })
            }
            list.addView(item)
        }
        historyPanel.removeAllViews()
        historyPanel.addView(list)
        historyPanel.visibility = View.VISIBLE
        historyPanel.post { historyPanel.fullScroll(View.FOCUS_DOWN) }
    }

    private fun showMenu(anchor: View) {
        val popup = PopupMenu(this, anchor)
        popup.menu.add(0, 1, 0, R.string.clear_history)
        popup.menu.add(0, 2, 1, R.string.choose_theme)
        popup.menu.add(0, 4, 2, R.string.choose_keys)
        popup.menu.add(0, 3, 3, R.string.choose_language)
        popup.setOnMenuItemClickListener { item ->
            when (item.itemId) {
                1 -> { History.clear(this); historyPanel.visibility = View.GONE }
                2 -> chooseTheme()
                3 -> chooseLanguage()
                4 -> chooseKeys()
            }
            true
        }
        popup.show()
    }

    // El del teléfono, inglés o español; cada idioma se nombra en sí mismo.
    private fun chooseLanguage() {
        val names = arrayOf(getString(R.string.language_system), "English", "Español")
        val current = Language.TAGS.indexOf(Language.current(this)).coerceAtLeast(0)
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.choose_language)
            .setSingleChoiceItems(names, current) { dialog, which ->
                dialog.dismiss()
                if (which != current) Language.set(this, Language.TAGS[which])
            }
            .show()
    }

    // Los colores de las teclas: los del teléfono o un esquema fijo. La
    // actividad se rehace para tomarlos (lo escrito sobrevive, como al girar).
    private fun chooseKeys() {
        val names = arrayOf(getString(R.string.keys_system), getString(R.string.keys_material),
            getString(R.string.keys_holo))
        val current = Schemes.NAMES.indexOf(Palette.chosen(this)).coerceAtLeast(0)
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.choose_keys)
            .setSingleChoiceItems(names, current) { dialog, which ->
                dialog.dismiss()
                if (which != current) {
                    Palette.choose(this, Schemes.NAMES[which])
                    // El icono cambia al salir de la app (LauncherIcon); se avisa
                    Toast.makeText(this, R.string.keys_icon_later, Toast.LENGTH_LONG).show()
                    recreate()
                }
            }
            .show()
    }

    // Claro, oscuro o como el sistema: Android lo recuerda para esta app.
    private fun chooseTheme() {
        val modes = intArrayOf(UiModeManager.MODE_NIGHT_AUTO, UiModeManager.MODE_NIGHT_NO, UiModeManager.MODE_NIGHT_YES)
        val ui = getSystemService(UiModeManager::class.java)
        // Android does not say which one this app has: it is kept here
        val prefs = getSharedPreferences("calculator", MODE_PRIVATE)
        val current = prefs.getInt("theme", 0)
        android.app.AlertDialog.Builder(this)
            .setTitle(R.string.choose_theme)
            .setSingleChoiceItems(arrayOf(getString(R.string.theme_system), getString(R.string.theme_light),
                getString(R.string.theme_dark)), current) { dialog, which ->
                prefs.edit().putInt("theme", which).apply()
                ui.setApplicationNightMode(modes[which])
                dialog.dismiss()
            }
            .show()
    }

    override fun onDestroy() {
        worker.shutdown()
        super.onDestroy()
    }
}
