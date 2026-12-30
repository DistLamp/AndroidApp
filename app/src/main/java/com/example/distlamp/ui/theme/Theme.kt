package com.example.distlamp.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val Couleurs = darkColorScheme(
    primary = Jaune,
    onPrimary = BleuNuit,
    secondary = Jaune,
    onSecondary = BleuNuit,
    background = GrisFond,
    onBackground = Creme,
    surface = GrisFond,
    onSurface = Creme,
    surfaceVariant = GrisMoyen,
    onSurfaceVariant = GrisClair,
    outline = GrisContour,
    error = RougeClair,
    onError = BleuNuit
)

/** Thème toujours sombre : fond gris et couleurs de l'icône, quel que soit le réglage du téléphone. */
@Composable
fun DistLampTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Couleurs, typography = Typography) {
        // Surface peint le fond et donne la bonne couleur par défaut aux textes
        Surface(modifier = Modifier.fillMaxSize(), content = content)
    }
}
