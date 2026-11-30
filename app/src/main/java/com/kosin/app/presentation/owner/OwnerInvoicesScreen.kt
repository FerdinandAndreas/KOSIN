package com.kosin.app.presentation.owner

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kelola Tagihan Sewa Pemilik Kos (Figma Image #19)
 * - Dropdown pilihan properti kos: menyesuaikan dengan jumlah kos pemilik (off jika hanya 1 kos, aktif jika > 1 kos).
 * - Kalender aktif interaktif: bisa geser bulan kiri/kanan dan klik kalender untuk memilih bulan & tahun secara leluasa.
 * - Terhubung langsung ke layar verifikasi pembayaran (Image #9 & #10).
 */
@Composable
fun OwnerInvoicesScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToVerification: (String) -> Unit = {},
    onNavigateToChat: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invoices by viewModel.invoicesList.collectAsState()
    val properties by viewModel.ownerProperties.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshOwnerInvoices()
        viewModel.refreshOwnerContacts()
    }

    val hasMultipleProperties = properties.size > 1

    var selectedFilterTab by remember { mutableStateOf("Semua") }
    var selectedKosOption by remember(properties) {
        mutableStateOf(if (hasMultipleProperties) "Semua Kos" else (properties.firstOrNull()?.name ?: "Belum Ada Properti"))
    }
    var showKosDropdown by remember { mutableStateOf(false) }

    // Kalender Aktif (Bulan & Tahun)
    val monthNames = remember {
        listOf(
            "Januari", "Februari", "Maret", "April", "Mei", "Juni",
            "Juli", "Agustus", "September", "Oktober", "November", "Desember"
        )
    }
    var selectedMonthIndex by remember { mutableIntStateOf(10) } // 10 = November (0-indexed)
    var selectedYear by remember { mutableIntStateOf(2026) }
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val currentMonthYear = "${monthNames[selectedMonthIndex]} $selectedYear"

    // Dialog Pemilih Bulan & Tahun Interaktif
    if (showDatePickerDialog) {
        InvoiceMonthYearPickerDialog(
            currentMonthIndex = selectedMonthIndex,
            currentYear = selectedYear,
            monthNames = monthNames,
            onDismiss = { showDatePickerDialog = false },
            onSelect = { mIndex, yVal ->
                selectedMonthIndex = mIndex
                selectedYear = yVal
                showDatePickerDialog = false
            }
        )
    }

    val filteredInvoices = invoices.filter { inv ->
        val matchesTab = when (selectedFilterTab) {
            "Belum dibayar" -> inv.status.equals("Belum dibayar", true)
            "Menunggu" -> inv.status.equals("Menunggu", true)
            "Lunas" -> inv.status.equals("Lunas", true)
            else -> true
        }

        val matchesKos = if (!hasMultipleProperties || selectedKosOption == "Semua Kos") {
            true
        } else {
            inv.roomInfo.contains(selectedKosOption, ignoreCase = true)
        }

        matchesTab && matchesKos
    }

    val countUnpaid = filteredInvoices.count { it.status.equals("Belum dibayar", true) }
    val countWaiting = filteredInvoices.count { it.status.equals("Menunggu", true) }
    val countPaid = filteredInvoices.count { it.status.equals("Lunas", true) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Top Bar: Kembali + Judul Layar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    text = "Kelola Tagihan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }
        }

        // 2. Dropdown Pemilih Kos (Aktif jika > 1 kos, Non-aktif/Off jika hanya 1 kos)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .then(
                        if (hasMultipleProperties) {
                            Modifier.clickable { showKosDropdown = true }
                        } else {
                            Modifier
                        }
                    )
                    .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Apartment,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(24.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (hasMultipleProperties) selectedKosOption else (properties.firstOrNull()?.name ?: "Belum Ada Properti"),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (hasMultipleProperties) {
                                "Ketuk untuk memilih properti (${properties.size} properti)"
                            } else {
                                "1 Properti Terdaftar"
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = if (hasMultipleProperties) PrimaryPurple else TextMuted
                        )
                    }

                    if (hasMultipleProperties) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Pilih",
                                tint = TextDark,
                                modifier = Modifier.size(22.dp)
                            )

                            DropdownMenu(
                                expanded = showKosDropdown,
                                onDismissRequest = { showKosDropdown = false }
                            ) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Semua Kos",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = if (selectedKosOption == "Semua Kos") FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedKosOption == "Semua Kos") PrimaryPurple else TextDark
                                        )
                                    },
                                    onClick = {
                                        selectedKosOption = "Semua Kos"
                                        showKosDropdown = false
                                    }
                                )

                                properties.forEach { prop ->
                                    val isSelected = selectedKosOption == prop.name
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = prop.name,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                color = if (isSelected) PrimaryPurple else TextDark
                                            )
                                        },
                                        onClick = {
                                            selectedKosOption = prop.name
                                            showKosDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 3. 3 Stat Summary Cards (Belum dibayar [Pink] | Menunggu [Orange] | Lunas [Hijau])
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Card 1: Belum dibayar
                InvoiceSummaryStatCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = Icons.Default.CalendarMonth,
                    iconBg = Color(0xFFFFDDE5),
                    iconTint = Color(0xFFE11D48),
                    count = countUnpaid.toString(),
                    label = "Belum dibayar",
                    containerColor = Color(0xFFFFF0F3),
                    borderColor = Color(0xFFFFD6DE)
                )

                // Card 2: Menunggu verifikasi
                InvoiceSummaryStatCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = Icons.Default.Schedule,
                    iconBg = Color(0xFFFFE5CD),
                    iconTint = Color(0xFFEA580C),
                    count = countWaiting.toString(),
                    label = "Menunggu\nverifikasi",
                    containerColor = Color(0xFFFFF6ED),
                    borderColor = Color(0xFFFFE5CD)
                )

                // Card 3: Lunas
                InvoiceSummaryStatCard(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    icon = Icons.Default.CheckCircle,
                    iconBg = Color(0xFFCEF2DE),
                    iconTint = Color(0xFF10B981),
                    count = countPaid.toString(),
                    label = "Lunas",
                    containerColor = Color(0xFFF0FAF4),
                    borderColor = Color(0xFFCEF2DE)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 4. Bar Pemilih Bulan Aktif: < November 2026 >
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(24.dp)),
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF1EBFF)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tombol Panah Kiri (Bulan Sebelumnya)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                if (selectedMonthIndex > 0) {
                                    selectedMonthIndex--
                                } else {
                                    selectedMonthIndex = 11
                                    selectedYear--
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Bulan Lalu",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Teks Tengah Interaktif: Klik untuk buka kalender picker
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showDatePickerDialog = true }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = "Pilih Periode",
                            tint = Color(0xFF2C225B),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = currentMonthYear,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    // Tombol Panah Kanan (Bulan Selanjutnya)
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                if (selectedMonthIndex < 11) {
                                    selectedMonthIndex++
                                } else {
                                    selectedMonthIndex = 0
                                    selectedYear++
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Bulan Depan",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 5. Filter Tabs (Semua, Belum dibayar, Menunggu, Lunas)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Semua", "Belum dibayar", "Menunggu", "Lunas").forEach { tab ->
                    val isSelected = selectedFilterTab == tab
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) PrimaryPurple else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (isSelected) PrimaryPurple else Color(0xFFE4DCFF),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { selectedFilterTab = tab }
                            .padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = tab,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextDark
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 6. Daftar Kartu Tagihan (Figma Image #19)
        if (filteredInvoices.isEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Text(
                        text = "Belum ada pembayaran atau tagihan dari penghuni pada filter ini.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        } else {
            items(filteredInvoices, key = { it.id }) { inv ->
                val tenantAvatarUrl = viewModel.resolveTenantAvatar(
                    directAvatarUrl = inv.tenantAvatarUrl,
                    tenantUid = inv.tenantUid,
                    roomId = inv.roomId,
                    tenantName = inv.tenantName,
                    rooms = roomsList
                )
                InvoiceCardItem(
                    invoice = inv,
                    avatarUrl = tenantAvatarUrl,
                    onDetailClick = {
                        onNavigateToVerification(inv.id)
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // 7. Bottom Banner: "Bukti Pembayaran Tersedia" (Figma Image #19)
        item {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .border(1.dp, Color(0xFFC7B9FF), RoundedCornerShape(22.dp)),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFF3EFFF))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFD1F4E0)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = Color(0xFF008254),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Bukti Pembayaran Tersedia",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Mohon verifikasi pembayaran penghuni tepat waktu",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = TextMuted,
                            lineHeight = 15.sp
                        )
                    }

                    Button(
                        onClick = {
                            val firstWaiting = filteredInvoices.firstOrNull { it.status.equals("Menunggu", true) }
                                ?: filteredInvoices.firstOrNull()
                            if (firstWaiting != null) {
                                onNavigateToVerification(firstWaiting.id)
                            } else {
                                Toast.makeText(context, "Tidak ada bukti pembayaran yang menunggu verifikasi.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Verifikasi\nPembayaran",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                            lineHeight = 14.sp
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dialog Modal Pemilih Bulan & Tahun Kalender Aktif
 */
@Composable
private fun InvoiceMonthYearPickerDialog(
    currentMonthIndex: Int,
    currentYear: Int,
    monthNames: List<String>,
    onDismiss: () -> Unit,
    onSelect: (Int, Int) -> Unit
) {
    var tempYear by remember { mutableIntStateOf(currentYear) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Dialog
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Pilih Periode Tagihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "Tampilkan sewa untuk bulan terpilih",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Pemilih Tahun (< 2026 >)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF1EBFF))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    IconButton(
                        onClick = { tempYear-- },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Tahun Lalu",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Text(
                        text = tempYear.toString(),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )

                    IconButton(
                        onClick = { tempYear++ },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Tahun Depan",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Grid 12 Bulan (3 Kolom x 4 Baris)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (row in 0..3) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (col in 0..2) {
                                val monthIndex = row * 3 + col
                                val isSelected = monthIndex == currentMonthIndex && tempYear == currentYear

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isSelected) PrimaryPurple else Color(0xFFF7F5FC))
                                        .border(
                                            width = 1.dp,
                                            color = if (isSelected) PrimaryPurple else Color(0xFFE4DCFF),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            onSelect(monthIndex, tempYear)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = monthNames[monthIndex].take(3),
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else TextDark
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Tombol "Bulan Ini"
                TextButton(
                    onClick = {
                        onSelect(10, 2026) // November 2026
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Kembali ke Bulan Ini (November 2026)",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }
        }
    }
}

@Composable
private fun InvoiceSummaryStatCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    count: String,
    label: String,
    containerColor: Color,
    borderColor: Color
) {
    Card(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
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
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                color = TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
private fun InvoiceCardItem(
    invoice: OwnerInvoiceItem,
    avatarUrl: String? = null,
    onDetailClick: () -> Unit
) {
    val (badgeBg, badgeText) = when (invoice.status.lowercase()) {
        "lunas" -> Color(0xFFE8F8F0) to Color(0xFF10B981)
        "menunggu" -> Color(0xFFFFE5CD) to Color(0xFFE65100)
        "ditolak" -> Color(0xFFFFECEC) to Color(0xFFDC2626)
        else -> Color(0xFFFFD6E0) to Color(0xFFD81B60)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar Foto Profil Penghuni
            com.kosin.app.core.components.TenantAvatarBadge(
                name = invoice.tenantName,
                avatarUrl = avatarUrl,
                size = 54.dp,
                backgroundColor = Color(0xFFF9F7FF),
                borderColor = PrimaryPurple,
                borderWidth = 2.dp,
                textColor = PrimaryPurple,
                fontSize = 20.sp
            )

            Spacer(modifier = Modifier.width(14.dp))

            // Info Detail Tagihan
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = invoice.tenantName,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Text(
                    text = invoice.roomInfo,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    color = TextMuted
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = CurrencyUtils.formatRupiah(invoice.amountIdr),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1B1736)
                )

                Text(
                    text = invoice.period,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = TextMuted
                )
            }

            // Status Badge & Tombol "Lihat Detail"
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Badge Status
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = invoice.status,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }

                // Tombol "Lihat Detail"
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(SoftPurpleBg)
                        .clickable { onDetailClick() }
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Lihat Detail",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }
        }
    }
}
