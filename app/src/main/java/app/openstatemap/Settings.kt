package app.openstatemap

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class HistoryMode { ARROWS, CALENDAR, SLIDER }

class Settings(context: Context) {
    private val sp = context.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    var language by mutableStateOf(sp.getString("language", "system") ?: "system")
        private set
    var themeMode by mutableStateOf(enumOf(sp.getString("theme", null), ThemeMode.DARK))
        private set
    var amoled by mutableStateOf(sp.getBoolean("amoled", true))
        private set
    var dynamicColor by mutableStateOf(sp.getBoolean("dynamic", true))
        private set
    var haptics by mutableStateOf(sp.getBoolean("haptics", true))
        private set
    var historyMode by mutableStateOf(enumOf(sp.getString("history_mode", null), HistoryMode.ARROWS))
        private set

    fun updateLanguage(v: String) { language = v; sp.edit().putString("language", v).apply() }
    fun updateThemeMode(v: ThemeMode) { themeMode = v; sp.edit().putString("theme", v.name).apply() }
    fun updateAmoled(v: Boolean) { amoled = v; sp.edit().putBoolean("amoled", v).apply() }
    fun updateDynamicColor(v: Boolean) { dynamicColor = v; sp.edit().putBoolean("dynamic", v).apply() }
    fun updateHaptics(v: Boolean) { haptics = v; sp.edit().putBoolean("haptics", v).apply() }
    fun updateHistoryMode(v: HistoryMode) { historyMode = v; sp.edit().putString("history_mode", v.name).apply() }

    companion object {
        const val NAME = "settings"
        private inline fun <reified E : Enum<E>> enumOf(name: String?, default: E): E =
            enumValues<E>().firstOrNull { it.name == name } ?: default
    }
}
