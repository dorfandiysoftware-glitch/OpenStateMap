package app.openstatemap.data

import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.io.IOException
import java.util.concurrent.TimeUnit

data class PlaceHit(val name: String, val subtitle: String, val lat: Double, val lon: Double, val zoom: Double)

/**
 * Settlement search on OpenStreetMap's Nominatim. Per its usage policy: identifying User-Agent,
 * at most one request per second and no search-as-you-type, so a request is sent only on submit.
 */
class Geocoder(private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(15, TimeUnit.SECONDS).build()) {

    fun search(query: String, language: String): List<PlaceHit> {
        val url = "https://nominatim.openstreetmap.org/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", query.trim())
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("countrycodes", "ua")
            .addQueryParameter("featuretype", "settlement")
            .addQueryParameter("addressdetails", "1")
            .addQueryParameter("limit", "10")
            .addQueryParameter("accept-language", language)
            .build()
        val req = Request.Builder().url(url)
            .header("User-Agent", "OpenStateMap/0.3 (+https://github.com/dorfandiysoftware-glitch/OpenStateMap)")
            .build()
        client.newCall(req).execute().use { r ->
            if (!r.isSuccessful) throw IOException("HTTP ${r.code}")
            return parse(r.body?.string().orEmpty())
        }
    }

    companion object {
        fun parse(body: String): List<PlaceHit> {
            val arr = try { JSONArray(body) } catch (_: Exception) { return emptyList() }
            val out = ArrayList<PlaceHit>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val lat = o.optString("lat").toDoubleOrNull() ?: continue
                val lon = o.optString("lon").toDoubleOrNull() ?: continue
                val addr = o.optJSONObject("address")
                val display = o.optString("display_name")
                val name = o.optString("name").ifBlank { display.substringBefore(",") }
                val subtitle = listOfNotNull(
                    addr?.optString("county")?.takeIf { it.isNotBlank() },
                    addr?.optString("state")?.takeIf { it.isNotBlank() },
                ).joinToString(", ").ifBlank { display.substringAfter(",", "").trim() }
                val zoom = when (o.optString("addresstype").ifBlank { o.optString("type") }) {
                    "city" -> 11.0
                    "town" -> 12.0
                    "village" -> 12.5
                    "hamlet", "isolated_dwelling", "suburb", "neighbourhood" -> 13.0
                    else -> 11.5
                }
                out += PlaceHit(name, subtitle, lat, lon, zoom)
            }
            return out
        }
    }
}
