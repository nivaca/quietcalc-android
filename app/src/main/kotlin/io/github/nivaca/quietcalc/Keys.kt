// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Las teclas de la calculadora y sus colores. Los colores salen de la paleta
 * del sistema (Material You, desde Android 12), la misma que usan las apps del
 * teléfono, en claro o en oscuro, salvo que se elija en el menú uno de los
 * esquemas fijos de Schemes.kt. Cada tecla es redonda y, mientras se pulsa,
 * se vuelve un cuadrado de esquinas redondas. La letra es quietcalc Sans, un
 * recorte de Google Sans Flex (véase tools/make_font.py).
 */
package io.github.nivaca.quietcalc

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.AssetManager
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.TypedValue
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.TextView

/**
 * The colours of the calculator, light or dark as the phone is: those of the
 * system's palette, or a fixed scheme if one was chosen (see [Schemes]).
 */
class Palette(context: Context) {
    val dark = context.resources.configuration.uiMode and
        Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
    private val c = { light: Int, night: Int -> context.getColor(if (dark) night else light) }

    init { load(context.applicationContext.assets) }

    // El esquema elegido en el menú; si no hay ninguno, la paleta del sistema
    private val s = Schemes.fixed(chosen(context), dark) ?: system()

    val background = s.background
    val panel = s.panel
    val text = s.text
    val icon = s.icon
    val result = s.result
    val cursor = s.cursor
    val digit = s.digit
    val onDigit = s.onDigit
    val operation = s.operation
    val onOperation = s.onOperation
    val strong = s.strong
    val onStrong = s.onStrong
    val equals = s.equals
    val onEquals = s.onEquals

    // Los colores de Material You, como el teléfono los tenga
    private fun system() = Scheme(
        // El fondo, el texto y los iconos; desde Android 14, el fondo es el de
        // superficie del sistema, un punto más oscuro que el neutro más claro
        background = if (Build.VERSION.SDK_INT >= 34)
            c(android.R.color.system_surface_light, android.R.color.system_surface_dark)
        else c(android.R.color.system_neutral1_10, android.R.color.system_neutral1_900),
        panel = c(android.R.color.system_neutral1_50, android.R.color.system_neutral1_800),
        text = c(android.R.color.system_neutral1_900, android.R.color.system_neutral1_100),
        icon = c(android.R.color.system_neutral2_700, android.R.color.system_neutral2_200),
        result = c(android.R.color.system_accent3_600, android.R.color.system_accent3_200),
        cursor = c(android.R.color.system_accent1_600, android.R.color.system_accent1_200),
        // Las cifras, en gris
        digit = c(android.R.color.system_neutral1_100, android.R.color.system_neutral1_800),
        onDigit = c(android.R.color.system_neutral1_900, android.R.color.system_neutral1_100),
        // Operations and the scientific keys
        operation = c(android.R.color.system_accent2_100, android.R.color.system_accent2_700),
        onOperation = c(android.R.color.system_accent2_800, android.R.color.system_accent2_100),
        // AC, and a key that is switched on (Inv)
        strong = c(android.R.color.system_accent1_100, android.R.color.system_accent1_700),
        onStrong = c(android.R.color.system_accent1_700, android.R.color.system_accent1_100),
        // =
        equals = c(android.R.color.system_accent3_600, android.R.color.system_accent3_200),
        onEquals = c(android.R.color.system_accent3_0, android.R.color.system_accent3_800),
    )

    companion object {
        private const val FONT = "fonts/quietcalc-sans.ttf"
        private const val PREFS = "calculator"
        private const val KEY = "keys"

        /** The name of the scheme chosen for the keys ("system" if none). */
        fun chosen(context: Context): String =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null) ?: "system"

        /**
         * Keeps NAME as the scheme of the keys, and gives the launcher the icon
         * of the same colours; the activities take it when they are made again.
         */
        fun choose(context: Context, name: String) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, name).apply()
            // Una entrada del lanzador activa, la de ese esquema; las otras, no
            val chosen = Schemes.LAUNCHERS[name] ?: Schemes.LAUNCHERS.getValue("system")
            for (alias in Schemes.LAUNCHERS.values) {
                val state = if (alias == chosen) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                // Sin DONT_KILL_APP, Android cerraría la app en ese mismo momento
                context.packageManager.setComponentEnabledSetting(
                    ComponentName(context, "${context.packageName}$alias"), state, PackageManager.DONT_KILL_APP)
            }
        }

        /** The calculator's letter; the system's, until it is loaded. */
        var font: Typeface = Typeface.DEFAULT
            private set
        private var loaded = false

        // Una sola vez, de los recursos de la app; si falla, la del sistema
        private fun load(assets: AssetManager) {
            if (loaded) return
            loaded = true
            font = try { Typeface.Builder(assets, FONT).build() } catch (_: RuntimeException) { null }
                ?: Typeface.DEFAULT
        }

        /**
         * The variation settings of a text of SP: an optical size that follows
         * the size (from 18 to 72), and a weight (300 light, 400 regular).
         */
        fun variation(sp: Float, weight: Int = 400) =
            "'opsz' ${sp.coerceIn(18f, 72f)}, 'wght' $weight"
    }
}

/** A key: its label (or an icon), drawn on a coloured, rounded background. */
@SuppressLint("ViewConstructor")
class Key(context: Context, label: String, val icon: Drawable? = null) : View(context) {
    var label: String = label
        set(value) { field = value; contentDescription = value; invalidate() }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Palette.font
    }
    private val box = RectF()
    // 1 = round; 0.56 = the rounded square of a pressed key
    private var roundness = 1f
    private var animator: ValueAnimator? = null

    /** The weight of the label's letter: 300 light, 400 regular. */
    var weight = 400
        set(value) { field = value; restyle() }

    /** The size of the label, in sp. */
    var textSp = 32f
        set(value) { field = value; restyle() }

    // El tamaño óptico y el peso, solo cuando cambian: rehacer la letra cuesta
    private fun restyle() {
        ink.fontVariationSettings = Palette.variation(textSp, weight)
        invalidate()
    }

    init {
        restyle()
        contentDescription = label
        isClickable = true
        isFocusable = true
    }

    fun colours(background: Int, foreground: Int) {
        fill.color = background
        ink.color = foreground
        icon?.setTint(foreground)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        box.set(0f, 0f, width.toFloat(), height.toFloat())
        val radius = minOf(width, height) / 2f * roundness
        canvas.drawRoundRect(box, radius, radius, fill)
        if (icon != null) {
            // El icono, centrado, del tamaño de una cifra
            val size = (px(textSp) * 0.95f).toInt()
            val left = (width - size) / 2
            val top = (height - size) / 2
            icon.setBounds(left, top, left + size, top + size)
            icon.draw(canvas)
        } else {
            ink.textSize = px(textSp)
            // Centred on the height of the letters, not on the line
            val y = height / 2f - (ink.descent() + ink.ascent()) / 2
            canvas.drawText(label, width / 2f, y, ink)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                morph(0.56f)
                performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> morph(1f)
        }
        return super.onTouchEvent(event)
    }

    private fun px(sp: Float) =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, resources.displayMetrics)

    // De redonda a cuadrada y de vuelta, en un instante
    private fun morph(to: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(roundness, to).apply {
            duration = 120
            addUpdateListener { roundness = it.animatedValue as Float; invalidate() }
            start()
        }
    }
}

/** Writes this text in the calculator's letter, at SP and WEIGHT. */
fun TextView.useFont(sp: Float, weight: Int = 400) {
    typeface = Palette.font
    fontVariationSettings = Palette.variation(sp, weight)
}

/**
 * The keypad: rows of four keys (or of COLUMNS). It is as tall as five rows
 * of round keys; with more rows, as with the scientific ones, the keys become
 * flatter.
 */
class KeyGrid(context: Context) : ViewGroup(context) {
    var rows = 5
        set(value) { field = value; requestLayout() }
    var columns = 4
        set(value) { field = value; requestLayout() }
    // Como cuántas filas de teclas redondas es de alta
    var tallAs = 5
        set(value) { field = value; requestLayout() }

    private val gap = context.dp(4)
    private val edge = context.dp(4)

    // El ancho de una tecla, y el alto de la cuadrícula de cinco filas redondas
    private fun keyWidth(width: Int) = (width - 2 * edge - (columns - 1) * gap) / columns

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        var height = tallAs * keyWidth(width) + (tallAs - 1) * gap + 2 * edge
        // Landscape, or a short screen: never more than what is given
        if (MeasureSpec.getMode(heightSpec) != MeasureSpec.UNSPECIFIED)
            height = minOf(height, MeasureSpec.getSize(heightSpec))
        setMeasuredDimension(width, height)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val w = keyWidth(r - l)
        val h = (b - t - 2 * edge - (rows - 1) * gap) / rows
        var index = 0
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            val row = index / columns
            val column = index % columns
            val x = edge + column * (w + gap)
            val y = edge + row * (h + gap)
            child.measure(MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY))
            child.layout(x, y, x + w, y + h)
            index++
        }
    }
}
