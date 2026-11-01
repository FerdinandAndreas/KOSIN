package com.kosin.app.presentation.profile

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.data.model.UserProfile

// Warna spesifik Figma Profile Pengguna (Image 4)
private val HeaderGradientStart = Color(0xFF7050F5)
private val HeaderGradientEnd = Color(0xFF5341CD)
private val MenuPurpleBg = Color(0xFFF1EBFF)
private val MenuPurpleIcon = Color(0xFF5341CD)
private val MenuTextTitle = Color(0xFF1B1736)
private val MenuTextSubtitle = Color(0xFF6B6785)
private val MenuDividerColor = Color(0xFFF4F0FF)
private val LogoutRed = Color(0xFFDC2626)
private val LogoutBg = Color(0xFFF6F0FF)
private val SwitchOwnerPurple = Color(0xFF5341CD)

@Composable
fun UserProfileScreen(
    profile: UserProfile,
    onLogout: () -> Unit,
    onNavigateToOwnerMode: () -> Unit,
    onNavigateToAccountInfo: () -> Unit = {},
    onNavigateToOccupiedKos: () -> Unit = {},
    onNavigateToInquiries: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showLogoutDialog by remember { mutableStateOf(false) }

    // Dialog Konfirmasi Keluar Akun
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Keluar dari Akun?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MenuTextTitle
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin keluar dari akun KOSIN? Anda dapat masuk kembali kapan saja.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = MenuTextSubtitle
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LogoutRed),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Keluar",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text(
                        text = "Batal",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = MenuPurpleIcon
                    )
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // 1. Header Banner Ungu Gradien (Figma: #7050F5 -> #5731DB)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HeaderGradientStart, HeaderGradientEnd)
                        )
                    )
            ) {
                // Lingkaran aksen latar belakang
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 30.dp, y = 30.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    // Tombol Pengaturan di Pojok Kanan Atas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = onNavigateToAccountInfo,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Pengaturan",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Baris Informasi Profil (Avatar + Nama + Email + No HP)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Avatar dengan Tombol Kamera di Sudut (Figma Image 4)
                        Box(
                            modifier = Modifier.size(80.dp)
                        ) {
                            if (!profile.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = profile.avatarUrl,
                                    contentDescription = "Avatar Pengguna",
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(80.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            }

                            // Badge Edit Kamera di Kanan Bawah
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(MenuPurpleIcon)
                                    .border(2.dp, Color.White, CircleShape)
                                    .shadow(elevation = 2.dp, shape = CircleShape)
                                    .clickable { /* Ubah foto profil */ },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CameraAlt,
                                    contentDescription = "Ubah Foto",
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }

                        // Identitas Pengguna
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.fullName.ifBlank { "Naufal Rizqi" },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.5).sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = profile.email.ifBlank { "naufal.rizqi@gmail.com" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.95f)
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = profile.phone.ifBlank { "0821 3306 4172" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Kontainer Menu Putih Melengkung ke Atas (Overlap)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-20).dp)
                    .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                    .background(Color.White)
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Menu List Section Card (Figma Node: 367:9532)
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 4.dp,
                                shape = RoundedCornerShape(20.dp),
                                spotColor = Color(0x2E1F1B3A)
                            ),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF0EDFC))
                        )
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // 1. Informasi Akun
                            ProfileMenuItemRow(
                                icon = Icons.Default.AccountCircle,
                                title = "Informasi Akun",
                                subtitle = "Ubah nama, email, dan kata sandi",
                                onClick = onNavigateToAccountInfo
                            )

                            HorizontalDivider(
                                color = MenuDividerColor.copy(alpha = 0.7f),
                                thickness = 1.dp
                            )

                            // 2. Kos yang Saya Huni
                            ProfileMenuItemRow(
                                icon = Icons.Default.Home,
                                title = "Kos yang Saya Huni",
                                subtitle = profile.displayOccupancy,
                                onClick = onNavigateToOccupiedKos
                            )

                            HorizontalDivider(
                                color = MenuDividerColor.copy(alpha = 0.7f),
                                thickness = 1.dp
                            )

                            // 3. Riwayat Pengajuan Kos (dengan dot indikator ungu)
                            ProfileMenuItemRow(
                                icon = Icons.Default.Description,
                                title = "Riwayat Pengajuan Kos",
                                subtitle = "Pantau status minat kos Anda",
                                hasIndicatorDot = true,
                                onClick = onNavigateToInquiries
                            )

                            HorizontalDivider(
                                color = MenuDividerColor.copy(alpha = 0.7f),
                                thickness = 1.dp
                            )

                            // 4. Pengaturan Notifikasi & Privasi
                            ProfileMenuItemRow(
                                icon = Icons.Default.Notifications,
                                title = "Pengaturan Notifikasi & Privasi",
                                subtitle = "Atur pesan & pemberitahuan",
                                onClick = { /* Buka notifikasi & privasi */ }
                            )

                            HorizontalDivider(
                                color = MenuDividerColor.copy(alpha = 0.7f),
                                thickness = 1.dp
                            )

                            // 5. Pusat Bantuan & FAQ
                            ProfileMenuItemRow(
                                icon = Icons.Default.HelpOutline,
                                title = "Pusat Bantuan & FAQ",
                                subtitle = "Hubungi CS KOSIN Madiun",
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://wa.me/6287757771142?text=Halo%20Admin%20KOSIN%20Madiun,%20saya%20ingin%20bertanya%20seputar%20aplikasi.")
                                    )
                                    context.startActivity(intent)
                                }
                            )

                            HorizontalDivider(
                                color = MenuDividerColor.copy(alpha = 0.7f),
                                thickness = 1.dp
                            )

                            // 6. Tentang Aplikasi KOSIN
                            ProfileMenuItemRow(
                                icon = Icons.Default.Info,
                                title = "Tentang Aplikasi KOSIN",
                                subtitle = "Versi 1.0.0 Madiun",
                                onClick = { /* Dialog info versi */ }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Tombol 1: Beralih ke Mode Kelola Kos (Ungu Solid - Image 4)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(elevation = 3.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x3D5341CD))
                            .clip(RoundedCornerShape(16.dp))
                            .background(SwitchOwnerPurple)
                            .clickable { onNavigateToOwnerMode() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Beralih ke Mode Kelola Kos",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Tombol 2: Keluar dari Akun (Soft Red / Lavender - Node: 367:9624)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(LogoutBg)
                            .clickable { showLogoutDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "Keluar",
                                tint = LogoutRed,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Keluar dari Akun",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = LogoutRed
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Baris item menu profil dengan ikon bulat, judul, subjudul, dan tanda panah.
 */
@Composable
private fun ProfileMenuItemRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    hasIndicatorDot: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            // Container Icon Lingkaran Ungu Muda
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MenuPurpleBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MenuPurpleIcon,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MenuTextTitle
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = MenuTextSubtitle
                )
            }
        }

        // Sisi Kanan: Dot Indikator + Panah Chevron
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (hasIndicatorDot) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(MenuPurpleIcon)
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF9C97B8),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
