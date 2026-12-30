package com.example.distlamp

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Teste l'écran seul : ni Firebase ni la vraie torche ne sont utilisés. */
class LampeScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val commandes = mutableListOf<Boolean>()

    private fun afficher(allumee: Boolean, flashDisponible: Boolean = true) {
        compose.setContent {
            LampeScreen(allumee, flashDisponible, onCommande = { commandes += it })
        }
    }

    @Test
    fun lampeEteinte_leBoutonDemandeDAllumer() {
        afficher(allumee = false)

        compose.onNodeWithText("Lampe éteinte").assertIsDisplayed()
        compose.onNodeWithText("Allumer").performClick()
        compose.runOnIdle { assertEquals(listOf(true), commandes) }
    }

    @Test
    fun lampeAllumee_leBoutonDemandeDEteindre() {
        afficher(allumee = true)

        compose.onNodeWithText("🔦 Lampe allumée").assertIsDisplayed()
        compose.onNodeWithText("Éteindre").performClick()
        compose.runOnIdle { assertEquals(listOf(false), commandes) }
    }

    @Test
    fun avecFlash_pasDAvertissement() {
        afficher(allumee = false)

        compose.onNodeWithText("Aucun flash détecté sur cet appareil").assertDoesNotExist()
    }

    @Test
    fun sansFlash_unAvertissementSAffiche() {
        afficher(allumee = false, flashDisponible = false)

        compose.onNodeWithText("Aucun flash détecté sur cet appareil").assertIsDisplayed()
    }
}
