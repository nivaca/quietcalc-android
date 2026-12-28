// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Mientras una app de la bóveda está a la vista, este servicio en primer plano
 * espera a que se apague la pantalla para volver a ocultarla, o a que pase el
 * tiempo elegido en el menú de la bóveda. Su notificación, discreta
 * (“nv-calculator — Toque para cerrar”), cierra la bóveda a mano.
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
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class VaultService : Service() {

    // En Android 12, el idioma elegido en el menú; después lo pone el sistema
    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(Language.wrap(newBase))

    companion object {
        private const val ACTION_LOCK = "io.github.nivaca.quietcalc.LOCK"
        // Un canal nuevo: la importancia de uno ya creado no se puede bajar
        private const val CHANNEL = "quiet"
        private const val OLD_CHANNEL = "vault"
        private const val NOTIFICATION_ID = 1
        private const val EXTRA_UPDATING = "updating"

        /**
         * Called when an app of the vault has just been shown, or all of them
         * (UPDATING), so that a store can update them.
         */
        fun start(context: Context, updating: Boolean = false) {
            context.startForegroundService(
                Intent(context, VaultService::class.java).putExtra(EXTRA_UPDATING, updating)
            )
        }

        /** The choices of the lock timer, in minutes; 0 is never. */
        val TIMER_CHOICES = intArrayOf(0, 1, 5, 10, 30)

        // Los minutos tras los que se cierra la bóveda; 0, solo al apagar la pantalla
        fun timerMinutes(context: Context) =
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("lock_minutes", 0)

        fun setTimerMinutes(context: Context, minutes: Int) {
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
                .putInt("lock_minutes", minutes).apply()
        }

        /** Hides every app of the vault and stops the service. */
        fun lock(context: Context) {
            context.startService(Intent(context, VaultService::class.java).setAction(ACTION_LOCK))
        }
    }

    private val screenOff = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = lockAndStop()
    }

    // El reloj de la bóveda: vuelve a contar cada vez que se abre una app
    private val handler = Handler(Looper.getMainLooper())
    private val timeUp = Runnable { lockAndStop() }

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
        handler.removeCallbacks(timeUp)
        // Mientras se actualizan, el reloj no cuenta: ocultar una app a media
        // instalación la estropearía. Solo el apagado de la pantalla las cierra
        val minutes = timerMinutes(this)
        if (minutes > 0 && !intent.getBooleanExtra(EXTRA_UPDATING, false)) {
            handler.postDelayed(timeUp, minutes * 60_000L)
        }
        return START_STICKY
    }

    private fun lockAndStop() {
        handler.removeCallbacks(timeUp)
        Vault.lockAll(this)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun notification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        // Importancia mínima: sin sonido y plegada en el panel. Android la sube
        // a baja en un servicio en primer plano, cuyo icono no se puede quitar
        manager.deleteNotificationChannel(OLD_CHANNEL)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, getString(R.string.notif_channel), NotificationManager.IMPORTANCE_MIN).apply {
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                setShowBadge(false)
            }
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
            // Ni la hora ni nada en la pantalla de bloqueo
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_SECRET)
            .build()
    }

    override fun onDestroy() {
        handler.removeCallbacks(timeUp)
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
