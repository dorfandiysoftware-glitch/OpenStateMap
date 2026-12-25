package app.openstatemap

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.openstatemap.data.DeepLink
import app.openstatemap.data.LinkCamera
import app.openstatemap.ui.MapScreen
import app.openstatemap.ui.OpenStateMapTheme

class MainActivity : ComponentActivity() {
    private val vm: FrontViewModel by viewModels()
    private lateinit var settings: Settings

    private var camera by mutableStateOf<LinkCamera?>(null)
    private var cameraToken by mutableIntStateOf(0)

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = Settings(this)
        if (savedInstanceState == null) handleLink(intent)

        setContent {
            val state by vm.state.collectAsState()
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            DisposableEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }
            OpenStateMapTheme(darkTheme = dark, amoled = settings.amoled, dynamicColor = settings.dynamicColor) {
                MapScreen(
                    state = state,
                    settings = settings,
                    darkMap = dark,
                    camera = camera,
                    cameraToken = cameraToken,
                    onRefresh = vm::refresh,
                    onSelect = vm::select,
                    onSelectLatest = vm::selectLatest,
                    onSelectDate = vm::selectDate,
                    onLanguageChanged = { recreate() },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleLink(intent)
    }

    /** Opens `https://deepstatemap.live/...#zoom/lat/lon` (and the www host) at the linked position. */
    private fun handleLink(intent: Intent?) {
        val uri = intent?.data ?: return
        if (intent.action != Intent.ACTION_VIEW || !DeepLink.isDeepStateHost(uri.host)) return
        val cam = DeepLink.parseCamera(uri.toString()) ?: return
        camera = cam
        cameraToken++
    }
}
