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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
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
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.kosin.app.core.util.WhatsAppHelper
import com.kosin.app.data.model.UserProfile
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

// Warna spesifik Figma Profile Pengguna
private val HeaderGradientStart = Color(0xFF5B3CEE)
private val HeaderGradientEnd = Color(0xFF6B45F3)
private val MenuPurpleBg = Color(0xFFEDE9FE)
private val MenuPurpleIcon = Color(0xFF5B3CEE)
private val MenuTextTitle = Color(0xFF1B1736)
private val MenuTextSubtitle = Color(0xFF6B6785)
private val MenuDividerColor = Color(0xFFF4F0FF)
private val LogoutRed = Color(0xFFDC2626)
private val LogoutBg = Color(0xFFFDF2F2)
private val SwitchOwnerPurple = Color(0xFF5B3CEE)
private val CardBorderColor = Color(0xFFF0ECFD)

@Composable
fun UserProfileScreen(
    profile: UserProfile,
    onLogout: () -> Unit,
    onNavigateToOwnerMode: () -> Unit,
    onNavigateToAccountInfo: () -> Unit = {},
    onNavigateToOccupiedKos: () -> Unit = {},
    onNavigateToInquiries: () -> Unit = {},
    onUpdateAvatar: (String) -> Unit = {},
    onChangePassword: (oldPwd: String, newPwd: String, onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit = { _, _, _, onErr ->
        onErr("Fitur ubah kata sandi belum tersedia.")
    },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showAccountInfoDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showNotifSettingsDialog by remember { mutableStateOf(false) }
    var showAboutAppDialog by remember { mutableStateOf(false) }
    var notifInquiryEnabled by rememberSaveable { mutableStateOf(true) }
    var notifPromoEnabled by rememberSaveable { mutableStateOf(false) }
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
                    try {
                        FileOutputStream(tempFile).use { fos ->
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
                        }
                        val fileUri = Uri.fromFile(tempFile)
                        val uploadedUrl = ImageUploadHelper.uploadImage(context, fileUri)
                        onUpdateAvatar(uploadedUrl)
                        isUploadingAvatar = false
                        Toast.makeText(context, "Foto profil dari kamera berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    } finally {
                        tempFile.delete()
                    }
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

    if (showAccountInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAccountInfoDialog = false },
            title = {
                Text(
                    text = "Informasi Akun",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MenuTextTitle
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Nama: ${profile.fullName.ifBlank { "-" }}", fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, color = MenuTextTitle)
                    Text("Email: ${profile.email.ifBlank { "-" }}", fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, color = MenuTextTitle)
                    Text("No. WhatsApp/HP: ${profile.phone.ifBlank { "-" }}", fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, color = MenuTextTitle)
                    Text("Jenis Kelamin: ${profile.gender.ifBlank { "-" }}", fontFamily = PlusJakartaSansFamily, fontSize = 13.sp, color = MenuTextTitle)
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = {
                            showAccountInfoDialog = false
                            showChangePasswordDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MenuPurpleIcon)
                    ) {
                        Text("Ubah Kata Sandi", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = MenuPurpleIcon)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccountInfoDialog = false }) {
                    Text("Tutup", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = MenuPurpleIcon)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    if (showChangePasswordDialog) {
        var oldPwd by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirmPwd by remember { mutableStateOf("") }
        var isSubmittingPwd by remember { mutableStateOf(false) }
        var pwdError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { if (!isSubmittingPwd) showChangePasswordDialog = false },
            title = {
                Text("Ubah Kata Sandi", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MenuTextTitle)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = oldPwd,
                        onValueChange = { oldPwd = it; pwdError = null },
                        label = { Text("Kata Sandi Lama") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPwd,
                        onValueChange = { newPwd = it; pwdError = null },
                        label = { Text("Kata Sandi Baru (min. 8 karakter + simbol)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = confirmPwd,
                        onValueChange = { confirmPwd = it; pwdError = null },
                        label = { Text("Konfirmasi Kata Sandi Baru") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!pwdError.isNullOrBlank()) {
                        Text(pwdError.orEmpty(), fontFamily = PlusJakartaSansFamily, fontSize = 12.sp, color = LogoutRed)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSubmittingPwd,
                    onClick = {
                        if (newPwd != confirmPwd) {
                            pwdError = "Konfirmasi kata sandi tidak cocok."
                        } else {
                            isSubmittingPwd = true
                            pwdError = null
                            onChangePassword(
                                oldPwd,
                                newPwd,
                                {
                                    isSubmittingPwd = false
                                    showChangePasswordDialog = false
                                    Toast.makeText(context, "Kata sandi berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                                },
                                { err ->
                                    isSubmittingPwd = false
                                    pwdError = err
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchOwnerPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(if (isSubmittingPwd) "Menyimpan..." else "Simpan", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(enabled = !isSubmittingPwd, onClick = { showChangePasswordDialog = false }) {
                    Text("Batal", fontFamily = PlusJakartaSansFamily, color = MenuPurpleIcon)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    if (showNotifSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showNotifSettingsDialog = false },
            title = {
                Text(
                    "Pengaturan Notifikasi & Privasi",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = MenuTextTitle
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Status Pengajuan Kos", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MenuTextTitle)
                            Text("Tampilkan info perubahan status minat sewa.", fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = MenuTextSubtitle)
                        }
                        Switch(
                            checked = notifInquiryEnabled,
                            onCheckedChange = { notifInquiryEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SwitchOwnerPurple)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Info Ketersediaan Kamar", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = MenuTextTitle)
                            Text("Pengingat pembaruan kos favorit & promo.", fontFamily = PlusJakartaSansFamily, fontSize = 11.5.sp, color = MenuTextSubtitle)
                        }
                        Switch(
                            checked = notifPromoEnabled,
                            onCheckedChange = { notifPromoEnabled = it },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SwitchOwnerPurple)
                        )
                    }
                    Text(
                        "Data pribadi Anda dilindungi enkripsi AES-256-GCM Android Keystore & koneksi HTTPS.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = MenuTextSubtitle
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showNotifSettingsDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchOwnerPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Simpan", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    if (showAboutAppDialog) {
        AlertDialog(
            onDismissRequest = { showAboutAppDialog = false },
            title = {
                Text("Tentang KOSIN Madiun", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MenuTextTitle)
            },
            text = {
                Text(
                    "Versi Aplikasi: 1.0.0\nPlatform pencari kos, manajemen penghuni, dan pengelola properti di Kota & Kabupaten Madiun.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = MenuTextSubtitle
                )
            },
            confirmButton = {
                Button(
                    onClick = { showAboutAppDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchOwnerPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text("Tutup", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = Color.White)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FE)),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Header Banner Ungu Gradien
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(198.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(HeaderGradientStart, HeaderGradientEnd)
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    // Tombol Pengaturan di Pojok Kanan Atas
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        IconButton(
                            onClick = {
                                onNavigateToAccountInfo()
                                showAccountInfoDialog = true
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = "Pengaturan",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Baris Informasi Profil (Avatar + Nama + Email + No HP)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Avatar dengan Tombol Kamera di Sudut
                        Box(
                            modifier = Modifier.size(78.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(78.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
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
                                        contentDescription = "Avatar Pengguna",
                                        tint = MenuPurpleIcon.copy(alpha = 0.7f),
                                        modifier = Modifier.size(40.dp)
                                    )
                                }
                            }

                            // Badge Edit Kamera di Kanan Bawah
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(SwitchOwnerPurple)
                                    .border(1.5.dp, Color.White, CircleShape)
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
                                fontSize = 19.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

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
                                    text = profile.email.ifBlank { "-" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(3.dp))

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
                                    text = profile.phone.ifBlank { "-" },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Kartu Putih Menu Utama Profil (Persis Sesuai Gambar)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-24).dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    ProfileMenuItem(
                        icon = Icons.Outlined.AccountCircle,
                        title = "Informasi Akun",
                        subtitle = "Lihat detail akun & ubah kata sandi",
                        onClick = {
                            onNavigateToAccountInfo()
                            showAccountInfoDialog = true
                        }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Home,
                        title = "Kos yang Saya Huni",
                        subtitle = if (!profile.currentKosName.isNullOrBlank() && !profile.currentRoomName.isNullOrBlank()) {
                            "${profile.currentKosName} ${profile.currentRoomName}"
                        } else if (!profile.currentKosName.isNullOrBlank()) {
                            profile.currentKosName
                        } else {
                            "Belum terhubung dengan kos"
                        },
                        onClick = onNavigateToOccupiedKos
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.AutoMirrored.Outlined.ReceiptLong,
                        title = "Riwayat Pengajuan Kos",
                        subtitle = "Pantau status minat kos Anda",
                        onClick = onNavigateToInquiries
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Notifications,
                        title = "Pengaturan Notifikasi & Privasi",
                        subtitle = "Atur pesan & pemberitahuan",
                        onClick = { showNotifSettingsDialog = true }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Pusat Bantuan & FAQ",
                        subtitle = "Hubungi CS KOSIN Madiun",
                        onClick = {
                            WhatsAppHelper.openWhatsApp(
                                context = context,
                                phone = "6287757771142",
                                message = "Halo CS KOSIN Madiun, saya butuh bantuan."
                            )
                        }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Info,
                        title = "Tentang Aplikasi KOSIN",
                        subtitle = "Versi 1.0.0 Madiun",
                        onClick = { showAboutAppDialog = true }
                    )
                }
            }
        }

        // 3. Tombol Beralih ke Mode Kelola Kos & Tombol Keluar dari Akun
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-10).dp)
            ) {
                // Tombol Beralih ke Mode Kelola Kos
                Button(
                    onClick = onNavigateToOwnerMode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SwitchOwnerPurple)
                ) {
                    Text(
                        text = if (profile.isOwner) "Beralih ke Mode Kelola Kos" else "Daftar Sebagai Pemilik Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.5.sp,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Tombol Keluar dari Akun
                Button(
                    onClick = { showLogoutDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = LogoutBg)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar Akun",
                            tint = LogoutRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Keluar dari Akun",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = LogoutRed
                        )
                    }
                }
            }
        }
    }
}

/**
 * Komponen Baris Menu Profil (Sesuai Gambar Figma)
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
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Kontainer Ikon Bulat Ungu Lembut
        Box(
            modifier = Modifier
                .size(42.dp)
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
                fontSize = 14.5.sp,
                color = MenuTextTitle
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Normal,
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
            modifier = Modifier.size(18.dp)
        )
    }
}
