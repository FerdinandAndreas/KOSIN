package com.kosin.app.core.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.R
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosUiModel

@Composable
fun KosGridCard(
    kos: KosUiModel,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier,
    targetCampusIds: Set<String> = emptySet(),
    maxCampusRadiusMeters: Int = CampusLocationUtils.PASSIVE_CARD_BADGE_MAX_METERS
) {
    val context = LocalContext.current
    val campusMatch = remember(kos, targetCampusIds, maxCampusRadiusMeters) {
        CampusLocationUtils.findNearestCampusMatch(
            kos = kos,
            targetCampusIds = targetCampusIds,
            maxRadiusMeters = maxCampusRadiusMeters
        )
    }

    // Decode asset bitmap dengan ARGB_8888 dan FilterQuality.High untuk ketajaman kristal (anti-blur)
    val assetBitmap = remember(kos.imageUrl) {
        if (kos.imageUrl.startsWith("file:///android_asset/")) {
            val filename = kos.imageUrl.removePrefix("file:///android_asset/")
            try {
                context.assets.open(filename).use { stream ->
                    val options = BitmapFactory.Options().apply {
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
                }
            } catch (e: Exception) {
                null
            }
        } else {
            null
        }
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 276.dp)
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(24.dp),
                spotColor = Color(0xFF94A3B8)
            )
            .clip(RoundedCornerShape(24.dp))
            .background(Color.White)
            .border(
                width = 1.dp,
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(24.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp)
        ) {
            // 1. Gambar Kos & Badges Overlay (Height 128.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                if (assetBitmap != null) {
                    Image(
                        bitmap = assetBitmap,
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(kos.imageUrl)
                            .crossfade(true)
                            .allowHardware(true)
                            .build(),
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Top-Left Badge (Menghormati primaryBadge termasuk "Baru Terdaftar", "Dekat Kampus", "Harga Bersahabat", "Populer")
                val badgeText = when {
                    !kos.primaryBadge.isNullOrBlank() && kos.primaryBadge in setOf("Baru Terdaftar", "Dekat Kampus", "Harga Bersahabat", "Populer") -> kos.primaryBadge
                    kos.name.contains("Putra Madiun", ignoreCase = true) -> "Dekat Kampus"
                    kos.name.contains("Asri Residence", ignoreCase = true) -> "Dekat Kampus"
                    kos.name.contains("Omah Arunika", ignoreCase = true) -> "Harga Bersahabat"
                    kos.name.contains("Graha Asri", ignoreCase = true) -> "Populer"
                    kos.name.contains("Melati Indah", ignoreCase = true) && (kos.rating >= 4.7f || kos.id.contains("populer") || kos.id.endsWith("-2")) -> "Populer"
                    kos.name.contains("Melati Indah", ignoreCase = true) -> "Harga Bersahabat"
                    kos.rating >= 4.7f -> "Populer"
                    kos.priceIdr <= 600000 -> "Harga Bersahabat"
                    else -> "Baru Terdaftar"
                }

                val (badgeBg, badgeIcon) = when (badgeText) {
                    "Dekat Kampus" -> Color(0xE6059669) to R.drawable.ic_badge_kampus
                    "Harga Bersahabat" -> Color(0xE6F59E0B) to R.drawable.ic_badge_harga
                    "Baru Terdaftar" -> Color(0xE60284C7) to R.drawable.ic_badge_kampus
                    else -> Color(0xE67050F5) to R.drawable.ic_badge_populer
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 7.dp, top = 6.dp)
                        .clip(RoundedCornerShape(9999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        painter = painterResource(id = badgeIcon),
                        contentDescription = badgeText,
                        tint = Color.White,
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = badgeText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        letterSpacing = (-0.2).sp
                    )
                }

                // Top-Right Favorite Button
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 6.dp, top = 6.dp)
                        .size(24.dp)
                        .shadow(elevation = 1.dp, shape = CircleShape)
                        .clip(CircleShape)
                        .background(Color(0xE6FFFFFF))
                        .clickable { onFavoriteToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (kos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Favorit",
                        tint = if (kos.isFavorite) Color(0xFFE11D48) else Color(0xFF475569),
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Bottom-Right Rating Badge
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 6.dp, bottom = 6.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color(0xF2FFFFFF))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_star_rating),
                        contentDescription = "Rating",
                        tint = Color(0xFFF59E0B),
                        modifier = Modifier.size(10.dp)
                    )
                    Text(
                        text = "%.1f".format(kos.rating).replace('.', ','),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 2. Info Detail: Nama Kos
            Text(
                text = kos.name,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0F172A),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(2.dp))

            // 3. Info Detail: Lokasi (Pin + Alamat)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_pin_location),
                    contentDescription = "Lokasi",
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = kos.address,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF94A3B8),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (campusMatch != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFECFDF5))
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = Color(0xFF059669),
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = CampusLocationUtils.formatProximityLabel(campusMatch),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF047857),
                        lineHeight = 12.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // 4. Harga (Rp XXX.XXX / bulan)
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = CurrencyUtils.formatRupiah(kos.priceIdr),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF6C5CE7)
                )
                Text(
                    text = "/ bulan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF94A3B8)
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 5. Divider & Facilities Tags
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Color(0xFFF1F5F9))
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                kos.facilities.take(3).forEach { facility ->
                    CompactFacilityTag(name = facility)
                }
            }
        }
    }
}

@Composable
private fun CompactFacilityTag(name: String) {
    val iconRes: Int? = when {
        name.contains("WiFi", ignoreCase = true) -> R.drawable.ic_facility_wifi
        name.contains("AC", ignoreCase = true) -> R.drawable.ic_facility_ac
        name.contains("Parkir", ignoreCase = true) -> R.drawable.ic_facility_parkir
        else -> null
    }

    val displayName = when {
        name.contains("Kamar Mandi Dalam", ignoreCase = true) -> "Kamar Mandi Dalam"
        name.contains("KM Dalam", ignoreCase = true) -> "KM Dalam"
        else -> name
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFFF1F5F9))
            .padding(horizontal = 5.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (iconRes != null) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(10.dp)
                )
            }
            Text(
                text = displayName,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
