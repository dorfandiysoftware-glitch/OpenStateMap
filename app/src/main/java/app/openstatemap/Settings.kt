package app.openstatemap

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class HistoryMode { ARROWS, CALENDAR, SLIDER }
enum class BaseMap { STANDARD, DETAILED, SATELLITE }

/** Everything that changes what the map draws, as one comparable value. */
data class MapOptions(
    val baseMap: BaseMap = BaseMap.STANDARD,
    val nato: Boolean = false,
    val units: Boolean = true,
    val hq: Boolean = true,
    val airfields: Boolean = true,
    val directions: Boolean = true,
    val railways: Boolean = true,
    val fortifications: Boolean = false,
    val fortSimple: Boolean = false,
    val polygonBorders: Boolean = false,
    val animations: Boolean = true,
)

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

    var baseMap by mutableStateOf(enumOf(sp.getString("base_map", null), BaseMap.STANDARD))
        private set
    var nato by mutableStateOf(sp.getBoolean("nato", false))
        private set
    var units by mutableStateOf(sp.getBoolean("m_units", true))
        private set
    var hq by mutableStateOf(sp.getBoolean("m_hq", true))
        private set
    var airfields by mutableStateOf(sp.getBoolean("m_air", true))
        private set
    var directions by mutableStateOf(sp.getBoolean("m_dir", true))
        private set
    var railways by mutableStateOf(sp.getBoolean("m_rail", true))
        private set
    var fortifications by mutableStateOf(sp.getBoolean("fort", false))
        private set
    var fortSimple by mutableStateOf(sp.getBoolean("fort_simple", false))
        private set
    var polygonBorders by mutableStateOf(sp.getBoolean("poly_borders", false))
        private set
    var centerMarker by mutableStateOf(sp.getBoolean("center_marker", false))
        private set
    var imperial by mutableStateOf(sp.getBoolean("imperial", false))
        private set
    var animations by mutableStateOf(sp.getBoolean("animations", true))
        private set

    val mapOptions: MapOptions
        get() = MapOptions(baseMap, nato, units, hq, airfields, directions, railways, fortifications, fortSimple, polygonBorders, animations)

    val allMarkersOn: Boolean get() = units && hq && airfields && directions && railways

    fun updateLanguage(v: String) { language = v; sp.edit().putString("language", v).apply() }
    fun updateThemeMode(v: ThemeMode) { themeMode = v; sp.edit().putString("theme", v.name).apply() }
    fun updateAmoled(v: Boolean) { amoled = v; put("amoled", v) }
    fun updateDynamicColor(v: Boolean) { dynamicColor = v; put("dynamic", v) }
    fun updateHaptics(v: Boolean) { haptics = v; put("haptics", v) }
    fun updateHistoryMode(v: HistoryMode) { historyMode = v; sp.edit().putString("history_mode", v.name).apply() }
    fun updateBaseMap(v: BaseMap) { baseMap = v; sp.edit().putString("base_map", v.name).apply() }
    fun updateNato(v: Boolean) { nato = v; put("nato", v) }
    fun updateUnits(v: Boolean) { units = v; put("m_units", v) }
    fun updateHq(v: Boolean) { hq = v; put("m_hq", v) }
    fun updateAirfields(v: Boolean) { airfields = v; put("m_air", v) }
    fun updateDirections(v: Boolean) { directions = v; put("m_dir", v) }
    fun updateRailways(v: Boolean) { railways = v; put("m_rail", v) }
    fun updateFortifications(v: Boolean) { fortifications = v; put("fort", v) }
    fun updateFortSimple(v: Boolean) { fortSimple = v; put("fort_simple", v) }
    fun updatePolygonBorders(v: Boolean) { polygonBorders = v; put("poly_borders", v) }
    fun updateCenterMarker(v: Boolean) { centerMarker = v; put("center_marker", v) }
    fun updateImperial(v: Boolean) { imperial = v; put("imperial", v) }
    fun updateAnimations(v: Boolean) { animations = v; put("animations", v) }

    /** The "Hide all / Show all" action of the markers section. */
    fun setAllMarkers(v: Boolean) { updateUnits(v); updateHq(v); updateAirfields(v); updateDirections(v); updateRailways(v) }

    private fun put(key: String, v: Boolean) { sp.edit().putBoolean(key, v).apply() }

    companion object {
        const val NAME = "settings"
        private inline fun <reified E : Enum<E>> enumOf(name: String?, default: E): E =
            enumValues<E>().firstOrNull { it.name == name } ?: default
    }
}
