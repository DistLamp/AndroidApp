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
class LoginScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val submissions = mutableListOf<Pair<String, String>>()

    private fun show(isSigningIn: Boolean = false, errorMessage: String? = null) {
        compose.setContent {
            LoginScreen(isSigningIn, errorMessage, onSignIn = { e, m -> submissions += e to m })
        }
    }

    @Test
    fun buttonRequiresBothFields() {
        show()

        compose.onNodeWithText("Se connecter").assertIsNotEnabled()
        compose.onNodeWithText("E-mail").performTextInput("a@exemple.fr")
        compose.onNodeWithText("Se connecter").assertIsNotEnabled()
        compose.onNodeWithText("Mot de passe").performTextInput("secret")
        compose.onNodeWithText("Se connecter").assertIsEnabled()
    }

    @Test
    fun trimsEmail_butNotPassword() {
        show()

        compose.onNodeWithText("E-mail").performTextInput(" a@exemple.fr ")
        compose.onNodeWithText("Mot de passe").performTextInput(" secret ")
        compose.onNodeWithText("Se connecter").performClick()
        compose.runOnIdle { assertEquals(listOf("a@exemple.fr" to " secret "), submissions) }
    }

    @Test
    fun passwordIsMasked() {
        show()

        compose.onNodeWithText("Mot de passe").performTextInput("secret")
        compose.onNodeWithText("••••••").assertIsDisplayed()
    }

    @Test
    fun whileSigningIn_buttonIsDisabled() {
        show(isSigningIn = true)

        compose.onNodeWithText("Connexion…").assertIsNotEnabled()
    }

    @Test
    fun showsError() {
        show(errorMessage = "E-mail ou mot de passe incorrect")

        compose.onNodeWithText("E-mail ou mot de passe incorrect").assertIsDisplayed()
    }
}
