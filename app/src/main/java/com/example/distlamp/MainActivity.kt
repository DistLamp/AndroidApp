package com.example.distlamp

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.distlamp.ui.theme.DistLampTheme

class MainActivity : ComponentActivity() {

    private val controller get() = (application as DistLampApp).controller

    // En cas de refus, l'écoute fonctionne quand même : seule la notification est masquée
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Icônes claires dans les barres du système, sur le fond sombre de l'app
        val barStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)

        setContent {
            DistLampTheme {
                if (controller.isSignedIn) {
                    // À l'ouverture de l'app et après une connexion
                    LifecycleStartEffect(Unit) {
                        LampService.start(this@MainActivity)
                        requestNotificationPermission()
                        onStopOrDispose { }
                    }
                    // Le bouton n'allume pas directement : il écrit dans Firebase,
                    // exactement comme le ferait la télécommande.
                    LampScreen(
                        isOn = controller.lamp.isOn,
                        hasFlash = controller.lamp.hasFlash,
                        isListening = controller.isListening,
                        errorMessage = controller.errorMessage,
                        onCommand = controller::sendCommand,
                        onResumeListening = { LampService.start(this) },
                        onSignOut = controller::signOut
                    )
                } else {
                    LoginScreen(
                        isSigningIn = controller.isSigningIn,
                        errorMessage = controller.errorMessage,
                        onSignIn = controller::signIn
                    )
                }
            }
        }
    }

    private var notificationRequested = false

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificationRequested) return
        notificationRequested = true
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            notificationPermissionLauncher.launch(permission)
        }
    }
}
