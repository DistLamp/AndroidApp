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

    private var deconnexions = 0

    private var reprises = 0

    private fun afficher(
        allumee: Boolean,
        flashDisponible: Boolean = true,
        enEcoute: Boolean = true,
        erreur: String? = null
    ) {
        compose.setContent {
            LampeScreen(
                allumee, flashDisponible, enEcoute, erreur,
                onCommande = { commandes += it },
                onReprendre = { reprises++ },
                onDeconnexion = { deconnexions++ }
            )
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

    @Test
    fun ecouteArretee_leBoutonProposeDeReprendre() {
        afficher(allumee = false, enEcoute = false)

        compose.onNodeWithText("Écoute arrêtée").assertIsDisplayed()
        compose.onNodeWithText("Allumer").assertDoesNotExist()
        compose.onNodeWithText("Reprendre").performClick()
        compose.runOnIdle {
            assertEquals(1, reprises)
            assertEquals(emptyList<Boolean>(), commandes)
        }
    }

    @Test
    fun erreurEtDeconnexion() {
        afficher(allumee = false, erreur = "Accès à la base refusé")

        compose.onNodeWithText("Accès à la base refusé").assertIsDisplayed()
        compose.onNodeWithText("Se déconnecter").performClick()
        compose.runOnIdle {
            assertEquals(1, deconnexions)
            assertEquals(emptyList<Boolean>(), commandes)
        }
    }
}
