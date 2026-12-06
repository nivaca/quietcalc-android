// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Mientras una app de la bóveda está a la vista, este servicio en primer plano
 * espera a que se apague la pantalla para volver a ocultarla. Su notificación,
 * discreta («Calculadora — Toque para cerrar»), cierra la bóveda a mano.
 */
package io.github.nivaca.quietcalc

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.IBinder

class VaultService : Service() {

    companion object {
        private const val ACTION_LOCK = "io.github.nivaca.quietcalc.LOCK"
        private const val CHANNEL = "vault"
        private const val NOTIFICATION_ID = 1

        /** Called when an app of the vault has just been shown. */
        fun start(context: Context) {
            context.startForegroundService(Intent(context, VaultService::class.java))
        }

        /** Hides every app of the vault and stops the service. */
        fun lock(context: Context) {
            context.startService(Intent(context, VaultService::class.java).setAction(ACTION_LOCK))
        }
    }

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = lockAndStop()
    }

    override fun onCreate() {
        super.onCreate()
        // Un anuncio del sistema: no hace falta exportar el receptor
        registerReceiver(screenOff, IntentFilter(Intent.ACTION_SCREEN_OFF), Context.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Restarted by Android after being killed (no intent): lock, to be safe
        if (intent == null || intent.action == ACTION_LOCK) {
            lockAndStop()
            return START_NOT_STICKY
        }
        startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        return START_STICKY
    }

    private fun lockAndStop() {
        Vault.lockAll(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        // Importancia baja: sin sonido ni ventana emergente
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_LOW)
        )
        val lockIntent = PendingIntent.getService(
            this, 0,
            Intent(this, VaultService::class.java).setAction(ACTION_LOCK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notif_text))
            .setContentIntent(lockIntent)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        unregisterReceiver(screenOff)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

// Al encender el teléfono (o al actualizar esta app), todo vuelve a ocultarse.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Vault.lockAll(context)
    }
}
