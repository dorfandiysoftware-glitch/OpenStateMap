package app.openstatemap.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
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
import org.maplibre.android.style.sources.GeoJsonSource

private const val SRC = "front"
private val DEFAULT_RED = Expression.literal("#E5484D")

private fun colorFrom(vararg keys: String): Expression {
    val parts = keys.map { Expression.get(it) } + DEFAULT_RED
    return Expression.toColor(Expression.coalesce(*parts.toTypedArray()))
}

private fun applyFront(style: Style, geoJson: String) {
    val existing = style.getSourceAs<GeoJsonSource>(SRC)
    if (existing != null) {
        existing.setGeoJson(geoJson)
        return
    }
    style.addSource(GeoJsonSource(SRC, geoJson))
    style.addLayerBelow(
        FillLayer("front-fill", SRC).withProperties(
            PropertyFactory.fillColor(colorFrom("fill", "stroke")),
            PropertyFactory.fillOpacity(0.35f),
        ),
        MapStyle.BEFORE_LABELS,
    )
    style.addLayerBelow(
        LineLayer("front-line", SRC).withProperties(
            PropertyFactory.lineColor(colorFrom("stroke", "fill")),
            PropertyFactory.lineWidth(1.6f),
        ),
        MapStyle.BEFORE_LABELS,
    )
    style.addLayerBelow(
        CircleLayer("front-points", SRC).withProperties(
            PropertyFactory.circleRadius(3.5f),
            PropertyFactory.circleColor("#FFFFFF"),
            PropertyFactory.circleStrokeColor("#000000"),
            PropertyFactory.circleStrokeWidth(1f),
        ),
        MapStyle.BEFORE_LABELS,
    )
}

/**
 * MapLibre map with the AMOLED base style and the front line on top.
 * [camera] + [cameraToken]: whenever the token changes the map flies to [camera] (deep links).
 */
@Composable
fun FrontMap(
    geoJson: String?,
    version: Int,
    ukrainianLabels: Boolean,
    camera: LinkCamera?,
    cameraToken: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val mapView = remember { MapView(context) }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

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
            map = m
        }
        onDispose { lifecycle.removeObserver(observer) }
    }

    // (Re)load the base style when the map is ready or the label language changes.
    LaunchedEffect(map, ukrainianLabels) {
        val m = map ?: return@LaunchedEffect
        style = null
        m.setStyle(Style.Builder().fromJson(MapStyle.json(ukrainianLabels))) { loaded -> style = loaded }
    }

    // Draw / update the front line.
    LaunchedEffect(style, geoJson, version) {
        val s = style ?: return@LaunchedEffect
        if (geoJson != null) applyFront(s, geoJson)
    }

    LaunchedEffect(map, cameraToken) {
        val m = map ?: return@LaunchedEffect
        val c = camera ?: return@LaunchedEffect
        m.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(c.lat, c.lon), c.zoom))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
