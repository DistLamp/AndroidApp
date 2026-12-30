package com.example.distlamp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LampeTest {

    /** Fausse torche : note les ordres reçus et peut simuler une panne. */
    private class FausseTorche : Torche {
        val ordres = mutableListOf<Boolean>()
        var enPanne = false

        override fun regler(allumer: Boolean): Boolean {
            ordres += allumer
            return !enPanne
        }
    }

    private val torche = FausseTorche()
    private val lampe = Lampe(torche)

    @Test
    fun `la lampe est eteinte au depart et n'envoie aucun ordre`() {
        assertFalse(lampe.allumee)
        assertEquals(emptyList<Boolean>(), torche.ordres)
    }

    @Test
    fun `true allume puis false eteint`() {
        lampe.appliquer(true)
        assertTrue(lampe.allumee)

        lampe.appliquer(false)
        assertFalse(lampe.allumee)
        assertEquals(listOf(true, false), torche.ordres)
    }

    @Test
    fun `une valeur absente de la base eteint la lampe`() {
        lampe.appliquer(true)
        lampe.appliquer(null)

        assertFalse(lampe.allumee)
        assertEquals(listOf(true, false), torche.ordres)
    }

    @Test
    fun `si l'allumage echoue la lampe reste affichee eteinte`() {
        torche.enPanne = true
        lampe.appliquer(true)

        assertFalse(lampe.allumee)
    }

    @Test
    fun `si l'extinction echoue la lampe reste affichee allumee`() {
        lampe.appliquer(true)
        torche.enPanne = true
        lampe.appliquer(false)

        assertTrue(lampe.allumee)
    }

    @Test
    fun `sans flash la lampe ne s'allume jamais`() {
        val sansFlash = Lampe(null)
        sansFlash.appliquer(true)

        assertFalse(sansFlash.flashDisponible)
        assertFalse(sansFlash.allumee)
    }
}
