package com.kosin.app.presentation.owner

import android.widget.Toast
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Visibility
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
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.R
import com.kosin.app.core.components.KosinNotificationItem
import com.kosin.app.core.components.NotificationCenterFullFrame
import com.kosin.app.core.components.NotificationVisualType
import com.kosin.app.core.components.ProofImageDisplay
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.WhatsAppHelper

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val LightPurpleBox = Color(0xFFF4F0FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)
private val StatusOrange = Color(0xFFE65100)
private val StatusOrangeBg = Color(0xFFFFF1E6)
private val StatusGreen = Color(0xFF10B981)
private val StatusGreenBg = Color(0xFFEFFBF4)
private val StatusRed = Color(0xFFDC2626)
private val StatusRedBg = Color(0xFFFFECEC)

/**
 * Layar Verifikasi Pembayaran Tagihan Sewa
 * Mendukung 3 kondisi lengkap:
 * 1. Menunggu Verifikasi (Figma Image #9)
 * 2. Lunas / Telah Diverifikasi (Figma Image #10)
 * 3. Belum Dibayar / Lewat Jatuh Tempo (dengan opsi penagihan via Chat & WhatsApp)
 */
@Composable
fun OwnerPaymentVerificationScreen(
    invoiceId: String,
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToChat: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val invoices by viewModel.invoicesList.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshOwnerContacts()
    }
    val invoice = remember(invoiceId, invoices) {
        viewModel.getInvoiceById(invoiceId) ?: invoices.firstOrNull() ?: OwnerInvoiceItem(
            id = invoiceId,
            tenantName = "Data Tagihan Tidak Ditemukan",
            roomInfo = "Properti Kos",
            amountIdr = 0,
            status = "Belum dibayar",
            hasProof = false,
            tenantPhone = "",
            chatId = ""
        )
    }

    var selectedDecision by remember { mutableStateOf("Setujui") } // "Setujui", "Tolak", "Tunggu"
    var showProofDialog by remember { mutableStateOf(false) }
    var showNotificationsFrame by remember { mutableStateOf(false) }
    var readPaymentNotifIds by remember { mutableStateOf(setOf<String>()) }

    val paymentNotificationItems = remember(invoice, invoices) {
        buildList {
            add(
                KosinNotificationItem(
                    id = "pay-curr-${invoice.id}-${invoice.status}",
                    category = "Tagihan Ini",
                    title = "${invoice.tenantName} • ${invoice.status}",
                    message = "Periode ${invoice.period} senilai ${CurrencyUtils.formatRupiah(invoice.amountIdr)} (${invoice.roomInfo}).",
                    timeLabel = invoice.paymentDate.ifBlank { invoice.dueDate }.ifBlank { "Aktif" },
                    visualType = NotificationVisualType.BILLING
                )
            )
            invoices
                .filter { it.id != invoice.id && it.status.equals("Menunggu", ignoreCase = true) }
                .take(3)
                .forEach { pendingInv ->
                    add(
                        KosinNotificationItem(
                            id = "pay-wait-${pendingInv.id}",
                            category = "Menunggu",
                            title = "Menunggu Verifikasi: ${pendingInv.tenantName}",
                            message = "${pendingInv.roomInfo} • ${CurrencyUtils.formatRupiah(pendingInv.amountIdr)} (${pendingInv.period}).",
                            timeLabel = "Perlu Cek",
                            visualType = NotificationVisualType.BILLING,
                            actionLabel = "Kembali ke Daftar Tagihan",
                            onClickAction = {
                                showNotificationsFrame = false
                                onNavigateBack()
                            }
                        )
                    )
                }
            val unpaidCount = invoices.count { it.status.equals("Belum dibayar", ignoreCase = true) }
            if (unpaidCount > 0) {
                add(
                    KosinNotificationItem(
                        id = "pay-unpaid-summary-$unpaidCount",
                        category = "Pengingat",
                        title = "$unpaidCount Tagihan Belum Dibayar",
                        message = "Terdapat $unpaidCount tagihan sewa yang belum dilunasi penghuni. Anda dapat mengirim pengingat melalui Chat atau WhatsApp.",
                        timeLabel = "Pantau",
                        visualType = NotificationVisualType.ANNOUNCEMENT
                    )
                )
            }
            add(
                KosinNotificationItem(
                    id = "pay-verify-guide",
                    category = "Info",
                    title = "Panduan Verifikasi Bukti Transfer",
                    message = "Pastikan nominal transfer, tanggal transaksi, serta rekening tujuan sesuai sebelum menyetujui pembayaran.",
                    timeLabel = "Info KOSIN",
                    visualType = NotificationVisualType.SECURITY
                )
            )
        }
    }
    val hasUnreadPaymentNotifs = paymentNotificationItems.any { it.id !in readPaymentNotifIds }

    if (showNotificationsFrame) {
        NotificationCenterFullFrame(
            headerTitle = "Notifikasi Pembayaran",
            items = paymentNotificationItems,
            readIds = readPaymentNotifIds,
            onMarkAsRead = { id -> readPaymentNotifIds = readPaymentNotifIds + id },
            onMarkAllAsRead = { readPaymentNotifIds = paymentNotificationItems.map { it.id }.toSet() },
            onDismiss = { showNotificationsFrame = false }
        )
    }

    // Bottom Sheet Bukti Pembayaran (lebar penuh dari bawah, tidak sepenuh layar)
    if (showProofDialog) {
        PaymentReceiptBottomSheet(
            invoice = invoice,
            onDismiss = { showProofDialog = false }
        )
    }

    val isPending = invoice.status.equals("Menunggu", ignoreCase = true)
    val isPaid = invoice.status.equals("Lunas", ignoreCase = true)
    val isRejected = invoice.status.equals("Ditolak", ignoreCase = true)
    val isUnpaid = invoice.status.equals("Belum dibayar", ignoreCase = true)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFBFBFE))
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 36.dp)
        ) {
            // 1. Top Bar: Kembali + Judul Layar + Lonceng Notifikasi (Figma Image #9 & #10)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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

                    Text(
                        text = if (isUnpaid) "Detail Tagihan Sewa" else if (isRejected) "Status Penolakan" else "Verifikasi Pembayaran",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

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
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        if (hasUnreadPaymentNotifs) {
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

            // 2. Card 1: Identitas Penyewa & Info Kamar (Figma Image #9 & #10)
            item {
                Spacer(modifier = Modifier.height(6.dp))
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
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Avatar Foto Profil Penghuni
                        val tenantAvatarUrl = viewModel.resolveTenantAvatar(
                            directAvatarUrl = invoice.tenantAvatarUrl,
                            tenantUid = invoice.tenantUid,
                            roomId = invoice.roomId,
                            tenantName = invoice.tenantName,
                            rooms = roomsList
                        )
                        com.kosin.app.core.components.TenantAvatarBadge(
                            name = invoice.tenantName,
                            avatarUrl = tenantAvatarUrl,
                            size = 64.dp,
                            backgroundColor = Color(0xFFF9F7FF),
                            borderColor = PrimaryPurple,
                            borderWidth = 2.dp,
                            textColor = PrimaryPurple,
                            fontSize = 22.sp
                        )

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = invoice.tenantName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = "Penghuni - ${invoice.roomInfo.substringAfter(" - ").ifBlank { "Kamar 01" }}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = PrimaryPurple
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEDE7FF))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Home,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = invoice.roomInfo.substringBefore(" - ").ifBlank { invoice.kosName.ifBlank { "Properti Kos" } },
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Card 2: Detail Tagihan (Periode & Jumlah Tagihan) (Image #9 & #10)
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Text(
                            text = "Detail Tagihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Sisi Kiri: Periode Tagihan
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFEDE8FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Periode Tagihan",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.5.sp,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = invoice.period,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )
                                }
                            }

                            VerticalDivider(
                                modifier = Modifier.height(36.dp),
                                color = Color(0xFFE4DCFF)
                            )

                            // Sisi Kanan: Jumlah Tagihan
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFFEDE8FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalanceWallet,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                Column {
                                    Text(
                                        text = "Jumlah Tagihan",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.5.sp,
                                        color = TextMuted
                                    )
                                    Text(
                                        text = CurrencyUtils.formatRupiah(invoice.amountIdr),
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Card 3: Status Pembayaran (Dinamis: Menunggu, Lunas, atau Belum Dibayar)
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEDE8FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPaid) Icons.Default.Description else if (isPending) Icons.Default.Schedule else Icons.Default.ErrorOutline,
                                    contentDescription = null,
                                    tint = if (isPaid) StatusGreen else if (isPending) PrimaryPurple else StatusRed,
                                    modifier = Modifier.size(17.dp)
                                )
                            }

                            Text(
                                text = "Status Pembayaran",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when {
                            // KONDISI 1: MENUNGGU VERIFIKASI (IMAGE #9)
                            isPending -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(StatusOrangeBg)
                                        .border(1.dp, Color(0xFFFFCC99), RoundedCornerShape(14.dp))
                                        .padding(vertical = 12.dp, horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = StatusOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Menunggu Verifikasi",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = StatusOrange
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                Text(
                                    text = "Bukti pembayaran telah diterima dan sedang diverifikasi oleh pemilik",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    color = PrimaryPurple,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // KONDISI 2: LUNAS / TELAH DIVERIFIKASI (IMAGE #10)
                            isPaid -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(StatusGreenBg)
                                        .border(1.dp, Color(0xFF86EFAC), RoundedCornerShape(14.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(StatusGreen),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            Column {
                                                Text(
                                                    text = "Lunas",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StatusGreen
                                                )
                                                Text(
                                                    text = "Pembayaran telah diverifikasi",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.5.sp,
                                                    color = Color(0xFF047857)
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CalendarMonth,
                                                contentDescription = null,
                                                tint = Color(0xFF047857),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = invoice.paymentDate,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.sp,
                                                color = Color(0xFF047857),
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                            }

                            // KONDISI 3: DITOLAK
                            isRejected -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(StatusRedBg)
                                        .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(14.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(StatusRed),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Close,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            Column {
                                                Text(
                                                    text = "Pembayaran Ditolak",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StatusRed
                                                )
                                                Text(
                                                    text = "Bukti transfer tidak valid atau belum sah",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.5.sp,
                                                    color = Color(0xFFB91C1C)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Ditolak",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusRed
                                            )
                                        }
                                    }
                                }
                            }

                            // KONDISI 4: BELUM DIBAYAR / MENUNGGAK
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(StatusRedBg)
                                        .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(14.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .background(StatusRed),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }

                                            Column {
                                                Text(
                                                    text = "Belum Dibayar",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 16.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = StatusRed
                                                )
                                                Text(
                                                    text = "Penghuni belum transfer sewa",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.5.sp,
                                                    color = Color(0xFFB91C1C)
                                                )
                                            }
                                        }

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(Color.White)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "Tempo: ${invoice.dueDate}",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = StatusRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 5. Card 4: Bukti Pembayaran / Detail Pembayaran
            if (isPaid) {
                // Tampilan Detail Pembayaran Lengkap (Figma Image #10)
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEDE8FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Text(
                                    text = "Detail Pembayaran",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            PaymentInfoRow(
                                icon = Icons.Default.AccountBalance,
                                label = "Metode Pembayaran",
                                value = invoice.paymentMethod
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            PaymentInfoRow(
                                icon = Icons.Default.AccountBalanceWallet,
                                label = "Nomor Rekening",
                                value = invoice.bankAccountNumber
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            PaymentInfoRow(
                                icon = Icons.Default.Person,
                                label = "Nama Tujuan",
                                value = invoice.bankAccountTargetName
                            )

                            Spacer(modifier = Modifier.height(14.dp))
                            HorizontalDivider(color = Color(0xFFF1EBFF), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(14.dp))

                            // Baris Bukti Pembayaran dengan tombol Lihat Bukti
                            Text(
                                text = "Bukti Pembayaran",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BankReceiptPreviewThumbnail(
                                    invoice = invoice,
                                    onClick = { showProofDialog = true }
                                )

                                OutlinedButton(
                                    onClick = { showProofDialog = true },
                                    shape = RoundedCornerShape(20.dp),
                                    border = ButtonDefaults.outlinedButtonBorder().copy(
                                        brush = androidx.compose.ui.graphics.SolidColor(PrimaryPurple)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryPurple)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Lihat Bukti",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Catatan Ungu di Bagian Bawah (Figma Image #10)
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF4F0FF))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Catatan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "Pembayaran telah diverifikasi dan tidak perlu melakukan pembayaran ulang.",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    color = Color(0xFF382A88),
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            } else if (isPending) {
                // Tampilan Bukti Pembayaran untuk Diverifikasi (Figma Image #9)
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEDE8FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Text(
                                    text = "Bukti Pembayaran",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BankReceiptPreviewThumbnail(
                                    invoice = invoice,
                                    onClick = { showProofDialog = true }
                                )

                                OutlinedButton(
                                    onClick = { showProofDialog = true },
                                    shape = RoundedCornerShape(20.dp),
                                    border = ButtonDefaults.outlinedButtonBorder().copy(
                                        brush = androidx.compose.ui.graphics.SolidColor(PrimaryPurple)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryPurple)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Lihat Bukti",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card 5: Keputusan Verifikasi 3 Opsi (Figma Image #9)
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEDE8FF)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Security,
                                        contentDescription = null,
                                        tint = PrimaryPurple,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Text(
                                    text = "Keputusan Verifikasi",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Pilih status verifikasi untuk pembayaran ini :",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = TextMuted
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // 3 Opsi Pilihan Sejajar (Setujui, Tolak, Tunggu)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DecisionOptionBox(
                                    modifier = Modifier.weight(1f),
                                    label = "Setujui",
                                    subLabel = "(Pembayaran Lunas)",
                                    icon = Icons.Default.CheckCircle,
                                    isSelected = selectedDecision == "Setujui",
                                    activeColor = StatusGreen,
                                    activeBg = StatusGreenBg,
                                    onClick = { selectedDecision = "Setujui" }
                                )

                                DecisionOptionBox(
                                    modifier = Modifier.weight(1f),
                                    label = "Tolak",
                                    subLabel = "(Pembayaran tidak sah)",
                                    icon = Icons.Default.Close,
                                    isSelected = selectedDecision == "Tolak",
                                    activeColor = StatusRed,
                                    activeBg = StatusRedBg,
                                    onClick = { selectedDecision = "Tolak" }
                                )

                                DecisionOptionBox(
                                    modifier = Modifier.weight(1f),
                                    label = "Tunggu",
                                    subLabel = "(Perlu Konfirmasi)",
                                    icon = Icons.Default.Schedule,
                                    isSelected = selectedDecision == "Tunggu",
                                    activeColor = PrimaryPurple,
                                    activeBg = SoftPurpleBg,
                                    onClick = { selectedDecision = "Tunggu" }
                                )
                            }
                        }
                    }
                }

                // Tombol Aksi Bawah: "Konfirmasi Verifikasi" & "Batal" (Figma Image #9)
                item {
                    Spacer(modifier = Modifier.height(24.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                viewModel.updateInvoiceDecision(
                                    invoiceId = invoice.id,
                                    decision = selectedDecision,
                                    onSuccess = { newStatus ->
                                        if (newStatus == "Lunas") {
                                            Toast.makeText(context, "Pembayaran ${invoice.tenantName} berhasil disetujui Lunas!", Toast.LENGTH_SHORT).show()
                                        } else if (newStatus == "Ditolak") {
                                            Toast.makeText(context, "Pembayaran ${invoice.tenantName} telah ditolak. Silakan hubungi penghuni untuk memberikan konfirmasi.", Toast.LENGTH_LONG).show()
                                        } else {
                                            Toast.makeText(context, "Status pembayaran ditandai menunggu konfirmasi lanjutan.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .shadow(elevation = 4.dp, shape = RoundedCornerShape(25.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                            shape = RoundedCornerShape(25.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Konfirmasi Verifikasi",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Button(
                            onClick = onNavigateBack,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = TextDark
                            ),
                            border = ButtonDefaults.outlinedButtonBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE4DCFF))
                            )
                        ) {
                            Text(
                                text = "Batal",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                        }
                    }
                }
            } else if (isRejected) {
                // Tampilan Khusus Pembayaran Ditolak: Menampilkan Bukti Ditolak & Tombol Hubungi Kontak
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(StatusRedBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = StatusRed,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }

                                Text(
                                    text = "Bukti Pembayaran yang Ditolak",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                BankReceiptPreviewThumbnail(
                                    invoice = invoice,
                                    onClick = { showProofDialog = true }
                                )

                                OutlinedButton(
                                    onClick = { showProofDialog = true },
                                    shape = RoundedCornerShape(20.dp),
                                    border = ButtonDefaults.outlinedButtonBorder().copy(
                                        brush = androidx.compose.ui.graphics.SolidColor(StatusRed)
                                    ),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = StatusRed)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Visibility,
                                            contentDescription = null,
                                            tint = StatusRed,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "Lihat Bukti",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Card Tindakan Komunikasi Penolakan
                item {
                    Spacer(modifier = Modifier.height(14.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "Hubungi Penghuni Terkait Penolakan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Sampaikan alasan mengapa bukti transfer tidak sah agar penghuni dapat segera mentransfer ulang atau mengirimkan bukti yang jelas.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = TextMuted,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Tombol 1: Hubungi via Chat KOSIN
                            Button(
                                onClick = {
                                    val targetChatId = invoice.chatId.ifBlank { "andi" }
                                    val rejectMsg = "Halo ${invoice.tenantName}, bukti transfer sewa ${invoice.roomInfo} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} belum dapat diverifikasi / ditolak. Mohon konfirmasi atau kirimkan ulang bukti transfer yang sah ya. Terima kasih."
                                    viewModel.sendChatMessage(chatId = targetChatId, text = rejectMsg)
                                    Toast.makeText(context, "Pesan konfirmasi penolakan terkirim ke chat ${invoice.tenantName}!", Toast.LENGTH_SHORT).show()
                                    onNavigateToChat(targetChatId)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(25.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Hubungi via Chat KOSIN",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Tombol 2: Hubungi via WhatsApp
                            OutlinedButton(
                                onClick = {
                                    val msg = "Halo ${invoice.tenantName}, ini pengelola ${invoice.roomInfo}. Bukti transfer sewa bulan ${invoice.period} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} belum dapat kami verifikasi karena tidak sesuai / tidak jelas. Mohon kirimkan bukti transfer yang sah ya. Terima kasih."
                                    WhatsAppHelper.openWhatsApp(
                                        context = context,
                                        phone = invoice.tenantPhone,
                                        message = msg,
                                        emptyPhoneMessage = "Nomor WhatsApp penghuni tidak tersedia."
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFFF0FDF4),
                                    contentColor = Color(0xFF16A34A)
                                ),
                                border = ButtonDefaults.outlinedButtonBorder().copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF86EFAC))
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Hubungi via WhatsApp",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF16A34A)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Tombol 3: Beri Kesempatan Upload Ulang
                            TextButton(
                                onClick = {
                                    viewModel.updateInvoiceDecision(invoice.id, "Tolak", "Perlu Upload Ulang") {
                                        viewModel.updateInvoiceDecision(invoice.id, "Tunggu") {
                                            Toast.makeText(context, "Status direset agar penghuni dapat mengunggah bukti baru.", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Beri Kesempatan Upload Ulang",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryPurple
                                )
                            }
                        }
                    }
                }
            } else if (isUnpaid) {
                // Tampilan Khusus Belum Dibayar: Opsi Tagih via Chat KOSIN & WhatsApp
                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp)
                        ) {
                            Text(
                                text = "Tindakan Penagihan Sewa",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Tagihan sewa untuk periode ${invoice.period} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} telah jatuh tempo pada ${invoice.dueDate}. Anda dapat mengirimkan pengingat langsung ke penghuni.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = TextMuted,
                                lineHeight = 18.sp
                            )

                            Spacer(modifier = Modifier.height(18.dp))

                            // Tombol 1: "Tagih via Chat KOSIN" (Langsung Buka Chat & Kirim Draf Pengingat)
                            Button(
                                onClick = {
                                    val targetChatId = invoice.chatId.ifBlank { "naufal" }
                                    viewModel.sendRentReminderMessage(
                                        tenantName = invoice.tenantName,
                                        roomInfo = invoice.roomInfo,
                                        amountIdr = invoice.amountIdr,
                                        dueDate = invoice.dueDate,
                                        chatId = targetChatId
                                    )
                                    Toast.makeText(context, "Pesan penagihan terkirim ke chat ${invoice.tenantName}!", Toast.LENGTH_SHORT).show()
                                    onNavigateToChat(targetChatId)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .shadow(elevation = 3.dp, shape = RoundedCornerShape(25.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(25.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Tagih via Chat KOSIN",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Tombol 2: "Hubungi via WhatsApp" (Membuka WhatsApp HP dengan Template Siap Kirim)
                            OutlinedButton(
                                onClick = {
                                    val msg = "Halo ${invoice.tenantName}, ini pengelola ${invoice.roomInfo}. Mengingatkan tagihan sewa bulan ${invoice.period} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} telah jatuh tempo pada ${invoice.dueDate}. Mohon konfirmasi bukti transfer ya. Terima kasih."
                                    WhatsAppHelper.openWhatsApp(
                                        context = context,
                                        phone = invoice.tenantPhone,
                                        message = msg,
                                        emptyPhoneMessage = "Nomor WhatsApp penghuni tidak tersedia."
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(24.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color(0xFFF0FDF4),
                                    contentColor = Color(0xFF16A34A)
                                ),
                                border = ButtonDefaults.outlinedButtonBorder().copy(
                                    brush = androidx.compose.ui.graphics.SolidColor(Color(0xFF86EFAC))
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Hubungi via WhatsApp",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF16A34A)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentInfoRow(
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
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PrimaryPurple,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                color = TextMuted
            )
        }

        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

@Composable
private fun DecisionOptionBox(
    modifier: Modifier = Modifier,
    label: String,
    subLabel: String,
    icon: ImageVector,
    isSelected: Boolean,
    activeColor: Color,
    activeBg: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) activeBg else Color(0xFFFAFAFE))
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) activeColor else Color(0xFFE4DCFF),
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isSelected) activeColor else TextMuted,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (isSelected) activeColor else TextDark
            )
            Text(
                text = subLabel,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 8.5.sp,
                color = if (isSelected) activeColor else TextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 11.sp
            )
        }
    }
}

/**
 * Thumbnail Bukti Pembayaran (menampilkan foto bukti asli jika tersedia)
 */
@Composable
private fun BankReceiptPreviewThumbnail(
    invoice: OwnerInvoiceItem,
    onClick: () -> Unit
) {
    val hasPhoto = !invoice.proofImageUrl.isNullOrBlank()
    Box(
        modifier = Modifier
            .size(width = 160.dp, height = 84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (hasPhoto) Color(0xFFF3F0FF) else Color(0xFFE8ECEF))
            .border(
                width = 1.dp,
                color = if (hasPhoto) BorderCard else Color(0xFFD1D5DB),
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            ProofImageDisplay(
                proofUrl = invoice.proofImageUrl,
                contentDescription = "Thumbnail Bukti Pembayaran",
                contentScale = ContentScale.Crop,
                isThumbnail = true,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .padding(vertical = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Ketuk perbesar bukti",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
        } else {
            Column(
                modifier = Modifier.padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = invoice.paymentMethod.ifBlank { "Transfer" },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrimaryPurple,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF10B981),
                        modifier = Modifier.size(12.dp)
                    )
                }
                Text(
                    text = invoice.paymentDate.ifBlank { "Menunggu bukti" },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 8.sp,
                    color = Color(0xFF6B7280),
                    maxLines = 1
                )
                Text(
                    text = CurrencyUtils.formatRupiah(invoice.amountIdr),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF1F2937)
                )
            }
        }
    }
}

/**
 * Bottom Sheet Bukti Pembayaran (muncul dari bawah, lebar penuh, tidak sepenuh layar)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentReceiptBottomSheet(
    invoice: OwnerInvoiceItem,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxSheetHeight = (LocalConfiguration.current.screenHeightDp * 0.74f).dp

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        sheetMaxWidth = Dp.Unspecified,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Bukti Pembayaran",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = "${invoice.tenantName} • ${invoice.period}",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF5F3FF))
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = TextDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Foto Bukti Pembayaran Asli
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 190.dp, max = 300.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF6F4FF))
                        .border(1.dp, BorderCard, RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    ProofImageDisplay(
                        proofUrl = invoice.proofImageUrl,
                        contentDescription = "Foto Bukti Pembayaran",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 190.dp, max = 300.dp)
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                }

                // Ringkasan Detail Transaksi
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF8F7FF))
                        .border(1.dp, BorderCard, RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = invoice.paymentMethod.ifBlank { "Transfer Bank" },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                            Text(
                                text = invoice.paymentDate.ifBlank { "-" },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }

                        HorizontalDivider(color = BorderCard, thickness = 1.dp)

                        ReceiptDetailRow(label = "Nominal", value = CurrencyUtils.formatRupiah(invoice.amountIdr), isBold = true)
                        ReceiptDetailRow(label = "Pengirim", value = invoice.tenantName)
                        if (invoice.bankAccountNumber.isNotBlank()) {
                            ReceiptDetailRow(label = "Rekening Tujuan", value = invoice.bankAccountNumber)
                        }
                        ReceiptDetailRow(
                            label = "Penerima",
                            value = invoice.bankAccountTargetName.ifBlank { invoice.kosName.ifBlank { "Pemilik Kos" } }
                        )
                        ReceiptDetailRow(label = "Keterangan", value = "Sewa ${invoice.roomInfo} (${invoice.period})")
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Tutup",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ReceiptDetailRow(
    label: String,
    value: String,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            color = TextMuted
        )
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontSize = if (isBold) 14.sp else 12.5.sp,
            fontWeight = if (isBold) FontWeight.Bold else FontWeight.SemiBold,
            color = if (isBold) PrimaryPurple else TextDark
        )
    }
}
