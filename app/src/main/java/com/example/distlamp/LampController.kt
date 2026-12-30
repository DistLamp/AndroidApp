package com.example.distlamp

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Relie le compte et la base Firebase au flash de l'appareil.
 *
 * L'écoute est démarrée et arrêtée par [LampService], pas par l'écran :
 * elle continue donc quand l'app n'est plus affichée.
 */
class LampController(private val context: Context) {

    // La "boîte aux lettres" partagée : une simple valeur true/false dans Firebase
    private val ref = FirebaseDatabase.getInstance().getReference("lamp")
    private val auth = FirebaseAuth.getInstance()

    val lampe = Lamp(trouverTorche())

    var connecte by mutableStateOf(auth.currentUser != null)
        private set
    var connexionEnCours by mutableStateOf(false)
        private set
    var enEcoute by mutableStateOf(false)
        private set
    var erreur by mutableStateOf<String?>(null)
        private set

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
            LampService.arreter(context)
            erreur = "Accès à la base refusé"
        }
    }

    init {
        auth.addAuthStateListener {
            connecte = it.currentUser != null
            if (!connecte) LampService.arreter(context)
        }
    }

    fun ecouter() {
        if (enEcoute) return
        enEcoute = true
        erreur = null
        ref.addValueEventListener(listener)
    }

    fun arreterEcoute() {
        if (!enEcoute) return
        enEcoute = false
        ref.removeEventListener(listener)
        // Sans écoute, plus personne ne pourrait éteindre la lampe à distance
        if (lampe.allumee) lampe.appliquer(false)
    }

    fun commander(allumer: Boolean) {
        ref.setValue(allumer).addOnFailureListener {
            Log.e(TAG, "Commande refusée : ${it.message}")
            erreur = "Commande refusée par la base"
        }
    }

    fun connecter(email: String, motDePasse: String) {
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

    fun deconnecter() {
        erreur = null
        auth.signOut()
    }

    /** Cherche la caméra qui possède un flash, ou `null` s'il n'y en a pas. */
    private fun trouverTorche(): Torche? {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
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
