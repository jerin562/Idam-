package com.example.data.local

import android.content.Context
import com.example.domain.models.PublicationStatus
import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.math.ln

object CsvSeedImporter {

    private val curatedMalayalamNames: Map<String, String> = mapOf(
        "Athirappilly Water Falls" to "അതിരപ്പിള്ളി വെള്ളച്ചാട്ടം",
        "Athirappilly Falls" to "അതിരപ്പിള്ളി വെള്ളച്ചാട്ടം",
        "Vazhachal Waterfalls" to "വാഴച്ചാൽ വെള്ളച്ചാട്ടം",
        "Munnar" to "മൂന്നാർ",
        "Vagamon Meadows" to "വാഗമൺ പുൽമേടുകൾ",
        "Vagamon" to "വാഗമൺ",
        "Alleppey Backwaters" to "ആലപ്പുഴ കായലുകൾ",
        "Sree Padmanabhaswamy Temple" to "ശ്രീ പത്മനാഭസ്വാമി ക്ഷേത്രം",
        "Periyar National Park" to "പെരിയാർ ദേശീയോദ്യാനം",
        "Soochipara Waterfalls" to "സൂചിപ്പാറ വെള്ളച്ചാട്ടം",
        "Ilaveezhapoonchira" to "ഇലവീഴാപൂഞ്ചിറ",
        "Palakkayam Thattu" to "പാലക്കയം തട്ട്",
        "Kovalam Beach" to "കോവളം ബീച്ച്",
        "Varkala Beach" to "വർക്കല ബീച്ച്",
        "Palaruvi Waterfalls" to "പാലരുവി വെള്ളച്ചാട്ടം",
        "Marmala Waterfalls" to "മാർമല വെള്ളച്ചാട്ടം",
        "Cherai Beach" to "ചെറായി ബീച്ച്",
        "Kadamakkudy Backwaters & Puzhayoram" to "കടമക്കുടി കായൽതീരം",
        "Bekal Fort" to "ബേക്കൽ കോട്ട",
        "Mattancherry Palace" to "മട്ടാഞ്ചേരി കൊട്ടാരം",
        "Lakkidi View Point" to "ലക്കിടി വ്യൂ പോയിന്റ്",
        "Silent Valley National Park" to "സൈലന്റ് വാലി ദേശീയോദ്യാനം"
    )

    fun loadFromAssets(context: Context): List<DestinationEntity> {
        return context.assets.open("kerala_tourist_spots.csv").use { input ->
            loadFromStream(input)
        }
    }

    fun loadFromStream(input: java.io.InputStream): List<DestinationEntity> {
        val entities = mutableListOf<DestinationEntity>()
        BufferedReader(InputStreamReader(input)).use { reader ->
            val headerLine = reader.readLine() ?: return emptyList()
            val headers = parseCsvLine(headerLine)
            val colIndex = headers.withIndex().associate { it.value.trim() to it.index }

            var line = reader.readLine()
            var rowNum = 0
            while (line != null) {
                if (line.isNotBlank()) {
                    val cols = parseCsvLine(line)
                    mapRowToEntity(cols, colIndex, rowNum)?.let { entities.add(it) }
                    rowNum++
                }
                line = reader.readLine()
            }
        }
        return entities.distinctBy { it.id }
    }

    private fun mapRowToEntity(
        cols: List<String>,
        colIndex: Map<String, Int>,
        rowIndex: Int
    ): DestinationEntity? {
        fun col(name: String): String =
            colIndex[name]?.let { idx -> cols.getOrNull(idx)?.trim().orEmpty() }.orEmpty()

        val rawId = col("id").ifBlank { "row_$rowIndex" }
        val safeId = rawId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val name = col("name")
        if (name.isBlank()) return null

        val rawDistrict = col("district")
        val district = if (rawDistrict.isNotBlank()) rawDistrict else "Unassigned"
        val category = col("category").ifBlank { "Heritage & Landmarks" }
        val region = col("region").ifBlank { KeralaDistrictCatalog.regionForDistrict(district) }
        val sourceName = col("source_name").takeIf { it.isNotBlank() }
        val sourceUrl = col("source_url").takeIf { it.isNotBlank() }
        val districtSource = col("district_source").takeIf { it.isNotBlank() }
        val lat = col("lat").toDoubleOrNull()
        val lng = col("lng").toDoubleOrNull()
        val googleRating = col("google_rating").toDoubleOrNull()
        val googlePlaceId = col("google_place_id").takeIf { it.isNotBlank() }
        val googleReviewCount = col("google_review_count").toIntOrNull()
        val csvVisibility = col("visibility").takeIf { it.isNotBlank() }
        val csvDescription = col("description").takeIf { it.isNotBlank() }
        val csvStatus = col("status").takeIf { it.isNotBlank() }

        val hasCoords = lat != null && lng != null && district != "Unassigned"
        val pubStatus = if (hasCoords) {
            PublicationStatus.PUBLISHED
        } else {
            PublicationStatus.RESEARCH_LEAD
        }

        val verificationLabel = when {
            hasCoords && !googlePlaceId.isNullOrBlank() -> "Coordinates & Place Ref Verified"
            hasCoords -> "Coordinates Verified"
            district == "Unassigned" -> "Needs District & Coordinate Verification"
            else -> "Research Lead · Pending Coordinates"
        }

        // Honest, deterministic indicator scores derived strictly from CSV metadata
        val genuinenessScore = buildDoubleScore(
            base = 4.5,
            addIf = listOf(
                (hasCoords) to 2.5,
                (!googlePlaceId.isNullOrBlank()) to 1.2,
                (sourceName?.contains("keralatourism", ignoreCase = true) == true) to 1.2,
                (googleRating != null && googleRating >= 4.2) to 0.5
            )
        )

        val popularityScore = when {
            googleReviewCount != null && googleReviewCount > 0 ->
                (ln(googleReviewCount.toDouble() + 1.0) / ln(25000.0) * 10.0).coerceIn(1.5, 10.0)
            csvVisibility == "popular" -> 8.2
            csvVisibility == "less known" -> 3.0
            googleRating != null -> 5.2
            else -> 2.5
        }

        val hiddenGemScore = when {
            csvVisibility == "less known" && (googleRating ?: 4.0) >= 4.2 -> 8.8
            csvVisibility == "less known" -> 8.0
            googleReviewCount != null && googleReviewCount in 1..400 -> 8.4
            googleReviewCount != null && googleReviewCount in 401..1200 -> 7.1
            csvVisibility == "popular" -> 3.2
            hasCoords && googleReviewCount == null -> 6.8
            else -> 6.0
        }

        val explorationValueScore = ((genuinenessScore * 0.45) + (hiddenGemScore * 0.35) + ((googleRating ?: 4.0) * 0.4))
            .coerceIn(1.0, 9.9)

        val description = csvDescription ?: buildHonestDescription(
            name = name,
            district = district,
            category = category,
            sourceName = sourceName,
            hasCoords = hasCoords
        )

        val descriptionMl = curatedMalayalamNames[name]?.let { mlTitle ->
            if (district != "Unassigned") {
                "${KeralaDistrictCatalog.translateDistrict(district, "ml")} ജില്ലയിലെ ${KeralaDistrictCatalog.translateCategory(category, "ml")} വിഭാഗത്തിലുള്ള $mlTitle."
            } else {
                "$mlTitle — കേരളത്തിലെ ഒരു പ്രധാന ${KeralaDistrictCatalog.translateCategory(category, "ml")} കേന്ദ്രം."
            }
        }

        val moods = deriveMoods(category, hiddenGemScore)
        val photoKey = photoKeyForCategory(category)

        return DestinationEntity(
            id = safeId,
            name = name,
            nameMl = curatedMalayalamNames[name],
            district = district,
            state = "Kerala",
            category = category,
            region = region,
            description = description,
            descriptionMl = descriptionMl,
            latitude = lat,
            longitude = lng,
            googleRating = googleRating,
            googleReviewCount = googleReviewCount,
            googlePlaceId = googlePlaceId,
            csvVisibility = csvVisibility,
            sourceName = sourceName,
            sourceUrl = sourceUrl,
            publicationStatus = pubStatus.name,
            verificationStatus = verificationLabel,
            genuinenessScore = genuinenessScore,
            hiddenGemScore = hiddenGemScore,
            popularityScore = popularityScore,
            explorationValueScore = explorationValueScore,
            accessibility = null, // Never fabricate access/hours/fees
            bestSeason = null,
            entryFee = null,
            howToReach = if (hasCoords) {
                "Coordinates mapped in $district (${"%.4f".format(lat)}, ${"%.4f".format(lng)}). Use Get Directions for turn-by-turn routing."
            } else null,
            safetyNotes = csvStatus?.let { "Catalog status: $it" },
            estimatedDuration = col("estimated_duration").takeIf { it.isNotBlank() },
            facilities = col("facilities").takeIf { it.isNotBlank() },
            moodsCsv = moods.joinToString(","),
            photoKey = photoKey,
            customPhotoUri = null,
            idamViewCount = 0,
            idamSaveCount = 0,
            idamDirectionsCount = 0,
            idamCheckInCount = 0,
            idamReviewCount = 0,
            idamAverageRating = null,
            createdBy = "idam_seed",
            createdAtMillis = 1700000000000L + rowIndex
        )
    }

    private fun buildHonestDescription(
        name: String,
        district: String,
        category: String,
        sourceName: String?,
        hasCoords: Boolean
    ): String {
        val locationText = if (district == "Unassigned") "Kerala (district pending verification)" else "$district District, Kerala"
        val sourceText = sourceName?.let { "Catalogued from $it." } ?: "Part of IDAM's Kerala destination catalog."
        val geoText = if (hasCoords) {
            "Verified geographic coordinates available for map discovery and directions."
        } else {
            "Listed as a research lead awaiting coordinate verification before public map pinning."
        }
        return "$name is a $category destination in $locationText. $sourceText $geoText"
    }

    private fun deriveMoods(category: String, hiddenGemScore: Double): List<String> {
        val result = mutableSetOf<String>()
        when (category) {
            "Hills" -> result.addAll(listOf("Hills", "Adventure", "Weekend Escapes"))
            "Waterfalls" -> result.addAll(listOf("Waterfalls", "Adventure", "Nature"))
            "Beaches" -> result.addAll(listOf("Beaches", "Calm", "Weekend Escapes"))
            "Backwaters & Lakes" -> result.addAll(listOf("Backwaters", "Calm", "Weekend Escapes"))
            "Viewpoints" -> result.addAll(listOf("Hills", "Calm", "Hidden Gems"))
            "Forests & Nature", "Caves & Nature" -> result.addAll(listOf("Nature", "Adventure"))
            "Wildlife & Parks" -> result.addAll(listOf("Nature", "Weekend Escapes"))
            "Forts & Palaces", "Heritage & Landmarks", "Religious Places" -> result.add("Heritage")
            "Dams & Lakes" -> result.addAll(listOf("Backwaters", "Calm"))
        }
        if (hiddenGemScore >= 7.0) result.add("Hidden Gems")
        return result.toList()
    }

    private fun photoKeyForCategory(category: String): String = when (category) {
        "Waterfalls" -> "img_kerala_waterfall"
        "Backwaters & Lakes", "Dams & Lakes" -> "img_kerala_backwaters"
        "Beaches" -> "img_kerala_beach"
        "Forts & Palaces", "Heritage & Landmarks", "Religious Places" -> "img_kerala_heritage"
        else -> "img_kerala_hero"
    }

    private fun buildDoubleScore(base: Double, addIf: List<Pair<Boolean, Double>>): Double {
        var score = base
        for ((cond, delta) in addIf) {
            if (cond) score += delta
        }
        return score.coerceIn(1.0, 9.9)
    }

    // RFC-4180 quote-aware single-line CSV parser
    fun parseCsvLine(line: String): List<String> {
        val tokens = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == ',' && !inQuotes -> {
                    tokens.add(current.toString())
                    current.clear()
                }
                else -> current.append(ch)
            }
            i++
        }
        tokens.add(current.toString())
        return tokens
    }
}
