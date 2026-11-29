package com.kosin.app.presentation.detail

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoNotDisturb
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kosin.app.core.theme.BadgeOccupiedBg
import com.kosin.app.core.theme.BadgeOccupiedText
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.data.remote.dto.RoomUiModel

// Warna spesifik Figma Detail Kos (Node: 367:8609)
private val DetailPurplePrimary = Color(0xFF5731DB)
private val DetailPurpleButton = Color(0xFF5341CD)
private val DetailPurpleLight = Color(0xFFF3F2FF)
private val DetailPurpleSoftBtn = Color(0xFF9987D7)
private val DetailTextDark = Color(0xFF04164D)
private val DetailTextMuted = Color(0xFF484555)
private val DetailGreenAvailable = Color(0xFF82F9BB)
private val DetailGreenText = Color(0xFF006348)
private val DetailGreenRoomText = Color(0xFF1FA87A)
private val DetailGreenRoomBg = Color(0xFFE9FAF4)
private val DetailStarAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailKosScreen(
    kosId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DetailViewModel = hiltViewModel()
) {
    LaunchedEffect(kosId) {
        viewModel.loadKosDetail(kosId)
    }

    val liveKos by viewModel.kos.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val context = LocalContext.current

    if (liveKos == null) {
        Scaffold(
            topBar = {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFBF8FF))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = DetailTextDark
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Detail Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DetailTextDark
                    )
                }
            },
            containerColor = Color(0xFFFBF8FF),
            modifier = modifier.fillMaxSize()
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isLoading) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = DetailPurplePrimary)
                        Text(
                            text = "Memuat detail kos...",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            color = DetailTextMuted
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = DetailPurplePrimary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            text = "Kos tidak ditemukan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailTextDark
                        )
                        Text(
                            text = "Data kos mungkin sudah dihapus pemilik atau jaringan sedang bermasalah.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = DetailTextMuted,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { viewModel.loadKosDetail(kosId) },
                                colors = ButtonDefaults.buttonColors(containerColor = DetailPurplePrimary),
                                shape = RoundedCornerShape(20.dp)
                            ) {
                                Text("Coba Lagi", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = onNavigateBack) {
                                Text("Kembali", color = DetailPurplePrimary, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
        return
    }

    val kos = liveKos!!
    val userProfile by viewModel.currentUserProfile.collectAsState()
    val isSubmittingInquiry by viewModel.isSubmittingInquiry.collectAsState()
    val inquiryError by viewModel.inquiryError.collectAsState()

    var showInquirySheet by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var isDescriptionExpanded by remember { mutableStateOf(false) }
    var showAllFacilities by remember { mutableStateOf(false) }
    var currentPhotoIndex by remember { mutableIntStateOf(0) }

    val gallery = remember(kos) {
        (listOf(kos.imageUrl) + kos.additionalImages).filter { it.isNotBlank() }.distinct()
    }

    // Modal Bottom Sheet untuk Formulir Kirim Minat Sewa
    if (showInquirySheet) {
        var inquiryName by remember(userProfile?.fullName) { mutableStateOf(userProfile?.fullName.orEmpty()) }
        var inquiryPhone by remember(userProfile?.phone) { mutableStateOf(userProfile?.phone.orEmpty()) }
        var inquiryMessage by remember(kos.id) { mutableStateOf("Halo, saya tertarik dengan ${kos.name} dan ingin mengajukan minat sewa.") }

        ModalBottomSheet(
            onDismissRequest = {
                if (!isSubmittingInquiry) {
                    viewModel.clearInquiryError()
                    showInquirySheet = false
                }
            },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kirim Minat Sewa",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = DetailTextDark
                    )
                    IconButton(
                        enabled = !isSubmittingInquiry,
                        onClick = {
                            viewModel.clearInquiryError()
                            showInquirySheet = false
                        }
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                OutlinedTextField(
                    value = inquiryName,
                    onValueChange = {
                        inquiryName = it
                        viewModel.clearInquiryError()
                    },
                    label = { Text("Nama Lengkap") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DetailPurplePrimary,
                        unfocusedBorderColor = Color(0xFFF1EBFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inquiryPhone,
                    onValueChange = {
                        inquiryPhone = it
                        viewModel.clearInquiryError()
                    },
                    label = { Text("Nomor WhatsApp (cth: 081234567890)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DetailPurplePrimary,
                        unfocusedBorderColor = Color(0xFFF1EBFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = inquiryMessage,
                    onValueChange = { inquiryMessage = it },
                    label = { Text("Pesan Tambahan") },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = DetailPurplePrimary,
                        unfocusedBorderColor = Color(0xFFF1EBFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                if (!inquiryError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = inquiryError.orEmpty(),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFFDC2626)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = {
                        viewModel.submitInquiry(
                            kos = kos,
                            applicantName = inquiryName,
                            applicantPhone = inquiryPhone,
                            message = inquiryMessage,
                            onSuccess = {
                                showInquirySheet = false
                                showSuccessDialog = true
                            }
                        )
                    },
                    enabled = !isSubmittingInquiry,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DetailPurplePrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    if (isSubmittingInquiry) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Kirim Pengajuan Minat",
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

    // Dialog Sukses Kirim Minat
    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = { showSuccessDialog = false },
            title = {
                Text(
                    text = "Minat Terkirim! 🎉",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = DetailTextDark
                )
            },
            text = {
                Text(
                    text = "Pemilik ${kos.name} telah menerima data minat Anda dan akan segera menghubungi Anda melalui WhatsApp.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = DetailTextMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = { showSuccessDialog = false },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = DetailPurplePrimary)
                ) {
                    Text("Selesai", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            shape = RoundedCornerShape(20.dp),
            containerColor = Color.White
        )
    }

    Scaffold(
        topBar = {
            // Sticky Top Bar Header (Figma Node: 367:8614)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFBF8FF).copy(alpha = 0.95f))
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = DetailTextDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "Detail Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = DetailTextDark
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Tombol Bagikan Listing
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, kos.name)
                                putExtra(Intent.EXTRA_TEXT, "Lihat kos ${kos.name} di Madiun dengan harga ${CurrencyUtils.formatRupiah(kos.priceIdr)}/bln: https://kosin.id/kos/${kos.id}")
                            }
                            try {
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kos"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Tidak ada aplikasi untuk membagikan.", Toast.LENGTH_SHORT).show()
                            }
                        },
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "Bagikan",
                            tint = DetailTextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Avatar Bulat Ungu
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(DetailPurplePrimary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Verified,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        },
        bottomBar = {
            // Fixed Bottom Action CTA Buttons (Figma Node: 367:8814 & 367:8817)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Tombol Hubungi Pemilik (Soft Purple Lavender Pill)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(50), spotColor = Color(0x337050F5))
                        .clip(RoundedCornerShape(50))
                        .background(DetailPurpleSoftBtn)
                        .clickable {
                            val draftMessage = "Halo Pemilik ${kos.name}, saya melihat listing kos Anda di aplikasi KOSIN dan berminat untuk menanyakan ketersediaan kamar."
                            com.kosin.app.core.util.WhatsAppHelper.openWhatsApp(
                                context = context,
                                phone = kos.ownerPhone,
                                message = draftMessage,
                                emptyPhoneMessage = "Nomor WhatsApp pemilik kos belum tersedia."
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(id = com.kosin.app.R.drawable.ic_whatsapp),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Hubungi Pemilik",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }

                // Tombol Kirim Minat Kos (Gradient Ungu Tegas)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(50), spotColor = Color(0x4D7050F5))
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF7050F5), Color(0xFF5731DB))
                            )
                        )
                        .clickable { showInquirySheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Kirim Minat Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFFFCF8FF))
                .padding(innerPadding),
            contentPadding = PaddingValues(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Image Carousel Section (Figma Node: 367:8633)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                ) {
                    AsyncImage(
                        model = gallery.getOrElse(currentPhotoIndex) { kos.imageUrl },
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(290.dp)
                            .background(Color(0xFFECEDFF))
                    )

                    // Panah Geser Kiri Foto
                    if (gallery.size > 1) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 12.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f))
                                .clickable {
                                    currentPhotoIndex = if (currentPhotoIndex > 0) currentPhotoIndex - 1 else gallery.size - 1
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowLeft,
                                contentDescription = "Sebelumnya",
                                tint = DetailTextDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Panah Geser Kanan Foto
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 12.dp)
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.85f))
                                .clickable {
                                    currentPhotoIndex = (currentPhotoIndex + 1) % gallery.size
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = "Berikutnya",
                                tint = DetailTextDark,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Tombol Hati Favorit di Sudut Kanan Atas Foto
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(16.dp)
                            .size(38.dp)
                            .shadow(elevation = 4.dp, shape = CircleShape)
                            .clip(CircleShape)
                            .background(Color.White)
                            .clickable { viewModel.toggleFavorite(kos.id) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (kos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Simpan Favorit",
                            tint = if (kos.isFavorite) DetailPurplePrimary else DetailTextDark,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Badge Kategori Tipe di Sudut Kiri Bawah Foto (♂ Kos Putra)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(start = 16.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(DetailPurplePrimary)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val typeLabel = when (kos.propertyType.lowercase()) {
                            "putra" -> "♂ Kos Putra"
                            "putri" -> "♀ Kos Putri"
                            else -> "👥 Kos Campur"
                        }
                        Text(
                            text = typeLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }

                    // Tag Penghitung Foto di Sudut Kanan Bawah (📷 1/6)
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 16.dp, bottom = 14.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color(0xFF1E2C62).copy(alpha = 0.75f))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = null,
                                tint = Color(0xFFEFEFFF),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${currentPhotoIndex + 1}/${gallery.size}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFEFEFFF)
                            )
                        }
                    }
                }
            }

            // 2. Property Identity (Nama Kos, Status Tersedia, Rating, Terverifikasi, Alamat)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Baris Nama Kos & Badge Status Tersedia
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = kos.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailTextDark,
                            letterSpacing = (-0.5).sp,
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(DetailGreenAvailable)
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(DetailGreenText)
                                )
                                Text(
                                    text = if (kos.availableRooms > 0) "Tersedia" else "Penuh",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DetailGreenText
                                )
                            }
                        }
                    }

                    // Rating, Ulasan, & Terverifikasi
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            tint = DetailStarAmber,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "%.1f".format(kos.rating),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailTextDark
                        )
                        Text(
                            text = "(${kos.reviewCount} ulasan)",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = DetailTextMuted
                        )
                        Text(text = "•", color = Color(0xFFC9C4D8))
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = DetailPurpleButton,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Terverifikasi",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DetailPurpleButton
                        )
                    }

                    // Baris Alamat Lengkap
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = DetailPurplePrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = kos.address,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = DetailTextMuted
                        )
                    }
                }
            }

            // 3. Price Banner (MULAI DARI, Bebas Air, Buka Peta - Figma Node: 367:8681)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DetailPurpleLight)
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "MULAI DARI",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DetailTextMuted,
                                letterSpacing = 0.5.sp
                            )
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = CurrencyUtils.formatRupiah(kos.priceIdr),
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DetailPurplePrimary
                                )
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = "/bulan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    color = DetailTextMuted
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Badge Tag Kos dari Fasilitas/Badge
                            val highlightTag = when {
                                kos.facilities.any { it.contains("Air", ignoreCase = true) || it.contains("PDAM", ignoreCase = true) } -> "Termasuk Air"
                                else -> kos.primaryBadge?.takeIf { it.isNotBlank() } ?: "Kos ${kos.district.ifBlank { "Madiun" }}"
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFDDE1FF))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.FlashOn,
                                        contentDescription = null,
                                        tint = DetailPurplePrimary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = highlightTag,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DetailPurplePrimary
                                    )
                                }
                            }

                            // Tautan Buka Peta
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                                modifier = Modifier.clickable {
                                    val mapIntentUri = Uri.parse("geo:${kos.latitude},${kos.longitude}?q=${kos.latitude},${kos.longitude}(${Uri.encode(kos.name)})")
                                    val mapIntent = Intent(Intent.ACTION_VIEW, mapIntentUri)
                                    try {
                                        context.startActivity(mapIntent)
                                    } catch (_: ActivityNotFoundException) {
                                        Toast.makeText(context, "Aplikasi peta tidak terpasang di perangkat ini.", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = DetailPurplePrimary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Buka Peta",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = DetailPurplePrimary,
                                    textDecoration = TextDecoration.Underline
                                )
                            }
                        }
                    }
                }
            }

            // 4. Quick Key Facilities / Fasilitas Unggulan (Figma Node: 367:8696)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allFacs = remember(kos.facilities) {
                        kos.facilities.filter { it.isNotBlank() }.distinct()
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Fasilitas Unggulan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = DetailTextDark
                        )
                        if (allFacs.size > 4) {
                            Text(
                                text = if (showAllFacilities) "Tutup" else "Lihat Semua (${allFacs.size})",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DetailPurplePrimary,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier.clickable { showAllFacilities = !showAllFacilities }
                            )
                        }
                    }

                    if (allFacs.isEmpty()) {
                        Text(
                            text = "Belum ada rincian fasilitas tercatat.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = DetailTextMuted
                        )
                    } else {
                        val visibleFacs = if (showAllFacilities) allFacs else allFacs.take(4)
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            maxItemsInEachRow = 4
                        ) {
                            visibleFacs.forEach { name ->
                                val icon = when {
                                    name.contains("Wi", ignoreCase = true) -> Icons.Default.Wifi
                                    name.contains("AC", ignoreCase = true) -> Icons.Default.AcUnit
                                    name.contains("KM", ignoreCase = true) || name.contains("Mandi", ignoreCase = true) -> Icons.Default.Bathtub
                                    name.contains("Parkir", ignoreCase = true) -> Icons.Default.DirectionsCar
                                    name.contains("Kasur", ignoreCase = true) || name.contains("Tempat Tidur", ignoreCase = true) -> Icons.Default.Bed
                                    else -> Icons.Default.CheckCircle
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f, fill = true)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DetailPurpleLight)
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .shadow(elevation = 1.dp, shape = CircleShape)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = name,
                                            tint = DetailPurplePrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = name,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Normal,
                                        color = DetailTextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Ketersediaan Kamar (Figma Node: 367:8728)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Ketersediaan Kamar",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = DetailTextDark
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(0xFFE4E7FF))
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${kos.availableRooms} Kosong",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DetailPurplePrimary
                                )
                            }
                        }

                        Text(
                            text = "Tipe ${kos.propertyType.ifBlank { "Campur" }.replaceFirstChar { it.uppercase() }}",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DetailPurplePrimary
                        )
                    }

                    // Daftar Kamar Nyata dari Firestore (SYNC-04)
                    val roomsToDisplay = kos.rooms
                    if (roomsToDisplay.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "Tersedia ${kos.availableRooms} dari ${kos.totalRooms} kamar. Hubungi pemilik untuk rincian unit kamar.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = DetailTextMuted
                            )
                        }
                    }

                    roomsToDisplay.forEachIndexed { index, room ->
                        val code = "A${index + 1}"
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp))
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Square Code Badge
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(DetailPurpleLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = code,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DetailPurplePrimary
                                    )
                                }

                                Column {
                                    Text(
                                        text = room.name,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = DetailTextDark
                                    )
                                    Text(
                                        text = room.size,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        color = DetailTextMuted
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(if (room.isAvailable) DetailGreenRoomBg else BadgeOccupiedBg)
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = if (room.isAvailable) "Tersedia" else "Terisi",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (room.isAvailable) DetailGreenRoomText else BadgeOccupiedText
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = CurrencyUtils.formatRupiah(room.priceIdr),
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DetailPurplePrimary
                                )
                            }
                        }
                    }
                }
            }

            // 6. Deskripsi Properti (Figma Node: 367:8779)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .shadow(elevation = 1.dp, shape = RoundedCornerShape(12.dp)),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Deskripsi Properti",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium,
                            color = DetailTextDark
                        )

                        Text(
                            text = kos.description,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            color = DetailTextMuted,
                            lineHeight = 22.sp,
                            maxLines = if (isDescriptionExpanded) 20 else 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = if (isDescriptionExpanded) "Tutup Selengkapnya" else "Baca Selengkapnya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = DetailPurplePrimary,
                            modifier = Modifier
                                .clickable { isDescriptionExpanded = !isDescriptionExpanded }
                                .padding(top = 4.dp)
                        )
                    }
                }
            }

            // 7. Peraturan Kos Singkat (Figma Node: 367:8787)
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(DetailPurpleLight)
                        .padding(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Peraturan Kos Singkat",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Medium,
                            color = DetailTextDark
                        )

                        // Daftar Peraturan Kos Riil
                        val effectiveRules = if (kos.rules.isNotEmpty()) kos.rules else listOf(
                            "Gerbang malam 23:00",
                            "Kamar dilarang merokok",
                            "Tamu lawan jenis di lobi",
                            "Hewan peliharaan tidak diizinkan"
                        )

                        effectiveRules.chunked(2).forEach { rulePair ->
                            Row(modifier = Modifier.fillMaxWidth()) {
                                rulePair.forEach { rule ->
                                    val icon = when {
                                        rule.contains("malam", true) || rule.contains("jam", true) || rule.contains("waktu", true) || rule.contains("22", true) || rule.contains("23", true) -> Icons.Default.Schedule
                                        rule.contains("rokok", true) || rule.contains("larang", true) -> Icons.Default.DoNotDisturb
                                        rule.contains("tamu", true) || rule.contains("lawan", true) || rule.contains("keluarga", true) -> Icons.Default.Group
                                        rule.contains("hewan", true) || rule.contains("pet", true) -> Icons.Default.Pets
                                        else -> Icons.Default.CheckCircle
                                    }
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(icon, contentDescription = null, tint = DetailPurplePrimary, modifier = Modifier.size(15.dp))
                                        Text(rule, fontFamily = PlusJakartaSansFamily, fontSize = 11.sp, color = DetailTextMuted, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (rulePair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
