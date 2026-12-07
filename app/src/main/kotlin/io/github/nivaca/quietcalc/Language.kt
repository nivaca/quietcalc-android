// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El idioma de la app: el del teléfono, inglés o español. Desde Android 13 lo
 * guarda el sistema (el idioma de cada app, que también se elige en Ajustes),
 * así que los dos sitios siempre coinciden; en Android 12 lo guarda la app y
 * cada pantalla lo aplica al crearse.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.util.Locale

object Language {
    /** The choices, as language tags; the empty one is the phone's language. */
    val TAGS = listOf("", "en", "es")

    // Android 12 only: where the choice is kept
    private const val PREFS = "settings"
    private const val KEY = "language"

    private val systemKeeps = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /** The tag chosen for this app, or "" for the phone's language. */
    fun current(context: Context): String =
        if (systemKeeps) {
            val locales = context.getSystemService(LocaleManager::class.java).applicationLocales
            if (locales.isEmpty) "" else locales[0].language
        } else {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        }

    /** Chooses TAG; the screens open now are drawn again in it. */
    fun set(activity: Activity, tag: String) {
        if (systemKeeps) {
            // Android redibuja él mismo las pantallas abiertas
            activity.getSystemService(LocaleManager::class.java).applicationLocales =
                if (tag.isEmpty()) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(tag)
        } else {
            activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, tag).commit()
            activity.recreate()
        }
    }

    /**
     * BASE in the chosen language, for attachBaseContext. From Android 13 on
     * the system does it, and BASE is returned as it is.
     */
    fun wrap(base: Context): Context {
        if (systemKeeps) return base
        val tag = base.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, "") ?: ""
        if (tag.isEmpty()) return base
        val locale = Locale.forLanguageTag(tag)
        // También el idioma por omisión, que usan los separadores de miles
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration).apply { setLocale(locale) }
        return base.createConfigurationContext(config)
    }
}
