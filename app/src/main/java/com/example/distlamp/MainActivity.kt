package com.example.distlamp

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : ComponentActivity() {

    // La "boîte aux lettres" partagée : une simple valeur true/false dans Firebase
    private val ref = FirebaseDatabase.getInstance().getReference("lamp")

    private val auth = FirebaseAuth.getInstance()

    private lateinit var lampe: Lampe

    private var connecte by mutableStateOf(false)
    private var connexionEnCours by mutableStateOf(false)
    private var erreur by mutableStateOf<String?>(null)
    private var ecouteActive = false

    // Appelé à chaque fois que la valeur "lamp" change dans Firebase
    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            erreur = null
            // Toute valeur autre qu'un booléen est traitée comme absente
            lampe.appliquer(snapshot.value as? Boolean)
        }

        override fun onCancelled(error: DatabaseError) {
            // Firebase a déjà retiré l'écoute (par exemple : accès refusé par les règles)
            Log.e(TAG, "Erreur Firebase : ${error.message}")
            ecouteActive = false
            erreur = "Accès à la base refusé"
        }
    }

    // Appelé à l'inscription, puis à chaque connexion ou déconnexion
    private val authListener = FirebaseAuth.AuthStateListener {
        connecte = it.currentUser != null
        if (connecte) {
            ecouter()
        } else {
            arreterEcoute()
            // Sans connexion, plus personne ne pourrait éteindre la lampe à distance
            if (lampe.allumee) lampe.appliquer(false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lampe = Lampe(trouverTorche())

        setContent {
            MaterialTheme {
                if (connecte) {
                    // Le bouton n'allume pas directement : il écrit dans Firebase,
                    // exactement comme le ferait la télécommande.
                    LampeScreen(
                        allumee = lampe.allumee,
                        flashDisponible = lampe.flashDisponible,
                        erreur = erreur,
                        onCommande = ::commander,
                        onDeconnexion = {
                            erreur = null
                            auth.signOut()
                        }
                    )
                } else {
                    ConnexionScreen(
                        enCours = connexionEnCours,
                        erreur = erreur,
                        onConnexion = ::connecter
                    )
                }
            }
        }
    }

    // Version 1 : on n'écoute Firebase que quand l'app est visible
    override fun onStart() {
        super.onStart()
        auth.addAuthStateListener(authListener)
    }

    override fun onStop() {
        super.onStop()
        auth.removeAuthStateListener(authListener)
        arreterEcoute()
    }

    private fun ecouter() {
        if (ecouteActive) return
        ecouteActive = true
        ref.addValueEventListener(listener)
    }

    private fun arreterEcoute() {
        ref.removeEventListener(listener)
        ecouteActive = false
    }

    private fun connecter(email: String, motDePasse: String) {
        connexionEnCours = true
        erreur = null
        auth.signInWithEmailAndPassword(email, motDePasse).addOnCompleteListener { resultat ->
            connexionEnCours = false
            if (!resultat.isSuccessful) {
                Log.e(TAG, "Connexion refusée", resultat.exception)
                erreur = messageErreurConnexion(resultat.exception)
            }
        }
    }

    private fun commander(allumer: Boolean) {
        ref.setValue(allumer).addOnFailureListener {
            Log.e(TAG, "Commande refusée : ${it.message}")
            erreur = "Commande refusée par la base"
        }
    }

    /** Cherche la caméra qui possède un flash, ou `null` s'il n'y en a pas. */
    private fun trouverTorche(): Torche? {
        val cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        val id = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return null

        return Torche { allumer ->
            try {
                cameraManager.setTorchMode(id, allumer)
                true
            } catch (e: CameraAccessException) {
                // Arrive par exemple si une autre app utilise déjà la caméra
                Log.e(TAG, "Impossible de changer la lampe : ${e.message}")
                false
            }
        }
    }

    companion object {
        private const val TAG = "LampeDistance"
    }
}
