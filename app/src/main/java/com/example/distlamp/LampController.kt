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

    val lamp = Lamp(findTorch())

    var isSignedIn by mutableStateOf(auth.currentUser != null)
        private set
    var isSigningIn by mutableStateOf(false)
        private set
    var isListening by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set

    // Appelé à chaque fois que la valeur "lamp" change dans Firebase
    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            errorMessage = null
            // Toute valeur autre qu'un booléen est traitée comme absente
            lamp.update(snapshot.value as? Boolean)
        }

        override fun onCancelled(error: DatabaseError) {
            // Firebase a déjà retiré l'écoute (par exemple : accès refusé par les règles)
            Log.e(TAG, "Erreur Firebase : ${error.message}")
            LampService.stop(context)
            errorMessage = "Accès à la base refusé"
        }
    }

    init {
        auth.addAuthStateListener {
            isSignedIn = it.currentUser != null
            if (!isSignedIn) LampService.stop(context)
        }
    }

    fun startListening() {
        if (isListening) return
        isListening = true
        errorMessage = null
        ref.addValueEventListener(listener)
    }

    fun stopListening() {
        if (!isListening) return
        isListening = false
        ref.removeEventListener(listener)
        // Sans écoute, plus personne ne pourrait éteindre la lampe à distance
        if (lamp.isOn) lamp.update(false)
    }

    fun sendCommand(on: Boolean) {
        ref.setValue(on).addOnFailureListener {
            Log.e(TAG, "Commande refusée : ${it.message}")
            errorMessage = "Commande refusée par la base"
        }
    }

    fun signIn(email: String, password: String) {
        isSigningIn = true
        errorMessage = null
        auth.signInWithEmailAndPassword(email, password).addOnCompleteListener { result ->
            isSigningIn = false
            if (!result.isSuccessful) {
                Log.e(TAG, "Connexion refusée", result.exception)
                errorMessage = signInErrorMessage(result.exception)
            }
        }
    }

    fun signOut() {
        errorMessage = null
        auth.signOut()
    }

    /** Cherche la caméra qui possède un flash, ou `null` s'il n'y en a pas. */
    private fun findTorch(): Torch? {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
        val id = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        } ?: return null

        return Torch { on ->
            try {
                cameraManager.setTorchMode(id, on)
                true
            } catch (e: CameraAccessException) {
                // Arrive par exemple si une autre app utilise déjà la caméra
                Log.e(TAG, "Impossible de changer la lampe : ${e.message}")
                false
            }
        }
    }

    companion object {
        private const val TAG = "DistLamp"
    }
}
