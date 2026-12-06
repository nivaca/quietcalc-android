// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Lo que la app hace como propietaria del dispositivo (device owner): ocultar
 * y mostrar apps con setApplicationHidden, y renunciar a ese papel. Una app
 * oculta no está en el lanzador ni en Ajustes y no corre, pero conserva sus
 * datos, su registro en el banco y su acceso a la SIM.
 */
package io.github.nivaca.quietcalc

import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context

// El receptor que Android exige a toda app administradora; no hace nada más.
class AdminReceiver : DeviceAdminReceiver()

object Owner {
    fun admin(context: Context) = ComponentName(context, AdminReceiver::class.java)

    private fun dpm(context: Context): DevicePolicyManager =
        context.getSystemService(DevicePolicyManager::class.java)

    fun isOwner(context: Context) = dpm(context).isDeviceOwnerApp(context.packageName)

    /** The adb command that makes this app the device owner. */
    fun adbCommand(context: Context) =
        "adb shell dpm set-device-owner ${context.packageName}/${AdminReceiver::class.java.name}"

    // Android answers false when nothing changed, so the caller checks isHidden afterwards.
    fun setHidden(context: Context, pkg: String, hidden: Boolean) {
        try {
            dpm(context).setApplicationHidden(admin(context), pkg, hidden)
        } catch (_: SecurityException) {
            // Sin ser propietaria no se puede; isHidden lo dirá
        } catch (_: IllegalArgumentException) {
            // Un paquete que ya no existe
        }
    }

    fun isHidden(context: Context, pkg: String): Boolean = try {
        dpm(context).isApplicationHidden(admin(context), pkg)
    } catch (_: SecurityException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

    // Deja de ser propietaria; después se puede desinstalar como cualquier app.
    @Suppress("DEPRECATION")
    fun release(context: Context) {
        dpm(context).clearDeviceOwnerApp(context.packageName)
    }
}
