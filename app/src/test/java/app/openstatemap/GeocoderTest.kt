package app.openstatemap

import app.openstatemap.data.Geocoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GeocoderTest {
    @Test fun parsesNominatimResult() {
        val json = """[{"lat":"50.5431","lon":"30.2152","name":"Буча","display_name":"Буча, Бучанська міська громада, Бучанський район, Київська область, Україна","addresstype":"city","address":{"county":"Бучанський район","state":"Київська область"}}]"""
        val hits = Geocoder.parse(json)
        assertEquals(1, hits.size)
        assertEquals("Буча", hits[0].name)
        assertEquals("Бучанський район, Київська область", hits[0].subtitle)
        assertEquals(50.5431, hits[0].lat, 1e-6)
        assertEquals(11.0, hits[0].zoom, 0.0)
    }

    @Test fun fallsBackToDisplayNameAndIgnoresGarbage() {
        val hits = Geocoder.parse("""[{"lat":"1","lon":"2","display_name":"Село, Область, Україна","type":"village"},{"lat":"x","lon":"2"}]""")
        assertEquals(1, hits.size)
        assertEquals("Село", hits[0].name)
        assertEquals("Область, Україна", hits[0].subtitle)
        assertTrue(Geocoder.parse("not json").isEmpty())
    }
}
