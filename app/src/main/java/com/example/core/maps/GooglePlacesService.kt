package com.example.core.maps

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.example.BuildConfig
import com.example.domain.models.Destination
import com.example.domain.models.ExternalPlaceResult
import com.example.domain.models.ResolvedPhoto
import com.example.domain.models.SearchSuggestion
import com.example.domain.models.SearchSuggestionSource
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.maps.MapsInitializer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

data class GeocodedLocation(
    val latitude: Double,
    val longitude: Double,
    val formattedAddress: String
)

object GooglePlacesService {

    private val json = Json { ignoreUnknownKeys = true }
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private data class CachedPhotoEntry(val photo: ResolvedPhoto?)

    // Session-only in-memory caches (Google Places temporary photo URLs are NEVER persisted to disk)
    private val sessionPhotoCache = ConcurrentHashMap<String, CachedPhotoEntry>()
    private val sessionDetailsCache = ConcurrentHashMap<String, ExternalPlaceResult>()

    @Volatile
    private var cachedMapRenderSupport: Boolean? = null

    private fun isPlausibleGoogleApiKey(rawKey: String?): Boolean {
        val key = rawKey?.trim().orEmpty()
        if (key.isBlank() ||
            key == "YOUR_GOOGLE_MAPS_API_KEY" ||
            key == "MY_API_KEY" ||
            key.all { it.isDigit() } ||
            key.any { it.isWhitespace() }
        ) {
            return false
        }
        return key.startsWith("AIza") && key.length >= 30
    }

    fun hasValidMapsApiKey(context: Context? = null): Boolean {
        if (!isPlausibleGoogleApiKey(BuildConfig.MAPS_API_KEY)) {
            return false
        }
        if (context != null) {
            val manifestKey = runCatching {
                val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.getApplicationInfo(
                        context.packageName,
                        PackageManager.ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.getApplicationInfo(
                        context.packageName,
                        PackageManager.GET_META_DATA
                    )
                }
                // Maps SDK uses Bundle.getString("com.google.android.geo.API_KEY"), which returns null
                // if the manifest value is purely numeric (parsed as Int by aapt2) or missing.
                appInfo.metaData?.getString("com.google.android.geo.API_KEY")
            }.getOrNull()
            if (!isPlausibleGoogleApiKey(manifestKey)) {
                return false
            }
        }
        return true
    }

    fun canRenderGoogleMap(context: Context): Boolean {
        cachedMapRenderSupport?.let { return it }
        if (!hasValidMapsApiKey(context)) {
            cachedMapRenderSupport = false
            return false
        }
        val initialized = runCatching {
            MapsInitializer.initialize(context.applicationContext) == ConnectionResult.SUCCESS
        }.getOrDefault(false)
        cachedMapRenderSupport = initialized
        return initialized
    }

    suspend fun autocomplete(
        query: String,
        biasLat: Double = 10.35,
        biasLng: Double = 76.35
    ): List<SearchSuggestion> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (!hasValidMapsApiKey() || trimmed.length < 2) return@withContext emptyList()

        val bodyJson = buildJsonObject {
            put("input", trimmed)
            put("includedRegionCodes", buildJsonArray { add("IN") })
            putJsonObject("locationBias") {
                putJsonObject("circle") {
                    putJsonObject("center") {
                        put("latitude", biasLat)
                        put("longitude", biasLng)
                    }
                    put("radius", 50000.0)
                }
            }
        }.toString()

        val request = Request.Builder()
            .url("https://places.googleapis.com/v1/places:autocomplete")
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()

        val raw = executeWithRetry(request) ?: return@withContext emptyList()
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val suggestions = root["suggestions"]?.jsonArray ?: return@runCatching emptyList()
            suggestions.mapNotNull { el ->
                val pred = el.jsonObject["placePrediction"]?.jsonObject ?: return@mapNotNull null
                val placeId = pred["placeId"]?.jsonPrimitive?.content ?: return@mapNotNull null
                val struct = pred["structuredFormat"]?.jsonObject
                val mainText = struct?.get("mainText")?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: pred["text"]?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: return@mapNotNull null
                val secondaryText = struct?.get("secondaryText")?.jsonObject?.get("text")?.jsonPrimitive?.content
                    ?: "Google Places · India"
                SearchSuggestion(
                    id = "gp_$placeId",
                    title = mainText,
                    subtitle = secondaryText,
                    source = SearchSuggestionSource.GOOGLE_PLACES,
                    googlePlaceId = placeId
                )
            }.take(6)
        }.getOrDefault(emptyList())
    }

    suspend fun searchText(
        query: String,
        biasLat: Double = 10.35,
        biasLng: Double = 76.35
    ): List<ExternalPlaceResult> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (!hasValidMapsApiKey() || trimmed.length < 2) return@withContext emptyList()

        val scopedQuery = if (trimmed.contains("kerala", ignoreCase = true)) trimmed else "$trimmed, Kerala"
        val bodyJson = buildJsonObject {
            put("textQuery", scopedQuery)
            put("maxResultCount", 8)
            put("regionCode", "IN")
            putJsonObject("locationBias") {
                putJsonObject("circle") {
                    putJsonObject("center") {
                        put("latitude", biasLat)
                        put("longitude", biasLng)
                    }
                    put("radius", 50000.0)
                }
            }
        }.toString()

        val fieldMask = "places.id,places.displayName,places.formattedAddress,places.location," +
            "places.types,places.rating,places.userRatingCount,places.editorialSummary," +
            "places.googleMapsUri,places.photos"

        val request = Request.Builder()
            .url("https://places.googleapis.com/v1/places:searchText")
            .header("Content-Type", "application/json")
            .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
            .header("X-Goog-FieldMask", fieldMask)
            .post(bodyJson.toRequestBody(jsonMediaType))
            .build()

        val raw = executeWithRetry(request) ?: return@withContext emptyList()
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val places = root["places"]?.jsonArray ?: return@runCatching emptyList()
            places.mapNotNull { parsePlaceObject(it.jsonObject, resolvePhotoMedia = false) }
                .filter { it.latitude in 7.8..13.2 && it.longitude in 74.3..77.9 }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchPlaceDetails(placeId: String): ExternalPlaceResult? = withContext(Dispatchers.IO) {
        if (!hasValidMapsApiKey() || placeId.isBlank()) return@withContext null
        sessionDetailsCache[placeId]?.let { return@withContext it }

        val cleanId = placeId.removePrefix("places/")
        val fieldMask = "id,displayName,formattedAddress,location,types,rating,userRatingCount," +
            "editorialSummary,regularOpeningHours.weekdayDescriptions,googleMapsUri,photos"

        val request = Request.Builder()
            .url("https://places.googleapis.com/v1/places/$cleanId")
            .header("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY)
            .header("X-Goog-FieldMask", fieldMask)
            .get()
            .build()

        val raw = executeWithRetry(request) ?: return@withContext null
        val parsed = runCatching {
            val obj = json.parseToJsonElement(raw).jsonObject
            parsePlaceObject(obj, resolvePhotoMedia = true)
        }.getOrNull()

        if (parsed != null) {
            sessionDetailsCache[placeId] = parsed
        }
        parsed
    }

    suspend fun geocodeLocation(query: String): GeocodedLocation? = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (!hasValidMapsApiKey() || trimmed.isBlank()) return@withContext null

        val encoded = URLEncoder.encode(trimmed, "UTF-8")
        val url = "https://maps.googleapis.com/maps/api/geocode/json" +
            "?address=$encoded&components=administrative_area:Kerala|country:IN&key=${BuildConfig.MAPS_API_KEY}"
        val request = Request.Builder().url(url).get().build()
        val raw = executeWithRetry(request) ?: return@withContext null
        runCatching {
            val root = json.parseToJsonElement(raw).jsonObject
            val results = root["results"]?.jsonArray ?: return@runCatching null
            val first = results.firstOrNull()?.jsonObject ?: return@runCatching null
            val formatted = first["formatted_address"]?.jsonPrimitive?.content ?: trimmed
            val loc = first["geometry"]?.jsonObject?.get("location")?.jsonObject ?: return@runCatching null
            val lat = loc["lat"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
            val lng = loc["lng"]?.jsonPrimitive?.doubleOrNull ?: return@runCatching null
            GeocodedLocation(lat, lng, formatted)
        }.getOrNull()
    }

    /**
     * Resolves an authentic, landmark-verified photo for a destination without ever substituting
     * generic placeholder stock photos as real destination photography.
     */
    suspend fun fetchVerifiedSpotPhoto(spot: Destination): ResolvedPhoto? = withContext(Dispatchers.IO) {
        if (!spot.customPhotoUri.isNullOrBlank()) {
            return@withContext ResolvedPhoto(
                imageUrl = spot.customPhotoUri,
                attribution = "Community uploaded photo",
                sourceLabel = "IDAM Community"
            )
        }

        sessionPhotoCache[spot.id]?.let { cached ->
            return@withContext cached.photo
        }

        var resolved: ResolvedPhoto? = null

        // 1. Primary source: Google Places API (New) if API key & googlePlaceId are present
        if (hasValidMapsApiKey() && !spot.googlePlaceId.isNullOrBlank()) {
            val details = fetchPlaceDetails(spot.googlePlaceId)
            val photoUrl = details?.photoUrl
            if (!photoUrl.isNullOrBlank()) {
                resolved = ResolvedPhoto(
                    imageUrl = photoUrl,
                    attribution = details.photoAttribution ?: "Google Places photo",
                    sourceLabel = "Google Places"
                )
            }
        }

        // 2. Fallback source: Real Wikimedia / Wikipedia REST summary thumbnail for the landmark
        if (resolved == null) {
            resolved = fetchWikipediaSummaryPhoto(spot.name, spot.district)
        }

        sessionPhotoCache[spot.id] = CachedPhotoEntry(resolved)
        resolved
    }

    private fun fetchWikipediaSummaryPhoto(name: String, district: String): ResolvedPhoto? {
        val candidates = listOf(
            name.replace(' ', '_'),
            "${name.replace(' ', '_')},_${district.replace(' ', '_')}"
        )
        for (title in candidates) {
            val encodedTitle = URLEncoder.encode(title, "UTF-8")
            val request = Request.Builder()
                .url("https://en.wikipedia.org/api/rest_v1/page/summary/$encodedTitle")
                .header("User-Agent", "IDAM-Kerala-Discovery/1.0 (https://idam.kerala.app)")
                .get()
                .build()
            val raw = executeWithRetry(request, maxRetries = 1) ?: continue
            val photo = runCatching {
                val obj = json.parseToJsonElement(raw).jsonObject
                val thumb = obj["thumbnail"]?.jsonObject?.get("source")?.jsonPrimitive?.content
                    ?: obj["originalimage"]?.jsonObject?.get("source")?.jsonPrimitive?.content
                    ?: return@runCatching null
                val extractTitle = obj["title"]?.jsonPrimitive?.content ?: name
                ResolvedPhoto(
                    imageUrl = thumb,
                    attribution = "Wikimedia Commons / Wikipedia · $extractTitle",
                    sourceLabel = "Wikimedia"
                )
            }.getOrNull()
            if (photo != null) return photo
        }
        return null
    }

    private fun parsePlaceObject(obj: JsonObject, resolvePhotoMedia: Boolean): ExternalPlaceResult? {
        val id = obj["id"]?.jsonPrimitive?.content ?: return null
        val displayName = obj["displayName"]?.jsonObject?.get("text")?.jsonPrimitive?.content ?: return null
        val loc = obj["location"]?.jsonObject ?: return null
        val lat = loc["latitude"]?.jsonPrimitive?.doubleOrNull ?: return null
        val lng = loc["longitude"]?.jsonPrimitive?.doubleOrNull ?: return null
        val address = obj["formattedAddress"]?.jsonPrimitive?.content ?: "Kerala, India"
        val rating = obj["rating"]?.jsonPrimitive?.doubleOrNull
        val reviewCount = obj["userRatingCount"]?.jsonPrimitive?.intOrNull
        val summary = obj["editorialSummary"]?.jsonObject?.get("text")?.jsonPrimitive?.content
        val mapsUri = obj["googleMapsUri"]?.jsonPrimitive?.content
        val types = obj["types"]?.jsonArray?.mapNotNull { it.jsonPrimitive.content }.orEmpty()
        val hours = obj["regularOpeningHours"]?.jsonObject
            ?.get("weekdayDescriptions")?.jsonArray
            ?.mapNotNull { it.jsonPrimitive.content }
            .orEmpty()

        var photoUrl: String? = null
        var photoAttr: String? = null
        if (resolvePhotoMedia) {
            val firstPhoto = obj["photos"]?.jsonArray?.firstOrNull()?.jsonObject
            val photoName = firstPhoto?.get("name")?.jsonPrimitive?.content
            val attributions = firstPhoto?.get("authorAttributions")?.jsonArray
                ?.mapNotNull { it.jsonObject["displayName"]?.jsonPrimitive?.content }
                .orEmpty()
            if (!photoName.isNullOrBlank()) {
                photoUrl = resolvePlacePhotoMediaUrl(photoName)
                photoAttr = if (attributions.isNotEmpty()) {
                    "Photo by ${attributions.joinToString(", ")} · Google"
                } else {
                    "Google Places photo"
                }
            }
        }

        return ExternalPlaceResult(
            placeId = id,
            name = displayName,
            formattedAddress = address,
            latitude = lat,
            longitude = lng,
            categoryLabel = mapPlaceTypesToLabel(types),
            rating = rating,
            reviewCount = reviewCount,
            editorialSummary = summary,
            googleMapsUri = mapsUri,
            openingHoursWeekday = hours,
            photoUrl = photoUrl,
            photoAttribution = photoAttr
        )
    }

    private fun resolvePlacePhotoMediaUrl(photoResourceName: String): String? {
        if (!hasValidMapsApiKey()) return null
        val url = "https://places.googleapis.com/v1/$photoResourceName/media" +
            "?maxWidthPx=900&skipHttpRedirect=true&key=${BuildConfig.MAPS_API_KEY}"
        val request = Request.Builder().url(url).get().build()
        val raw = executeWithRetry(request, maxRetries = 1) ?: return null
        return runCatching {
            json.parseToJsonElement(raw).jsonObject["photoUri"]?.jsonPrimitive?.content
        }.getOrNull()
    }

    private fun mapPlaceTypesToLabel(types: List<String>): String = when {
        types.any { it.contains("waterfall") } -> "Waterfalls"
        types.any { it.contains("beach") } -> "Beaches"
        types.any { it.contains("park") || it.contains("national_park") || it.contains("forest") } -> "Forests & Nature"
        types.any { it.contains("hindu_temple") || it.contains("church") || it.contains("mosque") || it.contains("place_of_worship") } -> "Religious Places"
        types.any { it.contains("museum") || it.contains("historical") || it.contains("monument") } -> "Heritage & Landmarks"
        types.any { it.contains("scenic") || it.contains("natural_feature") } -> "Viewpoints"
        else -> "Google Place"
    }

    private fun executeWithRetry(request: Request, maxRetries: Int = 2): String? {
        var attempt = 0
        while (attempt <= maxRetries) {
            try {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        return response.body?.string()
                    }
                    if (response.code != 429 && response.code < 500) {
                        return null
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // Retry transient network exceptions up to maxRetries
            }
            attempt++
            if (attempt <= maxRetries) {
                Thread.sleep(250L * attempt)
            }
        }
        return null
    }
}
