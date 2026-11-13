package com.kosin.app.presentation.tenant

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.OwnerViewModel

private val TenantPrimaryPurple = Color(0xFF5B3CEE)
private val TenantBackground = Color(0xFFF9F8FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val OccupiedKosCardBg = Color(0xFFF4F0FD)
private val OccupiedKosBorder = Color(0xFFE2D9FA)
private val LogoutRed = Color(0xFFDC2626)

/**
 * Layar Profil Saya untuk Mode Penghuni Kos (Kos yang Dihuni)
 * Berdasarkan desain Figma High Fidelity (Image #3)
 */
@Composable
fun TenantProfileScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onLogoutSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()

    // Data tampilan profil penghuni dengan default sesuai desain Image #3
    val tenantName = currentProfile?.fullName?.ifBlank { "Kuswanto Hadi" } ?: "Kuswanto Hadi"
    val tenantPhone = currentProfile?.phone?.ifBlank { "0812 3456 7890" } ?: "0812 3456 7890"
    val tenantEmail = currentProfile?.email?.ifBlank { "kuswantohadi@gmail.com" } ?: "kuswantohadi@gmail.com"
    val kosName = currentProfile?.currentKosName?.ifBlank { "Kos Putra Mandiri" } ?: "Kos Putra Mandiri"
    val roomName = currentProfile?.currentRoomName?.ifBlank { "Kamar 01" } ?: "Kamar 01"
    val kosAddress = "Jl. Anggrek No. 12, Madiun"
    val kosPhotoAsset = "kos_putra_madiun_jaya.png"

    var showLogoutDialog by remember { mutableStateOf(false) }

    // Dialog Konfirmasi Keluar dari Akun
    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Keluar dari Akun?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin keluar dari akun KOSIN? Anda dapat masuk kembali kapan saja.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = TextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutSuccess()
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
                        color = TenantPrimaryPurple
                    )
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color.White
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // 1. Top Bar: Tombol Kembali Bulat + Judul "Profil Saya" + Ikon Lonceng
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Tombol Kembali Bulat
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE9FE).copy(alpha = 0.7f))
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Profil Saya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Kelola informasi Akun Anda.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }

                // Ikon Lonceng Notifikasi di Kanan Atas
                IconButton(
                    onClick = {
                        Toast.makeText(context, "Membuka notifikasi penghuni", Toast.LENGTH_SHORT).show()
                    },
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifikasi",
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. Card Profil Pengguna (Avatar Ilustrasi + Data Diri)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Kontainer Avatar dengan Tombol Kamera di Sudut
                    Box(modifier = Modifier.size(92.dp)) {
                        Box(
                            modifier = Modifier
                                .size(92.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color(0xFFE8E5FD), Color(0xFFDDD6FE))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentProfile?.avatarUrl,
                                    contentDescription = tenantName,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                // Ilustrasi Karakter Penghuni (Anak muda berhoodie ungu sesuai Image #3)
                                TenantAvatarCharacter(modifier = Modifier.fillMaxSize())
                            }
                        }

                        // Badge Kamera Bulat Ungu
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(TenantPrimaryPurple)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable {
                                    Toast.makeText(context, "Ubah foto profil", Toast.LENGTH_SHORT).show()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Ubah Foto",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    // Detail Identitas Penghuni
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tenantName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            letterSpacing = (-0.3).sp
                        )

                        Spacer(modifier = Modifier.height(5.dp))

                        // Badge Ungu Muda "Penghuni Kos"
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SoftLavenderBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Penghuni Kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TenantPrimaryPurple
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(9.dp))
                        HorizontalDivider(color = Color(0xFFF1EEFC), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(8.dp))

                        // Nomor Telepon
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Phone,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tenantPhone,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = TextDark
                            )
                        }

                        Spacer(modifier = Modifier.height(5.dp))

                        // Email
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Email,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = tenantEmail,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 3. Card "Kos yang dihuni"
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1422185C)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = OccupiedKosCardBg),
                border = BorderStroke(1.dp, OccupiedKosBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Foto Kos
                    Box(
                        modifier = Modifier
                            .size(68.dp)
                            .clip(RoundedCornerShape(14.dp))
                    ) {
                        AsyncImage(
                            model = "file:///android_asset/$kosPhotoAsset",
                            contentDescription = kosName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Keterangan Kos
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kos yang dihuni",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = kosName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = kosAddress,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Pembatas Vertikal Halus
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(38.dp)
                            .background(Color(0xFFDDD5F7))
                    )
                    Spacer(modifier = Modifier.width(10.dp))

                    // Nomor Kamar
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = "No. Kamar",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = roomName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }
                }
            }
        }

        // 4. Bagian "Pengaturan Akun"
        item {
            Spacer(modifier = Modifier.height(22.dp))

            // Header Bagian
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
                    text = "Pengaturan Akun",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Item Menu Pengaturan Akun
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TenantProfileMenuItem(
                    icon = Icons.Default.Person,
                    title = "Ubah Informasi Akun",
                    subtitle = "Perbarui nama,nomor HP, atau email Anda",
                    onClick = {
                        Toast.makeText(context, "Ubah Informasi Akun", Toast.LENGTH_SHORT).show()
                    }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Lock,
                    title = "Ubah Kata Sandi",
                    subtitle = "Ganti kata sandi akun Anda",
                    onClick = {
                        Toast.makeText(context, "Ubah Kata Sandi", Toast.LENGTH_SHORT).show()
                    }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Notifications,
                    title = "Pengaturan Notifikasi",
                    subtitle = "Atur notifikasi pembayaran dan informasi",
                    onClick = {
                        Toast.makeText(context, "Pengaturan Notifikasi", Toast.LENGTH_SHORT).show()
                    }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Shield,
                    title = "Ubah Informasi Akun",
                    subtitle = "Kelola keamanan dan perangkat login",
                    onClick = {
                        Toast.makeText(context, "Keamanan dan Perangkat", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 5. Bagian "Tentang Aplikasi"
        item {
            Spacer(modifier = Modifier.height(20.dp))

            // Header Bagian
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
                    text = "Tentang Aplikasi",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Menu Tentang Aplikasi
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                TenantProfileMenuItem(
                    icon = Icons.Default.Info,
                    title = "Ubah Informasi Akun",
                    subtitle = "Kelola keamanan dan perangkat login",
                    onClick = {
                        Toast.makeText(context, "Tentang Aplikasi KOSIN Madiun v1.0.0", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }

        // 6. Tombol "Keluar Akun" Outlined
        item {
            Spacer(modifier = Modifier.height(26.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                OutlinedButton(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                    border = BorderStroke(1.5.dp, TenantPrimaryPurple)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar Akun",
                            tint = LogoutRed,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Keluar Akun",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                    }
                }
            }
        }
    }
}

/**
 * Komponen Baris Menu Profil dengan Ikon Bulat Lavender, Judul, Subjudul, dan Panah Chevron
 */
@Composable
private fun TenantProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = Color(0x14201658)
            ),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, CardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Container Ikon Bulat Ungu Muda
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(SoftLavenderBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = TenantPrimaryPurple,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detail",
                tint = Color(0xFF6B6785),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Karakter Avatar Penghuni (Anak muda berhoodie ungu yang ramah)
 * Dibuat secara presisi sesuai dengan representasi grafis di Image #3
 */
@Composable
private fun TenantAvatarCharacter(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height

        // 1. Badan / Hoodie Ungu
        val hoodieColor = Color(0xFF6C5CE7)
        val hoodieShadow = Color(0xFF5641D8)
        drawCircle(
            color = hoodieColor,
            radius = width * 0.44f,
            center = Offset(width * 0.5f, height * 0.95f)
        )

        // Kerah Hoodie
        drawCircle(
            color = hoodieShadow,
            radius = width * 0.22f,
            center = Offset(width * 0.5f, height * 0.76f)
        )

        // Tali Putih Hoodie
        drawLine(
            color = Color.White,
            start = Offset(width * 0.43f, height * 0.72f),
            end = Offset(width * 0.43f, height * 0.86f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White,
            start = Offset(width * 0.57f, height * 0.72f),
            end = Offset(width * 0.57f, height * 0.86f),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 2. Leher & Wajah
        val skinColor = Color(0xFFFDD5B7)
        val hairColor = Color(0xFF5D4037)

        // Leher
        drawRect(
            color = skinColor,
            topLeft = Offset(width * 0.42f, height * 0.55f),
            size = Size(width * 0.16f, height * 0.16f)
        )

        // Telinga
        drawCircle(
            color = skinColor,
            radius = width * 0.07f,
            center = Offset(width * 0.27f, height * 0.47f)
        )
        drawCircle(
            color = skinColor,
            radius = width * 0.07f,
            center = Offset(width * 0.73f, height * 0.47f)
        )

        // Wajah Oval
        drawOval(
            color = skinColor,
            topLeft = Offset(width * 0.28f, height * 0.28f),
            size = Size(width * 0.44f, height * 0.42f)
        )

        // Rambut
        drawArc(
            color = hairColor,
            startAngle = 170f,
            sweepAngle = 200f,
            useCenter = true,
            topLeft = Offset(width * 0.25f, height * 0.18f),
            size = Size(width * 0.50f, height * 0.35f)
        )

        // Poni Rambut Halus
        drawOval(
            color = hairColor,
            topLeft = Offset(width * 0.32f, height * 0.23f),
            size = Size(width * 0.36f, height * 0.16f)
        )

        // Alis
        drawLine(
            color = hairColor,
            start = Offset(width * 0.37f, height * 0.42f),
            end = Offset(width * 0.44f, height * 0.41f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = hairColor,
            start = Offset(width * 0.56f, height * 0.41f),
            end = Offset(width * 0.63f, height * 0.42f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Mata Cokelat Gelap
        drawCircle(
            color = Color(0xFF2D1E17),
            radius = width * 0.032f,
            center = Offset(width * 0.41f, height * 0.46f)
        )
        drawCircle(
            color = Color(0xFF2D1E17),
            radius = width * 0.032f,
            center = Offset(width * 0.59f, height * 0.46f)
        )

        // Kilau Mata Putih
        drawCircle(
            color = Color.White,
            radius = width * 0.01f,
            center = Offset(width * 0.418f, height * 0.452f)
        )
        drawCircle(
            color = Color.White,
            radius = width * 0.01f,
            center = Offset(width * 0.598f, height * 0.452f)
        )

        // Hidung
        drawLine(
            color = Color(0xFFE2A882),
            start = Offset(width * 0.5f, height * 0.49f),
            end = Offset(width * 0.5f, height * 0.52f),
            strokeWidth = 1.5.dp.toPx(),
            cap = StrokeCap.Round
        )

        // Senyum Ramah
        drawArc(
            color = Color(0xFFC2410C),
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(width * 0.43f, height * 0.53f),
            size = Size(width * 0.14f, height * 0.07f),
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}
