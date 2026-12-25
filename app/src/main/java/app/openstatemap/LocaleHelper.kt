package app.openstatemap

import android.content.Context
import android.content.res.Configuration
import java.util.Locale

/** In-app language (works on every Android version, unlike per-app locales which need API 33). */
object LocaleHelper {
    fun wrap(base: Context): Context {
        val lang = base.getSharedPreferences(Settings.NAME, Context.MODE_PRIVATE).getString("language", "system") ?: "system"
        if (lang == "system") return base
        val config = Configuration(base.resources.configuration)
        val locale = Locale.forLanguageTag(lang)
        Locale.setDefault(locale)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }
}
