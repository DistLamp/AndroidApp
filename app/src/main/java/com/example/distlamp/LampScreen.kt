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

/** @param onCommand reçoit l'état demandé par l'utilisateur (`true` = allumer) */
@Composable
fun LampScreen(
    isOn: Boolean,
    hasFlash: Boolean,
    isListening: Boolean,
    errorMessage: String?,
    onCommand: (Boolean) -> Unit,
    onResumeListening: () -> Unit,
    onSignOut: () -> Unit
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
                    !isListening -> "Écoute arrêtée"
                    isOn -> "🔦 Lampe allumée"
                    else -> "Lampe éteinte"
                },
                style = MaterialTheme.typography.headlineMedium
            )
            Spacer(Modifier.height(24.dp))

            if (isListening) {
                Button(onClick = { onCommand(!isOn) }) {
                    Text(if (isOn) "Éteindre" else "Allumer")
                }
            } else {
                Button(onClick = onResumeListening) { Text("Reprendre") }
            }

            if (!hasFlash) {
                Spacer(Modifier.height(16.dp))
                Text("Aucun flash détecté sur cet appareil")
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(16.dp))
                Text(errorMessage, color = MaterialTheme.colorScheme.error)
            }

            Spacer(Modifier.height(24.dp))
            TextButton(onClick = onSignOut) { Text("Se déconnecter") }
        }
    }
}
