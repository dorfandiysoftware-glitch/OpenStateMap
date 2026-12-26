package app.openstatemap

import app.openstatemap.map.MapStyle
import org.json.JSONObject
import org.junit.Assert.assertEquals
import java.io.File
import org.junit.Test

/** The hosted offline styles must reference the same resources as the displayed styles, or cached tiles would not be reused. */
class OfflineStylesTest {
    private fun load(name: String) = JSONObject(File("../styles/$name").readText())

    @Test fun standardMatchesDisplayedStyle() {
        val off = load("offline-standard.json")
        val shown = JSONObject(MapStyle.json(ukrainian = true, dark = true))
        assertEquals(shown.getString("glyphs"), off.getString("glyphs"))
        assertEquals(shown.getJSONObject("sources").getJSONObject("omt").getString("url"), off.getJSONObject("sources").getJSONObject("omt").getString("url"))
    }

    @Test fun satelliteMatchesDisplayedStyle() {
        val off = load("offline-satellite.json")
        val shown = JSONObject(MapStyle.json(ukrainian = true, dark = true, satellite = true))
        val a = off.getJSONObject("sources").getJSONObject("sat")
        val b = shown.getJSONObject("sources").getJSONObject("sat")
        assertEquals(b.getJSONArray("tiles").getString(0), a.getJSONArray("tiles").getString(0))
        assertEquals(b.getInt("tileSize"), a.getInt("tileSize"))
        assertEquals(b.getInt("maxzoom"), a.getInt("maxzoom"))
        assertEquals(shown.getString("glyphs"), off.getString("glyphs"))
    }
}
