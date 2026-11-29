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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
        textColor = Color(0xFF5B3CEE),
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
    val status: TenantInvoiceStatus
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
    val tenantBillStatus by viewModel.tenantBillStatus.collectAsState()
    val kosName = currentProfile?.currentKosName?.ifBlank { "Kos Putra Mandiri" } ?: "Kos Putra Mandiri"
    val roomName = currentProfile?.currentRoomName?.ifBlank { "Kamar 01" } ?: "Kamar 01"
    val kosAndRoomDefault = "$kosName – $roomName"

    var searchQuery by remember { mutableStateOf("") }
    val filterTabs = listOf("Semua", "Berhasil", "Gagal", "Tertunda")
    var selectedFilter by remember { mutableStateOf("Semua") }
    var selectedInvoiceDetail by remember { mutableStateOf<TenantInvoiceRecord?>(null) }

    // Dataset riwayat tagihan (November 2026 dinamis dari status ViewModel)
    val initialRecords = remember(kosAndRoomDefault, tenantBillStatus) {
        listOf(
            TenantInvoiceRecord(
                id = "inv-11-2026",
                title = "Tagihan November 2026",
                dateText = "25 Nov 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = when {
                    tenantBillStatus.equals("Lunas", true) -> TenantInvoiceStatus.SUCCESS
                    tenantBillStatus.equals("Ditolak", true) -> TenantInvoiceStatus.FAILED
                    else -> TenantInvoiceStatus.PENDING
                }
            ),
            TenantInvoiceRecord(
                id = "inv-10-2026",
                title = "Tagihan Oktober 2026",
                dateText = "25 Okt 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.PENDING
            ),
            TenantInvoiceRecord(
                id = "inv-09-2026",
                title = "Tagihan September 2026",
                dateText = "25 Sep 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.SUCCESS
            ),
            TenantInvoiceRecord(
                id = "inv-08-2026",
                title = "Tagihan Agustus 2026",
                dateText = "25 Agt 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.SUCCESS
            ),
            TenantInvoiceRecord(
                id = "inv-07-2026",
                title = "Tagihan Juli 2026",
                dateText = "25 Jul 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.SUCCESS
            ),
            TenantInvoiceRecord(
                id = "inv-06-2026-b",
                title = "Tagihan Juni 2026",
                dateText = "26 Jun 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.SUCCESS
            ),
            TenantInvoiceRecord(
                id = "inv-06-2026-a",
                title = "Tagihan Juni 2026",
                dateText = "25 Jun 2026",
                kosAndRoom = kosAndRoomDefault,
                amountText = "Rp 750.000",
                status = TenantInvoiceStatus.FAILED
            )
        )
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

    // Modal Struk Detail Tagihan
    selectedInvoiceDetail?.let { inv ->
        AlertDialog(
            onDismissRequest = { selectedInvoiceDetail = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "Struk Pembayaran Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = TextDark
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "No. Transaksi",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        Text(
                            text = "#${inv.id.uppercase()}",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Status Transaksi",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(inv.status.bgColor)
                                .border(1.dp, inv.status.borderColor, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = inv.status.label,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = inv.status.textColor
                            )
                        }
                    }

                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)

                    Text(
                        text = inv.title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "Hunian: ${inv.kosAndRoom}\nTanggal: ${inv.dateText} • 14:20 WIB\nMetode: Transfer Bank BCA",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        color = TextDark,
                        lineHeight = 17.sp
                    )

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
                            text = inv.amountText,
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
                            text = inv.amountText,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        Toast.makeText(context, "Membagikan Struk Pembayaran ${inv.title}", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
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
            },
            dismissButton = {
                TextButton(onClick = { selectedInvoiceDetail = null }) {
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
