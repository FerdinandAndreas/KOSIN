package com.kosin.app.presentation.owner

import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.AddressSearchSuggestion
import com.kosin.app.core.util.MapLocationHelper
import com.kosin.app.presentation.owner.components.OwnerStepIndicator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import java.util.Locale

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)

data class FacilityChipItem(
    val name: String,
    val icon: ImageVector
)

/**
 * Layar Step 2: Informasi Kos & Pin Lokasi GPS Interaktif
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerRegisterStep2Screen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToStep3: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val registrationData by viewModel.registrationData.collectAsState()

    var kosName by remember { mutableStateOf(registrationData.kosName) }
    var kosAddress by remember { mutableStateOf(registrationData.kosAddress) }
    var district by remember { mutableStateOf(registrationData.district.ifBlank { "Kartoharjo" }) }
    var latitude by remember { mutableDoubleStateOf(registrationData.latitude) }
    var longitude by remember { mutableDoubleStateOf(registrationData.longitude) }
    var propertyType by remember(registrationData.propertyType) { mutableStateOf(registrationData.propertyType.ifBlank { "Campur" }) }
    var totalRoomsText by remember { mutableStateOf(if (registrationData.totalRooms > 0) registrationData.totalRooms.toString() else "") }
    var priceText by remember { mutableStateOf(if (registrationData.priceMonthly > 0) registrationData.priceMonthly.toString() else "") }
    var rulesText by remember { mutableStateOf(registrationData.rulesText) }

    var showFullscreenMapDialog by remember { mutableStateOf(false) }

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
            addAll(registrationData.facilities)
        }
    }

    val scrollState = rememberScrollState()

    // Dialog Peta Layar Penuh (Dapat Diperbesar & Diarahkan dengan Bebas)
    if (showFullscreenMapDialog) {
        FullscreenMapPickerDialog(
            initialLat = latitude,
            initialLng = longitude,
            onDismiss = { showFullscreenMapDialog = false },
            onConfirmCoordinates = { newLat, newLng ->
                latitude = newLat
                longitude = newLng
                viewModel.updateCoordinates(newLat, newLng)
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
        // 1. Top Bar: Tombol Kembali + Judul Layar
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
                text = "Registrasi Pemilik Kos",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }

        // 2. Step Indicator (Langkah 2 Aktif)
        OwnerStepIndicator(currentStep = 2)

        Spacer(modifier = Modifier.height(10.dp))

        // 3. Form Input Informasi Kos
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
                placeholder = { Text("Contoh: Kos Putri Sari", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 2: Alamat Kos
            FormLabel(label = "Alamat Kos")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = kosAddress,
                onValueChange = { kosAddress = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                placeholder = { Text("Contoh: Jl. Cokroaminoto No.45 Madiun", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Field 3: Pin Lokasi Peta GPS (Header + Badge Koordinat)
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

            // Map Preview Box dengan OSMDroid
            var previewMapView by remember { mutableStateOf<MapView?>(null) }
            com.kosin.app.core.util.BindMapViewLifecycle(previewMapView)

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

                // Chip Indikator GPS Akurat di Sudut Kiri Atas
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
                            text = "GPS Akurat (±4m)",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1B1736)
                        )
                    }
                }

                // Center Pin Icon
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier
                        .size(38.dp)
                        .align(Alignment.Center)
                )

                // Tombol MyLocation di Sudut Kanan Bawah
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

                // Overlay transparan agar setiap ketukan pada area peta langsung membuka tampilan layar penuh
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { showFullscreenMapDialog = true }
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Tombol "Sesuaikan Titik Koordinat" (Membuka Peta Penuh untuk Mempermudah Pengarahan)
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

            // Field 4: Kecamatan Madiun
            FormLabel(label = "Kecamatan")
            Spacer(modifier = Modifier.height(10.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Kartoharjo", "Taman", "Manguharjo", "Jiwan", "Lainnya").forEach { itemDistrict ->
                    val isSelected = district.equals(itemDistrict, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isSelected) PrimaryPurple else SoftPurpleBg)
                            .clickable { district = itemDistrict }
                            .padding(horizontal = 14.dp, vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = itemDistrict,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF2C225B)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 5: Tipe Kos (Campur / Putra / Putri)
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
                placeholder = { Text("Contoh: 16", color = TextMuted) }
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

            Spacer(modifier = Modifier.height(36.dp))

            // Tombol "Selanjutnya"
            Button(
                onClick = {
                    val cleanKosName = kosName.trim()
                    if (cleanKosName.isBlank()) {
                        Toast.makeText(context, "Nama kos wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanKosName.length < 3) {
                        Toast.makeText(context, "Nama kos minimal 3 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val cleanKosAddress = kosAddress.trim()
                    if (cleanKosAddress.isBlank()) {
                        Toast.makeText(context, "Alamat kos lengkap wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanKosAddress.length < 5) {
                        Toast.makeText(context, "Alamat kos minimal 5 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (latitude == 0.0 || longitude == 0.0) {
                        Toast.makeText(context, "Harap tentukan pin lokasi kos pada peta.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val roomsCount = totalRoomsText.toIntOrNull() ?: 0
                    if (roomsCount <= 0) {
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
                    val finalRules = if (parsedRules.isNotEmpty()) parsedRules else listOf(
                        "Batas bertamu 22.00 WIB",
                        "Dilarang merokok di kamar",
                        "Tamu lawan jenis di ruang tamu",
                        "Dilarang membawa hewan peliharaan"
                    )

                    viewModel.updateStep2Data(
                        kosName = cleanKosName,
                        kosAddress = cleanKosAddress,
                        district = district,
                        latitude = latitude,
                        longitude = longitude,
                        propertyType = propertyType,
                        totalRooms = roomsCount,
                        priceMonthly = priceVal,
                        rules = finalRules,
                        rulesText = rulesText,
                        facilities = selectedFacilities.toList()
                    )
                    onNavigateToStep3()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(elevation = 5.dp, shape = RoundedCornerShape(28.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Selanjutnya",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

/**
 * Dialog Peta Layar Penuh (Fullscreen Map Picker)
 * Memungkinkan pengguna memperbesar (zoom in), memperkecil (zoom out), dan menggeser peta secara leluasa
 */
@Composable
fun FullscreenMapPickerDialog(
    initialLat: Double,
    initialLng: Double,
    onDismiss: () -> Unit,
    onConfirmCoordinates: (Double, Double) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    var centerLat by remember { mutableDoubleStateOf(initialLat) }
    var centerLng by remember { mutableDoubleStateOf(initialLng) }
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    com.kosin.app.core.util.BindMapViewLifecycle(mapViewInstance)

    var searchQuery by remember { mutableStateOf("") }
    var isSearchingAddress by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<AddressSearchSuggestion>>(emptyList()) }
    var hasSearchedEmpty by remember { mutableStateOf(false) }
    var selectedAddressLabel by remember { mutableStateOf<String?>(null) }
    var suppressAutoSearch by remember { mutableStateOf(false) }

    fun moveMapToSuggestion(suggestion: AddressSearchSuggestion) {
        suppressAutoSearch = true
        searchQuery = suggestion.title
        selectedAddressLabel = suggestion.subtitle
        searchResults = emptyList()
        hasSearchedEmpty = false
        centerLat = suggestion.latitude
        centerLng = suggestion.longitude
        mapViewInstance?.controller?.let { ctrl ->
            ctrl.setZoom(17.5)
            ctrl.animateTo(GeoPoint(suggestion.latitude, suggestion.longitude))
        }
        focusManager.clearFocus()
        keyboardController?.hide()
    }

    fun executeAddressSearch(jumpToFirstIfAvailable: Boolean = false) {
        val q = searchQuery.trim()
        if (q.isBlank()) {
            searchResults = emptyList()
            hasSearchedEmpty = false
            return
        }
        coroutineScope.launch {
            isSearchingAddress = true
            hasSearchedEmpty = false
            val results = MapLocationHelper.searchAddressSuggestions(context, q)
            isSearchingAddress = false
            if (jumpToFirstIfAvailable && results.isNotEmpty()) {
                moveMapToSuggestion(results.first())
            } else {
                searchResults = results
                hasSearchedEmpty = results.isEmpty()
            }
        }
    }

    LaunchedEffect(searchQuery) {
        if (suppressAutoSearch) {
            suppressAutoSearch = false
            return@LaunchedEffect
        }
        val q = searchQuery.trim()
        if (q.length < 3) {
            searchResults = emptyList()
            hasSearchedEmpty = false
            return@LaunchedEffect
        }
        delay(450)
        isSearchingAddress = true
        hasSearchedEmpty = false
        val results = MapLocationHelper.searchAddressSuggestions(context, q)
        isSearchingAddress = false
        searchResults = results
        hasSearchedEmpty = results.isEmpty()
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.White)
        ) {
            // 1. Peta Layar Penuh Interaktif
            AndroidView(
                factory = { ctx ->
                    Configuration.getInstance().userAgentValue = ctx.packageName
                    MapView(ctx).apply {
                        setTileSource(TileSourceFactory.MAPNIK)
                        setMultiTouchControls(true)
                        controller.setZoom(17.5)
                        controller.setCenter(GeoPoint(initialLat, initialLng))
                        mapViewInstance = this

                        addMapListener(object : org.osmdroid.events.MapListener {
                            override fun onScroll(event: org.osmdroid.events.ScrollEvent?): Boolean {
                                val mapCenter = mapCenter
                                centerLat = mapCenter.latitude
                                centerLng = mapCenter.longitude
                                return true
                            }

                            override fun onZoom(event: org.osmdroid.events.ZoomEvent?): Boolean {
                                val mapCenter = mapCenter
                                centerLat = mapCenter.latitude
                                centerLng = mapCenter.longitude
                                return true
                            }
                        })
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // 2. Fixed Center Marker Pin
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(48.dp)
                )
                Box(
                    modifier = Modifier
                        .size(10.dp, 4.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.25f))
                )
            }

            // 3. Header Atas: Tombol Tutup, Panduan & Bar Pencarian Alamat (Google Maps Style)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Tutup Peta",
                                    tint = Color(0xFF1B1736)
                                )
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Tentukan Lokasi Kos Anda",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B1736)
                                )
                                Text(
                                    text = "Cari alamat atau geser peta ke titik kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    color = TextMuted
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Bar Pencarian Alamat / Lokasi
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF5F3FF))
                                .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Cari Alamat",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari alamat, jalan, atau kampus...",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.5.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { executeAddressSearch(jumpToFirstIfAvailable = true) }
                                    ),
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextDark
                                    ),
                                    cursorBrush = SolidColor(PrimaryPurple),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            if (isSearchingAddress) {
                                CircularProgressIndicator(
                                    color = PrimaryPurple,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (searchQuery.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        searchQuery = ""
                                        searchResults = emptyList()
                                        hasSearchedEmpty = false
                                    },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Hapus Pencarian",
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PrimaryPurple)
                                    .clickable { executeAddressSearch(jumpToFirstIfAvailable = true) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = "Cari",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Daftar Saran Alamat Hasil Pencarian
                if (searchResults.isNotEmpty()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            searchResults.forEachIndexed { idx, suggestion ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { moveMapToSuggestion(suggestion) }
                                        .padding(horizontal = 14.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(SoftPurpleBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.title,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = TextDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = suggestion.subtitle,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 11.sp,
                                            color = TextMuted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                if (idx < searchResults.lastIndex) {
                                    HorizontalDivider(color = Color(0xFFF3EFFE), thickness = 1.dp)
                                }
                            }
                        }
                    }
                } else if (hasSearchedEmpty && !isSearchingAddress && searchQuery.isNotBlank()) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                    ) {
                        Text(
                            text = "Alamat tidak ditemukan. Coba kata kunci jalan/kecamatan atau geser pin secara manual.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }

            // 4. Floating Action Button: Pusatkan ke Titik Madiun (Tombol + dan - dihapus, zoom dilakukan dengan gesture pinch layar)
            FloatingActionButton(
                onClick = {
                    mapViewInstance?.controller?.animateTo(GeoPoint(-7.6298, 111.5239))
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 16.dp)
                    .size(46.dp),
                shape = CircleShape,
                containerColor = Color.White,
                contentColor = PrimaryPurple
            ) {
                Icon(Icons.Default.MyLocation, contentDescription = "Lokasi Madiun")
            }

            // 5. Panel Bawah: Koordinat Terpilih & Tombol Konfirmasi
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (!selectedAddressLabel.isNullOrBlank()) {
                        Text(
                            text = selectedAddressLabel.orEmpty(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Titik Koordinat:",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )

                        Text(
                            text = String.format(Locale.US, "%.5f, %.5f", centerLat, centerLng),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            onConfirmCoordinates(centerLat, centerLng)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text(
                            text = "Gunakan Titik Koordinat Ini",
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
}
