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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.LockClock
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosUiModel

// Warna spesifik Figma Favorit & Detail (Image #3)
private val FigmaPrimaryPurple = Color(0xFF5341CD)
private val FigmaBadgeGradientStart = Color(0xFF8372F3)
private val FigmaBadgeGradientEnd = Color(0xFF5341CD)
private val FigmaGreenPro = Color(0xFF008254)
private val FigmaGreenProText = Color(0xFFE0FFE9)
private val FigmaChipBg = Color(0xFFF1EBFF)
private val FigmaTextTitle = Color(0xFF1B1736)
private val FigmaTextMuted = Color(0xFF787586)
private val FigmaTextChip = Color(0xFF474554)
private val FigmaStarAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KosCard(
    kos: KosUiModel,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val campusMatch = remember(kos) {
        CampusLocationUtils.findNearestCampusMatch(kos)
    }

    // Decode asset jika model mengarah ke file:///android_asset/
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
        } else null
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = 3.dp, shape = RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF1EBFF))
        )
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // 1. Gambar Cover & Badges Overlay (Height 192.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(192.dp)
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(192.dp)
                            .background(Color(0xFFF1EBFF))
                    )
                }

                // Badge di Sudut Kiri Atas (Putra / Putri / Campur)
                val badgeText = when {
                    kos.propertyType.equals("putri", ignoreCase = true) -> "♀ Putri"
                    kos.propertyType.equals("putra", ignoreCase = true) -> "♂ Putra"
                    kos.propertyType.equals("campur", ignoreCase = true) -> "⚤ Campur"
                    !kos.secondaryBadge.isNullOrBlank() -> kos.secondaryBadge
                    !kos.primaryBadge.isNullOrBlank() -> kos.primaryBadge
                    else -> "⚤ Campur"
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(14.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.95f))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = badgeText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = FigmaPrimaryPurple
                    )
                }

                // Tombol Simpan ke Favorit di Sudut Kanan Atas (Figma Image #10)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(14.dp)
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1EBFF))
                        .clickable { onFavoriteToggle() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (kos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                        contentDescription = "Simpan Favorit",
                        tint = if (kos.isFavorite) FigmaPrimaryPurple else FigmaTextTitle,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            // 2. Konten Rincian Informasi Kos
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Baris Nama Kos & Badge Rating
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kos.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = FigmaTextTitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        // Baris Alamat dengan Ikon Pin
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = FigmaTextMuted,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = kos.address,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = FigmaTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (campusMatch != null) {
                            Spacer(modifier = Modifier.height(5.dp))
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFECFDF5))
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.School,
                                    contentDescription = null,
                                    tint = Color(0xFF059669),
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = CampusLocationUtils.formatProximityLabel(
                                        result = campusMatch,
                                        useFullCampusName = true
                                    ),
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF047857),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Badge Rating Bintang
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(FigmaChipBg)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = "Rating",
                                tint = FigmaStarAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "%.1f".format(kos.rating),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = FigmaTextTitle
                            )
                        }
                    }
                }

                // Baris Chips Fasilitas (WiFi, AC, KM Dalam, dll.)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    kos.facilities.take(3).forEach { facility ->
                        FacilityChip(name = facility)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Baris Harga & Tombol Detail (Figma Image #3)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Mulai dari",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = FigmaTextMuted
                        )
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = CurrencyUtils.formatRupiah(kos.priceIdr),
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FigmaPrimaryPurple
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "/bulan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = FigmaTextMuted
                            )
                        }
                    }

                    // Tombol Ungu "Detail" (Figma Image #3)
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .shadow(elevation = 3.dp, shape = RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .background(FigmaPrimaryPurple)
                            .clickable { onClick() }
                            .padding(horizontal = 22.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Detail",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FacilityChip(name: String) {
    val icon: ImageVector = when {
        name.contains("WiFi", ignoreCase = true) -> Icons.Default.Wifi
        name.contains("AC", ignoreCase = true) -> Icons.Default.AcUnit
        name.contains("KM", ignoreCase = true) || name.contains("Mandi", ignoreCase = true) -> Icons.Default.Bathtub
        name.contains("Kasur", ignoreCase = true) || name.contains("Springbed", ignoreCase = true) -> Icons.Default.Bed
        name.contains("Lemari", ignoreCase = true) -> Icons.Default.DoorSliding
        name.contains("24", ignoreCase = true) -> Icons.Default.LockClock
        name.contains("Parkir", ignoreCase = true) -> Icons.Default.DirectionsCar
        else -> Icons.Default.Wifi
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(FigmaChipBg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = FigmaTextChip,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = name,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = FigmaTextChip
            )
        }
    }
}
