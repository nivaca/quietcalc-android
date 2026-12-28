// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La entrada de la app en el lanzador. En la 1.7 y la 1.8 había una por
 * esquema de colores, cada una con su icono, y solo la elegida estaba activa.
 * Ahora hay una sola, con un icono fijo; a quien había elegido Material u Holo
 * le quedó apagada, y sin encenderla la app no saldría en el lanzador.
 */
package io.github.nivaca.quietcalc

import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object LauncherIcon {
    /** The only launcher entry, an activity-alias of the manifest. */
    const val ENTRY = ".CalculatorActivity"

    /** Turns the launcher entry on again if 1.7 or 1.8 left it off. */
    fun restore(context: Context) {
        val pm = context.packageManager
        val entry = ComponentName(context, "${context.packageName}$ENTRY")
        if (pm.getComponentEnabledSetting(entry) != PackageManager.COMPONENT_ENABLED_STATE_DISABLED) return
        // DEFAULT es lo que dice el manifiesto: encendida
        pm.setComponentEnabledSetting(entry, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP)
    }
}

/**
 * The app. After an update Android starts it for BootReceiver
 * (MY_PACKAGE_REPLACED), so the entry is back without opening anything.
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        LauncherIcon.restore(this)
    }
}
