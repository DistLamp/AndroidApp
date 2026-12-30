package com.example.distlamp

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** @param onCommande reçoit l'état demandé par l'utilisateur (`true` = allumer) */
@Composable
fun LampeScreen(
    allumee: Boolean,
    flashDisponible: Boolean,
    enEcoute: Boolean,
    erreur: String?,
    onCommande: (Boolean) -> Unit,
    onReprendre: () -> Unit,
    onDeconnexion: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(R.drawable.logo),
            contentDescription = "DistLamp, la lampe torche à distance"
        )
        // Défile si la hauteur manque, par exemple téléphone à l'horizontale
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = when {
                    !enEcoute -> "Écoute arrêtée"
                    allumee -> "🔦 Lampe allumée"
                    else -> "Lampe éteinte"
                },
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(24.dp))

            if (enEcoute) {
                Button(onClick = { onCommande(!allumee) }) {
                    Text(if (allumee) "Éteindre" else "Allumer")
                }
            } else {
                Button(onClick = onReprendre) { Text("Reprendre") }
            }

            if (!flashDisponible) {
                Spacer(Modifier.height(16.dp))
                Text("Aucun flash détecté sur cet appareil")
            }

            if (erreur != null) {
                Spacer(Modifier.height(16.dp))
                Text(erreur, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(24.dp))
            TextButton(onClick = onDeconnexion) { Text("Se déconnecter") }
        }
    }
}
