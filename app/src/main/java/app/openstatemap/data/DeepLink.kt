package app.openstatemap.data

/** Camera position carried by a DeepStateMap link, e.g. `https://deepstatemap.live/en#7/48.5/37.8`. */
data class LinkCamera(val zoom: Double, val lat: Double, val lon: Double)

object DeepLink {
    /** The two hosts the original app verifies. */
    val HOSTS = setOf("deepstatemap.live", "www.deepstatemap.live")

    private val FRAGMENT = Regex("""#(?:.*/)?(\d{1,2}(?:\.\d+)?)/(-?\d{1,3}(?:\.\d+)?)/(-?\d{1,3}(?:\.\d+)?)\b""")

    fun isDeepStateHost(host: String?): Boolean = host != null && host.lowercase() in HOSTS

    /** Returns null when the link has no (valid) `#zoom/lat/lon` fragment. */
    fun parseCamera(url: String?): LinkCamera? {
        if (url == null) return null
        val m = FRAGMENT.find(url) ?: return null
        val zoom = m.groupValues[1].toDoubleOrNull() ?: return null
        val lat = m.groupValues[2].toDoubleOrNull() ?: return null
        val lon = m.groupValues[3].toDoubleOrNull() ?: return null
        if (zoom !in 0.0..22.0 || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return LinkCamera(zoom, lat, lon)
    }
}
