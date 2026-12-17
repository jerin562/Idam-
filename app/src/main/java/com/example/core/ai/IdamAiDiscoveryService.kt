package com.example.core.ai

import com.example.domain.models.Destination
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiDiscoverySuggestion(
    val spotId: String,
    val spotName: String,
    val district: String,
    val whyItFits: String,
    val bestTimeHint: String,
    val crowdNote: String
)

data class AiDiscoveryResponse(
    val summary: String,
    val suggestions: List<AiDiscoverySuggestion>,
    val itineraryNote: String,
    val honestyDisclaimer: String
)

class IdamAiDiscoveryService {
    private val responseSchema = Schema.obj(
        mapOf(
            "summary" to Schema.string("Warm, concise answer tailored to the traveler's request."),
            "suggestions" to Schema.array(
                Schema.obj(
                    mapOf(
                        "spotId" to Schema.string("Exact destination ID from the provided IDAM catalog."),
                        "spotName" to Schema.string("Exact destination name from the provided IDAM catalog."),
                        "district" to Schema.string("Kerala district name."),
                        "whyItFits" to Schema.string("Why this spot matches the user's request."),
                        "bestTimeHint" to Schema.string("General seasonal or time-of-day visit guidance without inventing official hours."),
                        "crowdNote" to Schema.string("Honest crowd insight based on catalog visibility/review count.")
                    )
                )
            ),
            "itineraryNote" to Schema.string("Practical route or grouping note across suggested spots."),
            "honestyDisclaimer" to Schema.string("Clear note stating what information is verified vs pending local checks.")
        )
    )

    private val model by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.5f
                responseMimeType = "application/json"
                responseSchema = this@IdamAiDiscoveryService.responseSchema
            },
            systemInstruction = content {
                text(
                    """
                    You are IDAM's Kerala Discovery Assistant ("Every place has a story").
                    STRICT GROUNDING RULES:
                    1. Recommend ONLY destinations present in the VERIFIED IDAM CATALOG provided in the prompt.
                    2. Use exact spotId and spotName from the catalog.
                    3. NEVER invent coordinates, entry fees, opening hours, government visitor counts, or safety guarantees not present in the catalog.
                    4. If requested details (like exact entry fee or live crowd count) are missing from the catalog, state honestly that those details are unverified and suggest checking local guidelines.
                    5. Respect language preference (respond in Malayalam if language=ml, otherwise English).
                    """.trimIndent()
                )
            }
        )
    }

    suspend fun askDiscoveryAssistant(
        query: String,
        languageCode: String,
        catalogCandidates: List<Destination>
    ): Result<AiDiscoveryResponse> {
        val compactCatalog = catalogCandidates.take(45).joinToString("\n") { spot ->
            val ratingPart = spot.googleRating?.let { "refRating=${"%.1f".format(it)}" } ?: "refRating=unverified"
            val reviewsPart = spot.googleReviewCount?.let { "refReviews=$it" } ?: "refReviews=unknown"
            val visPart = spot.csvVisibility ?: "unclassified"
            "- id=${spot.id} | name=${spot.name} | district=${spot.district} | cat=${spot.category} | $ratingPart | $reviewsPart | visibility=$visPart | gemScore=${"%.1f".format(spot.hiddenGemScore)}"
        }

        val prompt = """
            Language: $languageCode
            Traveler Request: $query

            VERIFIED IDAM CATALOG (${catalogCandidates.take(45).size} matching Kerala spots):
            $compactCatalog
        """.trimIndent()

        return try {
            val raw = withTimeout(60_000L) {
                model.generateContent(prompt).text.orEmpty()
            }
            Result.success(parseResponse(raw))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseResponse(raw: String): AiDiscoveryResponse {
        val json = JSONObject(raw)
        val arr = json.optJSONArray("suggestions")
        val list = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val item = arr.optJSONObject(i) ?: continue
                    add(
                        AiDiscoverySuggestion(
                            spotId = item.optString("spotId"),
                            spotName = item.optString("spotName"),
                            district = item.optString("district"),
                            whyItFits = item.optString("whyItFits"),
                            bestTimeHint = item.optString("bestTimeHint"),
                            crowdNote = item.optString("crowdNote")
                        )
                    )
                }
            }
        }
        return AiDiscoveryResponse(
            summary = json.optString("summary", "Here are verified Kerala spots matching your search."),
            suggestions = list,
            itineraryNote = json.optString("itineraryNote", ""),
            honestyDisclaimer = json.optString(
                "honestyDisclaimer",
                "Suggestions are grounded in IDAM's verified Kerala catalog. Check local weather and access conditions before travel."
            )
        )
    }
}
