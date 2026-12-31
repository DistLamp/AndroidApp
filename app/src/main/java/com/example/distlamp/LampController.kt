package com.example.distlamp

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Relie la base Firebase au flash de l'appareil.
 *
 * Le téléphone a sa propre identité Firebase, anonyme et invisible : les règles
 * de la base s'en servent pour savoir qui peut le commander.
 *
 * L'écoute est démarrée et arrêtée par [LampService], pas par l'écran :
 * elle continue donc quand l'app n'est plus affichée.
 */
class LampController(private val context: Context) {

    private val auth = FirebaseAuth.getInstance()
    private val root = FirebaseDatabase.getInstance().reference
    private val connectedRef = FirebaseDatabase.getInstance().getReference(".info/connected")
    private val handler = Handler(Looper.getMainLooper())

    private val cameraManager =
        context.getSystemService(Context.CAMERA_SERVICE) as CameraManager
    private val torchId = findTorchId()

    val lamp = Lamp(torchId?.let(::createTorch))

    var isListening by mutableStateOf(false)
        private set
    var isConnected by mutableStateOf(false)
        private set
    var errorMessage by mutableStateOf<String?>(null)
        private set
    var pairing by mutableStateOf<Pairing?>(null)
        private set

    private var phoneRef: DatabaseReference? = null

    // Dernier état du flash annoncé par Android, quelle que soit l'app qui l'a changé
    private var isTorchOn = false
    private var isFirstValue = true

    // Appelé aussi quand la lampe est changée par le raccourci du téléphone ou une autre app
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) onTorchChanged(enabled)
        }

        // La caméra est utilisée : Android a éteint la lampe
        override fun onTorchModeUnavailable(cameraId: String) {
            if (cameraId == torchId) onTorchChanged(false)
        }
    }

    // Écrit l'état réel dans la base pour que la page l'affiche
    private val publishTorchState = Runnable {
        if (lamp.sync(isTorchOn)) {
            Log.i(TAG, "Lampe changée depuis le téléphone : $isTorchOn")
            phoneRef?.updateChildren(mapOf("on" to isTorchOn, "applied" to isTorchOn))
        }
    }

    private fun onTorchChanged(enabled: Boolean) {
        isTorchOn = enabled
        // Court délai : les annonces dues à nos propres commandes arrivent un peu après elles
        handler.removeCallbacks(publishTorchState)
        handler.postDelayed(publishTorchState, TORCH_SYNC_DELAY_MS)
    }

    // Appelé à chaque fois qu'un compte allume ou éteint ce téléphone
    private val lampListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            errorMessage = null
            // Toute valeur autre qu'un booléen est traitée comme absente
            val value = snapshot.value as? Boolean
            val keepsTorch = isFirstValue && isTorchOn && value != true
            isFirstValue = false
            if (keepsTorch) {
                // Lampe allumée à la main avant l'ouverture de l'app : on ne l'éteint pas
                lamp.sync(true)
                phoneRef?.updateChildren(mapOf("on" to true, "applied" to true))
                return
            }
            // Rien à commander si la lampe est déjà dans cet état. Sinon DistLamp la garderait
            // allumée après la fermeture de l'app qui l'a allumée.
            val on = value ?: false
            if (lamp.isOn != on || isTorchOn != on) lamp.update(on)
            // Confirme à la page l'état réel de la lampe, même si la commande a échoué
            phoneRef?.child("applied")?.setValue(lamp.isOn)
        }

        override fun onCancelled(error: DatabaseError) {
            // Firebase a déjà retiré l'écoute (par exemple : accès refusé par les règles)
            Log.e(TAG, "Erreur Firebase : ${error.message}")
            errorMessage = "Accès à la base refusé"
        }
    }

    // Appelé à chaque connexion ou coupure du réseau
    private val connectionListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            isConnected = snapshot.value == true
            Log.i(TAG, if (isConnected) "Connecté à Firebase" else "Déconnecté de Firebase")
            val onlineRef = phoneRef?.child("online") ?: return
            if (isConnected) {
                // Firebase passera lui-même le téléphone hors ligne si la connexion se coupe
                onlineRef.onDisconnect().setValue(false)
                onlineRef.setValue(true)
            }
        }

        override fun onCancelled(error: DatabaseError) {
            Log.e(TAG, "Erreur Firebase : ${error.message}")
        }
    }

    // Après une coupure, Firebase peut enregistrer la fin de l'ancienne connexion
    // alors que la nouvelle est déjà active : le téléphone semblerait hors ligne
    private val onlineListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (snapshot.value != false) return
            handler.postDelayed({
                if (isListening && isConnected) {
                    Log.i(TAG, "Présence rétablie")
                    phoneRef?.child("online")?.setValue(true)
                }
            }, ONLINE_FIX_DELAY_MS)
        }

        override fun onCancelled(error: DatabaseError) {
            Log.e(TAG, "Erreur Firebase : ${error.message}")
        }
    }

    fun startListening() {
        if (isListening) return
        isListening = true
        errorMessage = null
        if (torchId != null) cameraManager.registerTorchCallback(torchCallback, handler)
        signIn()
    }

    fun stopListening() {
        if (!isListening) return
        isListening = false
        if (torchId != null) cameraManager.unregisterTorchCallback(torchCallback)
        handler.removeCallbacksAndMessages(null)
        connectedRef.removeEventListener(connectionListener)
        isConnected = false
        pairing?.stop()
        phoneRef?.let {
            it.child("on").removeEventListener(lampListener)
            it.child("online").removeEventListener(onlineListener)
            it.child("on").setValue(false)
            it.child("applied").setValue(false)
            it.child("online").setValue(false)
        }
        phoneRef = null
        // Sans écoute, plus personne ne pourrait éteindre la lampe à distance
        if (lamp.isOn) lamp.update(false)
    }

    fun revokeAll() {
        phoneRef?.child("on")?.setValue(false)
        pairing?.revokeAll()
    }

    /** Retrouve l'identité du téléphone, ou la crée au premier lancement. */
    private fun signIn() {
        val user = auth.currentUser
        if (user != null && user.isAnonymous) {
            attach(user.uid)
            return
        }
        // Compte e-mail d'une ancienne version de l'app
        if (user != null) auth.signOut()
        auth.signInAnonymously().addOnCompleteListener { result ->
            if (!isListening || phoneRef != null) return@addOnCompleteListener
            val uid = auth.currentUser?.uid
            if (result.isSuccessful && uid != null) {
                errorMessage = null
                attach(uid)
            } else {
                Log.e(TAG, "Identité non créée", result.exception)
                errorMessage = "Connexion au service impossible, nouvel essai…"
                handler.postDelayed({ if (isListening) signIn() }, RETRY_DELAY_MS)
            }
        }
    }

    private fun attach(phoneId: String) {
        val ref = root.child("phones").child(phoneId)
        phoneRef = ref
        isFirstValue = true
        ref.child("on").addValueEventListener(lampListener)
        connectedRef.addValueEventListener(connectionListener)
        ref.child("online").addValueEventListener(onlineListener)
        val prefs = context.getSharedPreferences("pairing", Context.MODE_PRIVATE)
        val current = pairing ?: Pairing(phoneId, root.child("codes"), ref.child("members"), prefs)
        pairing = current
        current.start()
    }

    /** Cherche la caméra qui possède un flash, ou `null` s'il n'y en a pas. */
    private fun findTorchId(): String? = cameraManager.cameraIdList.firstOrNull { id ->
        cameraManager.getCameraCharacteristics(id)
            .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
    }

    private fun createTorch(id: String) = Torch { on ->
        try {
            cameraManager.setTorchMode(id, on)
            true
        } catch (e: CameraAccessException) {
            // Arrive par exemple si une autre app utilise déjà la caméra
            Log.e(TAG, "Impossible de changer la lampe : ${e.message}")
            false
        }
    }

    companion object {
        private const val TAG = "DistLamp"
        private const val RETRY_DELAY_MS = 15_000L
        private const val TORCH_SYNC_DELAY_MS = 300L
        private const val ONLINE_FIX_DELAY_MS = 1_000L
    }
}
