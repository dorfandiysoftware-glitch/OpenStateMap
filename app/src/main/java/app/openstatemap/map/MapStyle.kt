package app.openstatemap.map

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure-black (AMOLED) base map on OpenFreeMap vector tiles (OpenMapTiles schema).
 * Only water, borders, main roads and place labels are drawn; the front line is added on top.
 */
object MapStyle {
    const val BEFORE_LABELS = "labels-city"

    fun json(ukrainian: Boolean): String {
        val name = if (ukrainian) {
            JSONArray("[\"coalesce\",[\"get\",\"name:uk\"],[\"get\",\"name:latin\"],[\"get\",\"name\"]]")
        } else {
            JSONArray("[\"coalesce\",[\"get\",\"name:en\"],[\"get\",\"name:latin\"],[\"get\",\"name\"]]")
        }
        val layers = JSONArray()
        layers.put(JSONObject("""{"id":"bg","type":"background","paint":{"background-color":"#000000"}}"""))
        layers.put(JSONObject("""{"id":"water","type":"fill","source":"omt","source-layer":"water","paint":{"fill-color":"#07121d"}}"""))
        layers.put(JSONObject("""{"id":"border-country","type":"line","source":"omt","source-layer":"boundary","filter":["<=",["get","admin_level"],2],"paint":{"line-color":"#5b6168","line-width":1.2}}"""))
        layers.put(JSONObject("""{"id":"border-region","type":"line","source":"omt","source-layer":"boundary","minzoom":4,"filter":["==",["get","admin_level"],4],"paint":{"line-color":"#2c3036","line-width":0.8,"line-dasharray":[3,2]}}"""))
        layers.put(JSONObject("""{"id":"roads","type":"line","source":"omt","source-layer":"transportation","minzoom":6,"filter":["in",["get","class"],["literal",["motorway","trunk","primary"]]],"paint":{"line-color":"#262a2f","line-width":["interpolate",["linear"],["zoom"],6,0.4,12,2]}}"""))
        layers.put(
            JSONObject("""{"id":"labels-country","type":"symbol","source":"omt","source-layer":"place","filter":["==",["get","class"],"country"],"maxzoom":6,"layout":{"text-size":13,"text-font":["Noto Sans Bold"]},"paint":{"text-color":"#9aa0a6","text-halo-color":"#000000","text-halo-width":1.2}}""")
                .also { it.getJSONObject("layout").put("text-field", name) }
        )
        layers.put(
            JSONObject("""{"id":"$BEFORE_LABELS","type":"symbol","source":"omt","source-layer":"place","minzoom":4,"filter":["in",["get","class"],["literal",["city","town"]]],"layout":{"text-size":["interpolate",["linear"],["zoom"],4,10,10,15],"text-font":["Noto Sans Regular"]},"paint":{"text-color":"#c4c7cc","text-halo-color":"#000000","text-halo-width":1.2}}""")
                .also { it.getJSONObject("layout").put("text-field", name) }
        )
        layers.put(
            JSONObject("""{"id":"labels-village","type":"symbol","source":"omt","source-layer":"place","minzoom":9,"filter":["in",["get","class"],["literal",["village","suburb"]]],"layout":{"text-size":11,"text-font":["Noto Sans Regular"]},"paint":{"text-color":"#8b9096","text-halo-color":"#000000","text-halo-width":1}}""")
                .also { it.getJSONObject("layout").put("text-field", name) }
        )
        return JSONObject()
            .put("version", 8)
            .put("name", "OpenStateMap AMOLED")
            .put("glyphs", "https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf")
            .put("sources", JSONObject().put("omt", JSONObject().put("type", "vector").put("url", "https://tiles.openfreemap.org/planet")))
            .put("layers", layers)
            .toString()
    }
}
