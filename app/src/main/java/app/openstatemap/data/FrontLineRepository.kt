package app.openstatemap.data

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.File
import java.util.concurrent.TimeUnit

/** One snapshot of the front line: a GeoJSON FeatureCollection plus the time DeepState published it. */
data class FrontSnapshot(val geoJson: String, val publishedAt: String?)

class FrontLineRepository(context: Context) {
    private val cacheFile = File(context.filesDir, "front_latest.json")
    private val metaFile = File(context.filesDir, "front_latest.meta")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    fun cached(): FrontSnapshot? = try {
        if (cacheFile.exists()) FrontSnapshot(cacheFile.readText(), metaFile.takeIf { it.exists() }?.readText()?.ifBlank { null }) else null
    } catch (_: Exception) {
        null
    }

    /** Downloads the latest snapshot and stores it for offline use. Throws on network or format errors. */
    fun fetchLatest(): FrontSnapshot {
        val req = Request.Builder()
            .url(LATEST_URL)
            .header("User-Agent", "OpenStateMap/0.1 (+https://github.com/dorfandiysoftware-glitch/OpenStateMap)")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            val snap = parse(resp.body?.string() ?: error("empty body"))
            cacheFile.writeText(snap.geoJson)
            metaFile.writeText(snap.publishedAt.orEmpty())
            return snap
        }
    }

    companion object {
        // UNVERIFIED endpoint: taken from public documentation, not tested from the build sandbox.
        const val LATEST_URL = "https://deepstatemap.live/api/history/last"

        /** Accepts either a bare FeatureCollection or an object that wraps one under "map". */
        fun parse(body: String): FrontSnapshot {
            val root = JSONObject(body)
            return when {
                root.optString("type") == "FeatureCollection" -> FrontSnapshot(body, null)
                root.optJSONObject("map") != null ->
                    FrontSnapshot(
                        root.getJSONObject("map").toString(),
                        root.optString("datetime").ifBlank { root.optString("id") }.ifBlank { null }
                    )
                else -> error("unrecognised response")
            }
        }
    }
}
