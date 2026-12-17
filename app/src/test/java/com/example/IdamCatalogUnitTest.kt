package com.example

import com.example.core.location.LocationHelper
import com.example.data.local.CsvSeedImporter
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.PublicationStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class IdamCatalogUnitTest {

    private fun resolveProjectFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath"),
            File("../$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relativePath from working directory ${File(".").absolutePath}")
    }

    @Test
    fun `strings xml defines app_name IDAM`() {
        val stringsFile = resolveProjectFile("src/main/res/values/strings.xml")
        val content = stringsFile.readText()
        assertTrue(
            "Expected app_name IDAM in strings.xml",
            content.contains("<string name=\"app_name\">IDAM</string>")
        )
    }

    @Test
    fun `csv seed importer parses all 14 kerala districts honestly`() {
        val csvFile = resolveProjectFile("src/main/assets/kerala_tourist_spots.csv")
        val seeded = csvFile.inputStream().use { CsvSeedImporter.loadFromStream(it) }
        assertTrue("Expected at least 350 seeded rows, got ${seeded.size}", seeded.size >= 350)

        val published = seeded.filter { it.publicationStatus == PublicationStatus.PUBLISHED.name }
        assertTrue("Expected published spots with coordinates, got ${published.size}", published.size >= 150)

        val coveredDistricts = published.map { it.district }.toSet()
        for (district in KeralaDistrictCatalog.districts) {
            assertTrue("Expected published spots in ${district.name}", coveredDistricts.contains(district.name))
        }

        // Verify honest indicator bounds and non-fabrication of missing fees/hours
        for (spot in seeded) {
            assertTrue(spot.genuinenessScore in 1.0..10.0)
            assertTrue(spot.hiddenGemScore in 1.0..10.0)
            assertTrue(spot.popularityScore in 1.0..10.0)
            assertTrue(spot.explorationValueScore in 1.0..10.0)
            assertNull(spot.entryFee)
            assertNull(spot.accessibility)
        }
    }

    @Test
    fun `parseCsvLine handles quoted commas and escaped quotes`() {
        val row = "spot_1,\"Athirappilly, Thrissur\",\"Called \"\"Niagara of India\"\"\",10.2851,76.5698"
        val parsed = CsvSeedImporter.parseCsvLine(row)
        assertEquals(5, parsed.size)
        assertEquals("spot_1", parsed[0])
        assertEquals("Athirappilly, Thrissur", parsed[1])
        assertEquals("Called \"Niagara of India\"", parsed[2])
    }

    @Test
    fun `haversine distance between Ernakulam and Idukki is realistic`() {
        val ernakulam = KeralaDistrictCatalog.districtByName("Ernakulam")!!
        val idukki = KeralaDistrictCatalog.districtByName("Idukki")!!
        val km = LocationHelper.haversineKm(
            ernakulam.latitude,
            ernakulam.longitude,
            idukki.latitude,
            idukki.longitude
        )
        assertTrue("Expected distance 50..120 km, got $km", km in 50.0..120.0)
    }

    @Test
    fun `geojson boundaries parse all 14 districts and support point in polygon lookup`() {
        val geoJsonFile = resolveProjectFile("src/main/assets/kerala_districts.geojson")
        val boundaries = com.example.core.maps.KeralaDistrictGeoJson.parseGeoJson(geoJsonFile.readText())
        assertEquals(14, boundaries.size)

        val expectedNames = KeralaDistrictCatalog.districts.map { it.name }.toSet()
        assertEquals(expectedNames, boundaries.map { it.name }.toSet())

        // Munnar coordinates should match Idukki district polygon
        val idukkiHit = com.example.core.maps.KeralaDistrictGeoJson.findDistrictAt(10.0889, 77.0595, boundaries)
        assertEquals("Idukki", idukkiHit?.name)

        // Thiruvananthapuram city center should match Thiruvananthapuram polygon
        val tvmHit = com.example.core.maps.KeralaDistrictGeoJson.findDistrictAt(8.5241, 76.9366, boundaries)
        assertEquals("Thiruvananthapuram", tvmHit?.name)
    }

    @Test
    fun `spatial cluster engine clusters nearby spots at low zoom and expands at high zoom`() {
        val spots = (1..40).map { i ->
            com.example.domain.models.Destination(
                id = "s_$i",
                name = "Waterfall $i",
                nameMl = null,
                district = "Idukki",
                state = "Kerala",
                category = "Waterfalls",
                region = "Central",
                description = "Desc",
                descriptionMl = null,
                latitude = 9.85 + (i % 4) * 0.01,
                longitude = 76.95 + (i / 10) * 0.01,
                googleRating = 4.4,
                googleReviewCount = 120,
                googlePlaceId = null,
                csvVisibility = "less known",
                sourceName = null,
                sourceUrl = null,
                publicationStatus = PublicationStatus.PUBLISHED,
                verificationStatus = "Coordinates Verified",
                genuinenessScore = 8.0,
                hiddenGemScore = 8.4,
                popularityScore = 4.5,
                explorationValueScore = 8.2,
                accessibility = null,
                bestSeason = null,
                entryFee = null,
                howToReach = null,
                safetyNotes = null,
                moods = listOf("Waterfalls"),
                photoKey = "img_kerala_waterfall"
            )
        }
        val lowZoomNodes = com.example.core.maps.SpatialClusterEngine.clusterDestinations(
            spots = spots,
            bounds = null,
            zoomLevel = 7.4f
        )
        assertTrue(
            "Expected clustering at low zoom (fewer nodes than 40 spots), got ${lowZoomNodes.size}",
            lowZoomNodes.size < spots.size
        )

        val highZoomNodes = com.example.core.maps.SpatialClusterEngine.clusterDestinations(
            spots = spots,
            bounds = null,
            zoomLevel = 13.0f
        )
        assertEquals(spots.size, highZoomNodes.size)
        assertTrue(highZoomNodes.all { it is com.example.core.maps.MapClusterNode.SingleDestination })
    }

    @Test
    fun `smart search engine parses natural language discovery queries`() {
        val parsed1 = com.example.core.maps.SmartSearchEngine.parseNaturalQuery("Hidden waterfalls in Idukki")
        assertEquals("Idukki", parsed1.district)
        assertEquals("Waterfalls", parsed1.category)
        assertTrue(parsed1.hiddenGemsOnly)

        val parsed2 = com.example.core.maps.SmartSearchEngine.parseNaturalQuery("Quiet places near Munnar")
        assertTrue(parsed2.hiddenGemsOnly)
        assertEquals("Munnar", parsed2.nearLandmarkName)
        assertTrue(parsed2.nearLat != null && parsed2.nearLng != null)
        assertEquals(35, parsed2.radiusKm)
    }
}
