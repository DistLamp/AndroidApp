package com.example.distlamp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Le flash de l'appareil. Renvoie `true` si la commande a réussi. */
fun interface Torch {
    fun setEnabled(on: Boolean): Boolean
}

/**
 * Applique à la torche les valeurs reçues de Firebase et retient son état.
 *
 * @param torch le flash à piloter, ou `null` si l'appareil n'en a pas
 */
class Lamp(private val torch: Torch?) {

    // État affiché à l'écran (Compose se redessine quand il change)
    var isOn by mutableStateOf(false)
        private set

    val hasFlash: Boolean get() = torch != null

    /** Une valeur absente de la base (`null`) équivaut à « éteinte ». */
    fun update(value: Boolean?) {
        val on = value ?: false
        // En cas d'échec, on garde l'état précédent : la lampe n'a pas changé
        if (torch?.setEnabled(on) == true) isOn = on
    }
}
