package com.kosin.app.presentation.profile

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.data.model.UserProfile
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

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
    onUpdateAvatar: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var isUploadingAvatar by remember { mutableStateOf(false) }

    // Activity Result Launcher Galeri
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isUploadingAvatar = true
            Toast.makeText(context, "Mengunggah foto profil dari galeri...", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                try {
                    val uploadedUrl = ImageUploadHelper.uploadImage(context, uri)
                    onUpdateAvatar(uploadedUrl)
                    isUploadingAvatar = false
                    Toast.makeText(context, "Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    isUploadingAvatar = false
                    Toast.makeText(context, "Gagal mengunggah foto profil: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Activity Result Launcher Kamera
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            isUploadingAvatar = true
            Toast.makeText(context, "Mengunggah foto dari kamera...", Toast.LENGTH_SHORT).show()
            coroutineScope.launch {
                try {
                    val tempFile = File(context.cacheDir, "avatar_cam_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(tempFile).use { fos ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                    }
                    val fileUri = Uri.fromFile(tempFile)
                    val uploadedUrl = ImageUploadHelper.uploadImage(context, fileUri)
                    onUpdateAvatar(uploadedUrl)
                    isUploadingAvatar = false
                    Toast.makeText(context, "Foto profil dari kamera berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    isUploadingAvatar = false
                    Toast.makeText(context, "Gagal memproses foto kamera: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // Dialog Ubah Foto Profil
    if (showAvatarDialog) {
        AlertDialog(
            onDismissRequest = { showAvatarDialog = false },
            title = { Text("Ubah Foto Profil", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MenuTextTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Pilih Sumber Foto Profil Baru:", fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, color = MenuTextSubtitle)

                    Button(
                        onClick = {
                            showAvatarDialog = false
                            galleryLauncher.launch("image/*")
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MenuPurpleIcon),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Pilih dari Galeri HP", fontFamily = PlusJakartaSansFamily, color = Color.White, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            showAvatarDialog = false
                            cameraLauncher.launch(null)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MenuPurpleIcon)
                    ) {
                        Text("Ambil Foto dari Kamera", fontFamily = PlusJakartaSansFamily, color = MenuPurpleIcon, fontWeight = FontWeight.SemiBold)
                    }

                    if (!profile.avatarUrl.isNullOrBlank()) {
                        TextButton(
                            onClick = {
                                showAvatarDialog = false
                                onUpdateAvatar("")
                                Toast.makeText(context, "Foto profil dihapus", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Hapus Foto Profil", fontFamily = PlusJakartaSansFamily, color = LogoutRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAvatarDialog = false }) {
                    Text("Batal", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = MenuPurpleIcon)
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color.White
        )
    }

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
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color.White, CircleShape)
                                    .clickable { showAvatarDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isUploadingAvatar) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(28.dp),
                                        color = MenuPurpleIcon,
                                        strokeWidth = 3.dp
                                    )
                                } else if (!profile.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = profile.avatarUrl,
                                        contentDescription = "Avatar Pengguna",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Avatar Default",
                                        tint = MenuPurpleIcon,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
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
                                    .clickable { showAvatarDialog = true },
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
                                text = profile.fullName.ifBlank { "Pengguna KOSIN" },
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Email,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = profile.email.ifBlank { "email@kosin.app" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Phone,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = profile.phone.ifBlank { "-" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Banner/Card Beralih ke Mode Pemilik Kos (Figma Image 4)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-30).dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SwitchOwnerPurple)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "Pengelola Kos?",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White
                            )
                            Text(
                                text = "Beralih ke Dashboard Pemilik Kos",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Button(
                        onClick = onNavigateToOwnerMode,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "Kelola",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = SwitchOwnerPurple
                        )
                    }
                }
            }
        }

        // 3. Kelompok Menu Informasi Akun & Hunian
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-14).dp)
            ) {
                ProfileMenuItem(
                    icon = Icons.Default.Person,
                    title = "Informasi Akun",
                    subtitle = "Ubah profil, email, dan kata sandi Anda",
                    onClick = onNavigateToAccountInfo
                )

                HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                ProfileMenuItem(
                    icon = Icons.Default.Home,
                    title = "Kos yang Saya Huni",
                    subtitle = profile.displayOccupancy,
                    onClick = onNavigateToOccupiedKos
                )

                HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                ProfileMenuItem(
                    icon = Icons.Default.Description,
                    title = "Pengajuan & Transaksi",
                    subtitle = "Riwayat sewa dan status pengajuan kos",
                    onClick = onNavigateToInquiries
                )

                HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                ProfileMenuItem(
                    icon = Icons.Default.Notifications,
                    title = "Notifikasi",
                    subtitle = "Atur pengingat dan pemberitahuan kos",
                    onClick = {
                        Toast.makeText(context, "Membuka Pengaturan Notifikasi", Toast.LENGTH_SHORT).show()
                    }
                )

                HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                ProfileMenuItem(
                    icon = Icons.Default.HelpOutline,
                    title = "Bantuan & Dukungan",
                    subtitle = "FAQ, syarat & ketentuan, hubungi kami",
                    onClick = {
                        val intent = Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://wa.me/6287757771142?text=Halo%20Tim%20Dukungan%20KOSIN,%20saya%20butuh%20bantuan.")
                        )
                        context.startActivity(intent)
                    }
                )
            }
        }

        // 4. Tombol Keluar Akun (Figma Image 4)
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showLogoutDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = LogoutBg)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar Akun",
                            tint = LogoutRed,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Keluar dari Akun",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = LogoutRed
                        )
                    }
                }
            }
        }
    }
}

/**
 * Komponen Baris Menu Profil (Figma Image 4)
 */
@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Kontainer Ikon Bulat Ungu
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(MenuPurpleBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MenuPurpleIcon,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MenuTextTitle
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 11.5.sp,
                color = MenuTextSubtitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Detail",
            tint = Color(0xFF94A3B8),
            modifier = Modifier.size(20.dp)
        )
    }
}
