package app.openstatemap.ui

import android.graphics.PointF
import android.graphics.RectF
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
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.sources.GeoJsonSource

private const val SRC = "front"

/** What the user tapped on the map. */
data class FeatureInfo(val title: String, val description: String, val kind: String, val color: String)

private fun kindIs(vararg kinds: String): Expression =
    Expression.any(*kinds.map { Expression.eq(Expression.get("_kind"), Expression.literal(it)) }.toTypedArray())

private fun colorExpr(): Expression = Expression.toColor(Expression.get("_color"))

private fun applyFront(style: Style, geoJson: String, ukrainian: Boolean) {
    val existing = style.getSourceAs<GeoJsonSource>(SRC)
    if (existing != null) {
        existing.setGeoJson(geoJson)
        return
    }
    val labelKey = if (ukrainian) "_label_uk" else "_label_en"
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
        CircleLayer("front-points", SRC).withProperties(
            PropertyFactory.circleRadius(
                Expression.interpolate(Expression.linear(), Expression.zoom(), Expression.stop(4, 3f), Expression.stop(10, 7f))
            ),
            PropertyFactory.circleColor(colorExpr()),
            PropertyFactory.circleStrokeColor("#000000"),
            PropertyFactory.circleStrokeWidth(1.5f),
        ).also { it.setFilter(kindIs(FrontParser.UNIT, FrontParser.PLACE)) }
    )
    style.addLayer(
        SymbolLayer("front-labels", SRC).withProperties(
            PropertyFactory.textField(Expression.get(labelKey)),
            PropertyFactory.textFont(arrayOf("Noto Sans Regular")),
            PropertyFactory.textSize(11f),
            PropertyFactory.textColor("#FFFFFF"),
            PropertyFactory.textHaloColor("#000000"),
            PropertyFactory.textHaloWidth(1.4f),
            PropertyFactory.textOffset(arrayOf(0f, 0.9f)),
            PropertyFactory.textAnchor("top"),
            PropertyFactory.textOptional(true),
        ).also {
            it.setFilter(kindIs(FrontParser.UNIT, FrontParser.PLACE, FrontParser.AREA))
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    val uk by rememberUpdatedState(ukrainianLabels)
    val onFeatureState by rememberUpdatedState(onFeature)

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
                    onFeatureState(FeatureInfo(title, desc, hit.getStringProperty("_kind").orEmpty(), hit.getStringProperty("_color").orEmpty()))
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
        if (geoJson != null) applyFront(s, geoJson, uk)
    }

    LaunchedEffect(map, cameraToken) {
        val m = map ?: return@LaunchedEffect
        val c = camera ?: return@LaunchedEffect
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(c.lat, c.lon), c.zoom))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
