package app.openstatemap

import app.openstatemap.data.DeepLink
import app.openstatemap.data.FrontLineRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeepLinkTest {
    @Test fun hosts() {
        assertTrue(DeepLink.isDeepStateHost("deepstatemap.live"))
        assertTrue(DeepLink.isDeepStateHost("www.deepstatemap.live"))
        assertTrue(DeepLink.isDeepStateHost("WWW.DeepStateMap.live"))
        assertFalse(DeepLink.isDeepStateHost("evil-deepstatemap.live"))
        assertFalse(DeepLink.isDeepStateHost("deepstatemap.live.evil.com"))
        assertFalse(DeepLink.isDeepStateHost(null))
    }

    @Test fun cameraFromFragment() {
        val c = DeepLink.parseCamera("https://deepstatemap.live/en#7/48.5123/37.8")
        assertNotNull(c)
        assertEquals(7.0, c!!.zoom, 0.0)
        assertEquals(48.5123, c.lat, 1e-9)
        assertEquals(37.8, c.lon, 1e-9)
    }

    @Test fun cameraWithPathAndFractionalZoom() {
        val c = DeepLink.parseCamera("https://www.deepstatemap.live/ua/#8.5/-33.1/151.2")!!
        assertEquals(8.5, c.zoom, 0.0)
        assertEquals(-33.1, c.lat, 1e-9)
    }

    @Test fun invalidOrMissing() {
        assertNull(DeepLink.parseCamera("https://deepstatemap.live/en"))
        assertNull(DeepLink.parseCamera("https://deepstatemap.live/en#7/95/37"))
        assertNull(DeepLink.parseCamera("https://deepstatemap.live/en#99/48/37"))
        assertNull(DeepLink.parseCamera(null))
    }

    @Test fun parsesBothResponseShapes() {
        val bare = FrontLineRepository.parse("""{"type":"FeatureCollection","features":[]}""")
        assertNull(bare.time)
        val wrapped = FrontLineRepository.parse("""{"id":1700000000,"datetime":"2026-12-25T10:00:00+00:00","map":{"type":"FeatureCollection","features":[]}}""")
        assertEquals(1700000000L, wrapped.id)
        assertEquals(java.time.Instant.parse("2026-12-25T10:00:00Z"), wrapped.time)
        assertTrue(wrapped.geoJson.contains("FeatureCollection"))
        val idOnly = FrontLineRepository.parse("""{"id":1700000000,"map":{"type":"FeatureCollection","features":[]}}""")
        assertEquals(java.time.Instant.ofEpochSecond(1700000000L), idOnly.time)
    }

    @Test fun parsesSnapshotLists() {
        val objs = FrontLineRepository.parseList("""[{"id":1700086400},{"id":1700000000,"datetime":"2023-11-14T22:13:20+00:00"},{"id":1700000000}]""")
        assertEquals(listOf(1700000000L, 1700086400L), objs.map { it.id })
        val nums = FrontLineRepository.parseList("[1700086400, 1700000000]")
        assertEquals(listOf(1700000000L, 1700086400L), nums.map { it.id })
        val wrapped = FrontLineRepository.parseList("""{"history":[{"id":5000000000}]}""")
        assertEquals(1, wrapped.size)
    }
}
