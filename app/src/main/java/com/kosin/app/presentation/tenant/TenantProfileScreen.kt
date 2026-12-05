package com.kosin.app.presentation.tenant

import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.components.AvatarCropEditorDialog
import com.kosin.app.core.components.AvatarSourcePickerSheet
import com.kosin.app.core.components.KosinNotificationItem
import com.kosin.app.core.components.NotificationCenterFullFrame
import com.kosin.app.core.components.NotificationVisualType
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.presentation.owner.OwnerViewModel
import com.kosin.app.presentation.profile.AboutKosinFullFrame
import com.kosin.app.presentation.profile.ChangePasswordFullFrame
import com.kosin.app.presentation.profile.SecurityDeviceFullFrame
import com.kosin.app.presentation.profile.TenantEditProfileFullFrame
import com.kosin.app.presentation.profile.TenantNotificationSettingsFullFrame
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

private val TenantPrimaryPurple = Color(0xFF6C5CE7)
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
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantProfileScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onSwitchToSeekerMode: () -> Unit = {},
    onLogoutSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()
    val currentInvoice by viewModel.tenantCurrentInvoice.collectAsState()
    val notificationSettings by viewModel.notificationPrivacySettings.collectAsState()

    // Dynamic State Diri
    var tenantName by remember(currentProfile) { mutableStateOf(currentProfile?.fullName?.ifBlank { "Penghuni Kos" } ?: "Penghuni Kos") }
    var tenantPhone by remember(currentProfile) { mutableStateOf(currentProfile?.phone?.ifBlank { "Belum diatur" } ?: "Belum diatur") }
    var tenantEmail by remember(currentProfile) { mutableStateOf(currentProfile?.email?.ifBlank { "-" } ?: "-") }

    val kosName = housingDetails.kosName.ifBlank {
        currentProfile?.currentKosName?.ifBlank { "Belum terhubung ke kos" } ?: "Belum terhubung ke kos"
    }
    val roomName = housingDetails.roomName.ifBlank {
        currentProfile?.currentRoomName?.ifBlank { "-" } ?: "-"
    }
    val kosAddress = housingDetails.kosAddress.ifBlank { "Alamat kos belum tersedia" }
    val kosImageModel = housingDetails.kosImageUrl.trim().takeIf {
        it.startsWith("http://", ignoreCase = true) ||
            it.startsWith("https://", ignoreCase = true) ||
            it.startsWith("file:///")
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
                viewModel.updateUserAvatar(uploadedUrl) {
                    isUploadingAvatar = false
                    Toast.makeText(context, "Foto profil berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                }
            } catch (e: Exception) {
                isUploadingAvatar = false
                Toast.makeText(context, "Gagal mengunggah foto profil: ${e.message}", Toast.LENGTH_SHORT).show()
            } finally {
                croppedUri.path?.let { File(it).delete() }
            }
        }
    }

    // Activity Result Launcher Galeri (Pick Image -> Editor Crop/Zoom/Putar)
    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingCameraTempFile?.delete()
            pendingCameraTempFile = null
            pendingCropUri = uri
        }
    }

    // Activity Result Launcher Kamera (Take Photo Preview -> Editor Crop/Zoom/Putar)
    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            try {
                val tempFile = File(context.cacheDir, "tenant_cam_raw_${System.currentTimeMillis()}.jpg")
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

    // Dialog States
    var showSwitchModeDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showNotificationSettingsDialog by remember { mutableStateOf(false) }
    var showSecurityDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAvatarDialog by remember { mutableStateOf(false) }
    var showNotificationsListDialog by remember { mutableStateOf(false) }

    // 1. Full-Frame Ubah Informasi Akun
    if (showEditProfileDialog) {
        TenantEditProfileFullFrame(
            initialName = currentProfile?.fullName?.takeIf { it.isNotBlank() } ?: tenantName,
            initialPhone = currentProfile?.phone?.takeIf { it.isNotBlank() } ?: "",
            initialEmail = currentProfile?.email?.takeIf { it.isNotBlank() } ?: "",
            onDismiss = { showEditProfileDialog = false },
            onSubmit = { newName, newPhone, newEmail, onFinished ->
                tenantName = newName
                tenantPhone = newPhone
                tenantEmail = newEmail
                viewModel.updateUserProfile(newName, newPhone, newEmail) {
                    onFinished()
                    showEditProfileDialog = false
                    Toast.makeText(context, "Informasi akun berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // 2. Full-Frame Ubah Kata Sandi (SEC-09: re-autentikasi Firebase + PasswordValidator)
    if (showChangePasswordDialog) {
        ChangePasswordFullFrame(
            onDismiss = { showChangePasswordDialog = false },
            onSubmitChangePassword = { oldPwd, newPwd, onSuccess, onError ->
                viewModel.changePassword(
                    oldPassword = oldPwd,
                    newPassword = newPwd,
                    onSuccess = onSuccess,
                    onError = onError
                )
            },
            onPasswordUpdated = {
                showChangePasswordDialog = false
                Toast.makeText(context, "Kata sandi berhasil diperbarui!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    // 3. Full-Frame Pengaturan Notifikasi (tersimpan permanen ke SessionManager DataStore)
    if (showNotificationSettingsDialog) {
        var draftBillNotif by remember(showNotificationSettingsDialog, notificationSettings.tenantBillNotifEnabled) {
            mutableStateOf(notificationSettings.tenantBillNotifEnabled)
        }
        var draftOwnerNotif by remember(showNotificationSettingsDialog, notificationSettings.tenantOwnerNotifEnabled) {
            mutableStateOf(notificationSettings.tenantOwnerNotifEnabled)
        }
        var draftChatNotif by remember(showNotificationSettingsDialog, notificationSettings.tenantChatNotifEnabled) {
            mutableStateOf(notificationSettings.tenantChatNotifEnabled)
        }

        TenantNotificationSettingsFullFrame(
            billNotifEnabled = draftBillNotif,
            ownerNotifEnabled = draftOwnerNotif,
            chatNotifEnabled = draftChatNotif,
            onBillToggle = { draftBillNotif = it },
            onOwnerToggle = { draftOwnerNotif = it },
            onChatToggle = { draftChatNotif = it },
            onDismiss = { showNotificationSettingsDialog = false },
            onSave = {
                viewModel.saveTenantNotificationSettings(
                    billNotifEnabled = draftBillNotif,
                    ownerNotifEnabled = draftOwnerNotif,
                    chatNotifEnabled = draftChatNotif
                ) {
                    showNotificationSettingsDialog = false
                    Toast.makeText(context, "Pengaturan notifikasi disimpan!", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // 4. Full-Frame Keamanan & Perangkat
    if (showSecurityDialog) {
        val isEmailVerified = viewModel.isCurrentUserEmailVerified()
        val deviceModel = android.os.Build.MODEL ?: "Perangkat Android"
        val androidRelease = android.os.Build.VERSION.RELEASE ?: "-"
        SecurityDeviceFullFrame(
            deviceModel = deviceModel,
            androidRelease = androidRelease,
            isEmailVerified = isEmailVerified,
            onOpenChangePassword = {
                showSecurityDialog = false
                showChangePasswordDialog = true
            },
            onDismiss = { showSecurityDialog = false }
        )
    }

    // 5. Full-Frame Tentang Aplikasi KOSIN
    if (showAboutDialog) {
        AboutKosinFullFrame(onDismiss = { showAboutDialog = false })
    }

    // 6. Sheet Pilihan & Editor Crop Foto Profil
    if (showAvatarDialog) {
        AvatarSourcePickerSheet(
            currentAvatarUrl = currentProfile?.avatarUrl,
            onDismiss = { showAvatarDialog = false },
            onPickGallery = {
                showAvatarDialog = false
                galleryLauncher.launch("image/*")
            },
            onTakeCamera = {
                showAvatarDialog = false
                cameraLauncher.launch(null)
            },
            onRemoveAvatar = if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                {
                    showAvatarDialog = false
                    viewModel.updateUserAvatar("") {
                        Toast.makeText(context, "Foto profil dihapus (menggunakan avatar bawaan)", Toast.LENGTH_SHORT).show()
                    }
                }
            } else {
                null
            }
        )
    }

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

    // 7. Notification Center Penghuni
    var readTenantNotifIds by remember { mutableStateOf(setOf<String>()) }
    val tenantNotificationItems = remember(currentInvoice, kosName, roomName) {
        buildList {
            val activeInvoice = currentInvoice
            if (activeInvoice != null) {
                add(
                    KosinNotificationItem(
                        id = "tenant-inv-${activeInvoice.id}-${activeInvoice.status}",
                        category = "Tagihan",
                        title = "Tagihan ${activeInvoice.period} • ${activeInvoice.status}",
                        message = "Nominal ${CurrencyUtils.formatRupiah(activeInvoice.amountIdr)} untuk $kosName ($roomName). Jatuh tempo: ${activeInvoice.dueDate}.",
                        timeLabel = activeInvoice.dueDate.ifBlank { "Aktif" },
                        visualType = NotificationVisualType.BILLING
                    )
                )
            } else {
                add(
                    KosinNotificationItem(
                        id = "tenant-inv-none",
                        category = "Tagihan",
                        title = "Status Tagihan Terpantau",
                        message = "Belum ada tagihan tertunggak saat ini untuk $kosName ($roomName).",
                        timeLabel = "Terbaru",
                        visualType = NotificationVisualType.BILLING
                    )
                )
            }
            add(
                KosinNotificationItem(
                    id = "tenant-ann-clean",
                    category = "Pengumuman",
                    title = "Pengumuman Pengelola $kosName",
                    message = "Harap menjaga kebersihan area bersama (dapur, jemuran, parkir) dan ketenangan lingkungan kos.",
                    timeLabel = "2 hari lalu",
                    visualType = NotificationVisualType.ANNOUNCEMENT
                )
            )
            add(
                KosinNotificationItem(
                    id = "tenant-profile-sync",
                    category = "Info",
                    title = "Sinkronisasi Foto Profil Aktif",
                    message = "Foto profil penghuni otomatis tersinkron ke daftar kamar, tagihan, pengaduan, dan kontak pemilik kos.",
                    timeLabel = "Info KOSIN",
                    visualType = NotificationVisualType.SECURITY
                )
            )
        }
    }

    val hasUnreadTenantNotifs = tenantNotificationItems.any { it.id !in readTenantNotifIds }

    if (showNotificationsListDialog) {
        NotificationCenterFullFrame(
            headerTitle = "Notifikasi Penghuni",
            items = tenantNotificationItems,
            readIds = readTenantNotifIds,
            onMarkAsRead = { id -> readTenantNotifIds = readTenantNotifIds + id },
            onMarkAllAsRead = { readTenantNotifIds = tenantNotificationItems.map { it.id }.toSet() },
            onDismiss = { showNotificationsListDialog = false }
        )
    }

    // 8. Bottom Sheet Konfirmasi Kembali ke Mode Umum
    if (showSwitchModeDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSwitchModeDialog = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(SoftLavenderBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SwapHoriz,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Kembali ke Mode Umum?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Anda akan kembali ke mode pencari kos. Seluruh data hunian dan riwayat tagihan kos Anda tetap tersimpan dan dapat diakses kembali kapan saja.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        showSwitchModeDialog = false
                        onSwitchToSeekerMode()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Ya, Kembali ke Mode Umum",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(
                    onClick = { showSwitchModeDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Batal",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted
                    )
                }
            }
        }
    }

    // 9. Bottom Sheet Konfirmasi Keluar dari Mode Penghuni
    if (showLogoutDialog) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showLogoutDialog = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFFECEC)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = LogoutRed,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Keluar dari Mode Penghuni?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Anda dapat keluar dari mode penghuni dan kembali ke mode pencari kos tanpa keluar dari akun, atau keluar akun aplikasi sepenuhnya.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        showLogoutDialog = false
                        viewModel.logoutTenantMode {
                            onSwitchToSeekerMode()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Keluar Mode Penghuni",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutSuccess()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.2.dp, LogoutRed)
                ) {
                    Text(
                        text = "Keluar Akun Aplikasi",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = LogoutRed
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Batal",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.SemiBold,
                        color = TextMuted
                    )
                }
            }
        }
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
                Box(modifier = Modifier.size(38.dp), contentAlignment = Alignment.Center) {
                    IconButton(
                        onClick = { showNotificationsListDialog = true },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifikasi",
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    if (hasUnreadTenantNotifs) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 6.dp, end = 6.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .border(1.2.dp, Color.White, CircleShape)
                        )
                    }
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
                                )
                                .clickable { showAvatarDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isUploadingAvatar) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(32.dp),
                                    color = TenantPrimaryPurple,
                                    strokeWidth = 3.dp
                                )
                            } else if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentProfile?.avatarUrl,
                                    contentDescription = tenantName,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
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
                                .clickable { showAvatarDialog = true },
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
                            .background(SoftLavenderBg),
                        contentAlignment = Alignment.Center
                    ) {
                        if (!kosImageModel.isNullOrBlank()) {
                            AsyncImage(
                                model = kosImageModel,
                                contentDescription = kosName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Home,
                                contentDescription = kosName,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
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

        // 3.5. Banner Beralih ke Mode Umum / Pencari Kos
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clickable { showSwitchModeDialog = true }
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1F6B4EFF)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF6C5CE7))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.SwapHoriz,
                            contentDescription = "Beralih Mode",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kembali ke Mode Umum",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Eksplorasi dan cari kos-kosan lainnya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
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
                    subtitle = "Perbarui nama, nomor HP, atau email Anda",
                    onClick = { showEditProfileDialog = true }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Lock,
                    title = "Ubah Kata Sandi",
                    subtitle = "Ganti kata sandi akun Anda",
                    onClick = { showChangePasswordDialog = true }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Notifications,
                    title = "Pengaturan Notifikasi",
                    subtitle = "Atur notifikasi pembayaran dan informasi",
                    onClick = { showNotificationSettingsDialog = true }
                )

                TenantProfileMenuItem(
                    icon = Icons.Default.Shield,
                    title = "Keamanan & Perangkat",
                    subtitle = "Kelola keamanan dan perangkat login",
                    onClick = { showSecurityDialog = true }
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
                    title = "Tentang Aplikasi KOSIN",
                    subtitle = "Versi aplikasi, ketentuannya & kebijakan privasi",
                    onClick = { showAboutDialog = true }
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
                    border = BorderStroke(1.5.dp, LogoutRed)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Keluar Mode Penghuni",
                            tint = LogoutRed,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = "Keluar dari Mode Penghuni",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = LogoutRed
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
