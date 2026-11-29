package com.kosin.app.presentation.owner

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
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
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.ui.layout.ContentScale
import androidx.compose.material.icons.filled.Visibility
import coil.compose.AsyncImage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

private val PrimaryPurple = Color(0xFF5B3CEE)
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
    val invoice = remember(invoiceId, invoices) {
        viewModel.getInvoiceById(invoiceId) ?: invoices.firstOrNull() ?: OwnerInvoiceItem(
            id = invoiceId,
            tenantName = "Andi Pratama",
            roomInfo = "Kos Putra Mandiri - Kamar 01",
            amountIdr = 750000,
            status = "Menunggu",
            hasProof = true,
            chatId = "andi"
        )
    }

    var selectedDecision by remember { mutableStateOf("Setujui") } // "Setujui", "Tolak", "Tunggu"
    var showProofDialog by remember { mutableStateOf(false) }

    // Dialog Modal Layar Penuh Bukti Pembayaran
    if (showProofDialog) {
        PaymentReceiptDetailDialog(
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
                        IconButton(onClick = {
                            Toast.makeText(context, "Notifikasi tagihan sewa aktif.", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Pemberitahuan",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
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
                        // Avatar Bulat Ungu
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF9F7FF))
                                .border(2.dp, PrimaryPurple, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(34.dp)
                            )
                        }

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
                                        text = invoice.roomInfo.substringBefore(" - ").ifBlank { "Kos Putra Mandiri" },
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
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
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
                                    val formattedPhone = invoice.tenantPhone.replace("+", "").replace("-", "").replace(" ", "").let {
                                        if (it.startsWith("0")) "62" + it.substring(1) else it
                                    }
                                    val msg = "Halo ${invoice.tenantName}, ini pengelola ${invoice.roomInfo}. Bukti transfer sewa bulan ${invoice.period} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} belum dapat kami verifikasi karena tidak sesuai / tidak jelas. Mohon kirimkan bukti transfer yang sah ya. Terima kasih."
                                    val uri = Uri.parse("https://wa.me/$formattedPhone?text=${Uri.encode(msg)}")
                                    val waIntent = Intent(Intent.ACTION_VIEW, uri)
                                    try {
                                        context.startActivity(waIntent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Aplikasi WhatsApp tidak terpasang.", Toast.LENGTH_SHORT).show()
                                    }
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
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(17.dp)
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
                                        imageVector = Icons.AutoMirrored.Filled.Chat,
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
                                    val formattedPhone = invoice.tenantPhone.replace("+", "").replace("-", "").replace(" ", "").let {
                                        if (it.startsWith("0")) "62" + it.substring(1) else it
                                    }
                                    val msg = "Halo ${invoice.tenantName}, ini pengelola ${invoice.roomInfo}. Mengingatkan tagihan sewa bulan ${invoice.period} sebesar ${CurrencyUtils.formatRupiah(invoice.amountIdr)} telah jatuh tempo pada ${invoice.dueDate}. Mohon konfirmasi bukti transfer ya. Terima kasih."
                                    val uri = Uri.parse("https://wa.me/$formattedPhone?text=${Uri.encode(msg)}")
                                    val waIntent = Intent(Intent.ACTION_VIEW, uri)
                                    try {
                                        context.startActivity(waIntent)
                                    } catch (e: Exception) {
                                        Toast.makeText(context, "Aplikasi WhatsApp tidak terpasang.", Toast.LENGTH_SHORT).show()
                                    }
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
                                        imageVector = Icons.Default.Phone,
                                        contentDescription = null,
                                        tint = Color(0xFF16A34A),
                                        modifier = Modifier.size(17.dp)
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
 * Thumbnail Bukti Pembayaran (BCA Transfer Berhasil Sesuai Image #9 & #10)
 */
@Composable
private fun BankReceiptPreviewThumbnail(
    invoice: OwnerInvoiceItem,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 160.dp, height = 80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFE8ECEF))
            .border(1.dp, Color(0xFFD1D5DB), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "BCA",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFF005BAC)
                )
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF10B981),
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = "Transfer Berhasil",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF047857)
            )
            Text(
                text = invoice.paymentDate,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 7.5.sp,
                color = Color(0xFF6B7280)
            )
            Text(
                text = CurrencyUtils.formatRupiah(invoice.amountIdr),
                fontFamily = PlusJakartaSansFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1F2937)
            )
            Text(
                text = "Penerima **** 7890",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 7.sp,
                color = Color(0xFF6B7280)
            )
        }
    }
}

/**
 * Dialog Modal Layar Penuh untuk Melihat Bukti Transfer
 */
@Composable
private fun PaymentReceiptDetailDialog(
    invoice: OwnerInvoiceItem,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Bukti Transfer Bank",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Jika ada foto bukti asli yang diunggah oleh penghuni
                if (!invoice.proofImageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = invoice.proofImageUrl,
                        contentDescription = "Foto Bukti Pembayaran",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFD6DFE8), RoundedCornerShape(14.dp))
                            .background(Color(0xFFF3F6FA))
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Kartu Struk Transaksi Resmi BCA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFFF3F6FA))
                        .border(1.dp, Color(0xFFD6DFE8), RoundedCornerShape(16.dp))
                        .padding(20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "BCA",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF005BAC),
                            letterSpacing = 1.sp
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDCFCE7)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Transfer Berhasil",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF16A34A)
                        )

                        Text(
                            text = invoice.paymentDate,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider(color = Color(0xFFE2E8F0), thickness = 1.dp)
                        Spacer(modifier = Modifier.height(14.dp))

                        ReceiptDetailRow(label = "Nominal", value = CurrencyUtils.formatRupiah(invoice.amountIdr), isBold = true)
                        Spacer(modifier = Modifier.height(8.dp))
                        ReceiptDetailRow(label = "Pengirim", value = invoice.tenantName)
                        Spacer(modifier = Modifier.height(8.dp))
                        ReceiptDetailRow(label = "Rekening Tujuan", value = invoice.bankAccountNumber)
                        Spacer(modifier = Modifier.height(8.dp))
                        ReceiptDetailRow(label = "Penerima", value = invoice.bankAccountTargetName)
                        Spacer(modifier = Modifier.height(8.dp))
                        ReceiptDetailRow(label = "Keterangan", value = "Sewa ${invoice.roomInfo} (${invoice.period})")
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(23.dp),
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
