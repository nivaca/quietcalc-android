// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * La respuesta de Android a una desinstalación pedida desde la bóveda. Si salió
 * bien, la app se borra de la bóveda; si no, vuelve a ocultarse, como estaba.
 * Después avisa a la bóveda, si está abierta, para que rehaga su lista.
 */
package io.github.nivaca.quietcalc

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

class UninstallReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_PKG = "io.github.nivaca.quietcalc.PKG"
        /** Sent to this app alone when the vault's list has changed. */
        const val ACTION_CHANGED = "io.github.nivaca.quietcalc.CHANGED"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pkg = intent.getStringExtra(EXTRA_PKG) ?: return
        val label = Vault.label(context, pkg)
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            // Only without device owner: Android wants the user to confirm
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java) ?: return
                context.startActivity(confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            }
            PackageInstaller.STATUS_SUCCESS -> {
                Vault.forget(context, pkg)
                Toast.makeText(context, Language.wrap(context).getString(R.string.uninstalled, label), Toast.LENGTH_SHORT).show()
            }
            else -> {
                // Falló o se canceló: la app vuelve a ocultarse
                Owner.setHidden(context, pkg, true)
                val why = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: ""
                Toast.makeText(context, Language.wrap(context).getString(R.string.uninstall_failed, label, why), Toast.LENGTH_LONG).show()
            }
        }
        context.sendBroadcast(Intent(ACTION_CHANGED).setPackage(context.packageName))
    }
}
