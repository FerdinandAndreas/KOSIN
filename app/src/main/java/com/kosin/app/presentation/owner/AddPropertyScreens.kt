package com.kosin.app.presentation.owner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SmokeFree
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.kosin.app.core.theme.KosinBackground
import com.kosin.app.core.theme.KosinBorder
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinSurface
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import java.util.Locale

/**
 * Data Form Tambah Properti (Disimpan lintas langkah 1 & 2 hingga publikasi)
 */
class PropertyFormData {
    var name by mutableStateOf("")
    var genderType by mutableStateOf("Kos Putra") // Kos Putra, Kos Putri, Campur
    var buildingCategory by mutableStateOf("Rumah Kos Khusus") // Rumah Kos Khusus, Paviliun Mandiri, Kontrakan Mahasiswa
    var description by mutableStateOf("")
    var district by mutableStateOf("Kartoharjo")
    var address by mutableStateOf("")
    var latitude by mutableStateOf(-7.625120)
    var longitude by mutableStateOf(111.528410)
    var minPrice by mutableStateOf(650000)
    var depositPrice by mutableStateOf(200000)
    val photoUris = mutableStateListOf<String>()
    val facilities = mutableStateListOf("WiFi", "Dapur Bersama", "Parkir Motor", "CCTV 24 Jam")
    val rules = mutableStateListOf("Jam Malam 23.00 WIB", "Tamu Lawan Jenis di Ruang Tamu")
}

// ============================================================================
// LANGKAH 1 DARI 2: IDENTITAS & TIPE (FIGMA IMAGE #8)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddPropertyStep1Screen(
    formData: PropertyFormData,
    onNavigateBack: () -> Unit,
    onNavigateToStep2: () -> Unit,
    onSaveDraft: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Launcher untuk memilih foto dari galeri HP asli
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        uris.forEach { uri ->
            if (formData.photoUris.size < 10 && !formData.photoUris.contains(uri.toString())) {
                formData.photoUris.add(uri.toString())
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = KosinBackground,
        topBar = {
            FormTopBar(
                title = "Form Tambah Properti",
                onBackClick = onNavigateBack,
                onCloseClick = onNavigateBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(KosinBackground),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // 1. Progress Bar Langkah 1 dari 2 (50% Selesai)
            item {
                StepProgressHeader(
                    currentStep = 1,
                    totalSteps = 2,
                    percent = 50,
                    percentLabel = "50% Selesai",
                    activeLabel = "Identitas & Tipe",
                    nextLabel = "Lokasi & Fasilitas"
                )
            }

            // 2. Banner Informasi Identitas Properti
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E8FF).copy(alpha = 0.6f)),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE9D5FF))
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFFEDE9FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFF6C5CE7),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Identitas Properti",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Tampilkan identitas kos terbaikmu agar mudah ditemukan dan memikat calon mahasiswa atau pekerja.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = KosinTextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // 3. Nama Properti Kos *
            item {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = "Nama Properti Kos *",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = KosinTextPrimary
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedTextField(
                        value = formData.name,
                        onValueChange = { formData.name = it },
                        placeholder = { Text("Contoh: Kos Melati Asri Indah", color = Color(0xFF9CA3AF), fontSize = 13.sp) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = null,
                                tint = Color(0xFF6B7280),
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF5B3CEE),
                            unfocusedBorderColor = KosinBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Gunakan nama yang ramah dan mudah diingat oleh pencari kos.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            color = KosinTextSecondary
                        )
                    }
                }
            }

            // 4. Tipe Penghuni Kos * (Kos Putra, Kos Putri, Campur)
            item {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tipe Penghuni Kos *",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Text(
                            text = "Pilih salah satu",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = KosinTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFEDE9FE).copy(alpha = 0.5f))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val types = listOf("Kos Putra", "Kos Putri", "Campur")
                        types.forEach { type ->
                            val isSelected = formData.genderType == type
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (isSelected) Color(0xFF5B3CEE) else Color.Transparent)
                                    .clickable { formData.genderType = type },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = type,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else KosinTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // 5. Kategori Bangunan *
            item {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Kategori Bangunan *",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF16A34A),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "Standar Sewa",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = Color(0xFF16A34A),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val categories = listOf(
                            Triple("Rumah Kos Khusus", Icons.Default.Apartment, true),
                            Triple("Paviliun Mandiri", Icons.Default.Home, false),
                            Triple("Kontrakan Mahasiswa", Icons.Default.Store, false)
                        )
                        categories.forEach { (catName, icon, _) ->
                            val isSelected = formData.buildingCategory == catName
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSelected) Color(0xFF5B3CEE) else Color.White)
                                    .border(1.dp, if (isSelected) Color(0xFF5B3CEE) else KosinBorder, RoundedCornerShape(50))
                                    .clickable { formData.buildingCategory = catName }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else Color(0xFF5B3CEE),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = catName,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else KosinTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Deskripsi Singkat Kos * + Saran Cepat
            item {
                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Deskripsi Singkat Kos *",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Text(
                            text = "${formData.description.length}/500",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = KosinTextSecondary
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    OutlinedTextField(
                        value = formData.description,
                        onValueChange = { if (it.length <= 500) formData.description = it },
                        placeholder = { Text("Tuliskan gambaran singkat fasilitas, kenyamanan, atau keunggulan kos Anda...", color = Color(0xFF9CA3AF), fontSize = 12.sp) },
                        minLines = 3,
                        maxLines = 5,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedBorderColor = Color(0xFF5B3CEE),
                            unfocusedBorderColor = KosinBorder
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    // Saran Cepat
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Saran cepat:",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = KosinTextSecondary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("+ Dekat UNIPMA", "+ Suasana Asri Tenang", "+ Dekat Kuliner").forEach { tag ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFF3F4F6))
                                        .clickable {
                                            val cleanTag = tag.substring(2)
                                            if (!formData.description.contains(cleanTag)) {
                                                formData.description = (formData.description + " " + cleanTag).trim()
                                            }
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = tag,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.5.sp,
                                        color = Color(0xFF374151)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7. Foto Bangunan Properti (Input Foto dari Galeri Asli)
            item {
                Column(modifier = Modifier.padding(vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = Color(0xFF5B3CEE),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Foto Bangunan Properti",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEDE9FE))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "${formData.photoUris.size}/10 Foto",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF6D28D9)
                            )
                        }
                    }

                    Text(
                        text = "Foto berkualitas tinggi meningkatkan minat sewa hingga 3x lipat",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = KosinTextSecondary,
                        modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                    )

                    // Daftar Foto Terpilih atau Placeholder
                    if (formData.photoUris.isNotEmpty()) {
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            itemsIndexed(formData.photoUris) { index, uriStr ->
                                val title = when (index) {
                                    0 -> "Fasad Depan"
                                    1 -> "Area Parkir"
                                    else -> "Foto #${index + 1}"
                                }
                                val subtitle = when (index) {
                                    0 -> "Foto Utama"
                                    1 -> "Gerbang & Parkir"
                                    else -> "Detail Bangunan"
                                }
                                PhotoUploadPreviewCard(
                                    title = title,
                                    subtitle = subtitle,
                                    imageUrl = uriStr,
                                    onDelete = { formData.photoUris.removeAt(index) },
                                    modifier = Modifier.width(160.dp)
                                )
                            }
                        }
                    } else {
                        // Kotak Ajakan Upload Foto
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                                .clickable { photoPickerLauncher.launch("image/*") },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FAFB)),
                            border = CardDefaults.outlinedCardBorder().copy(
                                brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFD1D5DB))
                            )
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = Color(0xFF5B3CEE),
                                    modifier = Modifier.size(32.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Klik di sini untuk memilih foto dari galeri HP",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF5B3CEE)
                                )
                                Text(
                                    text = "Pilih fasad depan, kamar, dan area bersama",
                                    fontSize = 10.5.sp,
                                    color = KosinTextSecondary
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tombol Tambah Foto Bangunan
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch("image/*") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF5F3FF)),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9D5FF))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = Color(0xFF5B3CEE),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tambah Foto Bangunan dari Galeri (Maks. 10)",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF5B3CEE)
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Info Format Tip Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF9FAFB)),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE5E7EB))
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = Color(0xFF10B981),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Format JPG atau PNG. Pastikan pencahayaan cukup dan foto tidak buram.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = KosinTextSecondary
                            )
                        }
                    }
                }
            }

            // 8. Tombol Navigasi Bawah
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Button(
                    onClick = onNavigateToStep2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B3CEE))
                ) {
                    Text(
                        text = "Lanjut ke Lokasi, Fasilitas & Harga",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                TextButton(
                    onClick = onSaveDraft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = null,
                        tint = Color(0xFF5B3CEE),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Simpan sebagai Draft",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5B3CEE)
                    )
                }
            }
        }
    }
}

// ============================================================================
// LANGKAH 2 DARI 2: LOKASI DENGAN PETA INTERAKTIF OSMDROID (FIGMA IMAGE #9)
// ============================================================================

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddPropertyStep2Screen(
    formData: PropertyFormData,
    onNavigateBack: () -> Unit,
    onSaveAndValidate: () -> Unit,
    onBackToStep1: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expandedDistrict by remember { mutableStateOf(false) }
    var newFacilityText by remember { mutableStateOf("") }
    var newRuleText by remember { mutableStateOf("") }
    val districts = listOf("Kartoharjo", "Taman", "Manguharjo")

    // Instance MapView OSMDroid untuk pin koordinat interaktif
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = KosinBackground,
        topBar = {
            FormTopBar(
                title = "Form Tambah Properti",
                onBackClick = onNavigateBack,
                onCloseClick = onNavigateBack
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(KosinBackground),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // 1. Progress Bar Langkah 2 dari 2 (Hampir Selesai!)
            item {
                StepProgressHeader(
                    currentStep = 2,
                    totalSteps = 2,
                    percent = 100,
                    percentLabel = "Hampir Selesai!",
                    activeLabel = "Lokasi & Fasilitas",
                    nextLabel = "Selesai"
                )
            }

            // 2. Section: Lokasi & Titik GPS dengan Peta Interaktif
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = KosinSurface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEDE9FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF6C5CE7),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Lokasi & Titik GPS",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KosinTextPrimary
                                )
                                Text(
                                    text = "Pastikan calon penyewa mudah menemukan kos Anda",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = KosinTextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Kota & Kecamatan Dropdown
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Kota Madiun (Terkunci)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kota / Kabupaten",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KosinTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF3F4F6))
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Kota Madiun",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1F1B3A)
                                        )
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = Color(0xFF9CA3AF),
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }

                            // Kecamatan Dropdown (Kartoharjo, Taman, Manguharjo)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Kecamatan",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KosinTextPrimary
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                ExposedDropdownMenuBox(
                                    expanded = expandedDistrict,
                                    onExpandedChange = { expandedDistrict = it }
                                ) {
                                    OutlinedTextField(
                                        value = formData.district,
                                        onValueChange = {},
                                        readOnly = true,
                                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedDistrict) },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = Color(0xFF5B3CEE),
                                            unfocusedBorderColor = KosinBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                    )
                                    ExposedDropdownMenu(
                                        expanded = expandedDistrict,
                                        onDismissRequest = { expandedDistrict = false }
                                    ) {
                                        districts.forEach { dist ->
                                            DropdownMenuItem(
                                                text = { Text(dist, fontFamily = PlusJakartaSansFamily, fontSize = 12.sp) },
                                                onClick = {
                                                    formData.district = dist
                                                    expandedDistrict = false
                                                    // Animasikan peta ke pusat kecamatan tersebut
                                                    val (lat, lng) = when (dist) {
                                                        "Kartoharjo" -> -7.625120 to 111.528410
                                                        "Taman" -> -7.644120 to 111.537250
                                                        "Manguharjo" -> -7.618500 to 111.512300
                                                        else -> -7.625120 to 111.528410
                                                    }
                                                    formData.latitude = lat
                                                    formData.longitude = lng
                                                    mapViewInstance?.controller?.animateTo(GeoPoint(lat, lng))
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Alamat Lengkap & Patokan Khusus
                        Text(
                            text = "Alamat Lengkap & Patokan Khusus",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = formData.address,
                            onValueChange = { formData.address = it },
                            placeholder = { Text("Contoh: Jl. Melati No. 18, Kartoharjo, Madiun (dekat gerbang timur UNIPMA)", color = Color(0xFF9CA3AF), fontSize = 12.sp) },
                            minLines = 2,
                            maxLines = 3,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF9FAFB),
                                unfocusedContainerColor = Color(0xFFF9FAFB),
                                focusedBorderColor = Color(0xFF5B3CEE),
                                unfocusedBorderColor = KosinBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        // Pin Lokasi Peta GPS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Pin Lokasi Peta GPS",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFEDE9FE))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = String.format(Locale.US, "%.4f° S, %.4f° E", formData.latitude, formData.longitude),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6D28D9)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // PETA INTERAKTIF OSMDROID (Bisa digeser dan diklik untuk pilih titik)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, KosinBorder, RoundedCornerShape(14.dp))
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    MapView(ctx).apply {
                                        setTileSource(TileSourceFactory.MAPNIK)
                                        setMultiTouchControls(true)
                                        zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                                        controller.setZoom(16.0)
                                        controller.setCenter(GeoPoint(formData.latitude, formData.longitude))
                                        mapViewInstance = this

                                        // Listener tap di peta untuk pindah pin
                                        val mapEventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                                            override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                                                if (p != null) {
                                                    formData.latitude = p.latitude
                                                    formData.longitude = p.longitude
                                                    controller.animateTo(p)
                                                }
                                                return true
                                            }
                                            override fun longPressHelper(p: GeoPoint?): Boolean = false
                                        })
                                        overlays.add(mapEventsOverlay)
                                    }
                                },
                                update = { mapView ->
                                    mapViewInstance = mapView
                                },
                                modifier = Modifier.fillMaxSize()
                            )

                            // Pin Marker di tengah peta
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .offset(y = (-14).dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFF5B3CEE),
                                    modifier = Modifier.size(38.dp)
                                )
                            }

                            // Badge GPS Akurat di pojok kiri atas
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.White.copy(alpha = 0.95f))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF16A34A))
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "GPS Akurat (±4m)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1F1B3A)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Tombol Kunci Titik Koordinat GPS
                        OutlinedButton(
                            onClick = {
                                mapViewInstance?.let { map ->
                                    formData.latitude = map.mapCenter.latitude
                                    formData.longitude = map.mapCenter.longitude
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF5F3FF)),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9D5FF))
                        ) {
                            Icon(
                                imageVector = Icons.Default.MyLocation,
                                contentDescription = null,
                                tint = Color(0xFF5B3CEE),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Kunci Titik Koordinat GPS",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF5B3CEE)
                            )
                        }
                    }
                }
            }

            // 3. Section: Fasilitas Bersama (Figma Image #9)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = KosinSurface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xFFEDE9FE)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Apartment,
                                        contentDescription = null,
                                        tint = Color(0xFF6C5CE7),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Fasilitas Bersama",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KosinTextPrimary
                                    )
                                    Text(
                                        text = "Pilih yang dapat diakses seluruh penghuni",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        color = KosinTextSecondary
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFFDCFCE7))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${formData.facilities.size} Aktif",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Grid Fasilitas 2 Kolom
                        val facOptions = listOf(
                            Pair("WiFi", Icons.Default.Wifi),
                            Pair("Dapur Bersama", Icons.Default.Kitchen),
                            Pair("Parkir Motor", Icons.Default.TwoWheeler),
                            Pair("CCTV 24 Jam", Icons.Default.Videocam),
                            Pair("Mesin Cuci", Icons.Default.LocalLaundryService),
                            Pair("Penjaga Kos", Icons.Default.Security)
                        )

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            facOptions.forEach { (name, icon) ->
                                val isChecked = formData.facilities.contains(name)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (isChecked) Color(0xFF5B3CEE) else Color(0xFFF3F4F6))
                                        .clickable {
                                            if (isChecked) formData.facilities.remove(name)
                                            else formData.facilities.add(name)
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = null,
                                                tint = if (isChecked) Color.White else Color(0xFF374151),
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = name,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isChecked) Color.White else Color(0xFF374151)
                                            )
                                        }
                                        if (isChecked) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Input tambah fasilitas custom
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newFacilityText,
                                onValueChange = { newFacilityText = it },
                                placeholder = { Text("Tambah fasilitas lain (mis: Gazebo...)", fontSize = 11.sp) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = Color(0xFFF9FAFB),
                                    unfocusedContainerColor = Color(0xFFF9FAFB),
                                    focusedBorderColor = Color(0xFF5B3CEE),
                                    unfocusedBorderColor = KosinBorder
                                )
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Button(
                                onClick = {
                                    if (newFacilityText.isNotBlank()) {
                                        formData.facilities.add(newFacilityText.trim())
                                        newFacilityText = ""
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEDE9FE), contentColor = Color(0xFF5B3CEE))
                            ) {
                                Text("+ Tambah", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            // 4. Section: Aturan & Tata Tertib (Figma Image #9)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = KosinSurface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEDE9FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = Color(0xFF6C5CE7),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Aturan & Tata Tertib",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KosinTextPrimary
                                )
                                Text(
                                    text = "Terapkan norma ketertiban lingkungan kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = KosinTextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Chips Aturan Aktif dengan tombol delete (x)
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            formData.rules.forEach { rule ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .background(Color(0xFFEDE9FE).copy(alpha = 0.5f))
                                        .padding(horizontal = 14.dp, vertical = 8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = when {
                                                    rule.contains("Jam Malam") -> Icons.Default.AccessTime
                                                    rule.contains("Tamu") -> Icons.Default.People
                                                    else -> Icons.Default.SmokeFree
                                                },
                                                contentDescription = null,
                                                tint = Color(0xFF6C5CE7),
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = rule,
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF1F1B3A)
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Hapus Aturan",
                                            tint = Color(0xFF6B7280),
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clickable { formData.rules.remove(rule) }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Tombol Tambah Aturan Baru
                        OutlinedButton(
                            onClick = {
                                if (newRuleText.isNotBlank()) {
                                    formData.rules.add(newRuleText.trim())
                                    newRuleText = ""
                                } else {
                                    formData.rules.add("Dilarang membawa hewan peliharaan")
                                }
                            },
                            modifier = Modifier.height(36.dp),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = Color.White),
                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9D5FF))
                        ) {
                            Text("+ Aturan Baru", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF5B3CEE))
                        }
                    }
                }
            }

            // 5. Section: Tarif & Deposit Kos (Figma Image #9)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = KosinSurface),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xFFEDE9FE)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = null,
                                    tint = Color(0xFF6C5CE7),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Tarif & Deposit Kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KosinTextPrimary
                                )
                                Text(
                                    text = "Bisa disesuaikan per tipe kamar nanti",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    color = KosinTextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "Harga Sewa Terendah Mulai Dari *",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = KosinTextPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = "${formData.minPrice}",
                            onValueChange = {
                                val num = it.filter { char -> char.isDigit() }
                                formData.minPrice = num.toIntOrNull() ?: 0
                            },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = Color(0xFF5B3CEE)) },
                            suffix = { Text("/bulan", fontSize = 11.5.sp, color = KosinTextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF3F0FE),
                                unfocusedContainerColor = Color(0xFFF3F0FE),
                                focusedBorderColor = Color(0xFF5B3CEE),
                                unfocusedBorderColor = KosinBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Ditampilkan sebagai label harga 'Mulai dari' pada katalog pencarian.",
                            fontSize = 10.5.sp,
                            color = KosinTextSecondary,
                            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
                        )

                        // Opsi Deposit
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Opsi Deposit / Uang Muka",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                            Text(
                                text = "Opsional (Dapat Kembali)",
                                fontSize = 10.sp,
                                color = Color(0xFF5B3CEE),
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        OutlinedTextField(
                            value = "${formData.depositPrice}",
                            onValueChange = {
                                val num = it.filter { char -> char.isDigit() }
                                formData.depositPrice = num.toIntOrNull() ?: 0
                            },
                            prefix = { Text("Rp ", fontWeight = FontWeight.Bold, color = Color(0xFF1F1B3A)) },
                            suffix = { Text("/penyewa", fontSize = 11.5.sp, color = KosinTextSecondary) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFFF3F0FE),
                                unfocusedContainerColor = Color(0xFFF3F0FE),
                                focusedBorderColor = Color(0xFF5B3CEE),
                                unfocusedBorderColor = KosinBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // 6. Mini Card Foto Kos Sudah Terhubung
            item {
                val coverImage = formData.photoUris.firstOrNull() ?: "https://images.unsplash.com/photo-1555854877-bab0e564b8d5?w=600&auto=format&fit=crop&q=80"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = CardDefaults.outlinedCardBorder().copy(
                        brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                        ) {
                            AsyncImage(
                                model = coverImage,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Foto Kos Sudah Terhubung",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF16A34A)
                                )
                            }
                            Text(
                                text = formData.name.ifBlank { "Kos Baru Anda" },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = KosinTextPrimary
                            )
                            Text(
                                text = "Foto diverifikasi otomatis via geotag",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                color = KosinTextSecondary
                            )
                        }
                    }
                }
            }

            // 7. Tombol Aksi Bawah: Simpan Properti & Validasi Kelengkapan + Kembali
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onSaveAndValidate,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF5B3CEE))
                ) {
                    Text(
                        text = "Simpan Properti & Validasi Kelengkapan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                OutlinedButton(
                    onClick = onBackToStep1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFFF3E8FF).copy(alpha = 0.5f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE9D5FF))
                ) {
                    Text(
                        text = "Kembali ke Info Dasar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5B3CEE)
                    )
                }
            }
        }
    }
}

// ============================================================================
// HELPER SUB-KOMPONEN FORM TAMBAH PROPERTI
// ============================================================================

@Composable
private fun FormTopBar(
    title: String,
    onBackClick: () -> Unit,
    onCloseClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color(0xFF1F1B3A)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = KosinTextPrimary
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCloseClick) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Tutup",
                    tint = Color(0xFF1F1B3A)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF5B3CEE)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun StepProgressHeader(
    currentStep: Int,
    totalSteps: Int,
    percent: Int,
    percentLabel: String,
    activeLabel: String,
    nextLabel: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF5B3CEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$currentStep",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Langkah $currentStep dari $totalSteps",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF5B3CEE)
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFF3E8FF))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = percentLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF6D28D9)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress Line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFE5E7EB))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(percent / 100f)
                        .fillMaxSize()
                        .background(Color(0xFF5B3CEE))
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = activeLabel,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF5B3CEE)
                )
                Text(
                    text = nextLabel,
                    fontSize = 11.sp,
                    color = KosinTextSecondary
                )
            }
        }
    }
}

@Composable
private fun PhotoUploadPreviewCard(
    title: String,
    subtitle: String,
    imageUrl: String,
    onDelete: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.height(130.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = imageUrl,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Top tag
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF5B3CEE))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            // Bottom text & delete button
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Hapus",
                        tint = Color.White,
                        modifier = Modifier
                            .size(15.dp)
                            .clickable { onDelete() }
                    )
                }
            }
        }
    }
}
