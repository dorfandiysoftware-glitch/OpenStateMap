package app.openstatemap.offline

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import app.openstatemap.BaseMap
import app.openstatemap.map.MapStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.offline.OfflineManager
import org.maplibre.android.offline.OfflineRegion
import org.maplibre.android.offline.OfflineRegionError
import org.maplibre.android.offline.OfflineRegionStatus
import org.maplibre.android.offline.OfflineTilePyramidRegionDefinition
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.tan

data class OfflineRegionUi(
    val id: Long,
    val name: String,
    val completed: Long = 0,
    val required: Long = 0,
    val bytes: Long = 0,
    val complete: Boolean = false,
    val active: Boolean = false,
    val error: String? = null,
) {
    val progress: Float get() = if (required <= 0) 0f else (completed.toFloat() / required).coerceIn(0f, 1f)
}

enum class Preset { UKRAINE_OVERVIEW, UKRAINE_DETAILED, VISIBLE_AREA }

sealed interface OfflineMessage {
    data object None : OfflineMessage
    data class TooLarge(val tiles: Long) : OfflineMessage
    data class Failed(val reason: String) : OfflineMessage
    data object NoViewport : OfflineMessage
}

data class OfflineUi(val regions: List<OfflineRegionUi> = emptyList(), val message: OfflineMessage = OfflineMessage.None)

/** Offline map regions on top of MapLibre's OfflineManager. All MapLibre offline calls run on the main thread. */
class OfflineViewModel(private val app: Application) : AndroidViewModel(app) {
    private val manager = OfflineManager.getInstance(app)
    private val regions = HashMap<Long, OfflineRegion>()
    private val items = LinkedHashMap<Long, OfflineRegionUi>()
    private val _state = MutableStateFlow(OfflineUi())
    val state: StateFlow<OfflineUi> = _state.asStateFlow()

    init { refresh() }

    private fun push(message: OfflineMessage = _state.value.message) {
        _state.value = OfflineUi(items.values.sortedBy { it.id }, message)
    }

    fun refresh() {
        manager.listOfflineRegions(object : OfflineManager.ListOfflineRegionsCallback {
            override fun onList(offlineRegions: Array<OfflineRegion>?) {
                items.clear(); regions.clear()
                offlineRegions?.forEach { track(it) }
                push()
            }

            override fun onError(error: String?) { push(OfflineMessage.Failed(error.orEmpty())) }
        })
    }

    private fun nameOf(region: OfflineRegion): String =
        runCatching { JSONObject(String(region.metadata)).optString("name") }.getOrNull().orEmpty().ifBlank { "#${region.id}" }

    private fun track(region: OfflineRegion) {
        regions[region.id] = region
        items[region.id] = OfflineRegionUi(region.id, nameOf(region))
        region.setObserver(object : OfflineRegion.OfflineRegionObserver {
            override fun onStatusChanged(status: OfflineRegionStatus) { update(region.id, status) }
            override fun onError(error: OfflineRegionError) { items[region.id]?.let { items[region.id] = it.copy(error = error.message ?: error.reason) }; push() }
            override fun mapboxTileCountLimitExceeded(limit: Long) { items[region.id]?.let { items[region.id] = it.copy(error = "limit $limit") }; push() }
        })
        region.getStatus(object : OfflineRegion.OfflineRegionStatusCallback {
            override fun onStatus(status: OfflineRegionStatus?) { if (status != null) update(region.id, status) }
            override fun onError(error: String?) = Unit
        })
    }

    private fun update(id: Long, s: OfflineRegionStatus) {
        val cur = items[id] ?: return
        items[id] = cur.copy(
            completed = s.completedResourceCount,
            required = s.requiredResourceCount,
            bytes = s.completedResourceSize,
            complete = s.isComplete,
            active = s.downloadState == OfflineRegion.STATE_ACTIVE,
            error = null,
        )
        push()
    }

    fun dismissMessage() = push(OfflineMessage.None)

    fun download(preset: Preset, base: BaseMap, viewport: Pair<LatLngBounds, Double>?, baseName: String, presetName: String) {
        val (bounds, minZ, maxZ) = when (preset) {
            Preset.UKRAINE_OVERVIEW -> Triple(UKRAINE, 3, 8)
            Preset.UKRAINE_DETAILED -> Triple(UKRAINE, 3, 10)
            Preset.VISIBLE_AREA -> {
                if (viewport == null) { push(OfflineMessage.NoViewport); return }
                val z = floor(viewport.second).toInt().coerceIn(3, 13)
                Triple(viewport.first, z, min(z + 3, if (base == BaseMap.SATELLITE) 13 else 14))
            }
        }
        val maxZoom = if (base == BaseMap.SATELLITE) min(maxZ, 13) else maxZ
        val count = tileCount(bounds, minZ, maxZoom)
        if (count > MAX_TILES) { push(OfflineMessage.TooLarge(count)); return }
        val definition = OfflineTilePyramidRegionDefinition(styleUrl(base), bounds, minZ.toDouble(), maxZoom.toDouble(), app.resources.displayMetrics.density)
        val meta = JSONObject().put("name", "$presetName · $baseName").put("base", base.name).toString().toByteArray()
        manager.createOfflineRegion(definition, meta, object : OfflineManager.CreateOfflineRegionCallback {
            override fun onCreate(offlineRegion: OfflineRegion) {
                track(offlineRegion)
                push(OfflineMessage.None)
                offlineRegion.setDownloadState(OfflineRegion.STATE_ACTIVE)
            }

            override fun onError(error: String) { push(OfflineMessage.Failed(error)) }
        })
    }

    fun toggle(id: Long) {
        val r = regions[id] ?: return
        val active = items[id]?.active == true
        r.setDownloadState(if (active) OfflineRegion.STATE_INACTIVE else OfflineRegion.STATE_ACTIVE)
        items[id]?.let { items[id] = it.copy(active = !active) }
        push()
    }

    fun delete(id: Long) {
        val r = regions[id] ?: return
        r.setDownloadState(OfflineRegion.STATE_INACTIVE)
        r.delete(object : OfflineRegion.OfflineRegionDeleteCallback {
            override fun onDelete() { regions.remove(id); items.remove(id); push() }
            override fun onError(error: String) { push(OfflineMessage.Failed(error)) }
        })
    }

    /** MapLibre needs a style *URL* for a region, so built-in JSON styles are written to a file first. */
    private fun styleUrl(base: BaseMap): String = when (base) {
        BaseMap.DETAILED -> MapStyle.DETAILED_URL
        BaseMap.STANDARD -> fileUrl("standard.json", MapStyle.json(ukrainian = true, dark = true))
        BaseMap.SATELLITE -> fileUrl("satellite.json", MapStyle.json(ukrainian = true, dark = true, satellite = true))
    }

    private fun fileUrl(name: String, json: String): String {
        val f = File(app.filesDir, "offline-styles").apply { mkdirs() }.resolve(name)
        f.writeText(json)
        return "file://${f.absolutePath}"
    }

    companion object {
        const val MAX_TILES = 15_000L
        val UKRAINE: LatLngBounds = LatLngBounds.from(52.5, 40.5, 44.0, 22.0)

        private fun tileX(lon: Double, z: Int) = floor((lon + 180.0) / 360.0 * 2.0.pow(z)).toLong()
        private fun tileY(lat: Double, z: Int): Long {
            val r = Math.toRadians(lat.coerceIn(-85.05, 85.05))
            return floor((1.0 - ln(tan(r) + 1.0 / cos(r)) / PI) / 2.0 * 2.0.pow(z)).toLong()
        }

        /** Number of XYZ tiles covering [b] for zooms [minZ]..[maxZ]. */
        fun tileCount(b: LatLngBounds, minZ: Int, maxZ: Int): Long {
            var total = 0L
            for (z in minZ..maxZ) {
                val x1 = tileX(b.longitudeWest, z); val x2 = tileX(b.longitudeEast, z)
                val y1 = tileY(b.latitudeNorth, z); val y2 = tileY(b.latitudeSouth, z)
                total += (max(x2 - x1, 0) + 1) * (max(y2 - y1, 0) + 1)
            }
            return total
        }
    }
}
