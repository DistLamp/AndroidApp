package com.example.distlamp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Teste l'écran seul : ni Firebase ni la vraie torche ne sont utilisés. */
class LampScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val commands = mutableListOf<Boolean>()

    private var signOuts = 0

    private var resumes = 0

    private fun show(
        isOn: Boolean,
        hasFlash: Boolean = true,
        isListening: Boolean = true,
        errorMessage: String? = null
    ) {
        compose.setContent {
            LampScreen(
                isOn, hasFlash, isListening, errorMessage,
                onCommand = { commands += it },
                onResumeListening = { resumes++ },
                onSignOut = { signOuts++ }
            )
        }
    }

    @Test
    fun lampOff_buttonRequestsOn() {
        show(isOn = false)

        compose.onNodeWithText("Lampe éteinte").assertIsDisplayed()
        compose.onNodeWithText("Allumer").performClick()
        compose.runOnIdle { assertEquals(listOf(true), commands) }
    }

    @Test
    fun lampOn_buttonRequestsOff() {
        show(isOn = true)

        compose.onNodeWithText("🔦 Lampe allumée").assertIsDisplayed()
        compose.onNodeWithText("Éteindre").performClick()
        compose.runOnIdle { assertEquals(listOf(false), commands) }
    }

    @Test
    fun withFlash_noWarning() {
        show(isOn = false)

        compose.onNodeWithText("Aucun flash détecté sur cet appareil").assertDoesNotExist()
    }

    @Test
    fun withoutFlash_showsWarning() {
        show(isOn = false, hasFlash = false)

        compose.onNodeWithText("Aucun flash détecté sur cet appareil").assertIsDisplayed()
    }

    @Test
    fun listeningStopped_buttonOffersResume() {
        show(isOn = false, isListening = false)

        compose.onNodeWithText("Écoute arrêtée").assertIsDisplayed()
        compose.onNodeWithText("Allumer").assertDoesNotExist()
        compose.onNodeWithText("Reprendre").performClick()
        compose.runOnIdle {
            assertEquals(1, resumes)
            assertEquals(emptyList<Boolean>(), commands)
        }
    }

    @Test
    fun errorAndSignOut() {
        show(isOn = false, errorMessage = "Accès à la base refusé")

        compose.onNodeWithText("Accès à la base refusé").assertIsDisplayed()
        compose.onNodeWithText("Se déconnecter").performClick()
        compose.runOnIdle {
            assertEquals(1, signOuts)
            assertEquals(emptyList<Boolean>(), commands)
        }
    }
}
