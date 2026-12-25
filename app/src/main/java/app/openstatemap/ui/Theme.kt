package app.openstatemap.ui

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Black = Color.Black

/** Dark-only AMOLED scheme: background is pure black, raised surfaces are only a hair lighter. */
private fun ColorScheme.amoled(): ColorScheme = copy(
    background = Black,
    surface = Black,
    surfaceDim = Black,
    surfaceBright = Color(0xFF1E1E1E),
    surfaceContainerLowest = Black,
    surfaceContainerLow = Color(0xFF0A0A0A),
    surfaceContainer = Color(0xFF111111),
    surfaceContainerHigh = Color(0xFF181818),
    surfaceContainerHighest = Color(0xFF202020),
)

private val FallbackDark = darkColorScheme(
    primary = Color(0xFFFFB4AB),
    onPrimary = Color(0xFF561E19),
    primaryContainer = Color(0xFF73332D),
    onPrimaryContainer = Color(0xFFFFDAD6),
    secondaryContainer = Color(0xFF3A2A28),
    onSecondaryContainer = Color(0xFFFFDAD6),
)

@Composable
fun OpenStateMapTheme(dynamicColor: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val base = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) dynamicDarkColorScheme(ctx) else FallbackDark
    MaterialExpressiveTheme(
        colorScheme = base.amoled(),
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}
