package app.openstatemap.data

import android.content.Context
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit

/** One published snapshot: its id (a Unix timestamp on DeepState) and, when known, the time. */
data class SnapshotRef(val id: Long, val time: Instant?)

/** A downloaded snapshot before styling. [id] / [time] are null when the response did not say. */
data class RawSnapshot(val geoJson: String, val id: Long?, val time: Instant?)

class FrontLineRepository(context: Context) {
    private val cacheFile = File(context.filesDir, "front_latest.json")
    private val metaFile = File(context.filesDir, "front_latest.meta")

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    fun cachedLatest(): RawSnapshot? = try {
        if (!cacheFile.exists()) null else {
            val meta = metaFile.takeIf { it.exists() }?.readText()?.split("|").orEmpty()
            RawSnapshot(
                cacheFile.readText(),
                meta.getOrNull(0)?.toLongOrNull(),
                meta.getOrNull(1)?.toLongOrNull()?.let { Instant.ofEpochSecond(it) },
            )
        }
    } catch (_: Exception) {
        null
    }

    fun fetchLatest(): RawSnapshot {
        val snap = parse(get("$BASE/api/history/last"))
        cacheFile.writeText(snap.geoJson)
        metaFile.writeText("${snap.id ?: ""}|${snap.time?.epochSecond ?: ""}")
        return snap
    }

    /** Lists the published snapshots, oldest first. */
    fun fetchList(): List<SnapshotRef> = parseList(get("$BASE/api/history/public"))

    fun fetchById(id: Long): RawSnapshot {
        val first = runCatching { parse(get("$BASE/api/history/$id/geojson")) }
        val snap = first.getOrNull() ?: parse(get("$BASE/api/history/$id"))
        return snap.copy(id = snap.id ?: id)
    }

    private fun get(url: String): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "OpenStateMap/0.3 (+https://github.com/dorfandiysoftware-glitch/OpenStateMap)")
            .header("Accept", "application/json")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) error("HTTP ${resp.code}")
            return resp.body?.string() ?: error("empty body")
        }
    }

    companion object {
        // UNVERIFIED endpoints: from public descriptions, not tested from the build sandbox.
        const val BASE = "https://deepstatemap.live"

        fun parseTime(s: String?): Instant? {
            if (s.isNullOrBlank()) return null
            return runCatching { Instant.parse(s) }.getOrNull()
                ?: runCatching { OffsetDateTime.parse(s).toInstant() }.getOrNull()
                ?: runCatching { LocalDateTime.parse(s).toInstant(ZoneOffset.UTC) }.getOrNull()
        }

        private fun idTime(id: Long?): Instant? = if (id != null && id in 1_000_000_000L..9_999_999_999L) Instant.ofEpochSecond(id) else null

        /** Accepts a bare FeatureCollection or an object wrapping one under "map" (optionally with id / datetime). */
        fun parse(body: String): RawSnapshot {
            val root = JSONObject(body)
            return when {
                root.optString("type") == "FeatureCollection" -> RawSnapshot(body, null, null)
                root.optJSONObject("map") != null -> {
                    val id = root.optLong("id", 0L).takeIf { it != 0L }
                    val time = parseTime(root.optString("datetime").ifBlank { null }) ?: idTime(id)
                    RawSnapshot(root.getJSONObject("map").toString(), id, time)
                }
                else -> error("unrecognised response")
            }
        }

        /** Accepts `[{"id":..,"datetime":..}, ...]`, `[id, ...]` or an object holding such an array. */
        fun parseList(body: String): List<SnapshotRef> {
            val trimmed = body.trim()
            val arr: JSONArray = if (trimmed.startsWith("[")) JSONArray(trimmed) else {
                val o = JSONObject(trimmed)
                o.optJSONArray("history") ?: o.optJSONArray("items") ?: o.optJSONArray("data") ?: error("no list")
            }
            val out = ArrayList<SnapshotRef>(arr.length())
            for (i in 0 until arr.length()) {
                when (val e = arr.opt(i)) {
                    is JSONObject -> {
                        val id = e.optLong("id", 0L)
                        if (id != 0L) out += SnapshotRef(id, parseTime(e.optString("datetime").ifBlank { null }) ?: idTime(id))
                    }
                    is Number -> out += SnapshotRef(e.toLong(), idTime(e.toLong()))
                }
            }
            return out.distinctBy { it.id }.sortedBy { it.id }
        }
    }
}
