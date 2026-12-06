// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La bóveda: qué apps guarda (sus paquetes y sus nombres, en preferencias
 * privadas) y cómo se abre y se cierra. Al abrir una app se ocultan todas las
 * demás, así que nunca hay más de una a la vista. También desinstala las que
 * ya no se quieren.
 */
package io.github.nivaca.quietcalc

import android.app.PendingIntent
import android.content.Context
import android.content.Intent

object Vault {
    data class Entry(val pkg: String, val label: String)

    private const val PREFS = "vault"
    private const val APPS = "apps"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // A copy of the stored set: the one from getStringSet must not be changed
    private fun packages(context: Context): MutableSet<String> =
        HashSet(prefs(context).getStringSet(APPS, emptySet()) ?: emptySet())

    fun entries(context: Context): List<Entry> {
        val p = prefs(context)
        return packages(context)
            .map { Entry(it, p.getString("label.$it", null) ?: it) }
            .sortedBy { it.label.lowercase() }
    }

    fun contains(context: Context, pkg: String) = pkg in packages(context)

    /** Adds PKG and hides it; false (and nothing kept) if Android refused. */
    fun add(context: Context, pkg: String, label: String): Boolean {
        // Primero se anota y después se oculta: si el proceso muere en medio,
        // la app no queda oculta sin que la bóveda lo sepa
        val set = packages(context).apply { add(pkg) }
        prefs(context).edit().putStringSet(APPS, set).putString("label.$pkg", label).commit()
        Owner.setHidden(context, pkg, true)
        if (Owner.isHidden(context, pkg)) return true
        forget(context, pkg)
        return false
    }

    /** Shows PKG again and takes it out of the vault. */
    fun remove(context: Context, pkg: String) {
        Owner.setHidden(context, pkg, false)
        forget(context, pkg)
    }

    fun forget(context: Context, pkg: String) {
        val set = packages(context).apply { remove(pkg) }
        prefs(context).edit().putStringSet(APPS, set).remove("label.$pkg").commit()
    }

    /** The name kept for PKG, or PKG itself. */
    fun label(context: Context, pkg: String): String =
        prefs(context).getString("label.$pkg", null) ?: pkg

    // Desinstala PKG; la respuesta de Android llega a UninstallReceiver.
    fun uninstall(context: Context, pkg: String) {
        // A hidden package does not exist for the installer: show it first
        Owner.setHidden(context, pkg, false)
        val intent = Intent(context, UninstallReceiver::class.java)
            .putExtra(UninstallReceiver.EXTRA_PKG, pkg)
        // Mutable: Android adds the result to it
        val pending = PendingIntent.getBroadcast(
            context, pkg.hashCode(), intent,
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        context.packageManager.packageInstaller.uninstall(pkg, pending.intentSender)
    }

    /** Hides every app of the vault; the number that could not be hidden. */
    fun lockAll(context: Context): Int {
        var failed = 0
        for (pkg in packages(context)) {
            Owner.setHidden(context, pkg, true)
            if (!Owner.isHidden(context, pkg)) failed++
        }
        return failed
    }

    // Muestra PKG, oculta las demás y da el intent que lo abre; null si no se pudo.
    fun open(context: Context, pkg: String): Intent? {
        for (other in packages(context)) {
            if (other != pkg) Owner.setHidden(context, other, true)
        }
        Owner.setHidden(context, pkg, false)
        if (Owner.isHidden(context, pkg)) return null
        return context.packageManager.getLaunchIntentForPackage(pkg)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    /** Shows every app again and empties the vault (before giving up device owner). */
    fun releaseAll(context: Context) {
        for (pkg in packages(context)) Owner.setHidden(context, pkg, false)
        prefs(context).edit().clear().commit()
    }
}
