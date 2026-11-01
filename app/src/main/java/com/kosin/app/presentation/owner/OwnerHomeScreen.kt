package com.kosin.app.presentation.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DomainAdd
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import com.kosin.app.presentation.owner.components.OwnerBottomNavBar
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kosin.app.core.components.KosinLogo
import com.kosin.app.core.theme.BadgeAvailableBg
import com.kosin.app.core.theme.BadgeAvailableText
import com.kosin.app.core.theme.KosinBackground
import com.kosin.app.core.theme.KosinBorder
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinSurface
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

/**
 * Model Ringkasan Properti Pemilik Kos
 */
data class OwnerPropertyItem(
    val id: String,
    val name: String,
    val propertyType: String, // putra, putri, campur
    val district: String,
    val address: String,
    val totalRooms: Int,
    val occupiedRooms: Int,
    val availableRooms: Int,
    val priceMonthly: Int,
    val imageUrl: String,
    val isCatalogActive: Boolean = true
)

/**
 * Layar Beranda Pemilik Kos (Owner Portal Dashboard)
 * Diterjemahkan langsung dengan fidelity tinggi dari Figma Node: 356:562
 */
@Composable
fun OwnerHomeScreen(
    onNavigateToSeekerMode: () -> Unit = {},
    onNavigateToAddProperty: () -> Unit = {},
    onNavigateToManageRooms: (String) -> Unit = {},
    onNavigateToProperties: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToNotifications: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: OwnerViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val currentProfile by viewModel.currentProfile.collectAsState()

    // Ambil identitas pemilik dari sesi login aktif
    val ownerName = currentProfile?.fullName?.ifBlank { "Pemilik Kos Madiun" } ?: "Pemilik Kos Madiun"
    val ownerEmail = currentProfile?.email?.ifBlank { "pemilik@kosin.id" } ?: "pemilik@kosin.id"

    // Data properti diambil langsung dari database / pendaftaran pemilik (mulai dari 0 jika baru)
    val myProperties = when (val state = uiState) {
        is OwnerUiState.Success -> state.properties
        else -> emptyList()
    }

    // Statistik dinamis berdasarkan data riil kos pemilik
    val totalProperties = myProperties.size
    val totalRooms = myProperties.sumOf { it.totalRooms }
    val totalAvailable = myProperties.sumOf { it.availableRooms }
    val totalOccupied = myProperties.sumOf { it.occupiedRooms }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = KosinBackground,
        bottomBar = {
            OwnerBottomNavBar(
                selectedIndex = 0,
                onItemSelected = { index ->
                    when (index) {
                        0 -> { /* Beranda aktif */ }
                        1 -> onNavigateToChat()
                        2 -> onNavigateToProperties()
                        3 -> if (myProperties.isNotEmpty()) onNavigateToManageRooms(myProperties.first().id)
                        4 -> onNavigateToSeekerMode()
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(KosinBackground),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            // 1. Header Bar KOSIN MADIUN (Figma: Top Header with logo, notification & profile circle)
            item {
                OwnerTopHeader(
                    onNotificationClick = onNavigateToNotifications,
                    onProfileClick = onNavigateToSeekerMode
                )
            }

            // 2. Owner Profile Card dengan Chip Pemilik & Tombol Switch Mode (Figma 356:562)
            item {
                OwnerProfileCard(
                    ownerName = ownerName,
                    ownerEmail = ownerEmail,
                    onSwitchMode = onNavigateToSeekerMode
                )
            }

            // 3. Banner Utama Ungu: Tambah Kos Baru (Figma 356:562)
            item {
                OwnerAddPropertyBanner(
                    onAddPropertyClick = onNavigateToAddProperty
                )
            }

            // 4. Section: Ringkasan Properti (4 Stat Cards 2x2 Grid)
            item {
                OwnerStatCardsSection(
                    totalProperties = totalProperties,
                    totalRooms = totalRooms,
                    totalAvailable = totalAvailable,
                    totalOccupied = totalOccupied
                )
            }

            // 5. Section Header: Kos Milik Saya
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 22.dp, bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Kos Milik Saya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEDE9FE))
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$totalProperties",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6D28D9)
                            )
                        }
                    }

                    Text(
                        text = "Lihat Semua",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF5B3CEE),
                        modifier = Modifier.clickable { onNavigateToAddProperty() }
                    )
                }
            }

            // 6. List Properti Kos Milik Pemilik (Compact Horizontal Layout sesuai Figma)
            if (myProperties.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = KosinSurface),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEDE9FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = null,
                                    tint = Color(0xFF6C5CE7),
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Belum Ada Kos Terdaftar",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Daftarkan properti kos Anda sekarang untuk mulai menerima calon penghuni di Kota Madiun.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = KosinTextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onNavigateToAddProperty,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B3CEE))
                            ) {
                                Text("+ Daftarkan Kos Perdana", fontFamily = PlusJakartaSansFamily, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                items(myProperties) { property ->
                    OwnerPropertyCompactCard(
                        property = property,
                        onManageClick = { onNavigateToManageRooms(property.id) }
                    )
                }
            }

            // 7. Section: Tips Pengelola Kos (Lavender Card dengan 2 Tombol Aksi)
            item {
                OwnerTipsCard()
            }
        }
    }
}

// ============================================================================
// SUB-KOMPONEN TAMPILAN SESUAI FIGMA NODE 356:562
// ============================================================================

/**
 * 1. Top Header Bar: Logo Kosin Madiun, Notification Bell & Profile Circle
 */
@Composable
private fun OwnerTopHeader(
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(KosinSurface)
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            KosinLogo(size = 38.dp)
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = "KOSIN MADIUN",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = KosinTextPrimary,
                    letterSpacing = (-0.3).sp
                )
                Text(
                    text = "Cari Kos dan Kelola Properti",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = KosinTextSecondary
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Tombol Notifikasi (Circle Icon Outline)
            IconButton(
                onClick = onNotificationClick,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, KosinBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Notifications,
                    contentDescription = "Pemberitahuan",
                    tint = Color(0xFF5B3CEE),
                    modifier = Modifier.size(20.dp)
                )
            }

            // Avatar Pengguna (Solid Purple Circle with Person Icon)
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF5B3CEE))
                    .clickable { onProfileClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = "Profil Pengelola",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * 2. Owner Profile Card: Avatar Lingkaran, Nama + Verified Badge, Chip Pemilik & Tombol Switch
 */
@Composable
private fun OwnerProfileCard(
    ownerName: String,
    ownerEmail: String,
    onSwitchMode: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = KosinSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar Placeholder Lingkaran dengan border ungu halus
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF3E8FF))
                    .border(1.5.dp, Color(0xFF6C5CE7), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = ownerName,
                    tint = Color(0xFF6C5CE7),
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ownerName,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = KosinTextPrimary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = "Terverifikasi",
                        tint = Color(0xFF10B981), // Emerald Green
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Chip Badge Pemilik (Dot + Teks)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFF3E8FF))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF7C3AED))
                            )
                            Text(
                                text = "Pemilik",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = ownerEmail,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = KosinTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Tombol Switch Role (Panah Bolak-balik Sesuai Figma)
            IconButton(
                onClick = onSwitchMode,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF8F9FD))
                    .border(1.dp, KosinBorder, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "Beralih Mode",
                    tint = Color(0xFF4B5563),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

/**
 * 3. Banner Utama Ungu: Tambah Kos Baru (Figma 356:562)
 */
@Composable
private fun OwnerAddPropertyBanner(
    onAddPropertyClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp)
            .shadow(elevation = 8.dp, shape = RoundedCornerShape(22.dp), spotColor = Color(0x385433EB)),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFF6C47FF), Color(0xFF502FE7))
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // Icon Box
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.DomainAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tambah Kos Baru",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Daftarkan properti kos Anda untuk mulai menerima calon penghuni dengan aman dan mudah.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tombol Putih Daftarkan Kos Anda
                Button(
                    onClick = onAddPropertyClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF5B3CEE)
                    ),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AddCircleOutline,
                        contentDescription = null,
                        tint = Color(0xFF5B3CEE),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Daftarkan Kos Anda",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5B3CEE)
                    )
                }
            }
        }
    }
}

/**
 * 4. Section: Ringkasan Properti (2x2 Grid of Stat Cards Sesuai Figma)
 */
@Composable
private fun OwnerStatCardsSection(
    totalProperties: Int,
    totalRooms: Int,
    totalAvailable: Int,
    totalOccupied: Int
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 18.dp)
    ) {
        Text(
            text = "Ringkasan Properti",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = KosinTextPrimary,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        // Baris 1: Total Kos & Total Kamar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 1: Total Kos
            OwnerStatCard(
                title = "Total Kos",
                value = "$totalProperties",
                unit = "Properti",
                icon = Icons.Default.Apartment,
                iconBg = Color(0xFFEDE9FE),
                iconTint = Color(0xFF6C5CE7),
                modifier = Modifier.weight(1f)
            )

            // Card 2: Total Kamar
            OwnerStatCard(
                title = "Total Kamar",
                value = "$totalRooms",
                unit = "Kamar",
                icon = Icons.Default.DoorFront,
                iconBg = Color(0xFFEDE9FE),
                iconTint = Color(0xFF6C5CE7),
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Baris 2: Kamar Tersedia & Kamar Terisi
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Card 3: Kamar Tersedia
            OwnerStatCard(
                title = "Kamar Tersedia",
                value = "$totalAvailable",
                unit = "Kosong",
                icon = Icons.Default.CheckCircle,
                iconBg = Color(0xFFDCFCE7),
                iconTint = Color(0xFF16A34A),
                badgeText = "Tersedia",
                badgeBg = Color(0xFFDCFCE7),
                badgeTextColor = Color(0xFF16A34A),
                modifier = Modifier.weight(1f)
            )

            // Card 4: Kamar Terisi
            OwnerStatCard(
                title = "Kamar Terisi",
                value = "$totalOccupied",
                unit = "Huni",
                icon = Icons.Default.People,
                iconBg = Color(0xFFEDE9FE),
                iconTint = Color(0xFF7C3AED),
                badgeText = "Terisi",
                badgeBg = Color(0xFFEDE9FE),
                badgeTextColor = Color(0xFF7C3AED),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun OwnerStatCard(
    title: String,
    value: String,
    unit: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    badgeText: String? = null,
    badgeBg: Color = Color.Transparent,
    badgeTextColor: Color = Color.Transparent,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = KosinSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = KosinTextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = value,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = KosinTextPrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = unit,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = KosinTextSecondary,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                if (badgeText != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(badgeBg)
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = badgeText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = badgeTextColor
                        )
                    }
                }
            }
        }
    }
}

/**
 * 5. Kartu Properti Pemilik Kos (Compact Card Sesuai Figma)
 */
@Composable
private fun OwnerPropertyCompactCard(
    property: OwnerPropertyItem,
    onManageClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = KosinSurface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Bagian Atas: Gambar Thumbnail & Rincian Kos
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                // Gambar Kos dengan badge Putra/Putri di atasnya
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(RoundedCornerShape(14.dp))
                ) {
                    AsyncImage(
                        model = property.imageUrl,
                        contentDescription = property.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Badge Tipe Kos (Overlay di pojok kiri atas foto)
                    val labelType = when (property.propertyType.lowercase()) {
                        "putra" -> "Putra"
                        "putri" -> "Putri"
                        else -> "Campur"
                    }
                    Box(
                        modifier = Modifier
                            .padding(6.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color.White.copy(alpha = 0.92f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = labelType,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1F1B3A)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Detail Teks Properti
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = property.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )

                        Spacer(modifier = Modifier.width(4.dp))

                        // Badge "Aktif"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(BadgeAvailableBg)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "Aktif",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = BadgeAvailableText
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(3.dp))

                    // Baris Alamat
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = property.address,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = KosinTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Baris Kamar: 8 Kamar • 4 Tersedia
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Bed,
                            contentDescription = null,
                            tint = Color(0xFF6B7280),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${property.totalRooms} Kamar",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = KosinTextSecondary
                        )

                        Text(
                            text = "  •  ",
                            color = Color(0xFF9CA3AF),
                            fontSize = 10.sp
                        )

                        Icon(
                            imageVector = Icons.Default.MeetingRoom,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "${property.availableRooms} Tersedia",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bagian Bawah: Harga Mulai dari & Tombol Kelola
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Mulai dari",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        color = KosinTextSecondary
                    )
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = CurrencyUtils.formatRupiah(property.priceMonthly),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF5B3CEE)
                        )
                        Text(
                            text = "/bulan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = KosinTextSecondary,
                            modifier = Modifier.padding(bottom = 1.dp)
                        )
                    }
                }

                // Tombol Kelola (Pill Solid Ungu dengan Icon Sliders)
                Button(
                    onClick = onManageClick,
                    modifier = Modifier.height(36.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF5B3CEE),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Tune,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Kelola",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * 6. Section: Tips Pengelola Kos (Lavender Card dengan 2 Tombol Aksi Sesuai Figma)
 */
@Composable
private fun OwnerTipsCard() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .padding(top = 16.dp, bottom = 12.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F3FE)),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFEDE7FE))
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEDE6FE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = Color(0xFF6C47FF),
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Tips Pengelola Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = KosinTextPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Perbarui status kamar dan tagihan sewa tepat waktu agar reputasi kos Anda tetap tinggi di pencarian mahasiswa dan pekerja area Madiun.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = Color(0xFF6B6785),
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 2 Tombol Putih Pil: Kelola Tagihan & Chat Penghuni
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { /* Buka Tagihan */ },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5DEFE)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ReceiptLong,
                        contentDescription = null,
                        tint = Color(0xFF6C47FF),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Kelola Tagihan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1B3A)
                    )
                }

                OutlinedButton(
                    onClick = { /* Buka Chat */ },
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5DEFE)),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Chat,
                        contentDescription = null,
                        tint = Color(0xFF6C47FF),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = "Chat Penghuni",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1F1B3A)
                    )
                }
            }
        }
    }
}

