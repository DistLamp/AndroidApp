package com.example.distlamp

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sur appareil : les exceptions Firebase ont besoin des classes Android. */
class ErreursTest {

    @Test
    fun mauvaisMotDePasseEtCompteInconnu_memeMessage() {
        val attendu = "E-mail ou mot de passe incorrect"
        assertEquals(attendu, messageErreurConnexion(FirebaseAuthInvalidCredentialsException("CODE", "x")))
        assertEquals(attendu, messageErreurConnexion(FirebaseAuthInvalidUserException("CODE", "x")))
    }

    @Test
    fun reseauAbsentEtTropDeTentatives_messagesDedies() {
        assertEquals("Pas de connexion Internet", messageErreurConnexion(FirebaseNetworkException("x")))
        assertEquals("Trop de tentatives, réessaie plus tard", messageErreurConnexion(FirebaseTooManyRequestsException("x")))
    }

    @Test
    fun erreurInconnue_messageGeneral() {
        assertEquals("Connexion impossible", messageErreurConnexion(IllegalStateException("x")))
        assertEquals("Connexion impossible", messageErreurConnexion(null))
    }
}
