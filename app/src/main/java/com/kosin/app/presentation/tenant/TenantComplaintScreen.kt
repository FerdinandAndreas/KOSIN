package com.kosin.app.presentation.tenant

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.presentation.owner.OwnerViewModel

private val TenantPrimaryPurple = Color(0xFF5B3CEE)
private val TenantBackground = Color(0xFFF8F9FD)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF6B6785)
private val CardBorderColor = Color(0xFFF0ECFD)
private val SoftLavenderBg = Color(0xFFEDE9FE)
private val ActiveGreenBg = Color(0xFFE8FDF0)
private val ActiveGreenBorder = Color(0xFF86EFAC)
private val ActiveGreenText = Color(0xFF16A34A)
private val FieldBorderColor = Color(0xFFE5DEFA)

/**
 * Layar Pengaduan Masalah Fasilitas untuk Mode Penghuni Kos (Figma High Fidelity)
 */
@Composable
fun TenantComplaintScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentProfile by viewModel.currentProfile.collectAsState()

    val kosName = currentProfile?.currentKosName?.ifBlank { "Kos Putra Mandiri" } ?: "Kos Putra Mandiri"
    val roomName = currentProfile?.currentRoomName?.ifBlank { "Kamar 01" } ?: "Kamar 01"
    val kosAddress = "Jl. Anggrek No. 12, Madiun"
    val kosPhotoAsset = "kos_putra_madiun_jaya.png"

    var complaintTitle by remember { mutableStateOf("") }
    var complaintDescription by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        attachedImageUri = uri
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onNavigateBack()
            },
            title = {
                Text(
                    text = "Pengaduan Terkirim!",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = TextDark
                )
            },
            text = {
                Text(
                    text = "Laporan kendala Anda telah berhasil dikirimkan kepada Pemilik Kos. Anda akan menerima pembaruan segera setelah ditindaklanjuti.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    color = TextMuted,
                    lineHeight = 19.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "Selesai",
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(TenantBackground),
        contentPadding = PaddingValues(bottom = 36.dp)
    ) {
        // 1. Header dengan Icon Pengaduan Asli dari Assets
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
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(SoftLavenderBg)
                            .clickable { onNavigateBack() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengaduan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Sampaikan keluhan atau laporan terkait kos Anda",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.width(10.dp))

                // Ilustrasi Icon 3D Asli dari Assets
                AsyncImage(
                    model = "file:///android_asset/icondiframepengaduan.png",
                    contentDescription = "Icon Pengaduan",
                    modifier = Modifier.size(68.dp),
                    contentScale = ContentScale.Fit
                )
            }
        }

        // 2. Ringkasan Kos & Kamar Dihuni
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .shadow(
                        elevation = 2.dp,
                        shape = RoundedCornerShape(20.dp),
                        spotColor = Color(0x1F22185C)
                    ),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(74.dp)
                                .clip(RoundedCornerShape(14.dp))
                        ) {
                            AsyncImage(
                                model = "file:///android_asset/$kosPhotoAsset",
                                contentDescription = kosName,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = kosName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = TenantPrimaryPurple,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = kosAddress,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = CardBorderColor, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Nomor Kamar
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Nomor Kamar",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = roomName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                        }

                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color(0xFFEBE8F5))
                        )

                        // Status Hunian
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(
                                text = "Status Hunian",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(3.dp))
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
                    }
                }
            }
        }

        // 3. Form: Informasi Pengaduan (Judul / Jenis Kendala)
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionTitle(title = "Informasi Pengaduan")
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = complaintTitle,
                onValueChange = { complaintTitle = it },
                placeholder = {
                    Text(
                        text = "Contoh : Kipas Rusak, Ac Rusak, Lampu Mati...",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        color = Color(0xFF9CA3AF)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = TenantPrimaryPurple,
                    unfocusedBorderColor = FieldBorderColor,
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                ),
                singleLine = true
            )
        }

        // 4. Form: Deskripsi Pengaduan
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionTitle(title = "Deskripsi Pengaduan")
            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.White)
                    .border(1.dp, FieldBorderColor, RoundedCornerShape(16.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Icon Pensil Ungu
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(SoftLavenderBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = TenantPrimaryPurple,
                                modifier = Modifier.size(17.dp)
                            )
                        }

                        // Area Input Teks Deskripsi
                        OutlinedTextField(
                            value = complaintDescription,
                            onValueChange = {
                                if (it.length <= 500) complaintDescription = it
                            },
                            placeholder = {
                                Text(
                                    text = "Jelaskan detail keluhan atau laporan Anda di sini...",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF9CA3AF),
                                    lineHeight = 17.sp
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(115.dp),
                            shape = RoundedCornerShape(8.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Counter Karakter di Kanan Bawah
                    Text(
                        text = "${complaintDescription.length}/500",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF9CA3AF),
                        modifier = Modifier.align(Alignment.End)
                    )
                }
            }
        }

        // 5. Form: Lampiran (Opsional)
        item {
            Spacer(modifier = Modifier.height(14.dp))
            SectionTitle(title = "Lampiran (Opsional)")
            Spacer(modifier = Modifier.height(8.dp))

            if (attachedImageUri == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .border(1.5.dp, FieldBorderColor, RoundedCornerShape(18.dp))
                        .clickable { photoPickerLauncher.launch("image/*") }
                        .padding(vertical = 24.dp, horizontal = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudUpload,
                            contentDescription = "Upload Foto",
                            tint = TenantPrimaryPurple,
                            modifier = Modifier.size(38.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Unggah foto atau bukti pendukung",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TenantPrimaryPurple
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = "Pilih foto dari galeri atau kamera",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                // Tampilan Foto Terpilih dengan Tombol Hapus
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(180.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.5.dp, FieldBorderColor, RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = attachedImageUri,
                        contentDescription = "Lampiran Bukti",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable { attachedImageUri = null },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus Foto",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 6. Tombol Kirim Pengaduan
        item {
            Spacer(modifier = Modifier.height(26.dp))

            Button(
                onClick = {
                    if (complaintTitle.isBlank()) {
                        Toast.makeText(context, "Silakan isi jenis atau judul pengaduan Anda.", Toast.LENGTH_SHORT).show()
                    } else if (complaintDescription.isBlank()) {
                        Toast.makeText(context, "Silakan jelaskan detail kendala Anda.", Toast.LENGTH_SHORT).show()
                    } else {
                        showSuccessDialog = true
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TenantPrimaryPurple)
            ) {
                Text(
                    text = "Kirim Pengaduan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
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
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}
