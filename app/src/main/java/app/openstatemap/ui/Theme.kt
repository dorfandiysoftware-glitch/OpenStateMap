package app.openstatemap.ui

import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val Black = Color.Black

/** Pure-black background; raised surfaces are only a hair lighter. */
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

private val FallbackLight = lightColorScheme(
    primary = Color(0xFFA33B33),
    primaryContainer = Color(0xFFFFDAD6),
    onPrimaryContainer = Color(0xFF410002),
)

@Composable
fun OpenStateMapTheme(darkTheme: Boolean, amoled: Boolean, dynamicColor: Boolean, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val dyn = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        darkTheme -> (if (dyn) dynamicDarkColorScheme(ctx) else FallbackDark).let { if (amoled) it.amoled() else it }
        else -> if (dyn) dynamicLightColorScheme(ctx) else FallbackLight
    }
    MaterialExpressiveTheme(colorScheme = scheme, motionScheme = MotionScheme.expressive(), content = content)
}
