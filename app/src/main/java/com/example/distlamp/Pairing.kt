package com.example.distlamp

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.ValueEventListener

/**
 * Publie le code d'ajout de ce téléphone et suit les comptes qui le contrôlent.
 * Le code est remplacé dès qu'un compte l'a utilisé.
 */
class Pairing(
    private val phoneId: String,
    private val codesRef: DatabaseReference,
    private val membersRef: DatabaseReference,
    private val prefs: SharedPreferences
) {
    /** Code publié et utilisable, ou `null` tant qu'il n'est pas prêt. */
    var code by mutableStateOf<String?>(null)
        private set
    var memberCount by mutableIntStateOf(0)
        private set

    private val handler = Handler(Looper.getMainLooper())
    private var isActive = false
    private var isRotating = false
    private var watchedCode: String? = null

    private var storedCode: String?
        get() = prefs.getString(KEY_CODE, null)
        set(value) = prefs.edit(commit = true) { putString(KEY_CODE, value) }

    private val codeListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            if (snapshot.key != watchedCode) return
            // Le compte qui ajoute le téléphone supprime le code en même temps
            if (snapshot.value == phoneId) code = watchedCode else rotate(ownedCode = null)
        }

        override fun onCancelled(error: DatabaseError) = logRefusal(error)
    }

    private val membersListener = object : ValueEventListener {
        override fun onDataChange(snapshot: DataSnapshot) {
            memberCount = snapshot.childrenCount.toInt()
            // Au cas où le code aurait servi sans être supprimé
            val used = code
            if (used != null && snapshot.children.any { it.value == used }) rotate(ownedCode = used)
        }

        override fun onCancelled(error: DatabaseError) = logRefusal(error)
    }

    fun start() {
        if (isActive) return
        isActive = true
        isRotating = false
        val stored = storedCode
        if (stored == null) rotate(ownedCode = null) else watch(stored)
        membersRef.addValueEventListener(membersListener)
    }

    fun stop() {
        isActive = false
        handler.removeCallbacksAndMessages(null)
        unwatch()
        membersRef.removeEventListener(membersListener)
    }

    /** Retire l'accès à tous les comptes et invalide le code affiché. */
    fun revokeAll() {
        membersRef.removeValue()
        rotate(ownedCode = code)
    }

    /** @param ownedCode l'ancien code à supprimer, s'il est encore à nous */
    private fun rotate(ownedCode: String?) {
        if (!isActive || isRotating) return
        isRotating = true
        unwatch()
        val newCode = PairingCode.generate()
        // Enregistré avant l'envoi : si l'app s'arrête entre-temps, elle retrouvera ce code
        storedCode = newCode
        val changes = mutableMapOf<String, Any?>(newCode to phoneId)
        if (ownedCode != null) changes[ownedCode] = null
        codesRef.updateChildren(changes).addOnCompleteListener { result ->
            if (!isActive || storedCode != newCode) return@addOnCompleteListener
            isRotating = false
            if (result.isSuccessful) {
                watch(newCode)
            } else {
                // Accès refusé, ou code déjà pris par un autre téléphone
                Log.e(TAG, "Code non publié : ${result.exception?.message}")
                storedCode = ownedCode
                handler.postDelayed({ rotate(ownedCode) }, RETRY_DELAY_MS)
            }
        }
    }

    private fun watch(newCode: String) {
        unwatch()
        watchedCode = newCode
        codesRef.child(newCode).addValueEventListener(codeListener)
    }

    private fun unwatch() {
        watchedCode?.let { codesRef.child(it).removeEventListener(codeListener) }
        watchedCode = null
        code = null
    }

    private fun logRefusal(error: DatabaseError) {
        Log.e(TAG, "Lecture refusée : ${error.message}")
    }

    companion object {
        private const val TAG = "DistLamp"
        private const val KEY_CODE = "pairing_code"
        private const val RETRY_DELAY_MS = 5_000L
    }
}
