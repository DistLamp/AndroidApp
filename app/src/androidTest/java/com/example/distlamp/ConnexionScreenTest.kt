package com.example.distlamp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Teste l'écran seul : aucune vraie connexion n'est tentée. */
class ConnexionScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val envois = mutableListOf<Pair<String, String>>()

    private fun afficher(enCours: Boolean = false, erreur: String? = null) {
        compose.setContent {
            ConnexionScreen(enCours, erreur, onConnexion = { e, m -> envois += e to m })
        }
    }

    @Test
    fun leBoutonAttendLesDeuxChamps() {
        afficher()

        compose.onNodeWithText("Se connecter").assertIsNotEnabled()
        compose.onNodeWithText("E-mail").performTextInput("a@exemple.fr")
        compose.onNodeWithText("Se connecter").assertIsNotEnabled()
        compose.onNodeWithText("Mot de passe").performTextInput("secret")
        compose.onNodeWithText("Se connecter").assertIsEnabled()
    }

    @Test
    fun lesEspacesAutourDeLEmailSontRetires_pasCeuxDuMotDePasse() {
        afficher()

        compose.onNodeWithText("E-mail").performTextInput(" a@exemple.fr ")
        compose.onNodeWithText("Mot de passe").performTextInput(" secret ")
        compose.onNodeWithText("Se connecter").performClick()
        compose.runOnIdle { assertEquals(listOf("a@exemple.fr" to " secret "), envois) }
    }

    @Test
    fun leMotDePasseEstMasque() {
        afficher()

        compose.onNodeWithText("Mot de passe").performTextInput("secret")
        compose.onNodeWithText("••••••").assertIsDisplayed()
    }

    @Test
    fun pendantLaConnexion_leBoutonEstInactif() {
        afficher(enCours = true)

        compose.onNodeWithText("Connexion…").assertIsNotEnabled()
    }

    @Test
    fun lErreurSAffiche() {
        afficher(erreur = "E-mail ou mot de passe incorrect")

        compose.onNodeWithText("E-mail ou mot de passe incorrect").assertIsDisplayed()
    }
}
