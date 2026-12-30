package com.example.distlamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Le flash de l'appareil. Renvoie `true` si la commande a réussi. */
fun interface Torche {
    fun regler(allumer: Boolean): Boolean
}

/**
 * Applique à la torche les valeurs reçues de Firebase et retient son état.
 *
 * @param torche le flash à piloter, ou `null` si l'appareil n'en a pas
 */
class Lampe(private val torche: Torche?) {

    // État affiché à l'écran (Compose se redessine quand il change)
    var allumee by mutableStateOf(false)
        private set

    val flashDisponible: Boolean get() = torche != null

    /** Une valeur absente de la base (`null`) équivaut à « éteinte ». */
    fun appliquer(valeur: Boolean?) {
        val on = valeur ?: false
        // En cas d'échec, on garde l'état précédent : la lampe n'a pas changé
        if (torche?.regler(on) == true) allumee = on
    }
}
