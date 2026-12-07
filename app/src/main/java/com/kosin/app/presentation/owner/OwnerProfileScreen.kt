package com.kosin.app.presentation.owner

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
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.components.AvatarCropEditorDialog
import com.kosin.app.core.components.AvatarSourcePickerSheet
import com.kosin.app.core.components.KosinNotificationItem
import com.kosin.app.core.components.NotificationCenterFullFrame
import com.kosin.app.core.components.NotificationVisualType
import com.kosin.app.core.components.ProofImageDisplay
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryGradientEnd
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.ImageUploadHelper
import com.kosin.app.core.util.PaymentMethodUtils
import com.kosin.app.core.util.PhoneValidator
import com.kosin.app.core.util.RoomStatusUtils
import com.kosin.app.core.util.WhatsAppHelper
import com.kosin.app.presentation.profile.AboutKosinFullFrame
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

private val PrimaryPurple = Color(0xFF6C5CE7)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Profil Pemilik Kos (Figma Image #10)
 */
@Composable
fun OwnerProfileScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onLogoutSuccess: () -> Unit,
    onNavigateToInvoices: () -> Unit = {},
    onNavigateToComplaints: () -> Unit = {},
    onNavigateToRooms: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val registrationData by viewModel.registrationData.collectAsState()
    val currentProfile by viewModel.currentProfile.collectAsState()
    val invoicesList by viewModel.invoicesList.collectAsState()
    val complaintsList by viewModel.complaintsList.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showEditAccountDialog by remember { mutableStateOf(false) }
    var showPaymentSettingsDialog by remember { mutableStateOf(false) }
    var showAboutFrame by remember { mutableStateOf(false) }
    var showNotificationsFrame by remember { mutableStateOf(false) }
    var readOwnerNotifIds by remember { mutableStateOf(setOf<String>()) }

    var showAvatarSheet by remember { mutableStateOf(false) }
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

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            pendingCameraTempFile?.delete()
            pendingCameraTempFile = null
            pendingCropUri = uri
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null) {
            try {
                val tempFile = File(context.cacheDir, "owner_avatar_raw_${System.currentTimeMillis()}.jpg")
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

    val ownerNotificationItems = remember(invoicesList, complaintsList, roomsList) {
        buildList {
            invoicesList
                .filter { it.status.equals("Menunggu", ignoreCase = true) }
                .take(3)
                .forEach { inv ->
                    add(
                        KosinNotificationItem(
                            id = "owner-inv-wait-${inv.id}",
                            category = "Tagihan",
                            title = "Menunggu Verifikasi: ${inv.tenantName}",
                            message = "${inv.roomInfo} • ${CurrencyUtils.formatRupiah(inv.amountIdr)} (${inv.period}). Segera periksa bukti bayar.",
                            timeLabel = "Menunggu",
                            visualType = NotificationVisualType.BILLING,
                            actionLabel = "Kelola Tagihan",
                            onClickAction = {
                                showNotificationsFrame = false
                                onNavigateToInvoices()
                            }
                        )
                    )
                }

            invoicesList
                .filter { it.status.equals("Belum dibayar", ignoreCase = true) }
                .take(2)
                .forEach { inv ->
                    add(
                        KosinNotificationItem(
                            id = "owner-inv-due-${inv.id}",
                            category = "Tagihan",
                            title = "Tagihan Belum Dibayar: ${inv.tenantName}",
                            message = "${inv.roomInfo} • ${CurrencyUtils.formatRupiah(inv.amountIdr)}. Jatuh tempo: ${inv.dueDate}.",
                            timeLabel = inv.dueDate.ifBlank { "Jatuh Tempo" },
                            visualType = NotificationVisualType.BILLING,
                            actionLabel = "Lihat Tagihan",
                            onClickAction = {
                                showNotificationsFrame = false
                                onNavigateToInvoices()
                            }
                        )
                    )
                }

            complaintsList
                .filter { it.status != ComplaintStatus.SELESAI }
                .take(2)
                .forEach { comp ->
                    add(
                        KosinNotificationItem(
                            id = "owner-comp-${comp.id}-${comp.status.name}",
                            category = "Pengaduan",
                            title = "Pengaduan ${comp.status.label}: ${comp.title}",
                            message = "${comp.tenantName} (${comp.roomName}) • ${comp.description}".trim(),
                            timeLabel = comp.status.label,
                            visualType = NotificationVisualType.ANNOUNCEMENT,
                            actionLabel = "Tindak Lanjuti",
                            onClickAction = {
                                showNotificationsFrame = false
                                onNavigateToComplaints()
                            }
                        )
                    )
                }

            val occupiedRooms = roomsList.count { RoomStatusUtils.isOccupied(it.status) }
            val availableRooms = roomsList.count { RoomStatusUtils.isAvailable(it.status) }
            add(
                KosinNotificationItem(
                    id = "owner-rooms-$occupiedRooms-$availableRooms",
                    category = "Hunian",
                    title = "Ringkasan Kamar Properti",
                    message = if (roomsList.isEmpty()) {
                        "Tambahkan kamar properti agar penyewa dapat terhubung melalui kode kamar."
                    } else {
                        "Saat ini $occupiedRooms kamar terisi dan $availableRooms kamar tersedia dari total ${roomsList.size} kamar."
                    },
                    timeLabel = "Terbaru",
                    visualType = NotificationVisualType.HOUSING,
                    actionLabel = "Kelola Kamar",
                    onClickAction = {
                        showNotificationsFrame = false
                        onNavigateToRooms()
                    }
                )
            )

            add(
                KosinNotificationItem(
                    id = "owner-security-sync",
                    category = "Info",
                    title = "Keamanan Data Pemilik Aktif",
                    message = "Data NIK, kontak WhatsApp, serta rekening penerimaan sewa dilindungi enkripsi AES-256-GCM.",
                    timeLabel = "Info KOSIN",
                    visualType = NotificationVisualType.SECURITY
                )
            )
        }
    }
    val hasUnreadNotifications = ownerNotificationItems.any { it.id !in readOwnerNotifIds }

    if (showAvatarSheet) {
        AvatarSourcePickerSheet(
            currentAvatarUrl = currentProfile?.avatarUrl,
            onDismiss = { showAvatarSheet = false },
            onPickGallery = {
                showAvatarSheet = false
                galleryLauncher.launch("image/*")
            },
            onTakeCamera = {
                showAvatarSheet = false
                cameraLauncher.launch(null)
            },
            onRemoveAvatar = if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                {
                    showAvatarSheet = false
                    viewModel.updateUserAvatar("") {
                        Toast.makeText(context, "Foto profil dihapus", Toast.LENGTH_SHORT).show()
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

    if (showNotificationsFrame) {
        NotificationCenterFullFrame(
            headerTitle = "Notifikasi Pengelola",
            items = ownerNotificationItems,
            readIds = readOwnerNotifIds,
            onMarkAsRead = { id -> readOwnerNotifIds = readOwnerNotifIds + id },
            onMarkAllAsRead = { readOwnerNotifIds = ownerNotificationItems.map { it.id }.toSet() },
            onDismiss = { showNotificationsFrame = false }
        )
    }

    if (showAboutFrame) {
        AboutKosinFullFrame(onDismiss = { showAboutFrame = false })
    }

    val ownerName = currentProfile?.fullName?.ifBlank { registrationData.fullName } ?: registrationData.fullName
    val rawNik = registrationData.nik.trim()
    val ownerNik = when {
        rawNik.isBlank() -> "NIK belum diisi"
        rawNik.length > 8 -> "${rawNik.take(4)}${"•".repeat(rawNik.length - 8)}${rawNik.takeLast(4)}"
        else -> "•".repeat(rawNik.length)
    }
    val ownerPhone = if (currentProfile?.phone?.isNotBlank() == true) currentProfile!!.phone else registrationData.whatsapp
    val ownerAddress = registrationData.domicileAddress.ifBlank {
        registrationData.kosAddress.ifBlank { "Alamat belum diisi" }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Keluar Akun",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin keluar dari akun pemilik kos KOSIN?",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutSuccess()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Keluar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Batal", color = TextDark)
                }
            }
        )
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = {
                Text(
                    text = "Cara Menambahkan Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Untuk menambahkan atau memperbarui properti kos baru, Anda dapat menggunakan tombol 'Kelola Properti' pada Beranda Pemilik Kos atau menghubungi tim CS KOSIN.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showFaqDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text("Mengerti", color = Color.White)
                }
            }
        )
    }

    if (showEditAccountDialog) {
        var editName by remember(ownerName) { mutableStateOf(ownerName) }
        var editPhone by remember(ownerPhone) { mutableStateOf(ownerPhone) }
        var editError by remember { mutableStateOf<String?>(null) }
        var isSavingAccount by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSavingAccount) showEditAccountDialog = false },
            title = {
                Text("Ubah Informasi Akun", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = TextDark)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it; editError = null },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it; editError = null },
                        label = { Text("Nomor WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!editError.isNullOrBlank()) {
                        Text(
                            text = editError!!,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFDC2626)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingAccount,
                    onClick = {
                        val trimmedName = editName.trim()
                        val phoneCheck = PhoneValidator.validateIndonesianPhone(editPhone)
                        when {
                            trimmedName.length < 3 -> editError = "Nama lengkap minimal 3 karakter."
                            !phoneCheck.isValid -> editError = phoneCheck.errorMessage ?: "Masukkan nomor WhatsApp Indonesia yang valid."
                            else -> {
                                isSavingAccount = true
                                viewModel.updateUserProfile(
                                    fullName = trimmedName,
                                    phone = phoneCheck.normalizedE164 ?: editPhone.trim(),
                                    email = currentProfile?.email ?: registrationData.email
                                ) {
                                    isSavingAccount = false
                                    showEditAccountDialog = false
                                    Toast.makeText(context, "Informasi akun berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(if (isSavingAccount) "Menyimpan..." else "Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingAccount, onClick = { showEditAccountDialog = false }) {
                    Text("Batal", color = TextDark)
                }
            },
            containerColor = Color.White
        )
    }

    if (showPaymentSettingsDialog) {
        OwnerPaymentSettingsDialog(
            initialBank = registrationData.bankName.ifBlank { "BCA" },
            initialAccountNo = registrationData.bankAccountNumber,
            initialAccountName = registrationData.bankAccountName.ifBlank { ownerName },
            initialQrisName = registrationData.qrisName,
            initialQrisUrl = registrationData.qrisImageUrl,
            onDismiss = { showPaymentSettingsDialog = false },
            onSave = { bank, accNo, accHolder, qName, qUri, keepUrl, done ->
                viewModel.updateOwnerPaymentSettings(
                    bankName = bank,
                    bankAccountNumber = accNo,
                    bankAccountName = accHolder,
                    qrisName = qName,
                    newQrisUri = qUri,
                    keepExistingQris = keepUrl,
                    onSuccess = {
                        done()
                        showPaymentSettingsDialog = false
                        Toast.makeText(context, "Rekening utama & QRIS kos berhasil diperbarui!", Toast.LENGTH_SHORT).show()
                    },
                    onError = { err ->
                        done()
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Top Bar: Tombol Kembali + Judul + Lonceng Notifikasi
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1EBFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = Color(0xFF2C225B),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = "Profil Pemilik Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF1EBFF)),
                    contentAlignment = Alignment.Center
                ) {
                    IconButton(
                        onClick = { showNotificationsFrame = true },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Pemberitahuan",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    if (hasUnreadNotifications) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(top = 7.dp, end = 7.dp)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEF4444))
                                .border(1.2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }

        // 2. Kartu Profil Aurora Lavender Beranimasi + Kotak Informasi Akun Nested
        item {
            var appeared by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) { appeared = true }

            val cardScale by animateFloatAsState(
                targetValue = if (appeared) 1f else 0.96f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                label = "owner_profile_card_scale"
            )
            val cardAlpha by animateFloatAsState(
                targetValue = if (appeared) 1f else 0f,
                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                label = "owner_profile_card_alpha"
            )

            val infiniteTransition = rememberInfiniteTransition(label = "owner_profile_aurora_motion")
            val orbDrift by infiniteTransition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 5200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "owner_aurora_orb_drift"
            )
            val shimmerSweep by infiniteTransition.animateFloat(
                initialValue = -0.45f,
                targetValue = 1.65f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4400, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "owner_aurora_shimmer_sweep"
            )
            val ringPulse by infiniteTransition.animateFloat(
                initialValue = 0.95f,
                targetValue = 1.07f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "owner_avatar_ring_pulse"
            )

            val heroShape = RoundedCornerShape(26.dp)
            val ownerEmail = currentProfile?.email?.takeIf { it.isNotBlank() } ?: registrationData.email

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .scale(cardScale)
                    .alpha(cardAlpha)
                    .shadow(elevation = 12.dp, shape = heroShape, spotColor = Color(0x406C5CE7))
                    .clip(heroShape)
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                Color(0xFF9A8BFF),
                                KosinPrimaryGradientEnd,
                                KosinPrimary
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
                        shape = heroShape
                    )
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height

                    val orb1Center = Offset(w * (0.86f - 0.08f * orbDrift), h * (0.14f + 0.08f * orbDrift))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFE0D7FF).copy(alpha = 0.46f), Color.Transparent),
                            center = orb1Center,
                            radius = w * 0.42f
                        ),
                        radius = w * 0.42f,
                        center = orb1Center
                    )

                    val orb2Center = Offset(w * (0.14f + 0.08f * orbDrift), h * (0.88f - 0.08f * orbDrift))
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFD8B4FE).copy(alpha = 0.36f), Color.Transparent),
                            center = orb2Center,
                            radius = w * 0.38f
                        ),
                        radius = w * 0.38f,
                        center = orb2Center
                    )

                    drawCircle(
                        color = Color.White.copy(alpha = 0.11f),
                        radius = w * 0.28f,
                        center = Offset(w * 0.94f, h * 0.10f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.08f),
                        radius = w * 0.18f,
                        center = Offset(w * 0.08f, h * 0.92f),
                        style = Stroke(width = 1.5.dp.toPx())
                    )

                    val sweepStart = Offset(w * shimmerSweep - w * 0.35f, 0f)
                    val sweepEnd = Offset(w * shimmerSweep + w * 0.15f, h)
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.12f),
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
                        .padding(18.dp)
                ) {
                    // Avatar dengan Ring Bercahaya + Badge Kamera + Nama + Chip Pemilik Kos
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(82.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(80.dp)
                                    .scale(ringPulse)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(1.5.dp, Color.White.copy(alpha = 0.45f), CircleShape)
                            )

                            Box(
                                modifier = Modifier
                                    .size(70.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color.White, CircleShape)
                                    .clickable { showAvatarSheet = true },
                                contentAlignment = Alignment.Center
                            ) {
                                if (isUploadingAvatar) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = PrimaryPurple,
                                        strokeWidth = 2.5.dp
                                    )
                                } else if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = currentProfile?.avatarUrl,
                                        contentDescription = "Foto Profil Pemilik Kos",
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(CircleShape),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Person,
                                        contentDescription = "Avatar Pemilik Kos",
                                        tint = PrimaryPurple.copy(alpha = 0.8f),
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(25.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(1.5.dp, KosinPrimary, CircleShape)
                                    .clickable { showAvatarSheet = true },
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

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .border(0.8.dp, Color.White.copy(alpha = 0.36f), RoundedCornerShape(50))
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Verified,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Pemilik Kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = ownerName.ifBlank { "Pemilik Kos KOSIN" },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 18.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (ownerEmail.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = ownerEmail,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    color = Color.White.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Kotak Putih: Informasi Akun
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Informasi Akun",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )

                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = "Edit Akun",
                                    tint = PrimaryPurple,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clickable { showEditAccountDialog = true }
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Item 1: Nama Lengkap
                            InfoRow(icon = Icons.Default.Person, text = ownerName)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Item 2: NIK
                            InfoRow(icon = Icons.Default.Badge, text = ownerNik)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Item 3: No WhatsApp
                            InfoRow(icon = Icons.Default.Phone, text = ownerPhone)
                            Spacer(modifier = Modifier.height(10.dp))

                            // Item 4: Alamat Domisili / Kos
                            InfoRow(icon = Icons.Default.LocationOn, text = ownerAddress)
                        }
                    }
                }
            }
        }

        // 3. Section FAQ & Bantuan
        item {
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PrimaryPurple)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "FAQ",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Menu 0: Rekening & QRIS Penerima Sewa
                val bankSubtitle = if (registrationData.bankAccountNumber.isNotBlank()) {
                    val bankTag = "${registrationData.bankName.ifBlank { "Bank" }} • ${registrationData.bankAccountNumber}"
                    val qrisTag = if (registrationData.qrisImageUrl.isNotBlank()) " + QRIS aktif" else ""
                    "$bankTag$qrisTag"
                } else {
                    "Atur rekening utama & gambar kode QRIS kos"
                }
                OwnerMenuRowCard(
                    icon = Icons.Default.AccountBalance,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Rekening & QRIS Penerima Sewa",
                    subtitle = bankSubtitle,
                    onClick = { showPaymentSettingsDialog = true }
                )

                // Menu 1: Bagaimana cara menambahkan properti kos?
                OwnerMenuRowCard(
                    icon = Icons.Default.Help,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Bagaimana cara menambahkan properti kos?",
                    subtitle = null,
                    onClick = { showFaqDialog = true }
                )

                // Menu 2: Pusat Bantuan
                OwnerMenuRowCard(
                    icon = Icons.Default.HeadsetMic,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Pusat Bantuan",
                    subtitle = "Hubungi kami jika ada kendala",
                    onClick = {
                        WhatsAppHelper.openWhatsApp(
                            context = context,
                            phone = "6287757771142",
                            message = "Halo Admin KOSIN, saya pemilik kos butuh bantuan."
                        )
                    }
                )

                // Menu 3: Tentang Aplikasi KOSIN
                OwnerMenuRowCard(
                    icon = Icons.Default.Info,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Tentang Aplikasi KOSIN",
                    subtitle = "Versi 1.0.0 Madiun",
                    onClick = { showAboutFrame = true }
                )

                // Menu 4: Keluar Akun
                OwnerMenuRowCard(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconBg = Color(0xFFFFECEC),
                    iconTint = Color(0xFFDC2626),
                    title = "Keluar Akun",
                    subtitle = "Logout dari aplikasi",
                    onClick = { showLogoutDialog = true }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryPurple,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            color = Color(0xFF2C225B)
        )
    }
}

@Composable
private fun OwnerMenuRowCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF9E9AB0),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnerPaymentSettingsDialog(
    initialBank: String,
    initialAccountNo: String,
    initialAccountName: String,
    initialQrisName: String,
    initialQrisUrl: String,
    onDismiss: () -> Unit,
    onSave: (
        bankName: String,
        accountNumber: String,
        accountHolder: String,
        qrisName: String,
        newQrisUri: Uri?,
        keepExistingQris: Boolean,
        onComplete: () -> Unit
    ) -> Unit
) {
    var bankName by remember(initialBank) { mutableStateOf(initialBank.ifBlank { "BCA" }) }
    var accNo by remember(initialAccountNo) { mutableStateOf(initialAccountNo) }
    var accHolder by remember(initialAccountName) { mutableStateOf(initialAccountName) }
    var qrisName by remember(initialQrisName) { mutableStateOf(initialQrisName) }
    var newQrisUri by remember { mutableStateOf<Uri?>(null) }
    var keepExistingQris by remember(initialQrisUrl) { mutableStateOf(initialQrisUrl.isNotBlank()) }
    var errMsg by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val qrisPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            newQrisUri = uri
            keepExistingQris = false
            errMsg = null
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = Color.White,
        title = {
            Text(
                text = "Rekening & QRIS Kos",
                fontFamily = PlusJakartaSansFamily,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Pilih Bank Utama",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethodUtils.SUPPORTED_BANKS.forEach { bank ->
                        val active = bankName.equals(bank, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) PrimaryPurple else Color(0xFFEDE8FF))
                                .clickable { bankName = bank; errMsg = null }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = bank,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else TextDark
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = accNo,
                    onValueChange = { accNo = it; errMsg = null },
                    label = { Text("Nomor Rekening") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accHolder,
                    onValueChange = { accHolder = it; errMsg = null },
                    label = { Text("Nama Pengguna Rekening") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Gambar Kode QRIS (Opsional)",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )
                val previewModel = newQrisUri?.toString() ?: if (keepExistingQris) initialQrisUrl else ""
                if (previewModel.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ProofImageDisplay(
                            proofUrl = previewModel,
                            contentDescription = "Kode QRIS",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(78.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, BorderCard, RoundedCornerShape(10.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedButton(onClick = { qrisPicker.launch("image/*") }) {
                                Text("Ganti QRIS", fontSize = 11.sp, color = PrimaryPurple)
                            }
                            TextButton(
                                onClick = {
                                    newQrisUri = null
                                    keepExistingQris = false
                                }
                            ) {
                                Text("Hapus QRIS", fontSize = 11.sp, color = Color(0xFFDC2626))
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = { qrisPicker.launch("image/*") },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pilih Gambar Kode QRIS", color = PrimaryPurple, fontSize = 12.5.sp)
                    }
                }

                OutlinedTextField(
                    value = qrisName,
                    onValueChange = { qrisName = it; errMsg = null },
                    label = { Text("Nama QRIS") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (!errMsg.isNullOrBlank()) {
                    Text(
                        text = errMsg!!,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = Color(0xFFDC2626)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val hasQris = newQrisUri != null || (keepExistingQris && initialQrisUrl.isNotBlank())
                    val check = PaymentMethodUtils.validateOwnerPaymentInput(
                        bankName = bankName,
                        accountNumber = accNo,
                        accountHolder = accHolder,
                        hasQrisImage = hasQris,
                        qrisName = qrisName,
                        requireQris = false
                    )
                    if (!check.isValid) {
                        errMsg = check.errorMessage
                    } else {
                        isSaving = true
                        onSave(bankName, accNo, accHolder, qrisName, newQrisUri, keepExistingQris) {
                            isSaving = false
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(if (isSaving) "Menyimpan..." else "Simpan", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text("Batal", color = TextDark)
            }
        }
    )
}
