package com.example.core.maps

import android.content.Context
import com.example.domain.models.GeoBoundingBox
import com.google.android.gms.maps.model.LatLng
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
) {
    fun toLatLng(): LatLng = LatLng(latitude, longitude)
}

data class DistrictBoundary(
    val name: String,
    val region: String,
    val centerLat: Double,
    val centerLng: Double,
    val polygons: List<List<GeoPoint>>,
    val bounds: GeoBoundingBox
) {
    val primaryRing: List<GeoPoint>
        get() = polygons.firstOrNull().orEmpty()

    fun contains(lat: Double, lng: Double): Boolean {
        if (!bounds.contains(lat, lng)) return false
        return polygons.any { ring -> isPointInPolygon(lat, lng, ring) }
    }
}

object KeralaDistrictGeoJson {
    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var cachedBoundaries: List<DistrictBoundary>? = null

    fun loadFromAssets(context: Context): List<DistrictBoundary> {
        cachedBoundaries?.let { return it }
        return synchronized(this) {
            cachedBoundaries ?: runCatching {
                context.assets.open("kerala_districts.geojson").bufferedReader().use { reader ->
                    parseGeoJson(reader.readText())
                }
            }.getOrDefault(emptyList()).also {
                if (it.isNotEmpty()) cachedBoundaries = it
            }
        }
    }

    fun parseGeoJson(rawJson: String): List<DistrictBoundary> {
        val root = json.parseToJsonElement(rawJson).jsonObject
        val features = root["features"]?.jsonArray ?: return emptyList()
        return features.mapNotNull { featureEl ->
            val feature = featureEl.jsonObject
            val props = feature["properties"]?.jsonObject ?: return@mapNotNull null
            val name = props["name"]?.jsonPrimitive?.content?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val region = props["region"]?.jsonPrimitive?.content ?: "Central"
            val centerLat = props["centerLat"]?.jsonPrimitive?.doubleOrNull ?: 10.0
            val centerLng = props["centerLng"]?.jsonPrimitive?.doubleOrNull ?: 76.3
            val geometry = feature["geometry"]?.jsonObject ?: return@mapNotNull null
            val geomType = geometry["type"]?.jsonPrimitive?.content ?: return@mapNotNull null
            val coords = geometry["coordinates"]?.jsonArray ?: return@mapNotNull null

            val polygons: List<List<GeoPoint>> = when (geomType) {
                "Polygon" -> parsePolygonRings(coords)
                "MultiPolygon" -> coords.flatMap { poly -> parsePolygonRings(poly.jsonArray) }
                else -> emptyList()
            }
            if (polygons.isEmpty()) return@mapNotNull null

            val allPoints = polygons.flatten()
            val minLat = allPoints.minOf { it.latitude }
            val maxLat = allPoints.maxOf { it.latitude }
            val minLng = allPoints.minOf { it.longitude }
            val maxLng = allPoints.maxOf { it.longitude }

            DistrictBoundary(
                name = name,
                region = region,
                centerLat = centerLat,
                centerLng = centerLng,
                polygons = polygons,
                bounds = GeoBoundingBox(minLat, maxLat, minLng, maxLng)
            )
        }
    }

    private fun parsePolygonRings(ringsArray: JsonArray): List<List<GeoPoint>> {
        // GeoJSON Polygon first ring is outer shell; coordinates are [lng, lat]
        val outerRing = ringsArray.firstOrNull()?.jsonArray ?: return emptyList()
        val points = outerRing.mapNotNull { coordEl ->
            val pair = coordEl.jsonArray
            val lng = pair.getOrNull(0)?.jsonPrimitive?.doubleOrNull
            val lat = pair.getOrNull(1)?.jsonPrimitive?.doubleOrNull
            if (lat != null && lng != null) GeoPoint(latitude = lat, longitude = lng) else null
        }
        return if (points.size >= 3) listOf(points) else emptyList()
    }

    fun findDistrictAt(lat: Double, lng: Double, boundaries: List<DistrictBoundary>): DistrictBoundary? =
        boundaries.firstOrNull { it.contains(lat, lng) }
}

internal fun isPointInPolygon(lat: Double, lng: Double, polygon: List<GeoPoint>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val xi = polygon[i].longitude
        val yi = polygon[i].latitude
        val xj = polygon[j].longitude
        val yj = polygon[j].latitude
        val intersects = ((yi > lat) != (yj > lat)) &&
            (lng < (xj - xi) * (lat - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-12) + xi)
        if (intersects) inside = !inside
        j = i
    }
    return inside
}
