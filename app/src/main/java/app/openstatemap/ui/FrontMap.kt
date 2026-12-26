package app.openstatemap.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PointF
import android.graphics.RectF
import android.view.Gravity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.PathParser
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import app.openstatemap.data.FrontParser
import app.openstatemap.data.LinkCamera
import app.openstatemap.map.MapStyle
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val SRC = "front"

/** What the user tapped on the map. */
data class FeatureInfo(val title: String, val description: String, val kind: String, val color: String, val areaKm2: Double)

private const val PLANE = "M21,16v-2l-8,-5V3.5c0,-0.83 -0.67,-1.5 -1.5,-1.5S10,2.67 10,3.5V9l-8,5v2l8,-2.5V19l-2,1.5V22l3.5,-1l3.5,1v-1.5L13,19v-5.5L21,16z"

/** Round map pins drawn in code: red cross for enemy units, blue plane for airports, white dot for other places. */
private fun pin(kind: String, density: Float): Bitmap {
    val size = (30 * density).toInt()
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val r = size / 2f
    val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    val glyph = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() }
    val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f * density; color = 0xFF000000.toInt() }
    when (kind) {
        "pin-unit" -> {
            fill.color = 0xFFE5484D.toInt()
            c.drawCircle(r, r, r - density, fill); c.drawCircle(r, r, r - density, ring)
            glyph.style = Paint.Style.STROKE; glyph.strokeWidth = 3f * density; glyph.strokeCap = Paint.Cap.ROUND
            val d = size * 0.28f
            c.drawLine(r - d, r - d, r + d, r + d, glyph); c.drawLine(r - d, r + d, r + d, r - d, glyph)
        }
        "pin-airport" -> {
            fill.color = 0xFF4DA3FF.toInt()
            c.drawCircle(r, r, r - density, fill); c.drawCircle(r, r, r - density, ring)
            val path = PathParser.createPathFromPathData(PLANE)
            val scale = size * 0.62f / 24f
            c.save(); c.translate(size * 0.19f, size * 0.19f); c.scale(scale, scale); c.drawPath(path, glyph); c.restore()
        }
        else -> {
            fill.color = 0xFFFFFFFF.toInt()
            val rr = r * 0.55f
            c.drawCircle(r, r, rr, fill); c.drawCircle(r, r, rr, ring)
        }
    }
    return bmp
}

private fun kindIs(vararg kinds: String): Expression =
    Expression.any(*kinds.map { Expression.eq(Expression.get("_kind"), Expression.literal(it)) }.toTypedArray())

private fun colorExpr(): Expression = Expression.toColor(Expression.get("_color"))

private fun applyFront(style: Style, geoJson: String, ukrainian: Boolean, density: Float) {
    val existing = style.getSourceAs<GeoJsonSource>(SRC)
    if (existing != null) {
        existing.setGeoJson(geoJson)
        return
    }
    val labelKey = if (ukrainian) "_label_uk" else "_label_en"
    listOf("pin-unit", "pin-airport", "pin-place").forEach { style.addImage(it, pin(it, density)) }
    style.addSource(GeoJsonSource(SRC, geoJson))
    style.addLayerBelow(
        FillLayer("front-fill", SRC).withProperties(
            PropertyFactory.fillColor(colorExpr()),
            PropertyFactory.fillOpacity(0.32f),
        ),
        MapStyle.BEFORE_LABELS,
    )
    style.addLayerBelow(
        LineLayer("front-line", SRC).withProperties(
            PropertyFactory.lineColor(colorExpr()),
            PropertyFactory.lineWidth(1.6f),
            PropertyFactory.lineCap("round"),
            PropertyFactory.lineJoin("round"),
        ),
        MapStyle.BEFORE_LABELS,
    )
    style.addLayer(
        SymbolLayer("front-points", SRC).withProperties(
            PropertyFactory.iconImage(Expression.get("_img")),
            PropertyFactory.iconAllowOverlap(true),
            PropertyFactory.iconIgnorePlacement(true),
            PropertyFactory.iconSize(
                Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(4, 0.55f), Expression.stop(10, 1f))
            ),
        ).also { it.setFilter(kindIs(FrontParser.UNIT, FrontParser.PLACE, FrontParser.AIRPORT)) }
    )
    style.addLayer(
        SymbolLayer("front-labels", SRC).withProperties(
            PropertyFactory.textField(Expression.get(labelKey)),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(11f),
            PropertyFactory.textColor("#FFFFFF"),
            PropertyFactory.textHaloColor("#000000"),
            PropertyFactory.textHaloWidth(1.4f),
            PropertyFactory.textOffset(arrayOf(0f, 1.5f)),
            PropertyFactory.textAnchor("top"),
            PropertyFactory.textOptional(true),
        ).also {
            it.setFilter(kindIs(FrontParser.UNIT, FrontParser.PLACE, FrontParser.AIRPORT))
            it.setMinZoom(5.5f)
        }
    )
}

/**
 * MapLibre map with the base style and the front line on top.
 * [camera] + [cameraToken]: whenever the token changes the map flies to [camera] (deep links).
 */
@Composable
fun FrontMap(
    geoJson: String?,
    version: Int,
    ukrainianLabels: Boolean,
    darkMap: Boolean,
    camera: LinkCamera?,
    cameraToken: Int,
    onFeature: (FeatureInfo?) -> Unit,
    insetTopPx: Int,
    bottomBarPx: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val uk by rememberUpdatedState(ukrainianLabels)
    val onFeatureState by rememberUpdatedState(onFeature)
    val density = context.resources.displayMetrics.density

    DisposableEffect(lifecycle, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_CREATE -> mapView.onCreate(null)
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> mapView.onDestroy()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        mapView.getMapAsync { m ->
            m.uiSettings.isLogoEnabled = false
            m.setMinZoomPreference(3.0)
            m.cameraPosition = CameraPosition.Builder().target(LatLng(48.8, 31.5)).zoom(5.3).build()
            m.addOnMapClickListener { latLng ->
                val pt: PointF = m.projection.toScreenLocation(latLng)
                val box = RectF(pt.x - 28f, pt.y - 28f, pt.x + 28f, pt.y + 28f)
                val hit = m.queryRenderedFeatures(box, "front-points").firstOrNull()
                    ?: m.queryRenderedFeatures(pt, "front-fill").firstOrNull { it.hasProperty("_label_en") && (it.getStringProperty("_label_en")?.isNotBlank() == true || it.getStringProperty("_label_uk")?.isNotBlank() == true) }
                if (hit == null) {
                    onFeatureState(null)
                    false
                } else {
                    val suffix = if (uk) "uk" else "en"
                    val title = hit.getStringProperty("_label_$suffix").orEmpty().ifBlank { hit.getStringProperty("_label_en").orEmpty() }
                    val desc = hit.getStringProperty("_desc_$suffix").orEmpty().ifBlank { hit.getStringProperty("_desc_en").orEmpty() }
                    onFeatureState(FeatureInfo(title, desc, hit.getStringProperty("_kind").orEmpty(), hit.getStringProperty("_color").orEmpty(), hit.getNumberProperty("_area")?.toDouble() ?: 0.0))
                    true
                }
            }
            map = m
        }
        onDispose { lifecycle.removeObserver(observer) }
    }

    // (Re)load the base style when the map is ready or the label language / theme changes.
    LaunchedEffect(map, ukrainianLabels, darkMap) {
        val m = map ?: return@LaunchedEffect
        style = null
        m.setStyle(Style.Builder().fromJson(MapStyle.json(ukrainianLabels, darkMap))) { loaded -> style = loaded }
    }

    // Draw / update the front line.
    LaunchedEffect(style, geoJson, version) {
        val s = style ?: return@LaunchedEffect
        if (geoJson != null) applyFront(s, geoJson, uk, density)
    }

    // Keep the compass below the status bar and the "i" attribution button above our toolbar.
    LaunchedEffect(map, insetTopPx, bottomBarPx) {
        val m = map ?: return@LaunchedEffect
        val edge = (12 * density).toInt()
        m.uiSettings.compassGravity = Gravity.TOP or Gravity.START
        m.uiSettings.setCompassMargins(edge, insetTopPx + edge, 0, 0)
        m.uiSettings.attributionGravity = Gravity.BOTTOM or Gravity.START
        m.uiSettings.setAttributionMargins(edge, 0, 0, bottomBarPx + edge)
    }

    LaunchedEffect(map, cameraToken) {
        val m = map ?: return@LaunchedEffect
        val c = camera ?: return@LaunchedEffect
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(c.lat, c.lon), c.zoom))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
