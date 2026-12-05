package com.kosin.app.presentation.profile

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AccountCircle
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.components.AvatarCropEditorDialog
import com.kosin.app.core.components.AvatarSourcePickerSheet
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryGradientEnd
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.core.util.WhatsAppHelper
import com.kosin.app.data.model.UserProfile
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

// Warna spesifik Figma Profile Pengguna (diselaraskan dengan tema Soft Lavender KOSIN)
private val MenuPurpleBg = Color(0xFFEDE9FE)
private val MenuPurpleIcon = Color(0xFF6C5CE7)
private val MenuTextTitle = Color(0xFF1B1736)
private val MenuTextSubtitle = Color(0xFF6B6785)
private val MenuDividerColor = Color(0xFFF4F0FF)
private val LogoutRed = Color(0xFFDC2626)
private val LogoutBg = Color(0xFFFDF2F2)
private val SwitchOwnerPurple = Color(0xFF6C5CE7)
private val CardBorderColor = Color(0xFFEAE5FC)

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
    notifInquiryEnabled: Boolean = true,
    notifPromoEnabled: Boolean = false,
    onSaveNotificationSettings: (inquiryEnabled: Boolean, promoEnabled: Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showAvatarSheet by remember { mutableStateOf(false) }
    var showAccountInfoFrame by remember { mutableStateOf(false) }
    var showChangePasswordFrame by remember { mutableStateOf(false) }
    var showNotifSettingsFrame by remember { mutableStateOf(false) }
    var showHelpFaqFrame by remember { mutableStateOf(false) }
    var showAboutAppFrame by remember { mutableStateOf(false) }
    var draftNotifInquiryEnabled by remember(showNotifSettingsFrame, notifInquiryEnabled) {
        mutableStateOf(notifInquiryEnabled)
    }
    var draftNotifPromoEnabled by remember(showNotifSettingsFrame, notifPromoEnabled) {
        mutableStateOf(notifPromoEnabled)
    }
    var isUploadingAvatar by remember { mutableStateOf(false) }
    var pendingCropUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraTempFile by remember { mutableStateOf<File?>(null) }

    fun uploadCroppedAvatarUri(croppedUri: Uri) {
        isUploadingAvatar = true
        Toast.makeText(context, "Mengunggah foto profil...", Toast.LENGTH_SHORT).show()
        coroutineScope.launch {
            try {
                val uploadedUrl = ImageUploadHelper.uploadImage(context, croppedUri)
                onUpdateAvatar(uploadedUrl)
                isUploadingAvatar = false
                Toast.makeText(context, "Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                isUploadingAvatar = false
                Toast.makeText(context, "Gagal mengunggah foto profil: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                croppedUri.path?.let { File(it).delete() }
            }
        }
    }

    // Activity Result Launcher Galeri -> Buka editor crop/zoom/putar terlebih dahulu
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingCameraTempFile?.delete()
            pendingCameraTempFile = null
            pendingCropUri = uri
        }
    }

    // Activity Result Launcher Kamera -> Simpan sementara lalu buka editor crop/zoom/putar
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            try {
                val tempFile = File(context.cacheDir, "avatar_cam_raw_${System.currentTimeMillis()}.jpg")
                FileOutputStream(tempFile).use { fos ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                }
                pendingCameraTempFile?.delete()
                pendingCameraTempFile = tempFile
                pendingCropUri = Uri.fromFile(tempFile)
            } catch (e: Exception) {
                Toast.makeText(context, "Gagal memproses foto kamera: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // Sheet Pemilihan Sumber Foto Profil Modern
    if (showAvatarSheet) {
        AvatarSourcePickerSheet(
            currentAvatarUrl = profile.avatarUrl,
            onDismiss = { showAvatarSheet = false },
            onPickGallery = {
                showAvatarSheet = false
                galleryLauncher.launch("image/*")
            },
            onTakeCamera = {
                showAvatarSheet = false
                cameraLauncher.launch(null)
            },
            onRemoveAvatar = if (!profile.avatarUrl.isNullOrBlank()) {
                {
                    showAvatarSheet = false
                    onUpdateAvatar("")
                    Toast.makeText(context, "Foto profil dihapus", Toast.LENGTH_SHORT).show()
                }
            } else {
                null
            }
        )
    }

    // Frame Editor Crop / Zoom / Putar Foto Profil sebelum diunggah
    val activeCropUri = pendingCropUri
    if (activeCropUri != null) {
        AvatarCropEditorDialog(
            sourceUri = activeCropUri,
            onDismiss = {
                pendingCropUri = null
                pendingCameraTempFile?.delete()
                pendingCameraTempFile = null
            },
            onCropConfirmed = { croppedUri ->
                pendingCropUri = null
                pendingCameraTempFile?.delete()
                pendingCameraTempFile = null
                uploadCroppedAvatarUri(croppedUri)
            }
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

    // Frame Informasi Akun & Pengaturan (dipicu gerigi maupun menu Informasi Akun)
    if (showAccountInfoFrame) {
        AccountInfoFullFrame(
            profile = profile,
            onDismiss = { showAccountInfoFrame = false },
            onOpenChangePassword = {
                showAccountInfoFrame = false
                showChangePasswordFrame = true
            },
            onOpenNotifPrivacy = {
                showAccountInfoFrame = false
                showNotifSettingsFrame = true
            }
        )
    }

    if (showChangePasswordFrame) {
        ChangePasswordFullFrame(
            onDismiss = { showChangePasswordFrame = false },
            onSubmitChangePassword = onChangePassword,
            onPasswordUpdated = {
                showChangePasswordFrame = false
                Toast.makeText(context, "Kata sandi berhasil diperbarui!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showNotifSettingsFrame) {
        NotificationPrivacyFullFrame(
            notifInquiryEnabled = draftNotifInquiryEnabled,
            notifPromoEnabled = draftNotifPromoEnabled,
            onInquiryToggle = { draftNotifInquiryEnabled = it },
            onPromoToggle = { draftNotifPromoEnabled = it },
            onDismiss = { showNotifSettingsFrame = false },
            onSave = {
                onSaveNotificationSettings(draftNotifInquiryEnabled, draftNotifPromoEnabled)
                showNotifSettingsFrame = false
                Toast.makeText(context, "Pengaturan notifikasi & privasi disimpan!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    if (showHelpFaqFrame) {
        HelpFaqFullFrame(
            onDismiss = { showHelpFaqFrame = false },
            onContactCsWhatsApp = {
                WhatsAppHelper.openWhatsApp(
                    context = context,
                    phone = "6287757771142",
                    message = "Halo CS KOSIN Madiun, saya butuh bantuan."
                )
            }
        )
    }

    if (showAboutAppFrame) {
        AboutKosinFullFrame(
            onDismiss = { showAboutAppFrame = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF8F9FD)),
        contentPadding = PaddingValues(top = 12.dp, bottom = 28.dp)
    ) {
        // 1. Kartu Profil Aurora Lavender Beranimasi (Avatar, Nama, Email, No HP)
        item {
            AnimatedProfileHeroCard(
                profile = profile,
                isUploadingAvatar = isUploadingAvatar,
                onAvatarClick = { showAvatarSheet = true },
                onSettingsClick = {
                    onNavigateToAccountInfo()
                    showAccountInfoFrame = true
                },
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        // 2a. Tab Unggulan "Kos yang Saya Huni" (posisi paling atas, aksen lavender lembut)
        item {
            val isConnectedToKos = !profile.currentKosName.isNullOrBlank()
            val occupiedSubtitle = when {
                !profile.currentKosName.isNullOrBlank() && !profile.currentRoomName.isNullOrBlank() ->
                    "${profile.currentKosName} • ${profile.currentRoomName}"
                !profile.currentKosName.isNullOrBlank() ->
                    profile.currentKosName
                else ->
                    "Hubungkan kode kamar untuk masuk mode penghuni"
            }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = Color(0x226C5CE7)
                    )
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onNavigateToOccupiedKos() },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F4FF)),
                border = BorderStroke(1.2.dp, Color(0xFFDAD2FC))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(KosinPrimaryGradientEnd, KosinPrimary)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Kos yang Saya Huni",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Kos yang Saya Huni",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp,
                                color = MenuTextTitle
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isConnectedToKos) Color(0xFFD9F7E8) else MenuPurpleBg
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (isConnectedToKos) "Aktif" else "Hubungkan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 10.sp,
                                    color = if (isConnectedToKos) Color(0xFF15A06A) else KosinPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = occupiedSubtitle,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = MenuTextSubtitle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(MenuPurpleBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Detail",
                            tint = KosinPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 2b. Kartu Putih Menu Utama Profil
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(24.dp),
                        spotColor = Color(0x1F6C5CE7)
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
                            showAccountInfoFrame = true
                        }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Notifications,
                        title = "Pengaturan Notifikasi & Privasi",
                        subtitle = "Atur pesan & pemberitahuan",
                        onClick = { showNotifSettingsFrame = true }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.AutoMirrored.Outlined.HelpOutline,
                        title = "Pusat Bantuan & FAQ",
                        subtitle = "Panduan pertanyaan & CS KOSIN Madiun",
                        onClick = { showHelpFaqFrame = true }
                    )

                    HorizontalDivider(color = MenuDividerColor, thickness = 1.dp)

                    ProfileMenuItem(
                        icon = Icons.Outlined.Info,
                        title = "Tentang Aplikasi KOSIN",
                        subtitle = "Versi 1.0.0 Madiun",
                        onClick = { showAboutAppFrame = true }
                    )
                }
            }
        }

        // 3. Tombol Beralih ke Mode Kelola Kos & Tombol Keluar dari Akun
        item {
            Spacer(modifier = Modifier.height(16.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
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

/**
 * Kartu Header Profil dengan Animasi Aurora Lavender, Bola Cahaya Mengapung, Kilauan Halus, & Glassmorphism Chips.
 */
@Composable
private fun AnimatedProfileHeroCard(
    profile: UserProfile,
    isUploadingAvatar: Boolean,
    onAvatarClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }

    val cardScale by animateFloatAsState(
        targetValue = if (appeared) 1f else 0.96f,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "profile_card_scale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "profile_card_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "profile_aurora_motion")
    val orbDrift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aurora_orb_drift"
    )
    val shimmerSweep by infiniteTransition.animateFloat(
        initialValue = -0.45f,
        targetValue = 1.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aurora_shimmer_sweep"
    )
    val ringPulse by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatar_ring_pulse"
    )

    val roleLabel = when {
        profile.isOwner -> "Pemilik Kos"
        !profile.currentKosName.isNullOrBlank() -> "Penghuni Kos"
        else -> "Pencari Kos"
    }

    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .scale(cardScale)
            .alpha(cardAlpha)
            .shadow(
                elevation = 12.dp,
                shape = shape,
                spotColor = Color(0x406C5CE7)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF9A8BFF), // Soft Periwinkle Lavender cerah
                        KosinPrimaryGradientEnd, // #8B7BFF
                        KosinPrimary       // #6C5CE7 Ungu Lembut Utama
                    ),
                    start = Offset(0f, 0f),
                    end = Offset(950f + 180f * orbDrift, 620f)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.42f),
                        Color.White.copy(alpha = 0.14f)
                    )
                ),
                shape = shape
            )
    ) {
        // Lapisan Animasi Aurora Orbs, Lengkungan Halus, dan Kilauan Menyapu
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            // Orb 1: Lavender terang melayang di kanan atas
            val orb1Center = Offset(w * (0.86f - 0.08f * orbDrift), h * (0.16f + 0.10f * orbDrift))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFE0D7FF).copy(alpha = 0.48f),
                        Color.Transparent
                    ),
                    center = orb1Center,
                    radius = w * 0.44f
                ),
                radius = w * 0.44f,
                center = orb1Center
            )

            // Orb 2: Orchid/Violet lembut mengapung di kiri bawah
            val orb2Center = Offset(w * (0.12f + 0.09f * orbDrift), h * (0.90f - 0.10f * orbDrift))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFD8B4FE).copy(alpha = 0.40f),
                        Color.Transparent
                    ),
                    center = orb2Center,
                    radius = w * 0.40f
                ),
                radius = w * 0.40f,
                center = orb2Center
            )

            // Orb 3: Aksen cahaya putih lembut di sisi tengah-kanan
            val orb3Center = Offset(w * (0.64f + 0.05f * orbDrift), h * (0.74f + 0.06f * orbDrift))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.22f),
                        Color.Transparent
                    ),
                    center = orb3Center,
                    radius = w * 0.28f
                ),
                radius = w * 0.28f,
                center = orb3Center
            )

            // Cincin dekoratif transparan agar tidak polosan
            drawCircle(
                color = Color.White.copy(alpha = 0.11f),
                radius = w * 0.28f,
                center = Offset(w * 0.94f, h * 0.12f),
                style = Stroke(width = 2.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = w * 0.18f,
                center = Offset(w * 0.08f, h * 0.92f),
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Kilauan cahaya diagonal bergerak lembut melintasi kartu
            val sweepStart = Offset(w * shimmerSweep - w * 0.35f, 0f)
            val sweepEnd = Offset(w * shimmerSweep + w * 0.15f, h)
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.13f),
                        Color.Transparent
                    ),
                    start = sweepStart,
                    end = sweepEnd
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            // Baris Atas Kartu: Badge Peran Kaca + Tombol Pengaturan Kaca
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.34f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = roleLabel,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }

                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.20f))
                        .border(0.8.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                        .clickable { onSettingsClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Pengaturan",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Baris Utama: Avatar dengan Halo Berdenyut + Info Identitas Glass Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Avatar dengan Ring Bercahaya Berdenyut
                Box(
                    modifier = Modifier.size(86.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .scale(ringPulse)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.22f))
                            .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                    )

                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(2.dp, Color.White, CircleShape)
                            .clickable { onAvatarClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (isUploadingAvatar) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(26.dp),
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
                                tint = MenuPurpleIcon.copy(alpha = 0.78f),
                                modifier = Modifier.size(38.dp)
                            )
                        }
                    }

                    // Badge Edit Kamera di Kanan Bawah
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(1.5.dp, KosinPrimary, CircleShape)
                            .clickable { onAvatarClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Ubah Foto",
                            tint = KosinPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                // Nama + Chip Email & No. HP
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = profile.fullName.ifBlank { "Pengguna KOSIN" },
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 19.sp,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    ProfileGlassInfoChip(
                        icon = Icons.Default.Email,
                        text = profile.email.ifBlank { "-" }
                    )

                    ProfileGlassInfoChip(
                        icon = Icons.Default.Phone,
                        text = profile.phone.ifBlank { "-" }
                    )
                }
            }
        }
    }
}

@Composable
private fun ProfileGlassInfoChip(
    icon: ImageVector,
    text: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.16f))
            .border(0.75.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.95f),
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            color = Color.White.copy(alpha = 0.96f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
