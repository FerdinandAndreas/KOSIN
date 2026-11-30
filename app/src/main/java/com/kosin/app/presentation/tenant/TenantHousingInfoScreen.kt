package com.kosin.app.presentation.tenant

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Shower
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.R
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.WhatsAppHelper
import com.kosin.app.presentation.owner.OwnerViewModel

private val TenantPrimaryPurple = Color(0xFF5B3CEE)
private val TenantBackground = Color(0xFFF8F9FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val ActiveGreenBg = Color(0xFFE8FDF0)
private val ActiveGreenBorder = Color(0xFF86EFAC)
private val ActiveGreenText = Color(0xFF16A34A)

/**
 * Layar Info Hunian untuk Mode Penghuni Kos (Figma High Fidelity)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TenantHousingInfoScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingContext by viewModel.tenantHousingContext.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshTenantData()
    }

    val kosName = housingDetails.kosName.ifBlank { housingContext.kosName }.ifBlank { currentProfile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
    val roomName = housingDetails.roomName.ifBlank { housingContext.roomName }.ifBlank { currentProfile?.currentRoomName.orEmpty() }.ifBlank { "-" }
    val kosAddress = housingDetails.kosAddress.ifBlank { housingContext.kosAddress }.ifBlank { "Alamat hunian kos" }
    val effectiveRentPriceIdr = housingDetails.rentPriceIdr.takeIf { it > 0 } ?: housingContext.rentPriceIdr
    val rentPriceText = if (effectiveRentPriceIdr > 0) CurrencyUtils.formatRupiah(effectiveRentPriceIdr) else "-"
    val rawPhoto = housingDetails.kosImageUrl.ifBlank { housingContext.kosImageUrl }
    val kosPhotoModel = if (rawPhoto.startsWith("http://") || rawPhoto.startsWith("https://") || rawPhoto.startsWith("file:///")) {
        rawPhoto
    } else {
        "file:///android_asset/${rawPhoto.ifBlank { "kos_putra_madiun_jaya.png" }}"
    }
    val ownerName = housingDetails.ownerName.ifBlank { "Pemilik $kosName" }
    val ownerPhone = housingDetails.ownerPhone

    val facilities = housingDetails.facilities
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
        .map { facName ->
            val icon = when {
                facName.contains("wifi", true) || facName.contains("wi-fi", true) -> Icons.Default.Wifi
                facName.contains("mobil", true) -> Icons.Default.DirectionsCar
                facName.contains("parkir", true) -> Icons.Default.TwoWheeler
                facName.contains("ac", true) -> Icons.Default.AcUnit
                facName.contains("mandi", true) || facName.contains("km", true) -> Icons.Default.Shower
                facName.contains("dapur", true) -> Icons.Default.Kitchen
                else -> Icons.Default.Bed
            }
            icon to facName
        }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Top App Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoftLavenderBg)
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Text(
                        text = "Info Hunian",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable {
                            android.widget.Toast.makeText(
                                context,
                                "Semua informasi hunian $kosName ($roomName) tersinkronisasi.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifikasi",
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // 2. Banner Foto Kos Utama dengan Indikator Carousel
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .shadow(elevation = 2.dp, shape = RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = kosPhotoModel,
                    contentDescription = kosName,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )

                // Indikator Carousel di Kiri Bawah
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Dot Aktif
                    Box(
                        modifier = Modifier
                            .size(width = 16.dp, height = 7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(TenantPrimaryPurple)
                    )
                    // Dot Inaktif
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.8f))
                    )
                }
            }
        }

        // 3. Section: Informasi Kos
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionTitle(title = "Informasi Kos")
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Thumbnail Kos
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = kosPhotoModel,
                                contentDescription = kosName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = kosName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = kosAddress,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Nomor Kamar
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Bed,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Nomor Kamar",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = roomName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(28.dp)
                                .background(Color(0xFFEBE8F5))
                        )

                        // Harga Sewa
                        Column(
                            modifier = Modifier
                                .weight(1.2f)
                                .padding(start = 12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ReceiptLong,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Harga Sewa",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    color = TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = rentPriceText,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text(
                                    text = "/ Bulan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    color = Color(0xFF9CA3AF)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Section: Status Hunian
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Checkmark Icon Bulat Ungu
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(TenantPrimaryPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Status Hunian",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            // Badge Hijau Aktif
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(ActiveGreenBg)
                                    .border(1.dp, ActiveGreenBorder, RoundedCornerShape(50))
                                    .padding(horizontal = 8.dp, vertical = 2.5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = ActiveGreenText,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Aktif",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = ActiveGreenText
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Terhubung dengan $roomName",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TenantPrimaryPurple
                        )
                    }
                }
            }
        }

        // 5. Section: Fasilitas Kos
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionTitle(title = "Fasilitas Kos")
            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                facilities.forEach { (icon, name) ->
                    FacilityChip(icon = icon, label = name)
                }
            }
        }

        // 6. Section: Kontak & Informasi Pemilik
        item {
            Spacer(modifier = Modifier.height(16.dp))
            SectionTitle(title = "Kontak & Informasi Pemilik")
            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Avatar Pemilik dengan Lingkaran Border Ungu
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(SoftLavenderBg)
                                .border(2.dp, TenantPrimaryPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "P",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = TenantPrimaryPurple
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pemilik Kos",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = ownerName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Tombol Hubungi via WhatsApp
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDCFCE7))
                            .clickable {
                                WhatsAppHelper.openWhatsApp(
                                    context = context,
                                    phone = ownerPhone,
                                    message = "Halo $ownerName, saya penghuni $roomName di $kosName.",
                                    emptyPhoneMessage = "Nomor WhatsApp pemilik belum tersedia."
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 9.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_whatsapp),
                                contentDescription = "WhatsApp Pemilik",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "WhatsApp",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(TenantPrimaryPurple)
        )
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

@Composable
private fun FacilityChip(
    icon: ImageVector,
    label: String
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(SoftLavenderBg)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TenantPrimaryPurple,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }
    }
}
