// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * El icono del lanzador, con los colores elegidos para las teclas. Cada
 * esquema tiene su entrada (un activity-alias del manifiesto) y solo una está
 * activa. Desactivar la entrada por la que se abrió la app hace que Android
 * cierre su tarea, aun sin matar el proceso; por eso el cambio espera a que
 * la app deje de verse (ninguna actividad a la vista): al volver al inicio,
 * al apagar la pantalla o al abrir una app desde la bóveda.
 */
package io.github.nivaca.quietcalc

import android.app.Activity
import android.app.Application
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle

object LauncherIcon {
    /**
     * Turns on the launcher entry of the chosen scheme and turns off the
     * others; only those whose state changes are touched.
     */
    fun sync(context: Context) {
        val pm = context.packageManager
        val chosen = Schemes.LAUNCHERS[Palette.chosen(context)] ?: Schemes.LAUNCHERS.getValue("system")
        for (alias in Schemes.LAUNCHERS.values) {
            val component = ComponentName(context, "${context.packageName}$alias")
            val wanted = alias == chosen
            // Lo que dice el manifiesto cuenta mientras nadie lo haya cambiado
            val now = when (pm.getComponentEnabledSetting(component)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> alias == Schemes.LAUNCHERS.getValue("system")
                else -> false
            }
            if (now == wanted) continue
            val state = if (wanted) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            // DONT_KILL_APP: the process and the vault's service go on
            pm.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }
    }
}

/** The app: it changes the launcher icon once none of its screens is shown. */
class App : Application() {
    // Las actividades que están a la vista (entre onStart y onStop)
    private var started = 0

    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(object : ActivityLifecycleCallbacks {
            override fun onActivityStarted(activity: Activity) { started++ }
            override fun onActivityStopped(activity: Activity) {
                started--
                // Al girar la pantalla la actividad se para y se rehace: no cuenta como salir
                if (started <= 0 && !activity.isChangingConfigurations) {
                    started = 0
                    LauncherIcon.sync(this@App)
                }
            }
            override fun onActivityCreated(activity: Activity, state: Bundle?) {}
            override fun onActivityResumed(activity: Activity) {}
            override fun onActivityPaused(activity: Activity) {}
            override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) {}
            override fun onActivityDestroyed(activity: Activity) {}
        })
    }
}
