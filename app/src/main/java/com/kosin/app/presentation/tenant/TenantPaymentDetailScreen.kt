package com.kosin.app.presentation.tenant

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.components.ProofImageDisplay
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.PaymentMediaHelper
import com.kosin.app.core.util.PaymentMethodUtils
import com.kosin.app.core.util.TenantPaymentOption
import com.kosin.app.presentation.owner.OwnerViewModel
import kotlinx.coroutines.launch

private val TenantPrimaryPurple = Color(0xFF6C5CE7)
private val TenantBackground = Color(0xFFF9F8FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val RedCrimson = Color(0xFFDC2626)

/**
 * Layar Frame Detail Pembayaran Tagihan Sisi Penyewa / Penghuni Kos.
 * Desain pixel-perfect sesuai mockup Pembayaran Tagihan KOSIN.
 */
@Composable
fun TenantPaymentDetailScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onPaymentSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()
    val housingContext by viewModel.tenantHousingContext.collectAsState()
    val housingDetails by viewModel.tenantHousingDetails.collectAsState()
    val tenantBillStatus by viewModel.tenantBillStatus.collectAsState()
    val tenantCurrentInvoice by viewModel.tenantCurrentInvoice.collectAsState()
    val registrationData by viewModel.registrationData.collectAsState()
    val isSubmitting by viewModel.isPaymentSubmitting.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    val kosName = housingDetails.kosName.ifBlank { housingContext.kosName }.ifBlank { currentProfile?.currentKosName.orEmpty() }.ifBlank { "Hunian Kos" }
    val roomName = housingDetails.roomName.ifBlank { housingContext.roomName }.ifBlank { currentProfile?.currentRoomName.orEmpty() }.ifBlank { "-" }
    val kosAddress = housingDetails.kosAddress.ifBlank {
        housingContext.kosAddress
    }.ifBlank {
        tenantCurrentInvoice?.kosAddress.orEmpty()
    }.ifBlank { "Alamat hunian belum tersedia" }
    val effectiveAmountIdr = tenantCurrentInvoice?.amountIdr?.takeIf { it > 0 }
        ?: housingDetails.rentPriceIdr.takeIf { it > 0 }
        ?: housingContext.rentPriceIdr
    val billAmount = if (effectiveAmountIdr > 0) {
        CurrencyUtils.formatRupiah(effectiveAmountIdr)
    } else {
        "Belum ditentukan"
    }
    val fullDueDate = tenantCurrentInvoice?.dueDate?.ifBlank { "-" } ?: "-"
    val dueParts = fullDueDate.trim().split(" ")
    val dueDateText = if (dueParts.size >= 3) dueParts.dropLast(1).joinToString(" ") else fullDueDate
    val dueYearText = if (dueParts.size >= 3) dueParts.last() else ""
    val kosPhotoUrl = housingContext.kosImageUrl.ifBlank {
        tenantCurrentInvoice?.kosImageUrl.orEmpty()
    }.ifBlank { "file:///android_asset/kos_putra_madiun_jaya.png" }

    val ownerFallbackReg = if (housingContext.ownerId == currentProfile?.id && housingContext.ownerId.isNotBlank()) {
        registrationData
    } else {
        null
    }
    val paymentInfo = remember(housingDetails, ownerFallbackReg, tenantCurrentInvoice, kosName) {
        PaymentMethodUtils.resolvePaymentInfo(
            propBankName = housingDetails.paymentBankName,
            propAccountNumber = housingDetails.paymentAccountNumber,
            propAccountHolder = housingDetails.paymentAccountName,
            propQrisName = housingDetails.paymentQrisName,
            propQrisUrl = housingDetails.paymentQrisUrl,
            ownerBankName = ownerFallbackReg?.bankName.orEmpty(),
            ownerAccountNumber = ownerFallbackReg?.bankAccountNumber.orEmpty(),
            ownerAccountHolder = ownerFallbackReg?.bankAccountName.orEmpty(),
            ownerQrisName = ownerFallbackReg?.qrisName.orEmpty(),
            ownerQrisUrl = ownerFallbackReg?.qrisImageUrl.orEmpty(),
            invoicePaymentMethod = tenantCurrentInvoice?.paymentMethod.orEmpty(),
            invoiceBankAccount = tenantCurrentInvoice?.bankAccountNumber.orEmpty(),
            invoiceAccountHolder = tenantCurrentInvoice?.bankAccountTargetName.orEmpty(),
            fallbackOwnerName = housingDetails.ownerName.ifBlank { kosName }
        )
    }

    // 3 Pilihan Metode Pembayaran Resmi Kos: Transfer Bank, QRIS, Tunai
    var selectedOption by remember { mutableStateOf(TenantPaymentOption.BANK_TRANSFER) }
    var isDownloadingQris by remember { mutableStateOf(false) }
    var showFullQrisDialog by remember { mutableStateOf(false) }

    // State Unggah Bukti
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // Photo Picker Launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
            Toast.makeText(context, "Foto bukti pembayaran berhasil dipilih!", Toast.LENGTH_SHORT).show()
        }
    }

    // Salin nomor rekening ke clipboard
    fun copyToClipboard(text: String, label: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val clip = ClipData.newPlainText(label, text)
        clipboard.setPrimaryClip(clip)
        Toast.makeText(context, "$label disalin ke papan klip", Toast.LENGTH_SHORT).show()
    }

    fun downloadQrisToGallery() {
        if (paymentInfo.qrisImageUrl.isBlank() || isDownloadingQris) return
        coroutineScope.launch {
            isDownloadingQris = true
            val label = paymentInfo.qrisName.ifBlank { kosName }
            val result = PaymentMediaHelper.saveQrisImageToDevice(context, paymentInfo.qrisImageUrl, label)
            isDownloadingQris = false
            result.fold(
                onSuccess = { savedMsg ->
                    Toast.makeText(context, "Kode QRIS berhasil diunduh ($savedMsg)", Toast.LENGTH_LONG).show()
                },
                onFailure = { err ->
                    Toast.makeText(context, err.localizedMessage ?: "Gagal mengunduh gambar QRIS.", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }

    if (showFullQrisDialog && paymentInfo.hasQris) {
        Dialog(onDismissRequest = { showFullQrisDialog = false }) {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = paymentInfo.qrisName.ifBlank { "QRIS $kosName" },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Pindai atau unduh gambar QRIS untuk melakukan pembayaran",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    ProofImageDisplay(
                        proofUrl = paymentInfo.qrisImageUrl,
                        contentDescription = "Kode QRIS Pembayaran Kos",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(300.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFFAFAFE))
                            .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp))
                            .padding(8.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showFullQrisDialog = false },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Tutup", fontWeight = FontWeight.Bold, color = TextDark)
                        }
                        Button(
                            onClick = { downloadQrisToGallery() },
                            enabled = !isDownloadingQris,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (isDownloadingQris) "Mengunduh..." else "Unduh QRIS", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground)
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // 1. Top App Bar: Tombol Kembali + Judul Layar "Pembayaran Tagihan"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8EBF8))
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = Color(0xFF1B1736),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = "Pembayaran Tagihan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
            }

            // 2. Card 1: Informasi Properti Kos & Nomor Kamar
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Foto Kos Thumbnail
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(kosPhotoUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = kosName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )

                        // Data Kos & Kamar
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = kosName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF6C5CE7),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = kosAddress,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Color(0xFFF0ECFD), thickness = 1.dp)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Nomor Kamar",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                                Text(
                                    text = roomName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TenantPrimaryPurple
                                )
                            }
                        }
                    }
                }
            }

            // 3. Card 2: Tagihan Bulan Ini & Jatuh Tempo
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F5FE)),
                    border = BorderStroke(1.dp, Color(0xFFEAE6FC)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Kiri: Tagihan Bulan Ini
                        Column(
                            modifier = Modifier.weight(1.1f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Tagihan Bulan Ini",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = billAmount,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                color = RedCrimson
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Status Badge
                            val isPaid = tenantBillStatus.equals("Lunas", ignoreCase = true)
                            val isWaiting = tenantBillStatus.equals("Menunggu Verifikasi", ignoreCase = true) || tenantBillStatus.equals("Menunggu", ignoreCase = true)

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            isPaid -> Color(0xFFDCFCE7)
                                            isWaiting -> Color(0xFFFFEDD5)
                                            else -> Color(0xFFFFF1F2)
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = when {
                                            isPaid -> Color(0xFF86EFAC)
                                            isWaiting -> Color(0xFFFDBA74)
                                            else -> Color(0xFFFCA5A5)
                                        },
                                        shape = RoundedCornerShape(50)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = when {
                                            isPaid -> Icons.Default.CheckCircle
                                            isWaiting -> Icons.Default.Schedule
                                            else -> Icons.Default.Cancel
                                        },
                                        contentDescription = null,
                                        tint = when {
                                            isPaid -> Color(0xFF16A34A)
                                            isWaiting -> Color(0xFFEA580C)
                                            else -> RedCrimson
                                        },
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = when {
                                            isPaid -> "Lunas"
                                            isWaiting -> "Menunggu Verifikasi"
                                            else -> "Belum Dibayar"
                                        },
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isPaid -> Color(0xFF16A34A)
                                            isWaiting -> Color(0xFFEA580C)
                                            else -> RedCrimson
                                        }
                                    )
                                }
                            }
                        }

                        // Divider Vertikal
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(68.dp)
                                .background(Color(0xFFE2DEFA))
                        )

                        Spacer(modifier = Modifier.width(16.dp))

                        // Kanan: Jatuh Tempo
                        Column(
                            modifier = Modifier.weight(0.9f),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "Jatuh Tempo",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarMonth,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = dueDateText,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedCrimson,
                                        lineHeight = 20.sp
                                    )
                                    Text(
                                        text = dueYearText,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RedCrimson,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. Section 3: "Pilih Metode Pembayaran"
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Judul Section dengan Indikator Tegak Ungu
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
                                text = "Pilih Metode Pembayaran",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // 1. Opsi 1: Nomor Rekening Bank Utama Pemilik Kos + Atas Nama
                        PaymentOptionCard(
                            numberBadge = "1",
                            title = if (paymentInfo.bankName.isNotBlank()) "Transfer Bank (${paymentInfo.bankName})" else "Transfer Bank",
                            subtitle = if (paymentInfo.hasBankTransfer) "Transfer ke rekening utama pemilik kos" else "Rekening belum diatur pemilik",
                            icon = Icons.Default.AccountBalance,
                            isSelected = selectedOption == TenantPaymentOption.BANK_TRANSFER,
                            onClick = { selectedOption = TenantPaymentOption.BANK_TRANSFER }
                        ) {
                            if (paymentInfo.hasBankTransfer) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF7F6FE)),
                                    border = BorderStroke(1.dp, Color(0xFFEAE6FC))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Bank ${paymentInfo.bankName}",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TenantPrimaryPurple
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = paymentInfo.accountNumber,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 16.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Atas Nama: ${paymentInfo.accountHolder.ifBlank { housingDetails.ownerName.ifBlank { kosName } }}",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 12.sp,
                                                color = TextMuted
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = {
                                                copyToClipboard(
                                                    paymentInfo.accountNumber.replace(" ", ""),
                                                    "Nomor Rekening ${paymentInfo.bankName}"
                                                )
                                            },
                                            shape = RoundedCornerShape(20),
                                            border = BorderStroke(1.dp, TenantPrimaryPurple),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier.height(34.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ContentCopy,
                                                    contentDescription = "Salin",
                                                    tint = TenantPrimaryPurple,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Salin",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TenantPrimaryPurple
                                                )
                                            }
                                        }
                                    }
                                }
                            } else {
                                BankUnconfiguredNotice(
                                    message = "Pemilik kos belum mengisi nomor rekening utama. Silakan hubungi pemilik kos atau pilih metode QRIS / Tunai."
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 2. Opsi 2: Pembayaran melalui QRIS (Lihat & Unduh Kode QRIS Pemilik)
                        PaymentOptionCard(
                            numberBadge = "2",
                            title = if (paymentInfo.qrisName.isNotBlank()) "QRIS • ${paymentInfo.qrisName}" else "QRIS",
                            subtitle = if (paymentInfo.hasQris) "Pindai atau unduh kode QRIS pemilik kos" else "Kode QRIS belum diunggah pemilik",
                            icon = Icons.Default.QrCode2,
                            isSelected = selectedOption == TenantPaymentOption.QRIS,
                            onClick = { selectedOption = TenantPaymentOption.QRIS }
                        ) {
                            if (paymentInfo.hasQris) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F2FF)),
                                    border = BorderStroke(1.dp, Color(0xFFE4D9FF))
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = paymentInfo.qrisName.ifBlank { "QRIS $kosName" },
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark,
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "Pindai langsung atau unduh gambar QRIS ke galeri lalu unggah bukti bayar di bawah.",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 11.sp,
                                            color = TextMuted,
                                            textAlign = TextAlign.Center,
                                            lineHeight = 15.sp
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(185.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(Color.White)
                                                .border(1.dp, Color(0xFFE4D9FF), RoundedCornerShape(14.dp))
                                                .clickable { showFullQrisDialog = true }
                                                .padding(8.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            ProofImageDisplay(
                                                proofUrl = paymentInfo.qrisImageUrl,
                                                contentDescription = "Kode QRIS Pemilik Kos",
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(12.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { showFullQrisDialog = true },
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, TenantPrimaryPurple),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.ZoomIn,
                                                    contentDescription = null,
                                                    tint = TenantPrimaryPurple,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = "Perbesar",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TenantPrimaryPurple
                                                )
                                            }
                                            Button(
                                                onClick = { downloadQrisToGallery() },
                                                enabled = !isDownloadingQris,
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(38.dp)
                                            ) {
                                                if (isDownloadingQris) {
                                                    CircularProgressIndicator(
                                                        color = Color.White,
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = Icons.Default.Download,
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text(
                                                        text = "Unduh QRIS",
                                                        fontFamily = PlusJakartaSansFamily,
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                BankUnconfiguredNotice(
                                    message = "Pemilik kos belum mengunggah gambar kode QRIS. Gunakan metode Transfer Bank atau Tunai."
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // 3. Opsi 3: Pembayaran Tunai langsung ke Pemilik / Pengelola
                        PaymentOptionCard(
                            numberBadge = "3",
                            title = "Tunai",
                            subtitle = "Bayar langsung ke pemilik atau pengelola kos",
                            icon = Icons.Default.Payments,
                            isSelected = selectedOption == TenantPaymentOption.CASH,
                            onClick = { selectedOption = TenantPaymentOption.CASH }
                        ) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = null,
                                        tint = Color(0xFFD97706),
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Pembayaran Tunai: Serahkan uang tunai langsung ke ${paymentInfo.accountHolder.ifBlank { housingDetails.ownerName.ifBlank { "pemilik/pengelola kos" } }}, lalu unggah foto nota/kwitansi atau bukti serah-terima di kolom bawah.",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF92400E),
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Section 4: "Unggah Bukti Pembayaran" (Dashed Border Container)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorderColor),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        // Judul Section dengan Indikator Tegak Ungu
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
                                text = "Unggah Bukti Pembayaran",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Kontainer Putus-putus (Dashed Border Container)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFFAFAFE))
                                .drawBehind {
                                    val strokeWidthPx = 1.8.dp.toPx()
                                    val stroke = Stroke(
                                        width = strokeWidthPx,
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f), 0f)
                                    )
                                    drawRoundRect(
                                        color = Color(0xFFC7B8FA),
                                        cornerRadius = CornerRadius(16.dp.toPx()),
                                        style = stroke
                                    )
                                }
                                .clickable {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedPhotoUri == null) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = "Upload",
                                        tint = TenantPrimaryPurple,
                                        modifier = Modifier.size(46.dp)
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Text(
                                        text = "Unggah foto atau bukti pendukung",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TenantPrimaryPurple,
                                        textAlign = TextAlign.Center
                                    )

                                    Spacer(modifier = Modifier.height(4.dp))

                                    Text(
                                        text = "Pilih foto dari galeri atau kamera",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        color = TextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            } else {
                                // Tampilan Bukti yang Sudah Terpilih
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = selectedPhotoUri,
                                        contentDescription = "Bukti Pembayaran",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(86.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .border(1.dp, TenantPrimaryPurple, RoundedCornerShape(12.dp))
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = Color(0xFF16A34A),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Foto Siap Dikirim",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF16A34A)
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(4.dp))

                                        Text(
                                            text = "Ketuk untuk mengganti atau tombol hapus di samping",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 11.5.sp,
                                            color = TextMuted,
                                            lineHeight = 15.sp
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = {
                                                    photoPickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                },
                                                shape = RoundedCornerShape(20),
                                                border = BorderStroke(1.dp, TenantPrimaryPurple),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(
                                                    text = "Ganti",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = TenantPrimaryPurple
                                                )
                                            }

                                            OutlinedButton(
                                                onClick = { selectedPhotoUri = null },
                                                shape = RoundedCornerShape(20),
                                                border = BorderStroke(1.dp, RedCrimson),
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                                modifier = Modifier.height(28.dp)
                                            ) {
                                                Text(
                                                    text = "Hapus",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RedCrimson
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
        }

        // 6. Floating Bottom Button: "Kirim Bukti Pembayaran"
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Button(
                onClick = {
                    if (selectedOption == TenantPaymentOption.BANK_TRANSFER && !paymentInfo.hasBankTransfer) {
                        Toast.makeText(
                            context,
                            "Rekening utama pemilik belum tersedia. Pilih metode Tunai atau hubungi pemilik kos.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@Button
                    }
                    if (selectedOption == TenantPaymentOption.QRIS && !paymentInfo.hasQris) {
                        Toast.makeText(
                            context,
                            "Gambar kode QRIS belum tersedia. Pilih Transfer Bank atau Tunai.",
                            Toast.LENGTH_SHORT
                        ).show()
                        return@Button
                    }
                    if (selectedPhotoUri == null) {
                        val alertMsg = if (selectedOption == TenantPaymentOption.CASH) {
                            "Silakan unggah foto nota / kwitansi tanda terima terlebih dahulu."
                        } else {
                            "Silakan unggah foto bukti transfer atau tangkapan layar pembayaran terlebih dahulu."
                        }
                        Toast.makeText(context, alertMsg, Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.submitTenantPayment(
                            paymentOption = selectedOption,
                            proofUri = selectedPhotoUri,
                            onSuccess = {
                                val successMsg = if (selectedOption == TenantPaymentOption.CASH) {
                                    "Bukti nota pembayaran tunai berhasil dikirim! Menunggu konfirmasi pemilik kos."
                                } else {
                                    "Bukti pembayaran berhasil dikirim! Menunggu konfirmasi pemilik kos."
                                }
                                Toast.makeText(context, successMsg, Toast.LENGTH_LONG).show()
                                onPaymentSuccess()
                            },
                            onError = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    }
                },
                enabled = !isSubmitting,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = TenantPrimaryPurple,
                    disabledContainerColor = Color(0xFFA594F9)
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp)
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.5.dp
                    )
                } else {
                    Text(
                        text = "Kirim Bukti Pembayaran",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}

/**
 * Kartu Pilihan Metode Pembayaran (1. Transfer Bank, 2. QRIS, 3. Tunai)
 */
@Composable
private fun PaymentOptionCard(
    numberBadge: String,
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit,
    expandedContent: @Composable () -> Unit
) {
    val borderColor = if (isSelected) TenantPrimaryPurple else CardBorderColor
    val containerColor = if (isSelected) Color(0xFFFCFBFF) else Color.White

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) TenantPrimaryPurple else SoftLavenderBg),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = numberBadge,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isSelected) Color.White else TenantPrimaryPurple
                    )
                }

                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) TenantPrimaryPurple else TextMuted,
                    modifier = Modifier.size(20.dp)
                )

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = subtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                }

                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (isSelected) TenantPrimaryPurple else Color(0xFFD0C9EE), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (isSelected) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(TenantPrimaryPurple)
                        )
                    }
                }
            }

            if (isSelected) {
                Spacer(modifier = Modifier.height(12.dp))
                expandedContent()
            }
        }
    }
}

@Composable
private fun BankUnconfiguredNotice(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3F4F6)),
        border = BorderStroke(1.dp, Color(0xFFE5E7EB))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )
        }
    }
}
