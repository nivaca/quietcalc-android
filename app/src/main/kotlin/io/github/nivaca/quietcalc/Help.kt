// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Los textos largos de la app: la ayuda de la bóveda y los riesgos que se
 * muestran antes del primer PIN. Van en una ventana con desplazamiento, sobre
 * la pantalla en que se piden, para no cerrar la bóveda al leerlos.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.AlertDialog
import android.text.Html
import android.text.method.LinkMovementMethod
import android.widget.ScrollView
import android.widget.TextView

/**
 * Shows the text TEXT (simple HTML: bold, paragraphs, links) under TITLE,
 * with one button, BUTTON; THEN runs when the window is closed.
 */
fun Activity.showLongText(title: Int, text: Int, button: Int, then: () -> Unit = {}) {
    val body = TextView(this).apply {
        this.text = Html.fromHtml(getString(text), Html.FROM_HTML_MODE_LEGACY)
        textSize = 15f
        setLineSpacing(0f, 1.15f)
        // Los enlaces abren el navegador; LEGACY deja una línea entre párrafos
        movementMethod = LinkMovementMethod.getInstance()
        setPadding(dp(24), dp(8), dp(24), dp(8))
    }
    val scroll = ScrollView(this).apply { addView(body) }
    AlertDialog.Builder(this)
        .setTitle(title)
        .setView(scroll)
        .setPositiveButton(button, null)
        // Cerrada de cualquier modo, sigue lo que venía después
        .setOnDismissListener { then() }
        .showSecure()
}
