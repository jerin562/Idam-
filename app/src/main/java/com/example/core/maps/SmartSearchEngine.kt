package com.example.core.maps

import com.example.core.location.LocationHelper
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DestinationFilter
import com.example.domain.models.SearchSuggestion
import com.example.domain.models.SearchSuggestionSource

data class ParsedDiscoveryQuery(
    val rawQuery: String,
    val remainingKeywords: String,
    val district: String? = null,
    val category: String? = null,
    val hiddenGemsOnly: Boolean = false,
    val nearLandmarkName: String? = null,
    val nearLat: Double? = null,
    val nearLng: Double? = null,
    val radiusKm: Int? = null
)

object SmartSearchEngine {

    val emptyStateDiscoveryPrompts: List<String> = listOf(
        "Hidden waterfalls in Idukki",
        "Quiet beaches in Kannur",
        "Viewpoints in Wayanad",
        "Backwaters in Alappuzha",
        "Heritage forts in Kasaragod",
        "Quiet places near Munnar"
    )

    private val categorySynonyms: Map<String, String> = mapOf(
        "waterfall" to "Waterfalls",
        "waterfalls" to "Waterfalls",
        "falls" to "Waterfalls",
        "cascade" to "Waterfalls",
        "mountain" to "Hills",
        "mountains" to "Hills",
        "hill" to "Hills",
        "hills" to "Hills",
        "hill station" to "Hills",
        "peak" to "Hills",
        "beach" to "Beaches",
        "beaches" to "Beaches",
        "coast" to "Beaches",
        "shore" to "Beaches",
        "forest" to "Forests & Nature",
        "forests" to "Forests & Nature",
        "jungle" to "Forests & Nature",
        "wildlife" to "Wildlife & Parks",
        "sanctuary" to "Wildlife & Parks",
        "park" to "Wildlife & Parks",
        "lake" to "Backwaters & Lakes",
        "lakes" to "Backwaters & Lakes",
        "backwater" to "Backwaters & Lakes",
        "backwaters" to "Backwaters & Lakes",
        "lagoon" to "Backwaters & Lakes",
        "dam" to "Dams & Lakes",
        "dams" to "Dams & Lakes",
        "viewpoint" to "Viewpoints",
        "viewpoints" to "Viewpoints",
        "sunset" to "Viewpoints",
        "fort" to "Forts & Palaces",
        "forts" to "Forts & Palaces",
        "palace" to "Forts & Palaces",
        "palaces" to "Forts & Palaces",
        "temple" to "Religious Places",
        "church" to "Religious Places",
        "mosque" to "Religious Places",
        "historical" to "Heritage & Landmarks",
        "heritage" to "Heritage & Landmarks",
        "cave" to "Caves & Nature",
        "caves" to "Caves & Nature"
    )

    private val wellKnownHubs: Map<String, Pair<Double, Double>> = mapOf(
        "munnar" to (10.0889 to 77.0595),
        "vagamon" to (9.6862 to 76.9052),
        "thekkady" to (9.6031 to 77.1615),
        "fort kochi" to (9.9658 to 76.2421),
        "kochi" to (9.9312 to 76.2673),
        "alleppey" to (9.4981 to 76.3388),
        "kovalam" to (8.4004 to 76.9787),
        "varkala" to (8.7379 to 76.7163),
        "athirappilly" to (10.2851 to 76.5698),
        "kalpetta" to (11.6085 to 76.0830),
        "bekal" to (12.3924 to 75.0332)
    )

    private val hiddenGemTerms = setOf("hidden", "quiet", "peaceful", "offbeat", "less known", "secret", "underrated", "gems", "gem")
    private val noiseWords = setOf("places", "place", "spots", "spot", "in", "near", "around", "the", "best", "top", "to", "visit", "for")

    fun parseNaturalQuery(
        query: String,
        allSpots: List<Destination> = emptyList()
    ): ParsedDiscoveryQuery {
        val raw = query.trim()
        if (raw.isBlank()) return ParsedDiscoveryQuery(raw, "")

        val lower = raw.lowercase()
        var matchedDistrict: String? = null
        for (d in KeralaDistrictCatalog.districts) {
            if (lower.contains(d.name.lowercase())) {
                matchedDistrict = d.name
                break
            }
        }

        var matchedCategory: String? = null
        for ((synonym, canonical) in categorySynonyms) {
            if (Regex("\\b${Regex.escape(synonym)}\\b").containsMatchIn(lower)) {
                matchedCategory = canonical
                break
            }
        }

        val isHiddenGem = hiddenGemTerms.any { term ->
            Regex("\\b${Regex.escape(term)}\\b").containsMatchIn(lower)
        }

        var nearName: String? = null
        var nearLat: Double? = null
        var nearLng: Double? = null
        val nearRegex = Regex("\\b(?:near|around)\\s+([a-zA-Z ]{3,28})")
        val nearMatch = nearRegex.find(lower)
        if (nearMatch != null) {
            val anchor = nearMatch.groupValues[1].trim()
            val hubHit = wellKnownHubs.entries.firstOrNull { anchor.contains(it.key) }
            if (hubHit != null) {
                nearName = hubHit.key.replaceFirstChar { it.uppercase() }
                nearLat = hubHit.value.first
                nearLng = hubHit.value.second
            } else {
                val distHit = KeralaDistrictCatalog.districts.firstOrNull { anchor.contains(it.name.lowercase()) }
                if (distHit != null) {
                    matchedDistrict = distHit.name
                    nearName = distHit.name
                    nearLat = distHit.latitude
                    nearLng = distHit.longitude
                } else {
                    val spotHit = allSpots.firstOrNull {
                        it.latitude != null && it.longitude != null &&
                            it.name.lowercase().contains(anchor)
                    }
                    if (spotHit != null) {
                        nearName = spotHit.name
                        nearLat = spotHit.latitude
                        nearLng = spotHit.longitude
                    }
                }
            }
        }

        val tokens = lower.split(Regex("\\s+")).filter { tok ->
            tok.isNotBlank() &&
                tok !in noiseWords &&
                tok !in hiddenGemTerms &&
                tok !in categorySynonyms.keys &&
                (matchedDistrict == null || tok != matchedDistrict.lowercase()) &&
                (nearName == null || !nearName.lowercase().contains(tok))
        }

        return ParsedDiscoveryQuery(
            rawQuery = raw,
            remainingKeywords = tokens.joinToString(" "),
            district = matchedDistrict,
            category = matchedCategory,
            hiddenGemsOnly = isHiddenGem,
            nearLandmarkName = nearName,
            nearLat = nearLat,
            nearLng = nearLng,
            radiusKm = if (nearLat != null) 35 else null
        )
    }

    fun buildLocalSuggestions(
        query: String,
        publishedSpots: List<Destination>,
        maxSuggestions: Int = 8
    ): List<SearchSuggestion> {
        val q = query.trim().lowercase()
        if (q.isBlank()) return emptyList()

        val results = mutableListOf<SearchSuggestion>()

        // 1. Matching Kerala districts
        KeralaDistrictCatalog.districts
            .filter { it.name.lowercase().contains(q) || it.region.lowercase() == q }
            .take(2)
            .forEach { d ->
                results += SearchSuggestion(
                    id = "dist_${d.name}",
                    title = "${d.name} District",
                    subtitle = "${d.region} Kerala · Explore district on map",
                    source = SearchSuggestionSource.KERALA_DISTRICT,
                    districtName = d.name,
                    latitude = d.latitude,
                    longitude = d.longitude
                )
            }

        // 2. Matching Categories
        KeralaDistrictCatalog.categories
            .filter { it.lowercase().contains(q) }
            .take(2)
            .forEach { cat ->
                results += SearchSuggestion(
                    id = "cat_$cat",
                    title = cat,
                    subtitle = "Filter map by category",
                    source = SearchSuggestionSource.IDAM_CATEGORY,
                    categoryName = cat
                )
            }

        // 3. Matching IDAM Curated Destinations (ranked cleanly by prefix + exploration value)
        val parsed = parseNaturalQuery(query, publishedSpots)
        val spotMatches = if (parsed.district != null || parsed.category != null || parsed.hiddenGemsOnly || parsed.nearLat != null) {
            filterWithParsedQuery(publishedSpots, parsed)
        } else {
            publishedSpots.filter { s ->
                s.name.lowercase().contains(q) ||
                    (s.nameMl?.lowercase()?.contains(q) == true) ||
                    s.district.lowercase().contains(q) ||
                    s.category.lowercase().contains(q) ||
                    s.description.lowercase().contains(q)
            }.sortedByDescending { s ->
                val exactBoost = if (s.name.lowercase().startsWith(q)) 50.0 else if (s.name.lowercase().contains(q)) 20.0 else 0.0
                exactBoost + s.explorationValueScore
            }
        }

        spotMatches.take((maxSuggestions - results.size).coerceAtLeast(3)).forEach { spot ->
            val tag = if (spot.isHiddenGem) "Hidden Gem" else "IDAM Curated"
            results += SearchSuggestion(
                id = "idam_${spot.id}",
                title = spot.name,
                subtitle = "${spot.district} · ${spot.category} · $tag",
                source = SearchSuggestionSource.IDAM_CURATED,
                destination = spot,
                latitude = spot.latitude,
                longitude = spot.longitude
            )
        }

        return results.take(maxSuggestions)
    }

    fun filterWithParsedQuery(
        spots: List<Destination>,
        parsed: ParsedDiscoveryQuery
    ): List<Destination> {
        val kw = parsed.remainingKeywords.trim().lowercase()
        val filtered = spots.filter { s ->
            val okDist = parsed.district == null || s.district.equals(parsed.district, ignoreCase = true)
            val okCat = parsed.category == null || s.category.equals(parsed.category, ignoreCase = true)
            val okGem = !parsed.hiddenGemsOnly || s.isHiddenGem
            val okNear = if (parsed.nearLat != null && parsed.nearLng != null && parsed.radiusKm != null) {
                if (s.latitude != null && s.longitude != null) {
                    LocationHelper.haversineKm(parsed.nearLat, parsed.nearLng, s.latitude, s.longitude) <= parsed.radiusKm
                } else false
            } else true
            val okKw = kw.isBlank() ||
                s.name.lowercase().contains(kw) ||
                s.description.lowercase().contains(kw) ||
                s.category.lowercase().contains(kw) ||
                s.district.lowercase().contains(kw)
            okDist && okCat && okGem && okNear && okKw
        }
        return if (parsed.nearLat != null && parsed.nearLng != null) {
            filtered.sortedBy { s ->
                if (s.latitude != null && s.longitude != null) {
                    LocationHelper.haversineKm(parsed.nearLat, parsed.nearLng, s.latitude, s.longitude)
                } else Double.MAX_VALUE
            }
        } else {
            filtered.sortedByDescending {
                if (parsed.hiddenGemsOnly) it.hiddenGemScore else it.explorationValueScore
            }
        }
    }

    fun toDestinationFilter(parsed: ParsedDiscoveryQuery): DestinationFilter = DestinationFilter(
        query = parsed.remainingKeywords,
        district = parsed.district,
        category = parsed.category,
        hiddenGemsOnly = parsed.hiddenGemsOnly,
        radiusKm = parsed.radiusKm,
        centerLat = parsed.nearLat,
        centerLng = parsed.nearLng
    )
}
