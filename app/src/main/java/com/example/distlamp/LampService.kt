package com.example.distlamp

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

/**
 * Garde l'écoute de Firebase active quand l'app n'est plus à l'écran.
 * Android impose en échange une notification permanente.
 */
class LampService : Service() {

    private val controller get() = (application as DistLampApp).controller

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            startForeground(NOTIFICATION_ID, notification())
        } catch (e: IllegalStateException) {
            // Android 12+ peut refuser une relance automatique en arrière-plan
            Log.e(TAG, "Service refusé : ${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }
        if (!controller.isSignedIn) {
            stopSelf()
            return START_NOT_STICKY
        }
        controller.startListening()
        // Si Android tue le service pour libérer de la mémoire, il le relancera
        return START_STICKY
    }

    override fun onDestroy() {
        controller.stopListening()
        super.onDestroy()
    }

    private fun notification(): Notification {
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Écoute des commandes")
                .build()
        )
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 0, Intent(this, LampService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lamp)
            .setContentTitle("Lampe pilotable à distance")
            .setContentText("DistLamp attend les commandes")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Arrêter", stopIntent)
            .build()
    }

    companion object {
        private const val TAG = "DistLamp"
        private const val CHANNEL_ID = "ecoute"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_STOP = "com.example.distlamp.STOP"

        /** À appeler quand l'app est visible : Android le refuse en arrière-plan. */
        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, LampService::class.java))
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Démarrage refusé : ${e.message}")
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, LampService::class.java))
        }
    }
}
