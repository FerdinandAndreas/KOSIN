package com.kosin.app.presentation.tenant

import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.components.ProofImageDisplay
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.OwnerViewModel

private val TenantPrimaryPurple = Color(0xFF6C5CE7)
private val TenantBackground = Color(0xFFF9F8FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val InfoBoxBg = Color(0xFFF4F0FD)
private val InfoBoxBorder = Color(0xFFE2D9FA)

enum class TenantInvoiceStatus(
    val label: String,
    val textColor: Color,
    val bgColor: Color,
    val borderColor: Color
) {
    PENDING(
        label = "Tertunda",
        textColor = Color(0xFF6C5CE7),
        bgColor = Color(0xFFEDE9FE),
        borderColor = Color(0xFFDDD6FE)
    ),
    SUCCESS(
        label = "Berhasil",
        textColor = Color(0xFF16A34A),
        bgColor = Color(0xFFDCFCE7),
        borderColor = Color(0xFFBBF7D0)
    ),
    FAILED(
        label = "Gagal",
        textColor = Color(0xFFDC2626),
        bgColor = Color(0xFFFEE2E2),
        borderColor = Color(0xFFFECACA)
    )
}

data class TenantInvoiceRecord(
    val id: String,
    val title: String,
    val dateText: String,
    val kosAndRoom: String,
    val amountText: String,
    val status: TenantInvoiceStatus,
    val statusRaw: String = "",
    val proofImageUrl: String? = null,
    val paymentMethod: String = "",
    val paymentDate: String = "",
    val bankAccountNumber: String = "",
    val bankAccountTargetName: String = "",
    val rejectionReason: String? = null
)

/**
 * Layar Riwayat Tagihan / Pembayaran Penghuni Kos
 */
@Composable
fun TenantInvoiceHistoryScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingContext by viewModel.tenantHousingContext.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()
    val tenantInvoicesList by viewModel.tenantInvoicesList.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshTenantData()
    }

    val kosName = housingDetails.kosName.ifBlank { housingContext.kosName }.ifBlank { currentProfile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
    val roomName = housingDetails.roomName.ifBlank { housingContext.roomName }.ifBlank { currentProfile?.currentRoomName.orEmpty() }.ifBlank { "-" }
    val kosAndRoomDefault = "$kosName – $roomName"

    var searchQuery by remember { mutableStateOf("") }
    val filterTabs = listOf("Semua", "Berhasil", "Gagal", "Tertunda")
    var selectedFilter by remember { mutableStateOf("Semua") }
    var selectedInvoiceDetail by remember { mutableStateOf<TenantInvoiceRecord?>(null) }

    // Dataset riwayat tagihan nyata dari Firestore (SYNC-07 & BUG-15: bebas duplikat Juni & kontradiksi Oktober)
    val initialRecords = remember(tenantInvoicesList, kosAndRoomDefault) {
        tenantInvoicesList.map { inv ->
            TenantInvoiceRecord(
                id = inv.id,
                title = "Tagihan ${inv.period}",
                dateText = inv.dueDate.ifBlank { inv.paymentDate.ifBlank { "-" } },
                kosAndRoom = inv.roomInfo.ifBlank { kosAndRoomDefault },
                amountText = com.kosin.app.core.util.CurrencyUtils.formatRupiah(inv.amountIdr),
                status = when {
                    inv.status.equals("Lunas", true) -> TenantInvoiceStatus.SUCCESS
                    inv.status.equals("Ditolak", true) -> TenantInvoiceStatus.FAILED
                    else -> TenantInvoiceStatus.PENDING
                },
                statusRaw = inv.status,
                proofImageUrl = inv.proofImageUrl,
                paymentMethod = inv.paymentMethod,
                paymentDate = inv.paymentDate,
                bankAccountNumber = inv.bankAccountNumber,
                bankAccountTargetName = inv.bankAccountTargetName,
                rejectionReason = inv.rejectionReason
            )
        }
    }

    // Filter daftar
    val filteredRecords = initialRecords.filter { item ->
        val matchesTab = when (selectedFilter) {
            "Semua" -> true
            "Berhasil" -> item.status == TenantInvoiceStatus.SUCCESS
            "Gagal" -> item.status == TenantInvoiceStatus.FAILED
            "Tertunda" -> item.status == TenantInvoiceStatus.PENDING
            else -> true
        }

        val matchesSearch = if (searchQuery.isBlank()) {
            true
        } else {
            item.title.contains(searchQuery, ignoreCase = true) ||
                    item.dateText.contains(searchQuery, ignoreCase = true) ||
                    item.amountText.contains(searchQuery, ignoreCase = true) ||
                    item.kosAndRoom.contains(searchQuery, ignoreCase = true)
        }

        matchesTab && matchesSearch
    }

    // Bottom Sheet Struk & Riwayat Bukti Pembayaran (full lebar, muncul dari bawah, tidak sepenuh layar)
    selectedInvoiceDetail?.let { inv ->
        TenantInvoiceReceiptBottomSheet(
            invoice = inv,
            onShare = {
                Toast.makeText(
                    context,
                    "Membagikan Struk Pembayaran ${inv.title}",
                    Toast.LENGTH_SHORT
                ).show()
            },
            onDismiss = { selectedInvoiceDetail = null }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // 1. Header: Tombol Kembali + Teks Judul + Ilustrasi 3D Dokumen di Kanan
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
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.weight(1f)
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
                            text = "Riwayat Tagihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Lihat semua riwayat pembayaran\ntagihan kos Anda",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Ilustrasi 3D Bukti/Dokumen di Kanan Atas
                AsyncImage(
                    model = "file:///android_asset/riwayatbayar.webp",
                    contentDescription = "Riwayat Tagihan",
                    modifier = Modifier.size(80.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // 2. Bar Pencarian Rounded Pill
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(25.dp),
                            spotColor = Color(0x14201658)
                        )
                        .clip(RoundedCornerShape(25.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE5DEFA), RoundedCornerShape(25.dp))
                        .padding(horizontal = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            modifier = Modifier.weight(1f),
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Normal,
                                color = TextDark
                            ),
                            cursorBrush = SolidColor(TenantPrimaryPurple),
                            singleLine = true,
                            decorationBox = { innerTextField ->
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari riwayat pembayaran...",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        color = Color(0xFF9CA3AF)
                                    )
                                }
                                innerTextField()
                            }
                        )

                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus",
                                tint = Color(0xFF9CA3AF),
                                modifier = Modifier
                                    .size(18.dp)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            }
        }

        // 3. Filter Chips: Semua, Berhasil, Gagal, Tertunda
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                filterTabs.forEach { tabName ->
                    val isSelected = selectedFilter == tabName
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) TenantPrimaryPurple else Color.White)
                            .then(
                                if (!isSelected) Modifier.border(
                                    1.dp,
                                    Color(0xFFE5DEFA),
                                    RoundedCornerShape(20.dp)
                                ) else Modifier
                            )
                            .clickable { selectedFilter = tabName }
                            .padding(horizontal = 16.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tabName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (isSelected) Color.White else TextDark
                        )
                    }
                }
            }
        }

        // 4. Daftar Kartu Riwayat Tagihan
        if (filteredRecords.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Tidak ada riwayat pembayaran yang cocok.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            items(filteredRecords, key = { it.id }) { item ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                ) {
                    TenantInvoiceCardItem(
                        item = item,
                        onClick = { selectedInvoiceDetail = item }
                    )
                }
            }
        }

        // 5. Kotak Informasi di Bagian Bawah
        item {
            Spacer(modifier = Modifier.height(14.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = InfoBoxBg),
                border = BorderStroke(1.dp, InfoBoxBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Ikon Informasi Ungu Solid
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(TenantPrimaryPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = "Informasi",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Garis Pemisah Ungu
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(TenantPrimaryPurple)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    // Teks Keterangan Informasi
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Informasi",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Klik pada salah satu kartu tagihan untuk melihat struk rinci pembayaran.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TenantPrimaryPurple,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu Satuan Riwayat Tagihan
 */
@Composable
private fun TenantInvoiceCardItem(
    item: TenantInvoiceRecord,
    onClick: () -> Unit = {}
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
            // Icon Kalender dengan Badge Status di Sudut
            Box(modifier = Modifier.size(48.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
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

                // Badge bulat kecil di sudut kanan bawah ikon kalender
                Box(
                    modifier = Modifier
                        .size(17.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(item.status.textColor)
                        .border(1.5.dp, Color.White, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    when (item.status) {
                        TenantInvoiceStatus.PENDING -> {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        TenantInvoiceStatus.SUCCESS -> {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                        TenantInvoiceStatus.FAILED -> {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(10.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Kolom Detail Tagihan
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(3.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.dateText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Home,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = item.kosAndRoom,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!item.proofImageUrl.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = "Bukti foto terlampir",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TenantPrimaryPurple
                        )
                    }
                }
            }

            // Pembatas Vertikal Tipis
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(38.dp)
                    .background(Color(0xFFEBE8F5))
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Kolom Nominal & Pill Status
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = item.amountText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(5.dp))

                // Pill Badge Status (Tertunda, Berhasil, Gagal)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(item.status.bgColor)
                        .border(1.dp, item.status.borderColor, RoundedCornerShape(50))
                        .padding(horizontal = 8.dp, vertical = 2.5.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        when (item.status) {
                            TenantInvoiceStatus.PENDING -> {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = item.status.textColor,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            TenantInvoiceStatus.SUCCESS -> {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = item.status.textColor,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                            TenantInvoiceStatus.FAILED -> {
                                Icon(
                                    imageVector = Icons.Default.Cancel,
                                    contentDescription = null,
                                    tint = item.status.textColor,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }

                        Text(
                            text = item.status.label,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = item.status.textColor
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TenantInvoiceReceiptBottomSheet(
    invoice: TenantInvoiceRecord,
    onShare: () -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val maxSheetHeight = (screenHeightDp * 0.76f).dp
    val hasProofPhoto = !invoice.proofImageUrl.isNullOrBlank()
    val methodText = invoice.paymentMethod.ifBlank { "Belum dipilih" }
    val paymentDateText = invoice.paymentDate.ifBlank { invoice.dateText }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = Dp.Unspecified,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 42.dp, height = 4.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE0DAF5))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(SoftLavenderBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Receipt,
                            contentDescription = null,
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Detail & Bukti Tagihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = TextDark
                        )
                        Text(
                            text = "No. Transaksi #${invoice.id.uppercase()}",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = TextMuted
                    )
                }
            }

            HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

            // Scrollable Body
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Summary Banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF6F3FF))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = invoice.title,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = invoice.amountText,
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = TenantPrimaryPurple
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(invoice.status.bgColor)
                            .border(1.dp, invoice.status.borderColor, RoundedCornerShape(50))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (invoice.statusRaw.isNotBlank() && invoice.status == TenantInvoiceStatus.PENDING) {
                                invoice.statusRaw
                            } else {
                                invoice.status.label
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = invoice.status.textColor
                        )
                    }
                }

                // Alasan penolakan (jika ditolak pemilik)
                if (invoice.status == TenantInvoiceStatus.FAILED && !invoice.rejectionReason.isNullOrBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFFEF2F2))
                            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(14.dp))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(18.dp)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Alasan Penolakan",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFFDC2626)
                            )
                            Text(
                                text = invoice.rejectionReason,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = Color(0xFF7F1D1D),
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                // Riwayat Foto Bukti Pembayaran yang Diunggah
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFFCFBFF))
                        .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Image,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Bukti Pembayaran Diunggah",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = TextDark
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (hasProofPhoto) Color(0xFFDCFCE7) else Color(0xFFF3F0FF)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = if (hasProofPhoto) "Foto Terlampir" else "Belum Diunggah",
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 10.5.sp,
                                color = if (hasProofPhoto) Color(0xFF16A34A) else TenantPrimaryPurple
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFF4F1FD))
                            .border(1.dp, CardBorderColor, RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        ProofImageDisplay(
                            proofUrl = invoice.proofImageUrl,
                            contentDescription = "Bukti pembayaran ${invoice.title}",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Fit,
                            emptyMessage = "Belum ada foto bukti pembayaran yang diunggah untuk tagihan ini."
                        )
                    }

                    if (hasProofPhoto) {
                        Text(
                            text = "Dikirim via $methodText • $paymentDateText",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Detail Transaksi
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ReceiptDetailRow(
                        icon = Icons.Default.Home,
                        label = "Hunian & Kamar",
                        value = invoice.kosAndRoom
                    )
                    ReceiptDetailRow(
                        icon = Icons.Default.CalendarMonth,
                        label = "Tanggal",
                        value = paymentDateText
                    )
                    ReceiptDetailRow(
                        icon = Icons.Default.AccountBalanceWallet,
                        label = "Metode",
                        value = methodText
                    )
                    if (invoice.bankAccountNumber.isNotBlank()) {
                        ReceiptDetailRow(
                            icon = Icons.Default.AccountBalance,
                            label = "Tujuan Transfer",
                            value = invoice.bankAccountNumber
                        )
                    }
                    if (invoice.bankAccountTargetName.isNotBlank()) {
                        ReceiptDetailRow(
                            icon = Icons.Default.Person,
                            label = "Atas Nama",
                            value = invoice.bankAccountTargetName
                        )
                    }

                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Biaya Sewa Kamar",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted
                        )
                        Text(
                            text = invoice.amountText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextDark
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Biaya Layanan & Kebersihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted
                        )
                        Text(
                            text = "Rp 0",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextDark
                        )
                    }

                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Total Pembayaran",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = invoice.amountText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                    }
                }
            }

            HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

            // Bottom Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Text(
                        text = "Tutup",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = TenantPrimaryPurple
                    )
                }

                Button(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1.3f)
                        .height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Bagikan Struk",
                            fontFamily = PlusJakartaSansFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = TenantPrimaryPurple,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                color = TextMuted
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 12.5.sp,
            color = TextDark,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f)
        )
    }
}
