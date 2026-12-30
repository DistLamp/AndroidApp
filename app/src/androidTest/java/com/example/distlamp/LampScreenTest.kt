package com.example.distlamp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Teste l'écran seul : ni Firebase ni la vraie torche ne sont utilisés. */
class LampScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val copiedCodes = mutableListOf<String>()
    private var revocations = 0
    private var resumes = 0

    private fun show(
        isOn: Boolean = false,
        hasFlash: Boolean = true,
        isListening: Boolean = true,
        isConnected: Boolean = true,
        code: String? = "K7QF3MXP",
        memberCount: Int = 0,
        errorMessage: String? = null
    ) {
        compose.setContent {
            LampScreen(
                isOn, hasFlash, isListening, isConnected, code, memberCount, errorMessage,
                onCopyCode = { copiedCodes += it },
                onRevokeAll = { revocations++ },
                onResumeListening = { resumes++ }
            )
        }
    }

    @Test
    fun lampOff_showsStateWithoutSwitch() {
        show(isOn = false)

        compose.onNodeWithText("Lampe éteinte").assertIsDisplayed()
        compose.onNodeWithText("Allumer").assertDoesNotExist()
    }

    @Test
    fun lampOn_showsStateWithoutSwitch() {
        show(isOn = true)

        compose.onNodeWithText("🔦 Lampe allumée").assertIsDisplayed()
        compose.onNodeWithText("Éteindre").assertDoesNotExist()
    }

    @Test
    fun code_isFormattedAndCopied() {
        show()

        compose.onNodeWithText("K7QF-3MXP").assertIsDisplayed()
        compose.onNodeWithText("Copier").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("K7QF-3MXP"), copiedCodes) }
    }

    @Test
    fun codeNotReady_nothingToCopy() {
        show(code = null)

        compose.onNodeWithText("Préparation du code…").assertIsDisplayed()
        compose.onNodeWithText("Copier").assertDoesNotExist()
    }

    @Test
    fun offline_hidesCode() {
        show(isConnected = false)

        compose.onNodeWithText("Hors ligne, en attente du réseau…").assertIsDisplayed()
        compose.onNodeWithText("K7QF-3MXP").assertDoesNotExist()
    }

    @Test
    fun noMember_nothingToRevoke() {
        show(memberCount = 0)

        compose.onNodeWithText("Retirer tous les accès").assertDoesNotExist()
    }

    @Test
    fun revoke_requiresConfirmation() {
        show(memberCount = 2)

        compose.onNodeWithText("Contrôlé par 2 comptes").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Retirer tous les accès").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(0, revocations) }
        compose.onNodeWithText("Retirer").performClick()
        compose.runOnIdle { assertEquals(1, revocations) }
        compose.onNodeWithText("Retirer tous les accès ?").assertDoesNotExist()
    }

    @Test
    fun revoke_canBeCancelled() {
        show(memberCount = 1)

        compose.onNodeWithText("Contrôlé par 1 compte").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Retirer tous les accès").performScrollTo().performClick()
        compose.onNodeWithText("Annuler").performClick()
        compose.runOnIdle { assertEquals(0, revocations) }
    }

    @Test
    fun listeningStopped_buttonOffersResume() {
        show(isListening = false)

        compose.onNodeWithText("Écoute arrêtée").assertIsDisplayed()
        compose.onNodeWithText("K7QF-3MXP").assertDoesNotExist()
        compose.onNodeWithText("Reprendre").performClick()
        compose.runOnIdle { assertEquals(1, resumes) }
    }

    @Test
    fun withoutFlash_showsWarning() {
        show(hasFlash = false)

        compose.onNodeWithText("Aucun flash détecté sur cet appareil").assertIsDisplayed()
    }

    @Test
    fun error_isShown() {
        show(errorMessage = "Accès à la base refusé")

        compose.onNodeWithText("Accès à la base refusé").assertIsDisplayed()
    }
}
