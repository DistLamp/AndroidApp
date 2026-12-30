package com.example.distlamp

import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

class MainActivity : ComponentActivity() {

    // La "boîte aux lettres" partagée : une simple valeur true/false dans Firebase
    private val ref = FirebaseDatabase.getInstance().getReference("lampe")

    private lateinit var cameraManager: CameraManager
    private var cameraId: String? = null

    // État affiché à l'écran (Compose se redessine quand il change)
    private var allumee by mutableStateOf(false)

    // Appelé à chaque fois que la valeur "lampe" change dans Firebase
    private val listener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            val on = snapshot.getValue(Boolean::class.java) ?: false
            setTorch(on)
        }

        override fun onCancelled(error: DatabaseError) {
            Log.e(TAG, "Erreur Firebase : ${error.message}")
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // On cherche la caméra qui possède un flash
        cameraManager = getSystemService(CAMERA_SERVICE) as CameraManager
        cameraId = cameraManager.cameraIdList.firstOrNull { id ->
            cameraManager.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }

        setContent {
            MaterialTheme {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (allumee) "🔦 Lampe allumée" else "Lampe éteinte",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Spacer(Modifier.height(24.dp))

                    // Le bouton n'allume pas directement : il écrit dans Firebase,
                    // exactement comme le ferait la télécommande.
                    Button(onClick = { ref.setValue(!allumee) }) {
                        Text(if (allumee) "Éteindre" else "Allumer")
                    }

                    if (cameraId == null) {
                        Spacer(Modifier.height(16.dp))
                        Text("Aucun flash détecté sur cet appareil")
                    }
                }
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

    private fun setTorch(on: Boolean) {
        val id = cameraId ?: return
        try {
            cameraManager.setTorchMode(id, on)
            allumee = on
        } catch (e: CameraAccessException) {
            // Arrive par exemple si une autre app utilise déjà la caméra
            Log.e(TAG, "Impossible de changer la lampe : ${e.message}")
        }
    }

    companion object {
        private const val TAG = "LampeDistance"
    }
}