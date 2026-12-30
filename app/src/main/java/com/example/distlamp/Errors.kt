package com.example.distlamp

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException

/** Traduit une erreur de connexion Firebase en message pour l'utilisateur. */
fun messageErreurConnexion(erreur: Throwable?): String = when (erreur) {
    is FirebaseAuthInvalidCredentialsException,
    is FirebaseAuthInvalidUserException -> "E-mail ou mot de passe incorrect"
    is FirebaseNetworkException -> "Pas de connexion Internet"
    is FirebaseTooManyRequestsException -> "Trop de tentatives, réessaie plus tard"
    else -> "Connexion impossible"
}
