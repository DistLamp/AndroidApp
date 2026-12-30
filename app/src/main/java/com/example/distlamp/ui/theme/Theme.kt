package com.example.distlamp.ui.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

private val DistLampColors = darkColorScheme(
    primary = Yellow,
    onPrimary = NightBlue,
    secondary = Yellow,
    onSecondary = NightBlue,
    background = BackgroundGray,
    onBackground = Cream,
    surface = BackgroundGray,
    onSurface = Cream,
    surfaceContainerHigh = DialogGray,
    surfaceVariant = MediumGray,
    onSurfaceVariant = LightGray,
    outline = OutlineGray,
    error = LightRed,
    onError = NightBlue
)

/** Thème toujours sombre : fond gris et couleurs de l'icône, quel que soit le réglage du téléphone. */
@Composable
fun DistLampTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = DistLampColors, typography = Typography) {
        // Surface peint le fond et donne la bonne couleur par défaut aux textes
        Surface(modifier = Modifier.fillMaxSize(), content = content)
    }
}
