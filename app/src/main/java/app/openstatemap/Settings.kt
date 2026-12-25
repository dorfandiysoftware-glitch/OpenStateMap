package app.openstatemap

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class Settings(context: Context) {
    private val sp = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var haptics by mutableStateOf(sp.getBoolean("haptics", true))
        private set
    var dynamicColor by mutableStateOf(sp.getBoolean("dynamic", true))
        private set
    var ukrainianLabels by mutableStateOf(sp.getBoolean("labels_uk", true))
        private set

    fun updateHaptics(v: Boolean) { haptics = v; sp.edit().putBoolean("haptics", v).apply() }
    fun updateDynamicColor(v: Boolean) { dynamicColor = v; sp.edit().putBoolean("dynamic", v).apply() }
    fun updateUkrainianLabels(v: Boolean) { ukrainianLabels = v; sp.edit().putBoolean("labels_uk", v).apply() }
}
