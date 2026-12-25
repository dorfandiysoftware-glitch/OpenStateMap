package app.openstatemap

import android.app.Application
import org.maplibre.android.MapLibre

class OpenStateMapApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MapLibre.getInstance(this)
    }
}
