package com.kosin.app.presentation.tenant

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import com.kosin.app.R
import com.kosin.app.core.util.WhatsAppHelper
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.OwnerViewModel

// Warna tema resmi Dashboard Penghuni
private val TenantPrimaryPurple = Color(0xFF5B3CEE)
private val TenantHeaderGradientStart = Color(0xFF5B3CEE)
private val TenantHeaderGradientEnd = Color(0xFF6B45F3)
private val TenantBackground = Color(0xFFF8F9FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val QuickAccessBg = Color(0xFFF0ECFD)
private val QuickAccessBorder = Color(0xFFE5DEFA)
private val ActiveBadgeGreen = Color(0xFF22C55E)
private val PendingBadgeBg = Color(0xFFFFEDD5)
private val PendingBadgeBorder = Color(0xFFFDBA74)
private val PendingBadgeText = Color(0xFFEA580C)

data class AnnouncementData(
    val id: String,
    val icon: ImageVector,
    val title: String,
    val description: String,
    val timeText: String,
    val fullContent: String
)

/**
 * Bentuk lengkungan gelombang organik untuk bagian bawah header ungu.
 */
class TenantHeaderWaveShape : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val path = Path().apply {
            val rightHeight = size.height - with(density) { 36.dp.toPx() }
            val leftHeight = size.height - with(density) { 10.dp.toPx() }
            val dipBottom = size.height + with(density) { 16.dp.toPx() }

            moveTo(0f, 0f)
            lineTo(size.width, 0f)
            lineTo(size.width, rightHeight)
            cubicTo(
                size.width * 0.65f, rightHeight + with(density) { 8.dp.toPx() },
                size.width * 0.28f, dipBottom,
                0f, leftHeight
            )
            close()
        }
        return Outline.Generic(path)
    }
}

/**
 * Layar Dashboard Penghuni Kos (Kos yang Saya Huni)
 */
@Composable
fun TenantDashboardScreen(
    viewModel: OwnerViewModel,
    onSwitchToSeekerMode: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToProfile: () -> Unit = {},
    onNavigateToInvoiceHistory: () -> Unit = {},
    onNavigateToBills: () -> Unit = {},
    onNavigateToHousingInfo: () -> Unit = {},
    onNavigateToComplaint: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingContext by viewModel.tenantHousingContext.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()
    val tenantCurrentInvoice by viewModel.tenantCurrentInvoice.collectAsState()
    val tenantBillStatus by viewModel.tenantBillStatus.collectAsState()
    val isPaidBill = tenantBillStatus.equals("Lunas", ignoreCase = true)
    val isWaitingBill = tenantBillStatus.equals("Menunggu Verifikasi", ignoreCase = true) || tenantBillStatus.equals("Menunggu", ignoreCase = true)

    LaunchedEffect(Unit) {
        viewModel.refreshTenantData()
    }

    BackHandler {
        onNavigateBack()
    }

    // Data tampilan dari konteks hunian & invoice nyata
    val tenantName = currentProfile?.fullName?.ifBlank { "Penghuni" } ?: "Penghuni"
    val kosName = housingDetails.kosName.ifBlank { housingContext.kosName }.ifBlank { currentProfile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
    val roomName = housingDetails.roomName.ifBlank { housingContext.roomName }.ifBlank { currentProfile?.currentRoomName.orEmpty() }.ifBlank { "-" }
    val kosAddress = housingDetails.kosAddress.ifBlank { housingContext.kosAddress }.ifBlank { "Alamat kos tersedia di detail hunian" }
    val effectiveHousingPriceIdr = housingDetails.rentPriceIdr.takeIf { it > 0 }
        ?: housingContext.rentPriceIdr.takeIf { it > 0 }
        ?: tenantCurrentInvoice?.amountIdr?.takeIf { it > 0 }
        ?: 0
    val rentPriceText = if (effectiveHousingPriceIdr > 0) {
        com.kosin.app.core.util.CurrencyUtils.formatRupiah(effectiveHousingPriceIdr)
    } else {
        "Belum ditentukan"
    }
    val effectiveBillAmountIdr = tenantCurrentInvoice?.amountIdr?.takeIf { it > 0 }
        ?: effectiveHousingPriceIdr
    val billAmountText = if (effectiveBillAmountIdr > 0) {
        com.kosin.app.core.util.CurrencyUtils.formatRupiah(effectiveBillAmountIdr)
    } else {
        "-"
    }
    val dueDateText = tenantCurrentInvoice?.dueDate?.ifBlank { "-" } ?: "-"
    val kosPhotoAsset = housingDetails.kosImageUrl.ifBlank { housingContext.kosImageUrl }.ifBlank { "kos_putra_madiun_jaya.png" }

    // Dialog States
    var showProfileDialog by remember { mutableStateOf(false) }
    var showComplaintDialog by remember { mutableStateOf(false) }
    var showHousingInfoDialog by remember { mutableStateOf(false) }
    var selectedAnnouncement by remember { mutableStateOf<AnnouncementData?>(null) }
    var showAllAnnouncementsDialog by remember { mutableStateOf(false) }

    // Pengumuman dinamis sesuai hunian aktif
    val announcementsList = remember(kosName, dueDateText) {
        listOf(
            AnnouncementData(
                id = "ann-1",
                icon = Icons.Default.Campaign,
                title = "Pengumuman dari Pemilik",
                description = "Untuk menjaga kenyamanan bersama, harap menjaga kebersihan area kos.",
                timeText = "2 hari yang lalu",
                fullContent = "Halo seluruh penghuni $kosName, dimohon untuk selalu menjaga kebersihan area bersama seperti dapur, tempat jemuran, dan area parkir. Sampah harap dibuang pada tempatnya setiap pagi. Terima kasih atas kerja samanya!"
            ),
            AnnouncementData(
                id = "ann-2",
                icon = Icons.Default.Notifications,
                title = "Pengingat Pembayaran",
                description = "Pastikan pembayaran sewa dikonfirmasi tepat waktu di menu Tagihan Saya.",
                timeText = "1 minggu yang lalu",
                fullContent = "Mengingatkan kepada seluruh penghuni $kosName untuk memeriksa rincian tagihan sewa pada menu Tagihan Saya. Jatuh tempo saat ini: $dueDateText."
            ),
            AnnouncementData(
                id = "ann-3",
                icon = Icons.Default.Wifi,
                title = "Pembersihan Fasilitas & Wi-Fi",
                description = "Pemeliharaan rutin jaringan Wi-Fi dan kebersihan tandon air.",
                timeText = "2 minggu yang lalu",
                fullContent = "Akan dilakukan perawatan rutin jaringan Wi-Fi kos pada hari Sabtu pukul 09.00 - 11.00 WIB. Koneksi internet mungkin akan sedikit terganggu selama proses perbaikan. Mohon maaf atas ketidaknyamanannya."
            )
        )
    }

    // 1. Dialog Switch Mode
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            title = {
                Text(
                    text = "Mode Penghuni Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Column {
                    Text(
                        text = "Masuk sebagai: $tenantName\nHunian: $kosName ($roomName)",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Anda dapat beralih kembali ke mode pencari kos kapan saja.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = TextMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showProfileDialog = false
                        onSwitchToSeekerMode()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Mode Pencari",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showProfileDialog = false }) {
                    Text(
                        text = "Tutup",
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

    // 2. Dialog Pengaduan Fasilitas
    if (showComplaintDialog) {
        var selectedCategory by remember { mutableStateOf("Fasilitas Kamar") }
        var complaintNotes by remember { mutableStateOf("") }
        val categories = listOf("Fasilitas Kamar", "Air / Kran", "Listrik & Lampu", "Kebersihan", "Lainnya")

        AlertDialog(
            onDismissRequest = { showComplaintDialog = false },
            title = {
                Text(
                    text = "Pengaduan Fasilitas Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.verticalScroll(scrollState)
                ) {
                    Text(
                        text = "Pilih Kategori Kendala:",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    categories.forEach { category ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedCategory = category }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = (selectedCategory == category),
                                onClick = { selectedCategory = category },
                                colors = RadioButtonDefaults.colors(selectedColor = TenantPrimaryPurple)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = category,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                color = TextDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedTextField(
                        value = complaintNotes,
                        onValueChange = { complaintNotes = it },
                        label = {
                            Text(
                                "Deskripsi Kendala",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp
                            )
                        },
                        placeholder = {
                            Text(
                                "Jelaskan kerusakan atau masalah yang Anda alami...",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (complaintNotes.isBlank()) {
                            Toast.makeText(context, "Silakan isi deskripsi pengaduan Anda.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.submitTenantComplaint(
                                title = selectedCategory,
                                description = complaintNotes,
                                photoUri = null,
                                onSuccess = {
                                    showComplaintDialog = false
                                    Toast.makeText(context, "Pengaduan '$selectedCategory' berhasil terkirim ke Pemilik Kos!", Toast.LENGTH_LONG).show()
                                },
                                onError = { errMsg ->
                                    Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                                }
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Kirim Laporan",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showComplaintDialog = false }) {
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

    // 3. Dialog Info Hunian Kos
    if (showHousingInfoDialog) {
        AlertDialog(
            onDismissRequest = { showHousingInfoDialog = false },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Detail Info Hunian",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextDark
                    )
                }
            },
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier.verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = kosName,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = TenantPrimaryPurple
                    )
                    Text(
                        text = "Alamat: $kosAddress\nKamar: $roomName\nSewa: $rentPriceText / Bulan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = TextDark,
                        lineHeight = 18.sp
                    )

                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Wifi,
                            contentDescription = null,
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (housingDetails.facilities.isNotEmpty()) {
                                "Fasilitas: ${housingDetails.facilities.joinToString(", ")}"
                            } else {
                                "Fasilitas kos mengikuti rincian properti"
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        val ownerDisplay = housingDetails.ownerName.ifBlank { "Pemilik $kosName" }
                        val ownerContact = housingDetails.ownerPhone.ifBlank { "-" }
                        Text(
                            text = "Pengelola: $ownerDisplay ($ownerContact)",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextDark
                        )
                    }

                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

                    Text(
                        text = "Peraturan Kos:\n1. Jam malam bertamu maks pkl 22.00 WIB.\n2. Wajib menjaga kebersihan dan ketertiban.\n3. Hemat penggunaan listrik & air.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showHousingInfoDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Mengerti",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color.White
        )
    }

    // 4. Dialog Detail Pengumuman
    selectedAnnouncement?.let { ann ->
        AlertDialog(
            onDismissRequest = { selectedAnnouncement = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = ann.icon,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = ann.title,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = TextDark
                    )
                }
            },
            text = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = ann.timeText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = ann.fullContent,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        color = TextDark,
                        lineHeight = 19.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedAnnouncement = null },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Tutup",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            shape = RoundedCornerShape(22.dp),
            containerColor = Color.White
        )
    }

    // 5. Dialog Lihat Semua Pengumuman
    if (showAllAnnouncementsDialog) {
        AlertDialog(
            onDismissRequest = { showAllAnnouncementsDialog = false },
            title = {
                Text(
                    text = "Daftar Pengumuman Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                val scrollState = rememberScrollState()
                Column(
                    modifier = Modifier
                        .heightIn(max = 400.dp)
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    announcementsList.forEach { ann ->
                        TenantAnnouncementCard(
                            icon = ann.icon,
                            title = ann.title,
                            description = ann.description,
                            timeText = ann.timeText,
                            onClick = {
                                showAllAnnouncementsDialog = false
                                selectedAnnouncement = ann
                            }
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAllAnnouncementsDialog = false }) {
                    Text(
                        text = "Tutup",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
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
        // 1. Header Ungu Lengkung Organik
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(TenantHeaderWaveShape())
                    .background(
                        Brush.verticalGradient(
                            listOf(TenantHeaderGradientStart, TenantHeaderGradientEnd)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 48.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Avatar & Salam
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Avatar Bulat
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { showProfileDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentProfile?.avatarUrl,
                                    contentDescription = "Foto Profil",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                val initial = tenantName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "P"
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp)
                                        .clip(CircleShape)
                                        .background(SoftLavenderBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initial,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TenantPrimaryPurple
                                    )
                                }
                            }
                        }

                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                text = "Selamat datang,",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tenantName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                letterSpacing = (-0.4).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))

                            // Badge Putih "Penghuni Kos"
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White)
                                    .clickable { showProfileDialog = true }
                                    .padding(horizontal = 11.dp, vertical = 4.dp)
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
                                        color = TenantPrimaryPurple,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Dua Tombol Aksi Bulat di Kanan Atas (Pesan & Profil)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Tombol WhatsApp Pemilik
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    WhatsAppHelper.openWhatsApp(
                                        context = context,
                                        phone = housingDetails.ownerPhone,
                                        message = "Halo Pemilik $kosName, saya $tenantName penghuni $roomName.",
                                        emptyPhoneMessage = "Nomor WhatsApp pemilik $kosName belum tersedia."
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_whatsapp),
                                contentDescription = "WhatsApp Pemilik",
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(21.dp)
                            )
                        }

                        // Tombol Profil / Menu
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable { onNavigateToProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = "Profil Penghuni",
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Kartu Utama Informasi Kos & Kamar Dihuni
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 10.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = Color(0x1F22185C)
                    )
                    .clickable { onNavigateToHousingInfo() },
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Foto Kos dengan Badge Hijau "Aktif"
                    val resolvedPhotoModel = if (
                        kosPhotoAsset.startsWith("http://") ||
                        kosPhotoAsset.startsWith("https://") ||
                        kosPhotoAsset.startsWith("file:///")
                    ) {
                        kosPhotoAsset
                    } else {
                        "file:///android_asset/$kosPhotoAsset"
                    }
                    Box(
                        modifier = Modifier
                            .width(96.dp)
                            .height(104.dp)
                            .clip(RoundedCornerShape(16.dp))
                    ) {
                        AsyncImage(
                            model = resolvedPhotoModel,
                            contentDescription = kosName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )

                        // Badge "Aktif" di Kiri Bawah Foto
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(5.dp)
                                .clip(RoundedCornerShape(50))
                                .background(ActiveBadgeGreen)
                                .padding(horizontal = 7.dp, vertical = 2.5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                                Text(
                                    text = "Aktif",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Detail Kos & Kamar
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = kosName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(3.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = kosAddress,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Baris Informasi Kamar & Harga Sewa yang Responsif
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Nomor Kamar
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Bed,
                                        contentDescription = null,
                                        tint = TenantPrimaryPurple,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "No. Kamar",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = roomName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 6.dp)
                                    .width(1.dp)
                                    .height(26.dp)
                                    .background(Color(0xFFEBE8F5))
                            )

                            // Harga Sewa
                            Column(modifier = Modifier.weight(1.15f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReceiptLong,
                                        contentDescription = null,
                                        tint = TenantPrimaryPurple,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Harga Sewa",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        color = TextMuted,
                                        maxLines = 1
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = rentPriceText,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = "/bln",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        color = Color(0xFF9CA3AF),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Tagihan Bulan Ini
        item {
            Spacer(modifier = Modifier.height(20.dp))

            // Header Bagian
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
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
                        text = "Tagihan Bulan Ini",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Text(
                    text = "Lihat Detail",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TenantPrimaryPurple,
                    modifier = Modifier.clickable {
                        onNavigateToBills()
                    }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Kartu Tagihan
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .shadow(
                        elevation = 3.dp,
                        shape = RoundedCornerShape(22.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Icon Kalender Ungu
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(13.dp))
                                    .background(SoftLavenderBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    text = billAmountText,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = TenantPrimaryPurple,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Jatuh Tempo : $dueDateText",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TenantPrimaryPurple,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        // Dynamic Status Badge: Belum Dibayar / Menunggu / Lunas
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    when {
                                        isPaidBill -> Color(0xFFDCFCE7)
                                        isWaitingBill -> SoftLavenderBg
                                        else -> PendingBadgeBg
                                    }
                                )
                                .border(
                                    1.dp,
                                    when {
                                        isPaidBill -> Color(0xFF86EFAC)
                                        isWaitingBill -> CardBorderColor
                                        else -> PendingBadgeBorder
                                    },
                                    RoundedCornerShape(50)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isPaidBill -> Icons.Default.CheckCircle
                                        isWaitingBill -> Icons.Default.Schedule
                                        else -> Icons.Default.Error
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isPaidBill -> Color(0xFF16A34A)
                                        isWaitingBill -> TenantPrimaryPurple
                                        else -> PendingBadgeText
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = when {
                                        isPaidBill -> "Lunas"
                                        isWaitingBill -> "Menunggu Verifikasi"
                                        else -> "Belum Dibayar"
                                    },
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = when {
                                        isPaidBill -> Color(0xFF16A34A)
                                        isWaitingBill -> TenantPrimaryPurple
                                        else -> PendingBadgeText
                                    },
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Tombol Bayar Tagihan
                    Button(
                        onClick = onNavigateToBills,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isPaidBill) Color(0xFF16A34A) else TenantPrimaryPurple
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = if (isPaidBill) "Tagihan Telah Lunas" else "Bayar Tagihan Sekarang",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Akses Cepat (4 Menu Utama Penghuni)
        item {
            Spacer(modifier = Modifier.height(20.dp))

            // Header Akses Cepat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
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
                    text = "Akses Cepat",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 4 Tombol Akses Cepat
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TenantQuickAccessCard(
                    assetName = "tagihansaya.webp",
                    title = "Tagihan\nSaya",
                    onClick = onNavigateToBills,
                    modifier = Modifier.weight(1f)
                )

                TenantQuickAccessCard(
                    assetName = "riwayatbayar.webp",
                    title = "Riwayat\nTagihan",
                    onClick = onNavigateToInvoiceHistory,
                    modifier = Modifier.weight(1f)
                )

                TenantQuickAccessCard(
                    assetName = "pengaduan.webp",
                    title = "Pengaduan\nFasilitas",
                    onClick = onNavigateToComplaint,
                    modifier = Modifier.weight(1f)
                )

                TenantQuickAccessCard(
                    assetName = "infohunian.webp",
                    title = "Info\nHunian",
                    onClick = onNavigateToHousingInfo,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 5. Informasi Terbaru
        item {
            Spacer(modifier = Modifier.height(20.dp))

            // Header Informasi Terbaru
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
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
                        text = "Informasi Terbaru",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                Text(
                    text = "Lihat semua",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TenantPrimaryPurple,
                    modifier = Modifier.clickable {
                        showAllAnnouncementsDialog = true
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Daftar Kartu Informasi
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                announcementsList.take(2).forEach { ann ->
                    TenantAnnouncementCard(
                        icon = ann.icon,
                        title = ann.title,
                        description = ann.description,
                        timeText = ann.timeText,
                        onClick = {
                            selectedAnnouncement = ann
                        }
                    )
                }
            }
        }
    }
}

/**
 * Komponen Kartu Akses Cepat dengan Aset Gambar Asli dari Desain Figma
 */
@Composable
private fun TenantQuickAccessCard(
    assetName: String,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(QuickAccessBg)
            .border(1.dp, QuickAccessBorder, RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .padding(vertical = 10.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = "file:///android_asset/$assetName",
                contentDescription = title,
                modifier = Modifier.size(46.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                minLines = 2,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Komponen Baris Kartu Informasi / Pengumuman Pemilik Kos
 */
@Composable
private fun TenantAnnouncementCard(
    icon: ImageVector,
    title: String,
    description: String,
    timeText: String? = null,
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
            // Icon Bulat Ungu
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
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = description,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 15.sp
                )

                if (!timeText.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = Color(0xFF9CA3AF),
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = timeText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            color = Color(0xFF9CA3AF)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Detail",
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
