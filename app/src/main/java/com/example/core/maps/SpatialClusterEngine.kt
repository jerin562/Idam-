package com.example.core.maps

import com.example.domain.models.Destination
import com.example.domain.models.GeoBoundingBox
import kotlin.math.floor
import kotlin.math.pow

sealed interface MapClusterNode {
    data class SingleDestination(val destination: Destination) : MapClusterNode
    data class Cluster(
        val id: String,
        val centerLat: Double,
        val centerLng: Double,
        val count: Int,
        val destinations: List<Destination>,
        val hiddenGemCount: Int,
        val dominantCategory: String
    ) : MapClusterNode
}

object SpatialClusterEngine {

    /**
     * Filters destinations with valid coordinates inside the optional viewport bounding box
     * (with small buffer margin so pins near edges remain smooth) and groups them into
     * zoom-responsive clusters.
     */
    fun clusterDestinations(
        spots: List<Destination>,
        bounds: GeoBoundingBox?,
        zoomLevel: Float,
        alwaysExpandBelowCount: Int = 28
    ): List<MapClusterNode> {
        val paddedBounds = bounds?.let { b ->
            val latPad = ((b.maxLat - b.minLat) * 0.12).coerceAtLeast(0.02)
            val lngPad = ((b.maxLng - b.minLng) * 0.12).coerceAtLeast(0.02)
            GeoBoundingBox(
                minLat = b.minLat - latPad,
                maxLat = b.maxLat + latPad,
                minLng = b.minLng - lngPad,
                maxLng = b.maxLng + lngPad
            )
        }

        val visible = spots.filter { spot ->
            val lat = spot.latitude
            val lng = spot.longitude
            lat != null && lng != null && (paddedBounds == null || paddedBounds.contains(lat, lng))
        }

        if (visible.isEmpty()) return emptyList()

        // High zoom or small visible set: show individual category pins directly
        if (zoomLevel >= 11.8f || visible.size <= alwaysExpandBelowCount) {
            return visible.map { MapClusterNode.SingleDestination(it) }
        }

        // Spatial grid size shrinks smoothly as user zooms in
        val cellDeg = ((48.0 / 2.0.pow(zoomLevel.toDouble()))).coerceIn(0.02, 0.45)

        val buckets = LinkedHashMap<Pair<Int, Int>, MutableList<Destination>>()
        for (spot in visible) {
            val lat = spot.latitude!!
            val lng = spot.longitude!!
            val row = floor(lat / cellDeg).toInt()
            val col = floor(lng / cellDeg).toInt()
            buckets.getOrPut(row to col) { mutableListOf() }.add(spot)
        }

        return buckets.entries.map { (cell, items) ->
            if (items.size == 1) {
                MapClusterNode.SingleDestination(items.first())
            } else {
                val avgLat = items.mapNotNull { it.latitude }.average()
                val avgLng = items.mapNotNull { it.longitude }.average()
                val gems = items.count { it.isHiddenGem }
                val dominantCat = items.groupingBy { it.category }.eachCount()
                    .maxByOrNull { it.value }?.key ?: items.first().category
                MapClusterNode.Cluster(
                    id = "cluster_${cell.first}_${cell.second}",
                    centerLat = avgLat,
                    centerLng = avgLng,
                    count = items.size,
                    destinations = items,
                    hiddenGemCount = gems,
                    dominantCategory = dominantCat
                )
            }
        }
    }
}
