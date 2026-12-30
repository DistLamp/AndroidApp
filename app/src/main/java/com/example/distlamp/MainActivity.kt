package com.example.distlamp

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : ComponentActivity() {

    // La "boîte aux lettres" partagée : une simple valeur true/false dans Firebase
    private val ref = FirebaseDatabase.getInstance().getReference("lampe")

    private lateinit var lampe: Lampe

    // Appelé à chaque fois que la valeur "lampe" change dans Firebase
    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            lampe.appliquer(snapshot.getValue(Boolean::class.java))
        }

        override fun onCancelled(error: DatabaseError) {
            Log.e(TAG, "Erreur Firebase : ${error.message}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lampe = Lampe(trouverTorche())

        setContent {
            MaterialTheme {
                // Le bouton n'allume pas directement : il écrit dans Firebase,
                // exactement comme le ferait la télécommande.
                LampeScreen(
                    allumee = lampe.allumee,
                    flashDisponible = lampe.flashDisponible,
                    onCommande = { ref.setValue(it) }
                )
            }
        }
    }

    // Version 1 : on n'écoute Firebase que quand l'app est visible
    override fun onStart() {
        super.onStart()
        ref.addValueEventListener(listener)
    }

    override fun onStop() {
        super.onStop()
        ref.removeEventListener(listener)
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
