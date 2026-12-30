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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/**
 * @param code le code d'ajout, ou `null` tant qu'il n'est pas prêt
 * @param memberCount le nombre de comptes qui contrôlent ce téléphone
 */
@Composable
fun LampScreen(
    isOn: Boolean,
    hasFlash: Boolean,
    isListening: Boolean,
    isConnected: Boolean,
    code: String?,
    memberCount: Int,
    errorMessage: String?,
    onCopyCode: (String) -> Unit,
    onRevokeAll: () -> Unit,
    onResumeListening: () -> Unit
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
            if (!hasFlash) {
                Spacer(Modifier.height(16.dp))
                Text("Aucun flash détecté sur cet appareil")
            }
            if (errorMessage != null) {
                Spacer(Modifier.height(16.dp))
                Text(
                    errorMessage,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(32.dp))

            if (isListening) {
                PairingSection(isConnected, code, memberCount, onCopyCode, onRevokeAll)
            } else {
                Button(onClick = onResumeListening) { Text("Reprendre") }
            }
        }
    }
}

@Composable
private fun PairingSection(
    isConnected: Boolean,
    code: String?,
    memberCount: Int,
    onCopyCode: (String) -> Unit,
    onRevokeAll: () -> Unit
) {
    var isConfirming by rememberSaveable { mutableStateOf(false) }
    val secondary = MaterialTheme.colorScheme.onSurfaceVariant

    if (!isConnected) {
        Text("Hors ligne, en attente du réseau…", color = secondary)
        return
    }
    if (code == null) {
        Text("Préparation du code…", color = secondary)
    } else {
        val displayedCode = PairingCode.format(code)
        Text("Code pour ajouter ce téléphone", color = secondary)
        Spacer(Modifier.height(8.dp))
        Text(
            displayedCode,
            style = MaterialTheme.typography.headlineLarge,
            fontFamily = FontFamily.Monospace,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = { onCopyCode(displayedCode) }) { Text("Copier") }
        Spacer(Modifier.height(16.dp))
        Text(
            "À saisir sur distlampweb.netlify.app.\nIl change après chaque ajout.",
            style = MaterialTheme.typography.bodyMedium,
            color = secondary,
            textAlign = TextAlign.Center
        )
    }
    if (memberCount > 0) {
        Spacer(Modifier.height(32.dp))
        Text(
            if (memberCount == 1) "Contrôlé par 1 compte" else "Contrôlé par $memberCount comptes",
            style = MaterialTheme.typography.bodyMedium,
            color = secondary
        )
        TextButton(onClick = { isConfirming = true }) { Text("Retirer tous les accès") }
    }

    if (isConfirming) {
        AlertDialog(
            onDismissRequest = { isConfirming = false },
            title = { Text("Retirer tous les accès ?") },
            text = { Text("Plus aucun compte ne pourra allumer ce téléphone. Il faudra l'ajouter à nouveau avec un nouveau code.") },
            confirmButton = {
                TextButton(onClick = {
                    isConfirming = false
                    onRevokeAll()
                }) { Text("Retirer") }
            },
            dismissButton = {
                TextButton(onClick = { isConfirming = false }) { Text("Annuler") }
            }
        )
    }
}
