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
class LampeService : Service() {

    private val controleur get() = (application as DistLampApp).controleur

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_ARRETER) {
            stopSelf()
            return START_NOT_STICKY
        }
        try {
            startForeground(ID_NOTIFICATION, notification())
        } catch (e: IllegalStateException) {
            // Android 12+ peut refuser une relance automatique en arrière-plan
            Log.e(TAG, "Service refusé : ${e.message}")
            stopSelf()
            return START_NOT_STICKY
        }
        if (!controleur.connecte) {
            stopSelf()
            return START_NOT_STICKY
        }
        controleur.ecouter()
        // Si Android tue le service pour libérer de la mémoire, il le relancera
        return START_STICKY
    }

    override fun onDestroy() {
        controleur.arreterEcoute()
        super.onDestroy()
    }

    private fun notification(): Notification {
        NotificationManagerCompat.from(this).createNotificationChannel(
            NotificationChannelCompat.Builder(CANAL, NotificationManagerCompat.IMPORTANCE_LOW)
                .setName("Écoute des commandes")
                .build()
        )
        val ouvrir = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val arreter = PendingIntent.getService(
            this, 0, Intent(this, LampeService::class.java).setAction(ACTION_ARRETER),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CANAL)
            .setSmallIcon(R.drawable.ic_lampe)
            .setContentTitle("Lampe pilotable à distance")
            .setContentText("DistLamp attend les commandes")
            .setContentIntent(ouvrir)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, "Arrêter", arreter)
            .build()
    }

    companion object {
        private const val TAG = "LampeDistance"
        private const val CANAL = "ecoute"
        private const val ID_NOTIFICATION = 1
        private const val ACTION_ARRETER = "com.example.distlamp.ARRETER"

        /** À appeler quand l'app est visible : Android le refuse en arrière-plan. */
        fun demarrer(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, LampeService::class.java))
            } catch (e: IllegalStateException) {
                Log.e(TAG, "Démarrage refusé : ${e.message}")
            }
        }

        fun arreter(context: Context) {
            context.stopService(Intent(context, LampeService::class.java))
        }
    }
}
