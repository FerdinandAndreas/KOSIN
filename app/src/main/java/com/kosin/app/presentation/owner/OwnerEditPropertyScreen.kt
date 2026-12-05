package com.kosin.app.presentation.owner

import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.util.Locale

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val DangerRed = Color(0xFFDC2626)
private val DangerRedBg = Color(0xFFFFECEC)

/**
 * Layar Edit Properti Kos
 * Menampilkan formulir perubahan data kos yang sudah ada serta opsi untuk menghapus properti.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerEditPropertyScreen(
    propertyId: String,
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    onDeleteSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val property = remember(propertyId) { viewModel.getPropertyById(propertyId) }

    var kosName by remember(property) { mutableStateOf(property?.name ?: "") }
    var kosAddress by remember(property) { mutableStateOf(property?.address ?: "") }
    var latitude by remember(property) { mutableDoubleStateOf(property?.latitude ?: -7.6298) }
    var longitude by remember(property) { mutableDoubleStateOf(property?.longitude ?: 111.5239) }
    var propertyType by remember(property) {
        mutableStateOf(
            property?.propertyType?.ifBlank { "Campur" }?.replaceFirstChar { it.uppercase() } ?: "Campur"
        )
    }
    var totalRoomsText by remember(property) { mutableStateOf((property?.totalRooms ?: 1).toString()) }
    var priceText by remember(property) { mutableStateOf((property?.priceIdr ?: 650000).toString()) }
    var rulesText by remember(property) { mutableStateOf(property?.rules?.joinToString("\n") { "- $it" } ?: "") }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var isSaving by remember { mutableStateOf(false) }
    val currentImageUrl = property?.imageUrl.orEmpty()

    var showFullscreenMapDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    val allFacilities = remember {
        listOf(
            FacilityChipItem("Wi-Fi", Icons.Default.Wifi),
            FacilityChipItem("Parkir", Icons.Default.TwoWheeler),
            FacilityChipItem("AC", Icons.Default.AcUnit),
            FacilityChipItem("Parkir Mobil", Icons.Default.DirectionsCar),
            FacilityChipItem("Kamar Mandi Dalam", Icons.Default.Bathtub),
            FacilityChipItem("Dapur", Icons.Default.Kitchen)
        )
    }

    val selectedFacilities = remember {
        mutableStateListOf<String>().apply {
            addAll(property?.facilities ?: listOf("Wi-Fi", "Parkir", "AC", "Kamar Mandi Dalam"))
        }
    }

    val scrollState = rememberScrollState()

    // Dialog Konfirmasi Hapus Properti
    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            title = {
                Text(
                    text = "Hapus Properti Ini?",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = DangerRed
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus properti '${kosName}'? Tindakan ini tidak dapat dibatalkan.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = TextDark
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirmDialog = false
                        viewModel.deleteProperty(
                            propertyId = propertyId,
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            }
                        ) {
                            Toast.makeText(context, "Properti '$kosName' berhasil dihapus.", Toast.LENGTH_SHORT).show()
                            onDeleteSuccess()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text("Batal", color = TextDark)
                }
            }
        )
    }

    // Dialog Peta Layar Penuh (Pinch to zoom & tap to move pin)
    if (showFullscreenMapDialog) {
        FullscreenMapPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            onDismiss = { showFullscreenMapDialog = false },
            onConfirmCoordinates = { newLat, newLng ->
                latitude = newLat
                longitude = newLng
                showFullscreenMapDialog = false
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(scrollState)
    ) {
        // 1. Top Bar: Kembali + Judul "Edit Properti" + Tombol Hapus Cepat di Kanan
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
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
                    text = "Edit Properti",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            // Tombol Ikon Hapus di Header
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(DangerRedBg)
                    .clickable { showDeleteConfirmDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Hapus Properti",
                    tint = DangerRed,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 2. Form Input Edit Properti
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // Field 1: Nama Kos
            FormLabel(label = "Nama Kos")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = kosName,
                onValueChange = { kosName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Contoh: Kos Putra Mandiri", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 2: Alamat Kos
            FormLabel(label = "Alamat Kos Lengkap")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = kosAddress,
                onValueChange = { kosAddress = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Contoh: Jl. Anggrek No. 12, Madiun", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 3: Pin Lokasi Peta GPS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pin Lokasi Peta GPS",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(SoftPurpleBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(Locale.US, "%.4f° S, %.4f° E", kotlin.math.abs(latitude), longitude),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            var previewMapView by remember { mutableStateOf<MapView?>(null) }
            com.kosin.app.core.util.BindMapViewLifecycle(previewMapView)

            // Preview Map Box dengan Center Pin
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(16.dp))
                    .clickable { showFullscreenMapDialog = true }
            ) {
                AndroidView(
                    factory = { ctx ->
                        Configuration.getInstance().userAgentValue = ctx.packageName
                        MapView(ctx).apply {
                            setTileSource(TileSourceFactory.MAPNIK)
                            setMultiTouchControls(false)
                            controller.setZoom(16.0)
                            controller.setCenter(GeoPoint(latitude, longitude))
                            previewMapView = this
                        }
                    },
                    update = { view ->
                        previewMapView = view
                        view.controller.setCenter(GeoPoint(latitude, longitude))
                    },
                    modifier = Modifier.fillMaxSize()
                )

                // Indikator GPS Akurat
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.95f))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF10B981))
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "GPS Terpasang",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1736)
                        )
                    }
                }

                // Pin Tengah
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                )

                // Tombol MyLocation
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .shadow(2.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = "Pusatkan Peta",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }

                // Overlay transparan agar ketukan pada preview peta langsung membuka peta penuh
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { showFullscreenMapDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tombol "Sesuaikan Titik Koordinat"
            Button(
                onClick = { showFullscreenMapDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SoftPurpleBg,
                    contentColor = PrimaryPurple
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sesuaikan Titik Koordinat",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 4: Tipe Kos (Campur / Putra / Putri)
            FormLabel(label = "Tipe Kos")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf("Campur", "Putra", "Putri").forEach { type ->
                    val isSelected = propertyType.equals(type, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (isSelected) PrimaryPurple else SoftPurpleBg)
                            .clickable { propertyType = type },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = type,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF2C225B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 5: Jumlah Kamar
            FormLabel(label = "Jumlah Kamar")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = totalRoomsText,
                onValueChange = { totalRoomsText = it.filter { ch -> ch.isDigit() } },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                placeholder = { Text("Contoh: 12", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 6: Harga Sewa per Bulan
            FormLabel(label = "Harga Sewa per Bulan")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = priceText,
                onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                leadingIcon = {
                    Text(
                        text = "Rp",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                },
                placeholder = { Text("Contoh: 650000", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 7: Fasilitas Utama
            Text(
                text = "Fasilitas Utama",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allFacilities.forEach { facility ->
                    val isChecked = selectedFacilities.contains(facility.name)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isChecked) Color(0xFFECE7FF) else Color(0xFFF6F4FD))
                            .border(
                                width = if (isChecked) 1.5.dp else 1.dp,
                                color = if (isChecked) PrimaryPurple else Color(0xFFE4DCFF),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                if (isChecked) {
                                    selectedFacilities.remove(facility.name)
                                } else {
                                    selectedFacilities.add(facility.name)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = facility.icon,
                                contentDescription = facility.name,
                                tint = if (isChecked) PrimaryPurple else Color(0xFF4A4468),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = facility.name,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.5.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                color = if (isChecked) PrimaryPurple else Color(0xFF2C225B)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 8: Peraturan Kos
            FormLabel(label = "Aturan Kos")
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Ketik aturan kos atau ketuk opsi cepat di bawah:",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))

            val commonRuleSuggestions = listOf(
                "Gerbang malam 23:00",
                "Batas bertamu 22.00 WIB",
                "Dilarang merokok di kamar",
                "Tamu lawan jenis di ruang tamu",
                "Dilarang membawa hewan peliharaan",
                "Wajib menjaga ketenangan"
            )

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                commonRuleSuggestions.forEach { suggestion ->
                    val currentLines = rulesText.lines().map { it.trim().removePrefix("-").trim() }.filter { it.isNotBlank() }
                    val isAdded = currentLines.any { it.equals(suggestion, ignoreCase = true) }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isAdded) Color(0xFFEDE8FF) else Color(0xFFF6F4FD))
                            .border(1.dp, if (isAdded) PrimaryPurple else Color(0xFFE4DCFF), RoundedCornerShape(8.dp))
                            .clickable {
                                if (isAdded) {
                                    val remaining = currentLines.filter { !it.equals(suggestion, ignoreCase = true) }
                                    rulesText = if (remaining.isNotEmpty()) remaining.joinToString("\n") { "- $it" } else ""
                                } else {
                                    val newLines = currentLines + suggestion
                                    rulesText = newLines.joinToString("\n") { "- $it" }
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                contentDescription = null,
                                tint = if (isAdded) PrimaryPurple else Color(0xFF6B648C),
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = suggestion,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = if (isAdded) FontWeight.Bold else FontWeight.Normal,
                                color = if (isAdded) PrimaryPurple else Color(0xFF2C225B)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = rulesText,
                onValueChange = { rulesText = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(115.dp),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                placeholder = {
                    Text(
                        text = "Ketik peraturan kos Anda di sini (pisahkan tiap baris)...",
                        color = TextMuted,
                        fontSize = 12.sp,
                        lineHeight = 16.sp
                    )
                }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 9: Foto Properti (Upload Box)
            Text(
                text = "Foto Properti",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark
            )

            Spacer(modifier = Modifier.height(8.dp))

            val dashedBorderColor = Color(0xFFC7B9FF)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFFAF8FF))
                    .drawBehind {
                        val stroke = Stroke(
                            width = 2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                        drawRoundRect(
                            color = dashedBorderColor,
                            cornerRadius = CornerRadius(16.dp.toPx(), 16.dp.toPx()),
                            style = stroke
                        )
                    }
                    .clickable { photoPickerLauncher.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                if (selectedPhotoUri != null) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(selectedPhotoUri)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Foto Baru Properti",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else if (currentImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(currentImageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = "Foto Properti",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )

                    // Overlay transparan dengan label ubah foto
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.Black.copy(alpha = 0.65f))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Ubah Foto",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Home,
                            contentDescription = "Pilih Foto Properti",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(30.dp)
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Ketuk untuk unggah foto properti",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(30.dp))

            // Tombol 1: Simpan Perubahan
            Button(
                onClick = {
                    val cleanName = kosName.trim()
                    if (cleanName.isBlank()) {
                        Toast.makeText(context, "Nama kos wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanName.length < 3) {
                        Toast.makeText(context, "Nama kos minimal 3 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanAddress = kosAddress.trim()
                    if (cleanAddress.isBlank()) {
                        Toast.makeText(context, "Alamat kos lengkap wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanAddress.length < 5) {
                        Toast.makeText(context, "Alamat kos minimal 5 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val rooms = totalRoomsText.toIntOrNull() ?: 0
                    if (rooms <= 0) {
                        Toast.makeText(context, "Jumlah kamar minimal 1 kamar.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val priceVal = priceText.toIntOrNull() ?: 0
                    if (priceVal <= 0) {
                        Toast.makeText(context, "Harga sewa kos wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (selectedFacilities.isEmpty()) {
                        Toast.makeText(context, "Pilih minimal 1 fasilitas utama kos.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val parsedRules = rulesText.lines()
                        .map { it.trim().removePrefix("-").trim() }
                        .filter { it.isNotBlank() }
                    val finalRules = if (parsedRules.isNotEmpty()) parsedRules else (property?.rules ?: listOf(
                        "Batas bertamu 22.00 WIB",
                        "Dilarang merokok di kamar",
                        "Tamu lawan jenis di ruang tamu",
                        "Dilarang membawa hewan peliharaan"
                    ))

                    isSaving = true
                    viewModel.updateProperty(
                        propertyId = propertyId,
                        name = cleanName,
                        address = cleanAddress,
                        latitude = latitude,
                        longitude = longitude,
                        propertyType = propertyType,
                        totalRooms = rooms,
                        priceMonthly = priceVal,
                        rules = finalRules,
                        facilities = selectedFacilities.toList(),
                        photoUri = selectedPhotoUri,
                        onSuccess = {
                            isSaving = false
                            Toast.makeText(context, "Perubahan properti '$cleanName' berhasil disimpan!", Toast.LENGTH_SHORT).show()
                            onSaveSuccess()
                        },
                        onError = { errMsg ->
                            isSaving = false
                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                        }
                    )
                },
                enabled = !isSaving,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(elevation = 5.dp, shape = RoundedCornerShape(26.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSaving) "Menyimpan..." else "Simpan Perubahan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tombol 2: Hapus Properti
            OutlinedButton(
                onClick = { showDeleteConfirmDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = DangerRedBg,
                    contentColor = DangerRed
                ),
                border = ButtonDefaults.outlinedButtonBorder().copy(
                    brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFFFCDD2))
                )
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = null,
                        tint = DangerRed,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Hapus Properti",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = DangerRed
                    )
                }
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

