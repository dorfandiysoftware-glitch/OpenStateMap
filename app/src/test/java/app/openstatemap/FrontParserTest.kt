package app.openstatemap

import app.openstatemap.data.FrontParser
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrontParserTest {
    private fun fc(vararg features: String) = """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""
    private fun poly(name: String, fill: String? = null, extra: String = "") =
        """{"type":"Feature","properties":{"name":"$name"${if (fill != null) ""","fill":"$fill"""" else ""}$extra},"geometry":{"type":"Polygon","coordinates":[[[30,50,0],[31,50,0],[31,51,0],[30,50,0]]]}}"""
    private fun point(name: String) =
        """{"type":"Feature","properties":{"name":"$name"},"geometry":{"type":"Point","coordinates":[31,48,0]}}"""

    private fun kinds(r: FrontParser.Result): List<String> {
        val a = JSONObject(r.geoJson).getJSONArray("features")
        return (0 until a.length()).map { a.getJSONObject(it).getJSONObject("properties").getString("_kind") }
    }

    @Test fun classifiesByName() {
        val r = FrontParser.process(fc(poly("Occupied///Окуповано", "#a52714"), poly("Liberated///Звільнено", "#0f9d58"), poly("Gray zone///Сіра зона", "#bdbdbd")))
        assertEquals(listOf("occupied", "liberated", "gray"), kinds(r))
        assertEquals(listOf("occupied", "liberated", "gray"), r.legend.map { it.kind })
        assertEquals("#a52714", r.legend[0].color)
    }

    @Test fun unitsPlacesAndAreas() {
        val r = FrontParser.process(fc(point("19th Motor Rifle Division///19-та мотострілецька дивізія"), point("Kramatorsk"), poly("Pokrovsk direction")))
        assertEquals(listOf("unit", "place", "area"), kinds(r))
    }

    @Test fun picksLanguageParts() {
        assertEquals("19-та мотострілецька дивізія", FrontParser.pick("19th Motor Rifle Division///19-та мотострілецька дивізія", true))
        assertEquals("19th Motor Rifle Division", FrontParser.pick("19-та мотострілецька дивізія///19th Motor Rifle Division", false))
        assertEquals("Only", FrontParser.pick("Only", true))
        assertEquals("", FrontParser.pick("", false))
    }

    @Test fun flattensGeometryCollectionsAndReadsStyleUrl() {
        val gc = """{"type":"Feature","properties":{"name":"Trenches Russia","styleUrl":"#line-E65100-2000"},"geometry":{"type":"GeometryCollection","geometries":[
            {"type":"LineString","coordinates":[[30,50,0],[31,51,0]]},{"type":"LineString","coordinates":[[32,50,0],[33,51,0]]}]}}"""
        val r = FrontParser.process(fc(gc))
        assertEquals(2, r.featureCount)
        assertEquals(listOf("fort", "fort"), kinds(r))
        assertEquals("#E65100", r.legend.single().color)
    }

    @Test fun cleansDescriptionAndSurvivesNulls() {
        val f = """{"type":"Feature","properties":{"name":null,"description":"<p>Hello&nbsp;<b>world</b></p>"},"geometry":{"type":"Point","coordinates":[1,2]}}"""
        val r = FrontParser.process(fc(f))
        val p = JSONObject(r.geoJson).getJSONArray("features").getJSONObject(0).getJSONObject("properties")
        assertEquals("Hello world", p.getString("_desc_en"))
        assertEquals("", p.getString("_label_en"))
        assertTrue(p.getString("_color").startsWith("#"))
    }
}
