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

    private val controleur get() = (application as DistLampApp).controleur

    // En cas de refus, l'écoute fonctionne quand même : seule la notification est masquée
    private val demandeNotification =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {}

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Icônes claires dans les barres du système, sur le fond sombre de l'app
        val barres = SystemBarStyle.dark(Color.TRANSPARENT)
        enableEdgeToEdge(statusBarStyle = barres, navigationBarStyle = barres)

        setContent {
            DistLampTheme {
                if (controleur.connecte) {
                    // À l'ouverture de l'app et après une connexion
                    LifecycleStartEffect(Unit) {
                        LampeService.demarrer(this@MainActivity)
                        demanderNotification()
                        onStopOrDispose { }
                    }
                    // Le bouton n'allume pas directement : il écrit dans Firebase,
                    // exactement comme le ferait la télécommande.
                    LampeScreen(
                        allumee = controleur.lampe.allumee,
                        flashDisponible = controleur.lampe.flashDisponible,
                        enEcoute = controleur.enEcoute,
                        erreur = controleur.erreur,
                        onCommande = controleur::commander,
                        onReprendre = { LampeService.demarrer(this) },
                        onDeconnexion = controleur::deconnecter
                    )
                } else {
                    ConnexionScreen(
                        enCours = controleur.connexionEnCours,
                        erreur = controleur.erreur,
                        onConnexion = controleur::connecter
                    )
                }
            }
        }
    }

    private var notificationDemandee = false

    private fun demanderNotification() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || notificationDemandee) return
        notificationDemandee = true
        val permission = Manifest.permission.POST_NOTIFICATIONS
        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            demandeNotification.launch(permission)
        }
    }
}
