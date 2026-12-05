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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Tambah Kamar Baru (Figma Image #16)
 * - Pilihan properti kos di bagian atas (dropdown aktif jika > 1 kos, off jika hanya 1 kos).
 * - Kolom input bersih tanpa isian bawaan (placeholder kosong agar diisi sendiri oleh pengguna).
 * - Fitur status dinamis: jika status "Terisi", otomatis muncul input Nama & No. HP Penghuni.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerAddRoomScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onSaveSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val properties by viewModel.ownerProperties.collectAsState()
    val featuredProperty by viewModel.featuredProperty.collectAsState()

    val hasMultipleProperties = properties.size > 1

    var selectedPropertyId by remember(properties) {
        mutableStateOf(properties.firstOrNull()?.id ?: featuredProperty.id)
    }
    var showPropertyDropdown by remember { mutableStateOf(false) }

    val currentSelectedProperty = properties.find { it.id == selectedPropertyId }
        ?: properties.firstOrNull()
        ?: featuredProperty

    // Kolom input bersih tanpa isian bawaan (default kosong agar pengguna mengisi sendiri)
    var roomName by remember { mutableStateOf("") }
    var priceText by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("Tersedia") }
    var tenantNameText by remember { mutableStateOf("") }
    var tenantPhoneText by remember { mutableStateOf("") }
    var showStatusDropdown by remember { mutableStateOf(false) }
    var selectedPhotoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedPhotoUri = uri
        }
    }

    val allAvailableFacilities = remember {
        listOf(
            "Wi-Fi",
            "Kamar Mandi Dalam",
            "AC",
            "Lemari",
            "Kasur",
            "Meja Belajar",
            "Dapur Bersama",
            "Jendela Luar",
            "Water Heater"
        )
    }

    val selectedFacilities = remember {
        mutableStateListOf<String>()
    }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .verticalScroll(scrollState)
    ) {
        // 1. Top Bar: Kembali + Judul Layar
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
                text = "Tambah Kamar",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Formulir Tambah Kamar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
        ) {
            // Field 1: Pilih Properti (Aktif Dropdown jika > 1 kos, Off jika hanya 1 kos)
            FormLabel(label = "Pilih Properti Kos")
            Spacer(modifier = Modifier.height(6.dp))

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .then(
                        if (hasMultipleProperties) {
                            Modifier.clickable { showPropertyDropdown = true }
                        } else {
                            Modifier
                        }
                    )
                    .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(10.dp))
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(currentSelectedProperty.imageUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = currentSelectedProperty.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = currentSelectedProperty.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = if (hasMultipleProperties) {
                                "Ketuk untuk memilih properti (${properties.size} properti)"
                            } else {
                                currentSelectedProperty.address
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = if (hasMultipleProperties) PrimaryPurple else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (hasMultipleProperties) {
                        Box {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Pilih Properti",
                                tint = TextDark,
                                modifier = Modifier.size(24.dp)
                            )

                            DropdownMenu(
                                expanded = showPropertyDropdown,
                                onDismissRequest = { showPropertyDropdown = false }
                            ) {
                                properties.forEach { prop ->
                                    val isSelected = prop.id == currentSelectedProperty.id
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = prop.name,
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) PrimaryPurple else TextDark
                                                )
                                                Text(
                                                    text = "${prop.totalRooms} Kamar • ${prop.address}",
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 11.sp,
                                                    color = TextMuted
                                                )
                                            }
                                        },
                                        onClick = {
                                            selectedPropertyId = prop.id
                                            showPropertyDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Field 2: Nama / Nomor Kamar (Bersih tanpa isian awal)
            FormLabel(label = "Nama / Nomor Kamar")
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = roomName,
                onValueChange = { roomName = it },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = defaultFieldColors(),
                singleLine = true,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Bed,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(20.dp)
                    )
                },
                placeholder = { Text("Contoh: Kamar 01", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 3: Harga Sewa Kamar (Bersih tanpa isian awal)
            FormLabel(label = "Harga Sewa Bulanan")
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
                    Box(
                        modifier = Modifier
                            .padding(start = 6.dp, end = 6.dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFEDE8FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Payments,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                },
                trailingIcon = {
                    Text(
                        text = "/ bulan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                },
                placeholder = { Text("Contoh: 750000", color = TextMuted) }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Field 4: Status Kamar Dropdown
            FormLabel(label = "Status Kamar")
            Spacer(modifier = Modifier.height(6.dp))

            val statusColor = when (selectedStatus.lowercase()) {
                "tersedia" -> Color(0xFF10B981)
                "terisi" -> Color(0xFFF97316)
                else -> PrimaryPurple
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(14.dp))
                    .clickable { showStatusDropdown = true }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(statusColor)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = selectedStatus,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = TextDark
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = null,
                        tint = TextDark,
                        modifier = Modifier.size(20.dp)
                    )
                }

                DropdownMenu(
                    expanded = showStatusDropdown,
                    onDismissRequest = { showStatusDropdown = false }
                ) {
                    listOf("Tersedia", "Terisi", "Perbaikan").forEach { statusOption ->
                        DropdownMenuItem(
                            text = { Text(statusOption, fontFamily = PlusJakartaSansFamily) },
                            onClick = {
                                selectedStatus = statusOption
                                showStatusDropdown = false
                            }
                        )
                    }
                }
            }

            // Field Tambahan Dinamis: Hanya Muncul Jika Status Kamar "Terisi"
            if (selectedStatus.equals("Terisi", ignoreCase = true)) {
                Spacer(modifier = Modifier.height(16.dp))

                FormLabel(label = "Nama Penghuni Kamar")
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = tenantNameText,
                    onValueChange = { tenantNameText = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = defaultFieldColors(),
                    singleLine = true,
                    placeholder = { Text("Contoh: Naufal Rizqi", color = TextMuted) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                )

                Spacer(modifier = Modifier.height(14.dp))

                FormLabel(label = "Nomor WhatsApp / HP Penghuni")
                Spacer(modifier = Modifier.height(6.dp))
                OutlinedTextField(
                    value = tenantPhoneText,
                    onValueChange = { tenantPhoneText = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = defaultFieldColors(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    placeholder = { Text("Contoh: 082133064172", color = TextMuted) }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 5: Fasilitas Kamar
            FormLabel(label = "Fasilitas Kamar")
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                allAvailableFacilities.forEach { facility ->
                    val isChecked = selectedFacilities.contains(facility)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (isChecked) PrimaryPurple else Color(0xFFF9F7FF))
                            .border(
                                width = 1.dp,
                                color = if (isChecked) PrimaryPurple else Color(0xFFE4DCFF),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable {
                                if (isChecked) {
                                    selectedFacilities.remove(facility)
                                } else {
                                    selectedFacilities.add(facility)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isChecked) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                            }
                            Text(
                                text = facility,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                color = if (isChecked) Color.White else Color(0xFF2C225B)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Field 6: Foto Kamar (Dashed Upload Box)
            FormLabel(label = "Foto Kamar")
            Spacer(modifier = Modifier.height(8.dp))

            val dashedBorderColor = Color(0xFFC7B9FF)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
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
                        contentDescription = "Foto Kamar Terpilih",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFEDE8FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CameraAlt,
                                contentDescription = "Kamera",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "Unggah Foto Kamar",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = "Pilih foto dari galeri atau kamera",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Tombol "Simpan Kamar"
            Button(
                onClick = {
                    val cleanName = roomName.trim()
                    if (cleanName.isBlank()) {
                        Toast.makeText(context, "Nama / nomor kamar wajib diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (cleanName.length < 2) {
                        Toast.makeText(context, "Nama / nomor kamar minimal 2 karakter.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val price = priceText.toIntOrNull() ?: 0
                    if (price <= 0) {
                        Toast.makeText(context, "Harga sewa kamar harus diisi.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }
                    if (price < 100000) {
                        Toast.makeText(context, "Harga sewa kamar minimal Rp 100.000.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    if (selectedFacilities.isEmpty()) {
                        Toast.makeText(context, "Pilih minimal 1 fasilitas kamar.", Toast.LENGTH_SHORT).show()
                        return@Button
                    }

                    val finalTenantName = if (selectedStatus.equals("Terisi", ignoreCase = true)) tenantNameText.trim().ifBlank { null } else null
                    val finalTenantPhone = if (selectedStatus.equals("Terisi", ignoreCase = true)) tenantPhoneText.trim().ifBlank { null } else null

                    viewModel.addNewRoom(
                        propertyId = currentSelectedProperty.id,
                        name = cleanName,
                        priceIdr = price,
                        status = selectedStatus,
                        facilities = selectedFacilities.toList(),
                        photoUri = selectedPhotoUri,
                        tenantName = finalTenantName,
                        tenantPhone = finalTenantPhone,
                        onError = { errMsg ->
                            Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                        },
                        onSuccess = {
                            Toast.makeText(context, "$cleanName berhasil ditambahkan ke ${currentSelectedProperty.name}!", Toast.LENGTH_SHORT).show()
                            onSaveSuccess()
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .shadow(elevation = 5.dp, shape = RoundedCornerShape(26.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Simpan Kamar",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(36.dp))
        }
    }
}

