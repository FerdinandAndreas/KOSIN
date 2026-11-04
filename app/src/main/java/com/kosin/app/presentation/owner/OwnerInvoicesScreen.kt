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
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AlertDialog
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
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kelola Tagihan Sewa Pemilik Kos (Figma Image #19)
 */
@Composable
fun OwnerInvoicesScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invoices by viewModel.invoicesList.collectAsState()

    var selectedFilterTab by remember { mutableStateOf("Semua") }
    var selectedKosOption by remember { mutableStateOf("Semua Kos") }
    var showKosDropdown by remember { mutableStateOf(false) }
    var currentMonthYear by remember { mutableStateOf("November 2026") }

    var selectedDetailInvoice by remember { mutableStateOf<OwnerInvoiceItem?>(null) }
    var showVerifyDialog by remember { mutableStateOf(false) }

    val filteredInvoices = invoices.filter { inv ->
        when (selectedFilterTab) {
            "Belum dibayar" -> inv.status.equals("Belum dibayar", true)
            "Menunggu" -> inv.status.equals("Menunggu", true)
            "Lunas" -> inv.status.equals("Lunas", true)
            else -> true
        }
    }

    val countUnpaid = invoices.count { it.status.equals("Belum dibayar", true) }
    val countWaiting = invoices.count { it.status.equals("Menunggu", true) }
    val countPaid = 12

    // Dialog Rincian Tagihan
    if (selectedDetailInvoice != null) {
        val inv = selectedDetailInvoice!!
        AlertDialog(
            onDismissRequest = { selectedDetailInvoice = null },
            title = {
                Text(
                    text = "Detail Tagihan Sewa",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Penghuni: ${inv.tenantName}", fontWeight = FontWeight.SemiBold, color = TextDark)
                    Text("Properti: ${inv.roomInfo}", color = TextMuted)
                    Text("Nominal: ${CurrencyUtils.formatRupiah(inv.amountIdr)}", fontWeight = FontWeight.Bold, color = PrimaryPurple)
                    Text("Periode: ${inv.period}", color = TextDark)
                    Text("Status: ${inv.status}", fontWeight = FontWeight.SemiBold)
                    Text("Jatuh Tempo: ${inv.dueDate}", color = TextMuted)
                }
            },
            confirmButton = {
                if (inv.status.equals("Menunggu", true)) {
                    Button(
                        onClick = {
                            viewModel.verifyInvoicePayment(inv.id) {
                                Toast.makeText(context, "Pembayaran ${inv.tenantName} berhasil diverifikasi Lunas!", Toast.LENGTH_SHORT).show()
                                selectedDetailInvoice = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text("Verifikasi Lunas", color = Color.White)
                    }
                } else {
                    Button(
                        onClick = { selectedDetailInvoice = null },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text("Tutup", color = Color.White)
                    }
                }
            },
            dismissButton = {
                if (inv.status.equals("Menunggu", true)) {
                    TextButton(onClick = { selectedDetailInvoice = null }) {
                        Text("Tutup", color = TextDark)
                    }
                }
            }
        )
    }

    // Dialog Konfirmasi Verifikasi Pembayaran Massal
    if (showVerifyDialog) {
        AlertDialog(
            onDismissRequest = { showVerifyDialog = false },
            title = {
                Text(
                    text = "Verifikasi Pembayaran",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Terdapat $countWaiting bukti pembayaran dari penghuni yang menunggu verifikasi Anda.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val firstWaiting = invoices.firstOrNull { it.status.equals("Menunggu", true) }
                        if (firstWaiting != null) {
                            viewModel.verifyInvoicePayment(firstWaiting.id) {
                                Toast.makeText(context, "Bukti pembayaran ${firstWaiting.tenantName} telah diverifikasi Lunas!", Toast.LENGTH_LONG).show()
                            }
                        } else {
                            Toast.makeText(context, "Semua pembayaran telah diverifikasi.", Toast.LENGTH_SHORT).show()
                        }
                        showVerifyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text("Verifikasi Sekarang", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVerifyDialog = false }) {
                    Text("Batal", color = TextDark)
                }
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

        // 2. Dropdown Pemilih "Semua Kos" (Figma Image #19)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { showKosDropdown = true }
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

                    Text(
                        text = selectedKosOption,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        modifier = Modifier.weight(1f)
                    )

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(22.dp)
                    )
                }

                DropdownMenu(
                    expanded = showKosDropdown,
                    onDismissRequest = { showKosDropdown = false }
                ) {
                    listOf("Semua Kos", "Kos Putra Mandiri", "Kos Melati Indah").forEach { opt ->
                        DropdownMenuItem(
                            text = { Text(opt, fontFamily = PlusJakartaSansFamily) },
                            onClick = {
                                selectedKosOption = opt
                                showKosDropdown = false
                            }
                        )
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
                // Card 1: Belum dibayar (5)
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

                // Card 2: Menunggu verifikasi (3)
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

                // Card 3: Lunas (12)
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

        // 4. Bar Pemilih Bulan: < November 2026 >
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
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                Toast.makeText(context, "Oktober 2026", Toast.LENGTH_SHORT).show()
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

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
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

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable {
                                Toast.makeText(context, "Desember 2026", Toast.LENGTH_SHORT).show()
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
        items(filteredInvoices) { inv ->
            InvoiceCardItem(
                invoice = inv,
                onDetailClick = {
                    selectedDetailInvoice = inv
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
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
                        onClick = { showVerifyDialog = true },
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
                    .clip(RoundedCornerShape(10.dp))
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
    onDetailClick: () -> Unit
) {
    val (badgeBg, badgeText) = when (invoice.status.lowercase()) {
        "lunas" -> Color(0xFFE8F8F0) to Color(0xFF10B981)
        "menunggu" -> Color(0xFFFFE5CD) to Color(0xFFE65100)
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
            // Avatar Bulat Berbingkai Ungu
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF9F7FF))
                    .border(2.dp, PrimaryPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(28.dp)
                )
            }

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
