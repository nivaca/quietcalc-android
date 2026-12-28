// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La bóveda: qué apps guarda (sus paquetes y sus nombres, en preferencias
 * privadas) y cómo se abre y se cierra. Al abrir una app se ocultan todas las
 * demás, así que nunca hay más de una a la vista. También desinstala las que
 * ya no se quieren.
 *
 * Las reglas están en VaultCore, que no sabe de Android: le basta un Backend
 * que guarde la lista y oculte apps. En el teléfono es AndroidBackend; en las
 * pruebas, uno de mentira.
 */
package io.github.nivaca.quietcalc

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager

/** Where the vault keeps its list, and how it hides apps. */
interface Backend {
    /** The apps of the vault: package to label. */
    fun load(): Map<String, String>
    /** Whether the list could be written. */
    fun store(apps: Map<String, String>): Boolean
    fun setHidden(pkg: String, hidden: Boolean)
    /** Android also answers true for an app that is no longer in the phone. */
    fun isHidden(pkg: String): Boolean
    fun isInstalled(pkg: String): Boolean
}

/** The rules of the vault, the same on the phone and in the tests. */
class VaultCore(private val backend: Backend) {
    data class Entry(val pkg: String, val label: String)

    // Por nombre, sin distinguir mayúsculas
    fun entries(): List<Entry> =
        backend.load().map { (pkg, label) -> Entry(pkg, label) }.sortedBy { it.label.lowercase() }

    fun contains(pkg: String) = pkg in backend.load()

    /** Adds PKG and hides it; false (and nothing kept) if it could not be hidden. */
    fun add(pkg: String, label: String): Boolean {
        // Primero se anota y después se oculta: si el proceso muere en medio,
        // la app no queda oculta sin que la bóveda lo sepa
        val before = backend.load()
        if (!backend.store(before + (pkg to label))) {
            // Sin poder anotarla no se oculta; la lista en memoria vuelve a ser la de antes
            backend.store(before)
            return false
        }
        backend.setHidden(pkg, true)
        if (backend.isHidden(pkg)) return true
        forget(pkg)
        return false
    }

    /** Shows PKG again and takes it out of the vault. */
    fun remove(pkg: String) {
        backend.setHidden(pkg, false)
        forget(pkg)
    }

    fun forget(pkg: String) = backend.store(backend.load() - pkg)

    /** The name kept for PKG, or PKG itself. */
    fun label(pkg: String): String = backend.load()[pkg] ?: pkg

    /** Hides every app of the vault; the number that could not be hidden. */
    fun lockAll(): Int {
        var failed = 0
        for (pkg in backend.load().keys) {
            backend.setHidden(pkg, true)
            if (!backend.isHidden(pkg)) failed++
        }
        return failed
    }

    // Muestra PKG y oculta las demás; false si PKG sigue oculta.
    fun show(pkg: String): Boolean {
        for (other in backend.load().keys) {
            if (other != pkg) backend.setHidden(other, true)
        }
        backend.setHidden(pkg, false)
        return !backend.isHidden(pkg)
    }

    /**
     * Shows every app of the vault, without forgetting them, so that a store
     * can update them; the number still hidden.
     */
    fun showAll(): Int {
        var failed = 0
        for (pkg in backend.load().keys) {
            backend.setHidden(pkg, false)
            if (stillHidden(pkg)) failed++
        }
        return failed
    }

    // Una app desinstalada por fuera de la bóveda no cuenta como oculta
    private fun stillHidden(pkg: String) = backend.isHidden(pkg) && backend.isInstalled(pkg)

    /**
     * Shows every app again and empties the vault (before giving up device
     * owner). The apps still hidden stay in the list; the number of them.
     */
    fun releaseAll(): Int {
        showAll()
        val left = backend.load().filterKeys { stillHidden(it) }
        backend.store(left)
        return left.size
    }
}

/** The vault on the phone: its list in private preferences, the apps hidden as device owner. */
class AndroidBackend(private val context: Context) : Backend {
    private companion object {
        const val PREFS = "vault"
        const val APPS = "apps"
    }

    private val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    // The same keys as in 1.0 and 1.1: a set of packages, and "label.PKG" for each
    override fun load(): Map<String, String> =
        (prefs.getStringSet(APPS, emptySet()) ?: emptySet())
            .associateWith { prefs.getString("label.$it", null) ?: it }

    override fun store(apps: Map<String, String>): Boolean {
        val edit = prefs.edit().clear().putStringSet(APPS, HashSet(apps.keys))
        for ((pkg, label) in apps) edit.putString("label.$pkg", label)
        // commit, not apply: the list must be on disk before an app is hidden
        return edit.commit()
    }

    override fun setHidden(pkg: String, hidden: Boolean) = Owner.setHidden(context, pkg, hidden)
    override fun isHidden(pkg: String) = Owner.isHidden(context, pkg)

    // Una app oculta solo aparece entre las “desinstaladas”
    override fun isInstalled(pkg: String) = try {
        context.packageManager.getPackageInfo(pkg, PackageManager.MATCH_UNINSTALLED_PACKAGES)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }
}

/**
 * The vault of the decoy PIN: always empty, and it hides and shows nothing.
 * The real one is not within its reach, whatever is done from its menu.
 */
object DecoyBackend : Backend {
    override fun load(): Map<String, String> = emptyMap()
    override fun store(apps: Map<String, String>) = true
    override fun setHidden(pkg: String, hidden: Boolean) {}
    // Nada queda oculto: añadir una app dice que no se pudo
    override fun isHidden(pkg: String) = false
    override fun isInstalled(pkg: String) = false
}

object Vault {
    // Una VaultCore con el almacén de Android, para cada llamada
    private fun core(context: Context) = VaultCore(AndroidBackend(context))

    /** The rules over the real vault or, with DECOY, over the empty one. */
    fun of(context: Context, decoy: Boolean) = if (decoy) VaultCore(DecoyBackend) else core(context)

    fun forget(context: Context, pkg: String) = core(context).forget(pkg)
    fun label(context: Context, pkg: String) = core(context).label(pkg)
    fun lockAll(context: Context) = core(context).lockAll()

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

    // Muestra PKG, oculta las demás y da el intent que lo abre; null si no se pudo.
    fun open(context: Context, pkg: String): Intent? {
        if (!core(context).show(pkg)) return null
        return context.packageManager.getLaunchIntentForPackage(pkg)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
