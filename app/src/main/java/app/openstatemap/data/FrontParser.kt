package app.openstatemap.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Turns a DeepState-style GeoJSON snapshot into a lean FeatureCollection the map layers can style directly.
 *
 * The source format is only known from public descriptions, so everything here is defensive: colours come from
 * `fill` / `stroke` / a KML `styleUrl` / the feature kind; names may carry two languages joined by `///`;
 * GeometryCollections are flattened. Each output feature has:
 * `_kind` (occupied, liberated, gray, fort, area, unit, place, line), `_color`, `_label_uk`, `_label_en`, `_desc`.
 */
object FrontParser {
    data class LegendEntry(val kind: String, val color: String)
    data class Result(val geoJson: String, val legend: List<LegendEntry>, val featureCount: Int)

    const val OCCUPIED = "occupied"
    const val LIBERATED = "liberated"
    const val GRAY = "gray"
    const val FORT = "fort"
    const val AREA = "area"
    const val UNIT = "unit"
    const val PLACE = "place"
    const val LINE = "line"

    private val DEFAULT_COLOR = mapOf(
        OCCUPIED to "#E5484D", LIBERATED to "#34C759", GRAY to "#9AA0A6", FORT to "#FF9F0A",
        AREA to "#FF6B6B", UNIT to "#FF6B6B", PLACE to "#FFFFFF", LINE to "#FF9F0A",
    )
    private val HEX = Regex("""^#(?:[0-9a-fA-F]{3}|[0-9a-fA-F]{6})$""")
    private val STYLE_URL = Regex("""#(?:line|poly|icon|style)[-_]([0-9a-fA-F]{6})""")
    private val TAGS = Regex("<[^>]*>")
    private val UNIT_WORDS = Regex("(division|brigade|regiment|battalion|army|corps|detachment|garrison|дивіз|бригад|полк|батальй|армі|корпус|загін|гарнізон|дивиз|батальон)", RegexOption.IGNORE_CASE)

    fun hasCyrillic(s: String) = s.any { it in '\u0400'..'\u04FF' }

    private fun parts(s: String): List<String> = s.split("///").map { it.trim() }.filter { it.isNotEmpty() }

    /** Picks the Ukrainian (Cyrillic) or English (non-Cyrillic) part of a `a///b` string; falls back to the first part. */
    fun pick(s: String, ukrainian: Boolean): String {
        val p = parts(s)
        if (p.isEmpty()) return ""
        val cyr = p.firstOrNull { hasCyrillic(it) }
        val lat = p.firstOrNull { !hasCyrillic(it) }
        return (if (ukrainian) cyr ?: p[0] else lat ?: p[0])
    }

    private fun str(o: JSONObject, key: String): String {
        val v = o.opt(key)
        return if (v == null || v == JSONObject.NULL) "" else v.toString()
    }

    private fun cleanDescription(s: String): String =
        s.replace(TAGS, " ").replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
            .replace(Regex("\\s+"), " ").trim().take(600)

    private fun validColor(s: String): String? = s.trim().takeIf { HEX.matches(it) }

    private fun styleColor(styleUrl: String): String? = STYLE_URL.find(styleUrl)?.let { "#" + it.groupValues[1] }

    /** Rough hue bucket used only when the name gives no hint. */
    private fun kindFromColor(hex: String): String? {
        val h = hex.removePrefix("#").let { if (it.length == 3) it.map { c -> "$c$c" }.joinToString("") else it }
        val r = h.substring(0, 2).toInt(16)
        val g = h.substring(2, 4).toInt(16)
        val b = h.substring(4, 6).toInt(16)
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        if (max - min < 24) return GRAY
        return when {
            r >= g && r >= b -> OCCUPIED
            g >= r && g >= b -> LIBERATED
            else -> null
        }
    }

    fun classify(name: String, type: String, color: String?): String {
        val n = name.lowercase()
        val isPoint = type == "Point" || type == "MultiPoint"
        if (isPoint) return if (UNIT_WORDS.containsMatchIn(n)) UNIT else PLACE
        if (type == "LineString" || type == "MultiLineString") return if (n.contains("fort") || n.contains("укріп") || n.contains("укреп") || n.contains("trench") || n.contains("окоп")) FORT else LINE
        return when {
            listOf("liberat", "звільн", "освобо").any { n.contains(it) } -> LIBERATED
            listOf("gray", "grey", "сіра", "серая", "сіра зона").any { n.contains(it) } -> GRAY
            listOf("occup", "окупов", "оккупир", "окупац").any { n.contains(it) } -> OCCUPIED
            color != null && n.isBlank() -> kindFromColor(color) ?: AREA
            else -> AREA
        }
    }

    private fun flatten(geom: JSONObject, out: MutableList<JSONObject>) {
        if (geom.optString("type") == "GeometryCollection") {
            val gs = geom.optJSONArray("geometries") ?: return
            for (i in 0 until gs.length()) gs.optJSONObject(i)?.let { flatten(it, out) }
        } else if (geom.optString("type").isNotEmpty() && geom.has("coordinates")) {
            out += geom
        }
    }

    fun process(raw: String): Result {
        val root = JSONObject(raw)
        val feats = root.optJSONArray("features") ?: JSONArray()
        val out = JSONArray()
        val legendColors = linkedMapOf<String, String>()
        for (i in 0 until feats.length()) {
            val f = feats.optJSONObject(i) ?: continue
            val props = f.optJSONObject("properties") ?: JSONObject()
            val geom = f.optJSONObject("geometry") ?: continue
            val name = str(props, "name")
            val desc = cleanDescription(str(props, "description"))
            val given = validColor(str(props, "fill")) ?: validColor(str(props, "stroke")) ?: styleColor(str(props, "styleUrl"))
            val geoms = mutableListOf<JSONObject>()
            flatten(geom, geoms)
            for (g in geoms) {
                val kind = classify(name, g.optString("type"), given)
                val color = given ?: DEFAULT_COLOR.getValue(kind)
                val p = JSONObject()
                    .put("_kind", kind)
                    .put("_color", color)
                    .put("_label_uk", pick(name, true))
                    .put("_label_en", pick(name, false))
                    .put("_desc_uk", pick(desc, true))
                    .put("_desc_en", pick(desc, false))
                out.put(JSONObject().put("type", "Feature").put("geometry", g).put("properties", p))
                if (kind in setOf(OCCUPIED, LIBERATED, GRAY, FORT, UNIT) && kind !in legendColors) legendColors[kind] = color
            }
        }
        val fc = JSONObject().put("type", "FeatureCollection").put("features", out)
        val order = listOf(OCCUPIED, LIBERATED, GRAY, FORT, UNIT)
        val legend = order.filter { it in legendColors }.map { LegendEntry(it, legendColors.getValue(it)) }
        return Result(fc.toString(), legend, out.length())
    }
}
