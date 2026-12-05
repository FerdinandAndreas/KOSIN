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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.OwnerViewModel

private val TenantPrimaryPurple = Color(0xFF6C5CE7)
private val TenantBackground = Color(0xFFF9F8FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val PendingBadgeBg = Color(0xFFFFEDD5)
private val PendingBadgeBorder = Color(0xFFFDBA74)
private val PendingBadgeText = Color(0xFFEA580C)
private val ActiveGreenBg = Color(0xFFDCFCE7)
private val ActiveGreenBorder = Color(0xFF86EFAC)
private val ActiveGreenText = Color(0xFF16A34A)

/**
 * Layar Tagihan Saya untuk Mode Penghuni Kos
 */
@Composable
fun TenantBillsScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToInvoiceHistory: () -> Unit,
    onNavigateToPaymentDetail: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingContext by viewModel.tenantHousingContext.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()
    val tenantCurrentInvoice by viewModel.tenantCurrentInvoice.collectAsState()
    val tenantInvoicesList by viewModel.tenantInvoicesList.collectAsState()
    val billStatusFromVm by viewModel.tenantBillStatus.collectAsState()

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshTenantData()
    }

    val kosName = housingDetails.kosName.ifBlank { housingContext.kosName }.ifBlank { currentProfile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
    val roomName = housingDetails.roomName.ifBlank { housingContext.roomName }.ifBlank { currentProfile?.currentRoomName.orEmpty() }.ifBlank { "-" }
    val kosAddress = housingDetails.kosAddress.ifBlank { housingContext.kosAddress }.ifBlank { "Alamat hunian kos" }
    val dueDateText = tenantCurrentInvoice?.dueDate?.ifBlank { "-" } ?: "-"
    val effectiveAmountIdr = tenantCurrentInvoice?.amountIdr?.takeIf { it > 0 }
        ?: housingDetails.rentPriceIdr.takeIf { it > 0 }
        ?: housingContext.rentPriceIdr
    val billAmountText = if (effectiveAmountIdr > 0) {
        com.kosin.app.core.util.CurrencyUtils.formatRupiah(effectiveAmountIdr)
    } else {
        "-"
    }
    val rawPhoto = housingDetails.kosImageUrl.ifBlank { housingContext.kosImageUrl }
    val kosPhotoModel = if (rawPhoto.startsWith("http://") || rawPhoto.startsWith("https://") || rawPhoto.startsWith("file:///")) {
        rawPhoto
    } else {
        "file:///android_asset/${rawPhoto.ifBlank { "kos_putra_madiun_jaya.png" }}"
    }

    var showPaymentDialog by remember { mutableStateOf(false) }
    var currentBillStatus by remember(billStatusFromVm) { mutableStateOf(billStatusFromVm) }
    var uploadedFileName by remember { mutableStateOf<String?>(null) }

    // Dialog Pembayaran Tagihan Interaktif
    if (showPaymentDialog) {
        var selectedMethod by remember { mutableStateOf("Transfer Bank BCA") }
        val isCash = selectedMethod.contains("Tunai", ignoreCase = true)

        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = {
                Text(
                    text = "Konfirmasi Pembayaran",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Column {
                    Text(
                        text = "Metode Pembayaran:",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextDark
                    )
                    Spacer(modifier = Modifier.height(4.dp))

                    val methods = listOf(
                        "Transfer Bank BCA (1234 5678 9012)",
                        "Bank Mandiri (9876 5432 1000)",
                        "QRIS / GoPay / ShopeePay",
                        "Tunai (Bayar Langsung ke Pengelola Kos)"
                    )

                    methods.forEach { method ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedMethod = method }
                                .padding(vertical = 2.dp)
                        ) {
                            RadioButton(
                                selected = (selectedMethod == method),
                                onClick = { selectedMethod = method },
                                colors = RadioButtonDefaults.colors(selectedColor = TenantPrimaryPurple)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = method,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                color = TextDark
                            )
                        }
                    }

                    if (isCash) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                            border = BorderStroke(1.dp, Color(0xFFFDE68A))
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Pembayaran Tunai: Serahkan uang tunai langsung ke pemilik/pengelola kos, lalu unggah foto nota/kwitansi tanda terima sebagai verifikasi.",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = Color(0xFF92400E),
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Nominal: $billAmountText",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        color = TenantPrimaryPurple,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    // Unggah Bukti Bayar / Nota Kwitansi
                    OutlinedButton(
                        onClick = {
                            uploadedFileName = if (isCash) "Nota_Kwitansi_Tunai_Nov2026.jpg" else "Bukti_Transfer_Nopember2026.jpg"
                            val toastMsg = if (isCash) "Foto nota/kwitansi berhasil diunggah!" else "Bukti transfer berhasil diunggah!"
                            Toast.makeText(context, toastMsg, Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, TenantPrimaryPurple)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (uploadedFileName != null) {
                                    uploadedFileName!!
                                } else if (isCash) {
                                    "Unggah Foto Nota / Kwitansi"
                                } else {
                                    "Unggah Bukti Transfer"
                                },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TenantPrimaryPurple
                            )
                        }
                    }

                    if (uploadedFileName != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isCash) "✓ Foto nota pembayaran tunai siap dikirimkan." else "✓ Bukti pembayaran transfer siap dikirimkan.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = ActiveGreenText,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (uploadedFileName == null) {
                            val alertMsg = if (isCash) "Silakan unggah foto nota/kwitansi pembayaran tunai terlebih dahulu." else "Silakan unggah bukti transfer terlebih dahulu."
                            Toast.makeText(context, alertMsg, Toast.LENGTH_SHORT).show()
                        } else {
                            showPaymentDialog = false
                            currentBillStatus = "Menunggu Verifikasi"
                            val successMsg = if (isCash) {
                                "Bukti nota pembayaran tunai berhasil dikirim! Menunggu konfirmasi pemilik kos."
                            } else {
                                "Bukti pembayaran berhasil dikirim! Menunggu konfirmasi pemilik kos."
                            }
                            Toast.makeText(context, successMsg, Toast.LENGTH_LONG).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Kirim Bukti Bayar",
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) {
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // 1. Header: Tombol Kembali + Judul "Tagihan Saya" + Ilustrasi 3D Koin Rp di Kanan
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
                            text = "Tagihan Saya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Kelola tagihan sewa bulanan kos Anda",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Ilustrasi 3D Tagihan Saya di Kanan Atas
                AsyncImage(
                    model = "file:///android_asset/tagihansaya.webp",
                    contentDescription = "Tagihan Saya",
                    modifier = Modifier.size(80.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // 2. Card "Total Tagihan Aktif"
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(top = 4.dp, bottom = 16.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x14201658)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Icon Kalender Ungu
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
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "Total Tagihan Aktif",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = if (currentBillStatus.equals("Lunas", ignoreCase = true)) "Rp 0" else billAmountText,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }
                    }

                    // Dynamic Status Badge
                    if (currentBillStatus.equals("Belum Dibayar", ignoreCase = true)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(PendingBadgeBg)
                                .border(1.dp, PendingBadgeBorder, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Error,
                                    contentDescription = null,
                                    tint = PendingBadgeText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Belum Dibayar",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PendingBadgeText
                                )
                            }
                        }
                    } else if (currentBillStatus.equals("Menunggu Verifikasi", ignoreCase = true) ||
                        currentBillStatus.equals("Menunggu", ignoreCase = true)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(SoftLavenderBg)
                                .border(1.dp, Color(0xFFDDD6FE), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Menunggu Verifikasi",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TenantPrimaryPurple
                                )
                            }
                        }
                    } else if (currentBillStatus.equals("Ditolak", ignoreCase = true)) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFFEE2E2))
                                .border(1.dp, Color(0xFFFCA5A5), RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Error,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626),
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Ditolak",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFDC2626)
                                )
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ActiveGreenBg)
                                .border(1.dp, ActiveGreenBorder, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = ActiveGreenText,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = "Lunas",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ActiveGreenText
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Bagian "Tagihan Bulan Ini"
        item {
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
                    text = "Tagihan Bulan Ini",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Card Utama Tagihan Bulan Ini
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
                Column(modifier = Modifier.padding(16.dp)) {
                    // Baris Foto Kos & Info Detail
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Foto Kos
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(RoundedCornerShape(16.dp))
                        ) {
                            AsyncImage(
                                model = kosPhotoModel,
                                contentDescription = kosName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = kosName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )

                                // Badge "Aktif" Hijau
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(ActiveGreenBg)
                                        .border(1.dp, ActiveGreenBorder, RoundedCornerShape(50))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = ActiveGreenText,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Aktif",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = ActiveGreenText
                                        )
                                    }
                                }
                            }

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

                            Spacer(modifier = Modifier.height(10.dp))

                            // Nomor Kamar & Jatuh Tempo
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Nomor Kamar",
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

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(28.dp)
                                        .background(Color(0xFFEBE8F5))
                                )

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Jatuh Tempo",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        color = TextMuted
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CalendarMonth,
                                            contentDescription = null,
                                            tint = TenantPrimaryPurple,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = dueDateText,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Inner Box "Nominal Tagihan"
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFFF0ECFD))
                            .border(1.dp, Color(0xFFE5DEFA), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Ikon Uang Ungu Stylish
                            Box(
                                modifier = Modifier
                                    .size(54.dp, 36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(TenantPrimaryPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(Color.White)
                                )
                            }

                            Column {
                                Text(
                                    text = "Nominal Tagihan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TenantPrimaryPurple
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = billAmountText,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tombol Bayar Tagihan (Membuka Frame Detail Pembayaran Lengkap)
                    Button(
                        onClick = onNavigateToPaymentDetail,
                        enabled = !currentBillStatus.equals("Lunas", ignoreCase = true),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when {
                                currentBillStatus.equals("Menunggu Verifikasi", ignoreCase = true) ||
                                    currentBillStatus.equals("Menunggu", ignoreCase = true) -> Color(0xFF7C3AED)
                                currentBillStatus.equals("Ditolak", ignoreCase = true) -> Color(0xFFDC2626)
                                else -> TenantPrimaryPurple
                            }
                        )
                    ) {
                        Text(
                            text = when {
                                currentBillStatus.equals("Menunggu Verifikasi", ignoreCase = true) ||
                                    currentBillStatus.equals("Menunggu", ignoreCase = true) -> "Bukti Terkirim (Menunggu Verifikasi)"
                                currentBillStatus.equals("Lunas", ignoreCase = true) -> "Tagihan Telah Lunas"
                                currentBillStatus.equals("Ditolak", ignoreCase = true) -> "Unggah Ulang Bukti Pembayaran"
                                else -> "Bayar Tagihan Sekarang"
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // 4. Bagian "Riwayat Tagihan"
        item {
            Spacer(modifier = Modifier.height(22.dp))

            // Header Riwayat Tagihan
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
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
                        text = "Riwayat Tagihan",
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
                    modifier = Modifier.clickable { onNavigateToInvoiceHistory() }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Kartu Tagihan dari Firestore (SYNC-07 & BUG-15: bebas data mock/kontradiksi)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (tenantInvoicesList.isEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.dp, CardBorderColor)
                    ) {
                        Text(
                            text = "Belum ada riwayat tagihan tercatat untuk $kosName ($roomName).",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                } else {
                    tenantInvoicesList.take(3).forEach { inv ->
                        TenantInvoiceMiniCard(
                            title = "Tagihan ${inv.period}",
                            dateText = inv.dueDate.ifBlank { "-" },
                            kosAndRoom = inv.roomInfo.ifBlank { "$kosName – $roomName" },
                            amountText = com.kosin.app.core.util.CurrencyUtils.formatRupiah(inv.amountIdr),
                            isSuccess = inv.status.equals("Lunas", ignoreCase = true),
                            onClick = onNavigateToInvoiceHistory
                        )
                    }
                }
            }
        }
    }
}

/**
 * Kartu Ringkas Riwayat Tagihan di Layar Tagihan Saya
 */
@Composable
private fun TenantInvoiceMiniCard(
    title: String,
    dateText: String,
    kosAndRoom: String,
    amountText: String,
    isSuccess: Boolean,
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
            // Icon Kalender Ungu
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SoftLavenderBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.CalendarMonth,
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
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = TenantPrimaryPurple,
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = dateText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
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
                        modifier = Modifier.size(11.dp)
                    )
                    Text(
                        text = kosAndRoom,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(Color(0xFFEBE8F5))
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = amountText,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (isSuccess) {
                    // Pill Berhasil
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFDCFCE7))
                            .border(1.dp, Color(0xFFBBF7D0), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "Berhasil",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF16A34A)
                            )
                        }
                    }
                } else {
                    // Pill Tertunda
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFFEDE9FE))
                            .border(1.dp, Color(0xFFDDD6FE), RoundedCornerShape(50))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "Tertunda",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = TenantPrimaryPurple
                            )
                        }
                    }
                }
            }
        }
    }
}
