package com.example.distlamp

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import org.junit.Assert.assertEquals
import org.junit.Test

/** Sur appareil : les exceptions Firebase ont besoin des classes Android. */
class ErrorsTest {

    @Test
    fun wrongPasswordAndUnknownAccount_sameMessage() {
        val expected = "E-mail ou mot de passe incorrect"
        assertEquals(expected, signInErrorMessage(FirebaseAuthInvalidCredentialsException("CODE", "x")))
        assertEquals(expected, signInErrorMessage(FirebaseAuthInvalidUserException("CODE", "x")))
    }

    @Test
    fun noNetworkAndTooManyAttempts_dedicatedMessages() {
        assertEquals("Pas de connexion Internet", signInErrorMessage(FirebaseNetworkException("x")))
        assertEquals("Trop de tentatives, réessaie plus tard", signInErrorMessage(FirebaseTooManyRequestsException("x")))
    }

    @Test
    fun unknownError_genericMessage() {
        assertEquals("Connexion impossible", signInErrorMessage(IllegalStateException("x")))
        assertEquals("Connexion impossible", signInErrorMessage(null))
    }
}
