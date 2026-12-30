package com.example.distlamp

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.widget.Toast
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
                // À chaque ouverture de l'app
                LifecycleStartEffect(Unit) {
                    LampService.start(this@MainActivity)
                    requestNotificationPermission()
                    onStopOrDispose { }
                }
                LampScreen(
                    isOn = controller.lamp.isOn,
                    hasFlash = controller.lamp.hasFlash,
                    isListening = controller.isListening,
                    isConnected = controller.isConnected,
                    code = controller.pairing?.code,
                    memberCount = controller.pairing?.memberCount ?: 0,
                    errorMessage = controller.errorMessage,
                    onCopyCode = ::copyCode,
                    onRevokeAll = controller::revokeAll,
                    onResumeListening = { LampService.start(this) }
                )
            }
        }
    }

    private fun copyCode(code: String) {
        val clipboard = getSystemService(ClipboardManager::class.java)
        clipboard.setPrimaryClip(ClipData.newPlainText("Code DistLamp", code))
        // Android 13 et plus affiche déjà sa propre confirmation
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(this, "Code copié", Toast.LENGTH_SHORT).show()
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
