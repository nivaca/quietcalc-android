// SPDX-License-Identifier: GPL-3.0-or-later
/*
 * Mientras hay apps de la bóveda a la vista, este servicio en primer plano
 * espera a que llegue el momento de ocultarlas, el elegido en el menú de la
 * bóveda: al apagarse la pantalla, al pasar un tiempo o solo a mano (Session).
 * Su notificación, discreta (“Toque para cerrar”), cierra la bóveda a mano.
 */
package io.github.nivaca.quietcalc

import android.app.AlarmManager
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
        private const val ACTION_RESUME = "io.github.nivaca.quietcalc.RESUME"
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

        /** Goes on with the session under way, after an update of this app. */
        fun resume(context: Context) {
            context.startForegroundService(Intent(context, VaultService::class.java).setAction(ACTION_RESUME))
        }

        /** The choices of the lock timer: with the screen, some minutes, or by hand. */
        val TIMER_CHOICES = intArrayOf(Session.SCREEN_OFF, 1, 5, 10, 30, 60, Session.BY_HAND)

        // Los minutos tras los que se cierra la bóveda, o una de las constantes de Session
        fun timerMinutes(context: Context) =
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("lock_minutes", Session.SCREEN_OFF)

        fun setTimerMinutes(context: Context, minutes: Int) {
            context.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
                .putInt("lock_minutes", minutes).apply()
        }

        /** Hides every app of the vault and stops the service. */
        fun lock(context: Context) {
            context.startService(Intent(context, VaultService::class.java).setAction(ACTION_LOCK))
        }

        /** Hides everything without the service, which may not be running. */
        fun lockWithout(context: Context) {
            Vault.lockAll(context)
            Session.clear(context)
            context.stopService(Intent(context, VaultService::class.java))
        }

        // La alarma del tiempo; siempre la misma, para poder quitarla
        private fun alarm(context: Context) = PendingIntent.getBroadcast(
            context, 1, Intent(context, TimeUpReceiver::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }

    private var session: Session? = null

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val now = session ?: return
            when (intent.action) {
                // Solo cierra si se eligió así, o mientras se actualizan
                Intent.ACTION_SCREEN_OFF -> if (now.screenOff) lockAndStop()
                // The alarm may come late while the phone sleeps: look at the time first
                Intent.ACTION_SCREEN_ON -> if (now.expired(Session.now())) lockAndStop()
            }
        }
    }

    // El reloj de la bóveda: vuelve a contar cada vez que se abre una app. Este
    // es puntual con el teléfono despierto; dormido se para, y queda la alarma
    private val handler = Handler(Looper.getMainLooper())
    private val timeUp = Runnable { lockAndStop() }

    override fun onCreate() {
        super.onCreate()
        // Un anuncio del sistema: no hace falta exportar el receptor
        val filter = IntentFilter(Intent.ACTION_SCREEN_OFF).apply { addAction(Intent.ACTION_SCREEN_ON) }
        registerReceiver(screen, filter, Context.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_LOCK) {
            lockAndStop()
            return START_NOT_STICKY
        }
        // No intent: Android restarted it after killing it. The apps stay open
        // as they were, unless their time passed meanwhile
        val going = if (intent == null || intent.action == ACTION_RESUME) Session.current(this)
        else Session.until(timerMinutes(this), intent.getBooleanExtra(EXTRA_UPDATING, false), Session.now())
            .also { Session.save(this, it) }
        try {
            startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } catch (e: IllegalStateException) {
            // Al reiniciarlo, Android puede negarlo; la alarma sigue puesta
            if (intent != null) throw e
        }
        if (going == null) {
            lockAndStop()
            return START_NOT_STICKY
        }
        session = going
        setClock(going)
        return START_STICKY
    }

    private fun setClock(going: Session) {
        stopClock()
        if (going.deadline == 0L) return
        handler.postDelayed(timeUp, going.deadline - Session.now())
        // Sin permiso de alarmas exactas: basta que llegue poco después
        getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, going.deadline, alarm(this))
    }

    private fun stopClock() {
        handler.removeCallbacks(timeUp)
        getSystemService(AlarmManager::class.java).cancel(alarm(this))
    }

    private fun lockAndStop() {
        stopClock()
        session = null
        Vault.lockAll(this)
        Session.clear(this)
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
        // La alarma no se quita: si el servicio muere, ella cierra la bóveda
        handler.removeCallbacks(timeUp)
        unregisterReceiver(screen)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}

// Al encender el teléfono, todo vuelve a ocultarse. Al actualizarse esta app,
// lo que estaba abierto sigue abierto, si no ha pasado su tiempo.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED && Session.current(context) != null) {
            VaultService.resume(context)
        } else {
            VaultService.lockWithout(context)
        }
    }
}

/** The alarm of the lock timer: it closes the vault even if the service is gone. */
class TimeUpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Si entretanto se abrió otra app, el tiempo es otro, con su alarma
        if (Session.current(context) == null) VaultService.lockWithout(context)
    }
}
