package net.tamasoft.saywhatyouwant

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** The colours of a running turn: the darker one is the screen, the lighter one the bar. */
val Green = Color(0xFF1B5E20)
val LightGreen = Color(0xFF9CCC65)
val Orange = Color(0xFFE65100)
val LightOrange = Color(0xFFFFCC80)
val Red = Color(0xFFD50000)

@Composable
fun GameTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) {
        darkColorScheme(
            primary = Color(0xFF9CCC65),
            onPrimary = Color(0xFF0E2A10),
            background = Color(0xFF101A12),
            surface = Color(0xFF101A12),
            surfaceVariant = Color(0xFF1C2B1F),
        )
    } else {
        lightColorScheme(
            primary = Color(0xFF2E7D32),
            surfaceVariant = Color(0xFFE3EFE0),
        )
    }
    MaterialTheme(colorScheme = colors, content = content)
}
