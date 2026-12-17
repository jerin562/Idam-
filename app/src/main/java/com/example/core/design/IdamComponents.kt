package com.example.core.design

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.firebase.AuthManager
import com.example.core.firebase.SignInResult
import com.example.core.location.LocationHelper
import com.example.core.location.UserCoordinates
import com.example.data.local.KeralaDistrictCatalog
import com.example.domain.models.Destination
import com.example.domain.models.DistrictInfo
import com.example.domain.models.GuestDataSummary
import kotlinx.coroutines.launch

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.text.style.TextAlign
import com.example.core.maps.DistrictBoundary
import com.example.core.maps.GooglePlacesService
import com.example.core.maps.KeralaDistrictGeoJson
import com.example.domain.models.ResolvedPhoto
import com.example.domain.models.TravelMode

@DrawableRes
fun drawableForPhotoKey(photoKey: String): Int = when (photoKey) {
    "img_kerala_waterfall" -> R.drawable.img_kerala_waterfall
    "img_kerala_backwaters" -> R.drawable.img_kerala_backwaters
    "img_kerala_beach" -> R.drawable.img_kerala_beach
    "img_kerala_heritage" -> R.drawable.img_kerala_heritage
    else -> R.drawable.img_kerala_hero
}

@Composable
fun DestinationPhoto(
    photoKey: String,
    customPhotoUri: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
    spot: Destination? = null,
    resolvedPhotoOverride: ResolvedPhoto? = null,
    showHonestPlaceholderLabel: Boolean = true
) {
    var sessionResolved by remember(spot?.id, resolvedPhotoOverride) {
        mutableStateOf(resolvedPhotoOverride)
    }
    var isLoadingRemote by remember(spot?.id) { mutableStateOf(false) }

    LaunchedEffect(spot?.id, customPhotoUri, resolvedPhotoOverride) {
        if (resolvedPhotoOverride == null && customPhotoUri.isNullOrBlank() && spot != null) {
            isLoadingRemote = true
            sessionResolved = GooglePlacesService.fetchVerifiedSpotPhoto(spot)
            isLoadingRemote = false
        }
    }

    val effectiveUrl = customPhotoUri?.takeIf { it.isNotBlank() } ?: sessionResolved?.imageUrl
    var remoteFailed by remember(effectiveUrl) { mutableStateOf(false) }

    Box(modifier = modifier) {
        if (!effectiveUrl.isNullOrBlank() && !remoteFailed) {
            AsyncImage(
                model = effectiveUrl,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                onError = { remoteFailed = true },
                modifier = Modifier.fillMaxSize()
            )
            val attrText = sessionResolved?.attribution ?: if (!customPhotoUri.isNullOrBlank()) "IDAM Community photo" else null
            if (showHonestPlaceholderLabel && !attrText.isNullOrBlank()) {
                Surface(
                    color = Color.Black.copy(alpha = 0.56f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = attrText,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
        } else {
            Image(
                painter = painterResource(id = drawableForPhotoKey(photoKey)),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                alpha = 0.38f,
                modifier = Modifier
                    .fillMaxSize()
                    .background(IdamForestGreen)
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                IdamForestGreen.copy(alpha = 0.48f),
                                IdamForestGreen.copy(alpha = 0.78f)
                            )
                        )
                    )
            )
            if (isLoadingRemote) {
                CircularProgressIndicator(
                    color = IdamWarmOrange,
                    strokeWidth = 2.dp,
                    modifier = Modifier
                        .size(24.dp)
                        .align(Alignment.Center)
                )
            } else if (showHonestPlaceholderLabel) {
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoCamera,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Verified spot photo pending",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.92f),
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun IdamLogoBadge(size: Dp = 44.dp, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.img_idam_logo),
        contentDescription = "IDAM Logo",
        contentScale = ContentScale.Crop,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
    )
}

@Composable
fun DestinationCard(
    spot: Destination,
    isSaved: Boolean,
    userLocation: UserCoordinates?,
    onClick: () -> Unit,
    onToggleSave: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val lang = LocalLanguageCode.current
    val displayName = if (lang == "ml" && !spot.nameMl.isNullOrBlank()) spot.nameMl else spot.name
    val districtLabel = KeralaDistrictCatalog.translateDistrict(spot.district, lang)
    val categoryLabel = KeralaDistrictCatalog.translateCategory(spot.category, lang)
    val distanceKm = remember(spot.latitude, spot.longitude, userLocation) {
        if (spot.latitude != null && spot.longitude != null && userLocation != null) {
            LocationHelper.haversineKm(userLocation.latitude, userLocation.longitude, spot.latitude, spot.longitude)
        } else null
    }

    Card(
        onClick = onClick,
        modifier = modifier.testTag("destination_card_${spot.id}"),
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (compact) 136.dp else 168.dp)
            ) {
                DestinationPhoto(
                    photoKey = spot.photoKey,
                    customPhotoUri = spot.customPhotoUri,
                    contentDescription = displayName,
                    spot = spot,
                    showHonestPlaceholderLabel = true,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                            )
                        )
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (spot.isHiddenGem) {
                        Surface(
                            color = IdamWarmOrange,
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Text(
                                text = if (lang == "ml") "രഹസ്യ ഇടം" else "Hidden Gem",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF281900),
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (spot.hasCoordinates) {
                        Surface(
                            color = IdamForestGreen.copy(alpha = 0.88f),
                            shape = RoundedCornerShape(99.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (lang == "ml") "മാപ്പ്" else "Mapped",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onToggleSave,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                        .testTag("save_btn_${spot.id}")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.45f),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove bookmark" else "Save destination",
                                tint = if (isSaved) IdamWarmOrange else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (spot.googleRating != null) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    tint = IdamWarmOrange,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "${"%.1f".format(spot.googleRating)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = buildString {
                            append(districtLabel)
                            if (distanceKm != null) append(" · ${"%.0f".format(distanceKm)} km")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun DiscoveryIndicatorsCard(spot: Destination, modifier: Modifier = Modifier) {
    var showExplainDialog by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "IDAM Discovery Indicators",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                IconButton(
                    onClick = { showExplainDialog = true },
                    modifier = Modifier.size(48.dp).testTag("indicators_info_button")
                ) {
                    Icon(Icons.Filled.Info, contentDescription = "How indicators work")
                }
            }

            IndicatorBar("Genuineness & Verification", spot.genuinenessScore, MaterialTheme.colorScheme.primary)
            IndicatorBar("Hidden Gem Potential", spot.hiddenGemScore, IdamWarmOrange)
            IndicatorBar("Reference Popularity", spot.popularityScore, MaterialTheme.colorScheme.secondary)
            IndicatorBar("Exploration Value", spot.explorationValueScore, IdamPrimaryGreen)
        }
    }

    if (showExplainDialog) {
        AlertDialog(
            onDismissRequest = { showExplainDialog = false },
            title = { Text("How IDAM Indicators Work") },
            text = {
                Text(
                    "IDAM keeps four indicators independent:\n\n" +
                        "• Genuineness & Verification: Reflects verified coordinates, source provenance, and moderator review.\n" +
                        "• Hidden Gem Potential: Higher for lesser-known places with positive traveler feedback.\n" +
                        "• Reference Popularity: Derived from public Google review volume and platform engagement—separate from official government counts.\n" +
                        "• Exploration Value: Combines authenticity and offbeat discovery potential."
                )
            },
            confirmButton = {
                TextButton(onClick = { showExplainDialog = false }) { Text("Got it") }
            }
        )
    }
}

@Composable
private fun IndicatorBar(label: String, score: Double, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, style = MaterialTheme.typography.bodySmall)
            Text("${"%.1f".format(score)} / 10", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
        }
        LinearProgressIndicator(
            progress = { (score / 10.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        )
    }
}

@Composable
fun IdamKeralaMapCanvas(
    spots: List<Destination>,
    districts: List<DistrictInfo>,
    selectedSpotId: String?,
    selectedDistrict: String?,
    heatCountsByDistrict: Map<String, Int> = emptyMap(),
    pinDropMode: Boolean = false,
    droppedPinLatLng: Pair<Double, Double>? = null,
    nearbyCenter: Pair<Double, Double>? = null,
    nearbyRadiusKm: Int? = null,
    onSpotTapped: (Destination) -> Unit = {},
    onDistrictTapped: (DistrictInfo) -> Unit = {},
    onPinDropped: (Double, Double) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val boundaries: List<DistrictBoundary> = remember(context) {
        KeralaDistrictGeoJson.loadFromAssets(context)
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val transformState = rememberTransformableState { zoomChange, panChange, _ ->
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        offsetX += panChange.x
        offsetY += panChange.y
    }

    val minLat = 8.15
    val maxLat = 12.88
    val minLng = 74.75
    val maxLng = 77.45

    BoxWithConstraints(
        modifier = modifier
            .clip(MaterialTheme.shapes.large)
            .background(Color(0xFFE4EFE7))
            .transformable(state = transformState)
    ) {
        val mappedSpots = remember(spots) { spots.filter { it.latitude != null && it.longitude != null } }
        val maxHeat = (heatCountsByDistrict.values.maxOrNull() ?: 1).coerceAtLeast(1)

        val bgOcean = Color(0xFFD6E8EB)
        val keralaLand = Color(0xFFEEF3E8)
        val keralaBorder = IdamForestGreen
        val primaryPin = IdamPrimaryGreen
        val gemPin = IdamWarmOrange

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(mappedSpots, districts, boundaries, pinDropMode, scale, offsetX, offsetY) {
                    detectTapGestures { tapOffset ->
                        val w = size.width.toFloat()
                        val h = size.height.toFloat()

                        fun project(lat: Double, lng: Double): Offset {
                            val nx = ((lng - minLng) / (maxLng - minLng)).toFloat()
                            val ny = (1.0 - ((lat - minLat) / (maxLat - minLat))).toFloat()
                            val cx = w / 2f + (nx * w - w / 2f) * scale + offsetX
                            val cy = h / 2f + (ny * h - h / 2f) * scale + offsetY
                            return Offset(cx, cy)
                        }

                        val nx = (((tapOffset.x - offsetX - w / 2f) / scale) + w / 2f) / w
                        val ny = (((tapOffset.y - offsetY - h / 2f) / scale) + h / 2f) / h
                        val tappedLat = (minLat + (1f - ny) * (maxLat - minLat)).coerceIn(8.15, 12.88)
                        val tappedLng = (minLng + nx * (maxLng - minLng)).coerceIn(74.75, 77.45)

                        if (pinDropMode) {
                            onPinDropped(tappedLat.coerceIn(8.2, 12.85), tappedLng.coerceIn(74.8, 77.4))
                            return@detectTapGestures
                        }

                        val hitSpot = mappedSpots.minByOrNull { s ->
                            val p = project(s.latitude!!, s.longitude!!)
                            val dx = p.x - tapOffset.x
                            val dy = p.y - tapOffset.y
                            dx * dx + dy * dy
                        }
                        if (hitSpot != null) {
                            val p = project(hitSpot.latitude!!, hitSpot.longitude!!)
                            val distSq = (p.x - tapOffset.x) * (p.x - tapOffset.x) + (p.y - tapOffset.y) * (p.y - tapOffset.y)
                            if (distSq <= 42f * 42f) {
                                onSpotTapped(hitSpot)
                                return@detectTapGestures
                            }
                        }

                        val geoDistrict = KeralaDistrictGeoJson.findDistrictAt(tappedLat, tappedLng, boundaries)
                        if (geoDistrict != null) {
                            districts.firstOrNull { it.name.equals(geoDistrict.name, ignoreCase = true) }?.let {
                                onDistrictTapped(it)
                                return@detectTapGestures
                            }
                        }

                        val hitDistrict = districts.minByOrNull { d ->
                            val p = project(d.latitude, d.longitude)
                            val dx = p.x - tapOffset.x
                            val dy = p.y - tapOffset.y
                            dx * dx + dy * dy
                        }
                        if (hitDistrict != null) {
                            val p = project(hitDistrict.latitude, hitDistrict.longitude)
                            val distSq = (p.x - tapOffset.x) * (p.x - tapOffset.x) + (p.y - tapOffset.y) * (p.y - tapOffset.y)
                            if (distSq <= 64f * 64f) {
                                onDistrictTapped(hitDistrict)
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            fun project(lat: Double, lng: Double): Offset {
                val nx = ((lng - minLng) / (maxLng - minLng)).toFloat()
                val ny = (1.0 - ((lat - minLat) / (maxLat - minLat))).toFloat()
                val cx = w / 2f + (nx * w - w / 2f) * scale + offsetX
                val cy = h / 2f + (ny * h - h / 2f) * scale + offsetY
                return Offset(cx, cy)
            }

            // Arabian Sea west wash
            drawRect(
                brush = Brush.horizontalGradient(listOf(bgOcean, keralaLand.copy(alpha = 0.6f)))
            )

            // Draw real GeoJSON 14-District Polygons if loaded, else fallback outline
            if (boundaries.isNotEmpty()) {
                for (boundary in boundaries) {
                    val isSelected = selectedDistrict.equals(boundary.name, ignoreCase = true)
                    val heat = heatCountsByDistrict[boundary.name] ?: 0
                    val fillColor = when {
                        isSelected -> gemPin.copy(alpha = 0.28f)
                        heat > 0 -> {
                            val ratio = (heat.toFloat() / maxHeat.toFloat()).coerceIn(0.15f, 1f)
                            gemPin.copy(alpha = 0.12f + ratio * 0.28f)
                        }
                        else -> keralaLand
                    }
                    for (ring in boundary.polygons) {
                        val path = Path()
                        ring.forEachIndexed { idx, pt ->
                            val o = project(pt.latitude, pt.longitude)
                            if (idx == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y)
                        }
                        path.close()
                        drawPath(path, color = fillColor)
                        drawPath(
                            path,
                            color = if (isSelected) gemPin else keralaBorder.copy(alpha = 0.55f),
                            style = Stroke(width = if (isSelected) 2.5.dp.toPx() else 1.2.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
            } else {
                val outline = KeralaDistrictCatalog.keralaOutlineLatLng
                if (outline.isNotEmpty()) {
                    val path = Path()
                    outline.forEachIndexed { idx, (lat, lng) ->
                        val pt = project(lat, lng)
                        if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    path.close()
                    drawPath(path, color = keralaLand)
                    drawPath(
                        path,
                        color = keralaBorder.copy(alpha = 0.55f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Nearby radius ring overlay if active
            if (nearbyCenter != null && nearbyRadiusKm != null) {
                val c = project(nearbyCenter.first, nearbyCenter.second)
                val degLat = nearbyRadiusKm / 111.0
                val edge = project(nearbyCenter.first + degLat, nearbyCenter.second)
                val radiusPx = kotlin.math.abs(c.y - edge.y).coerceAtLeast(16.dp.toPx())
                drawCircle(color = primaryPin.copy(alpha = 0.10f), radius = radiusPx, center = c)
                drawCircle(
                    color = primaryPin.copy(alpha = 0.55f),
                    radius = radiusPx,
                    center = c,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // District centers
            for (d in districts) {
                val center = project(d.latitude, d.longitude)
                val isSelectedDistrict = selectedDistrict.equals(d.name, ignoreCase = true)
                drawCircle(
                    color = if (isSelectedDistrict) gemPin else keralaBorder.copy(alpha = 0.42f),
                    radius = if (isSelectedDistrict) 6.5.dp.toPx() else 3.5.dp.toPx(),
                    center = center
                )
            }

            // Destination markers
            for (s in mappedSpots) {
                val p = project(s.latitude!!, s.longitude!!)
                val isSelected = s.id == selectedSpotId
                val color = when {
                    isSelected -> IdamForestGreen
                    s.isHiddenGem -> gemPin
                    else -> primaryPin
                }
                drawCircle(
                    color = Color.White,
                    radius = if (isSelected) 11.dp.toPx() else 6.5.dp.toPx(),
                    center = p
                )
                drawCircle(
                    color = color,
                    radius = if (isSelected) 8.dp.toPx() else 4.8.dp.toPx(),
                    center = p
                )
            }

            // Dropped pin in Add Destination
            if (droppedPinLatLng != null) {
                val p = project(droppedPinLatLng.first, droppedPinLatLng.second)
                drawCircle(color = Color.White, radius = 12.dp.toPx(), center = p)
                drawCircle(color = IdamErrorRed, radius = 8.dp.toPx(), center = p)
            }
        }

        // Map legend & zoom reset pill
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(99.dp),
                shadowElevation = 2.dp
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(Icons.Filled.Explore, contentDescription = null, modifier = Modifier.size(14.dp), tint = IdamForestGreen)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (pinDropMode) "Tap Kerala map to set coordinates" else "${mappedSpots.size} mapped spots",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (scale > 1.05f || offsetX != 0f || offsetY != 0f) {
            Surface(
                onClick = { scale = 1f; offsetX = 0f; offsetY = 0f },
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                shape = RoundedCornerShape(99.dp),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
            ) {
                Text(
                    "Reset View",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
fun GoogleSignInButton(
    label: String = "Sign in with Google",
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isLoading by remember { mutableStateOf(false) }

    Button(
        onClick = {
            if (!isLoading) {
                isLoading = true
                scope.launch {
                    when (val result = AuthManager.signInWithGoogle(context)) {
                        is SignInResult.Success -> {
                            isLoading = false
                            onAuthSuccess()
                        }
                        SignInResult.Cancelled -> {
                            isLoading = false
                        }
                        is SignInResult.Error -> {
                            isLoading = false
                            onAuthError(result.message)
                        }
                    }
                }
            }
        },
        enabled = !isLoading,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = modifier.height(50.dp).testTag("google_sign_in_button")
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(label, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GuestMigrationDialog(
    summary: GuestDataSummary,
    onMigrate: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Sync Local Saves to Account?") },
        text = {
            Text(
                "You saved ${summary.savedCount} places, ${summary.collectionsCount} collections, and ${summary.tripsCount} trips while browsing as a guest. Would you like to move them into your Google account?"
            )
        },
        confirmButton = {
            Button(onClick = onMigrate, modifier = Modifier.testTag("confirm_guest_migration")) {
                Text("Sync Now")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Keep Local")
            }
        }
    )
}

object ExternalMapsHelper {
    private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

    fun openDirections(
        context: Context,
        lat: Double,
        lng: Double,
        label: String,
        travelMode: TravelMode = TravelMode.DRIVING
    ) {
        // 1. Prefer native Google Maps turn-by-turn navigation when supported & installed
        if (travelMode != TravelMode.TRANSIT) {
            val navUri = Uri.parse("google.navigation:q=$lat,$lng&mode=${travelMode.navMode}")
            val mapsNavIntent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage(GOOGLE_MAPS_PACKAGE)
            }
            if (mapsNavIntent.resolveActivity(context.packageManager) != null) {
                val started = runCatching { context.startActivity(mapsNavIntent) }.isSuccess
                if (started) return
            }
        }

        // 2. HTTPS Google Maps universal directions link (routes inside Maps app if installed, else browser)
        val encodedLabel = Uri.encode(label)
        val dirUrl = "https://www.google.com/maps/dir/?api=1&destination=$lat,$lng($encodedLabel)&travelmode=${travelMode.mapsDirMode}"
        val mapsAppIntent = Intent(Intent.ACTION_VIEW, Uri.parse(dirUrl)).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
        }
        if (mapsAppIntent.resolveActivity(context.packageManager) != null) {
            val started = runCatching { context.startActivity(mapsAppIntent) }.isSuccess
            if (started) return
        }

        // 3. Browser fallback preserving back stack to return cleanly to IDAM
        openUrl(context, dirUrl)
    }

    fun openPlaceOnGoogleMaps(
        context: Context,
        lat: Double,
        lng: Double,
        label: String,
        googlePlaceId: String? = null
    ) {
        val url = if (!googlePlaceId.isNullOrBlank()) {
            "https://www.google.com/maps/search/?api=1&query=$lat,$lng&query_place_id=${Uri.encode(googlePlaceId)}"
        } else {
            "https://www.google.com/maps/search/?api=1&query=$lat,$lng(${Uri.encode(label)})"
        }
        val mapsIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage(GOOGLE_MAPS_PACKAGE)
        }
        if (mapsIntent.resolveActivity(context.packageManager) != null) {
            if (runCatching { context.startActivity(mapsIntent) }.isSuccess) return
        }
        openUrl(context, url)
    }

    fun openUrl(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
    }

    fun shareDestination(context: Context, spot: Destination) {
        val deepLink = "idam://destination/${spot.id}"
        val mapsLink = if (spot.latitude != null && spot.longitude != null) {
            "\nMap: https://maps.google.com/?q=${spot.latitude},${spot.longitude}"
        } else ""
        val shareText = "Discover ${spot.name} (${spot.district}, Kerala) on IDAM — Every place has a story.\n$deepLink$mapsLink"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, "Share ${spot.name}"))
        }
    }
}
