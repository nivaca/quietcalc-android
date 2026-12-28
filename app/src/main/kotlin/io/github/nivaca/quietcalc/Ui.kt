// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Ayudas de la interfaz que comparten las ventanas. Desde Android 15 las apps
 * se dibujan de borde a borde, bajo las barras del sistema: cada ventana deja
 * su margen para ellas (y para el teclado).
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).toInt()

// Padding of EXTRA on each side, plus the status bar, navigation bar and keyboard.
fun View.padForSystemBars(extra: Int) {
    setOnApplyWindowInsetsListener { v, insets ->
        val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
        v.setPadding(extra + bars.left, extra + bars.top, extra + bars.right, extra + bars.bottom)
        insets
    }
}

// El título de una ventana, en lugar de la barra de acción del tema.
fun Context.titleView(text: String) = TextView(this).apply {
    this.text = text
    textSize = 22f
    setPadding(0, 0, 0, dp(12))
}

/**
 * Shows the dialog kept out of screenshots. A dialog is a window of its own,
 * and does not take FLAG_SECURE from the screen under it.
 */
fun AlertDialog.Builder.showSecure(): AlertDialog = create().apply {
    // Antes de mostrarse, para que no haya un instante sin protección
    window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
    show()
}

/** Shows NEW and keeps it once it is written down; THEN runs after that. */
fun Activity.showAndKeep(new: NewCode, then: () -> Unit = {}) = showRecoveryCode(new.code) {
    if (!Recovery.keep(this, new)) Toast.makeText(this, R.string.recovery_not_saved, Toast.LENGTH_LONG).show()
    then()
}

// Iconos oscuros en las barras del sistema sobre un fondo claro, y claros sobre uno oscuro.
fun Activity.darkBarIcons(on: Boolean) {
    val both = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
    window.decorView.post { window.insetsController?.setSystemBarsAppearance(if (on) both else 0, both) }
}
