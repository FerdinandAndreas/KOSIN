package com.kosin.app.presentation.owner

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kelola Kamar Kos (Figma Image #15)
 * - Jika pemilik hanya memiliki 1 kos: dropdown non-aktif (off).
 * - Jika memiliki > 1 kos: dropdown aktif dan menyesuaikan data kamar dari properti yang dipilih.
 * - Dilengkapi filter kamar (Semua, Tersedia, Terisi, Perbaikan) dan pencarian nomor kamar / penghuni.
 * - Setiap kamar memiliki kode unik dan menampilkan keterangan nama penghuni jika terisi.
 */
@Composable
fun OwnerRoomsScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddRoom: () -> Unit,
    onNavigateToEditRoom: (String) -> Unit,
    onNavigateToInviteCodes: () -> Unit = {},
    initialPropertyId: String? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rooms by viewModel.roomsList.collectAsState()
    val properties by viewModel.ownerProperties.collectAsState()
    val featuredProperty by viewModel.featuredProperty.collectAsState()

    val hasMultipleProperties = properties.size > 1

    var selectedPropertyId by remember(properties, initialPropertyId) {
        val targetId = initialPropertyId?.takeIf { id -> id.isNotBlank() && properties.any { it.id == id } }
            ?: properties.firstOrNull()?.id
            ?: featuredProperty.id
        mutableStateOf(targetId)
    }
    var showPropertyDropdown by remember { mutableStateOf(false) }
    var showFilterDropdown by remember { mutableStateOf(false) }

    val currentSelectedProperty = properties.find { it.id == selectedPropertyId }
        ?: properties.firstOrNull()
        ?: featuredProperty

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterStatus by remember { mutableStateOf("Semua") }

    // Ambil daftar kamar yang terkait dengan properti yang sedang dipilih
    val currentPropertyRooms = remember(currentSelectedProperty.id, rooms) {
        val list = rooms.filter { it.propertyId == currentSelectedProperty.id }
        if (list.isNotEmpty()) list
        else if (properties.size <= 1) rooms
        else rooms.filter { it.propertyId == "kos-putra-mandiri" || it.propertyId.isBlank() }
    }

    // Statistik Kamar dari Properti yang Dipilih
    val totalRoomsCount = currentPropertyRooms.size
    val occupiedRoomsCount = currentPropertyRooms.count { it.status.equals("Terisi", true) }
    val availableRoomsCount = currentPropertyRooms.count { it.status.equals("Tersedia", true) }

    // Filter Pencarian Kamar
    val cleanQuery = searchQuery.trim().lowercase()
    val queryDigits = cleanQuery.filter { it.isDigit() }

    val filteredRooms = currentPropertyRooms.filter { room ->
        val matchesFilter = when (selectedFilterStatus) {
            "Tersedia" -> room.status.equals("Tersedia", true)
            "Terisi" -> room.status.equals("Terisi", true)
            "Perbaikan" -> room.status.equals("Perbaikan", true)
            else -> true
        }

        if (!matchesFilter) return@filter false

        if (cleanQuery.isEmpty()) return@filter true

        val nameMatches = room.name.lowercase().contains(cleanQuery) ||
                (queryDigits.isNotEmpty() && room.name.filter { it.isDigit() }.contains(queryDigits))
        val codeMatches = room.roomCode.lowercase().contains(cleanQuery)
        val tenantMatches = room.tenantName?.lowercase()?.contains(cleanQuery) == true
        val facilityMatches = room.facilities.any { it.lowercase().contains(cleanQuery) }

        nameMatches || codeMatches || tenantMatches || facilityMatches
    }

    var roomToDelete by remember { mutableStateOf<OwnerRoomItem?>(null) }

    if (roomToDelete != null) {
        val target = roomToDelete!!
        AlertDialog(
            onDismissRequest = { roomToDelete = null },
            title = {
                Text(
                    text = "Hapus Kamar",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin menghapus ${target.name} (${target.roomCode})? Tindakan ini tidak dapat dibatalkan.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = TextDark
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        roomToDelete = null
                        viewModel.deleteRoom(
                            roomId = target.id,
                            onError = { errMsg ->
                                Toast.makeText(context, errMsg, Toast.LENGTH_LONG).show()
                            },
                            onSuccess = {
                                Toast.makeText(context, "${target.name} berhasil dihapus.", Toast.LENGTH_SHORT).show()
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { roomToDelete = null }) {
                    Text("Batal", color = TextDark)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // 1. Top Bar: Kembali + Judul
            item {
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
                        text = "Kelola Kamar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
            }

            // 2. Dropdown Pemilih Properti Kos (Aktif hanya jika kos > 1, jika hanya 1 kos dropdown off)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .then(
                            if (hasMultipleProperties) {
                                Modifier.clickable { showPropertyDropdown = true }
                            } else {
                                Modifier
                            }
                        )
                        .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                                .clip(RoundedCornerShape(12.dp))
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
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (hasMultipleProperties) {
                                    "Ketuk untuk ganti properti (${properties.size} properti)"
                                } else {
                                    "1 Properti Terdaftar"
                                },
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = if (hasMultipleProperties) PrimaryPurple else TextMuted
                            )
                        }

                        if (hasMultipleProperties) {
                            Box {
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = "Pilih Properti",
                                    tint = Color(0xFF1B1736),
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
            }

            // 3. Search Bar + Filter Icon
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari nomor kamar atau penghuni...",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.sp,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = TextDark
                                    ),
                                    cursorBrush = SolidColor(PrimaryPurple),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Hapus",
                                    tint = TextMuted,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }

                    // Tombol Kode Unik (Menggantikan tombol filter samping kolom pencarian)
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PrimaryPurple)
                            .shadow(2.dp, RoundedCornerShape(16.dp))
                            .clickable { onNavigateToInviteCodes() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = "Kode Undangan Penghuni",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 4. Filter Chips (Semua, Tersedia, Terisi, Perbaikan)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Semua", "Tersedia", "Terisi", "Perbaikan").forEach { filterText ->
                        val isSelected = selectedFilterStatus == filterText
                        val chipCount = when (filterText) {
                            "Tersedia" -> availableRoomsCount
                            "Terisi" -> occupiedRoomsCount
                            "Perbaikan" -> currentPropertyRooms.count { it.status.equals("Perbaikan", true) }
                            else -> totalRoomsCount
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) PrimaryPurple else Color.White)
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) PrimaryPurple else Color(0xFFE4DCFF),
                                    shape = RoundedCornerShape(20.dp)
                                )
                                .clickable { selectedFilterStatus = filterText }
                                .padding(horizontal = 13.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "$filterText ($chipCount)",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else PrimaryPurple
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 5. 3 Stat Summary Cards (Terisi [Orange] | Tersedia [Hijau] | Total [Ungu]) Sesuaikan Kos Terpilih
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Card 1: Terisi (Orange)
                    RoomSummaryStatCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        assetName = "iconterisi.png",
                        count = occupiedRoomsCount.toString(),
                        label = "Terisi",
                        containerColor = Color(0xFFFFF7F2),
                        borderColor = Color(0xFFFFDEC9)
                    )

                    // Card 2: Tersedia (Hijau)
                    RoomSummaryStatCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        assetName = "iconsiaphuni.png",
                        count = availableRoomsCount.toString(),
                        label = "Tersedia",
                        containerColor = Color(0xFFF2FBF6),
                        borderColor = Color(0xFFCEF2DE)
                    )

                    // Card 3: Total (Ungu)
                    RoomSummaryStatCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        assetName = "iconkosdimiliki.png",
                        count = totalRoomsCount.toString(),
                        label = "Total",
                        containerColor = Color(0xFFF7F4FF),
                        borderColor = Color(0xFFE4DCFF)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 6. Header Daftar Kamar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (cleanQuery.isEmpty()) {
                            "Daftar Kamar (${filteredRooms.size})"
                        } else {
                            "Hasil Pencarian (${filteredRooms.size})"
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    if (cleanQuery.isNotEmpty()) {
                        Text(
                            text = "Hapus",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple,
                            modifier = Modifier.clickable { searchQuery = "" }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 7. Daftar Kartu Kamar (Figma Image #15)
            if (filteredRooms.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Bed,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Kamar tidak ditemukan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tidak ada kamar yang sesuai dengan filter atau kata kunci pencarian Anda.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredRooms, key = { it.id }) { room ->
                    RoomCardRowItem(
                        room = room,
                        onEditClick = { onNavigateToEditRoom(room.id) },
                        onInfoClick = {
                            val info = if (!room.tenantName.isNullOrBlank()) {
                                "${room.name} (Kode: ${room.roomCode}) dihuni oleh ${room.tenantName}"
                            } else {
                                "${room.name} (Kode: ${room.roomCode}) berstatus ${room.status}"
                            }
                            Toast.makeText(context, info, Toast.LENGTH_SHORT).show()
                        },
                        onDeleteClick = { roomToDelete = room }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }
        }

        // 8. Tombol Melayang Bawah: "Tambah Kamar"
        Button(
            onClick = onNavigateToAddRoom,
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 24.dp, vertical = 20.dp)
                .height(52.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(26.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
        ) {
            Text(
                text = "Tambah Kamar",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun RoomSummaryStatCard(
    modifier: Modifier = Modifier,
    assetName: String,
    count: String,
    label: String,
    containerColor: Color,
    borderColor: Color
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .border(1.dp, borderColor, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/$assetName")
                    .crossfade(true)
                    .build(),
                contentDescription = label,
                modifier = Modifier.size(38.dp),
                contentScale = ContentScale.Fit
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun RoomCardRowItem(
    room: OwnerRoomItem,
    onEditClick: () -> Unit,
    onInfoClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val context = LocalContext.current
    var showMoreMenu by remember { mutableStateOf(false) }

    val (badgeBg, badgeText) = when (room.status.lowercase()) {
        "tersedia" -> Color(0xFFE8F8F0) to Color(0xFF10B981)
        "terisi" -> Color(0xFFFFF4EC) to Color(0xFFF97316)
        else -> Color(0xFFEDE8FF) to PrimaryPurple
    }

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
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Foto Kamar
            Box(
                modifier = Modifier
                    .size(width = 84.dp, height = 76.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(room.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = room.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Nama, Kode Kamar, Keterangan Penghuni & Harga
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = room.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    if (room.roomCode.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SoftPurpleBg)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = room.roomCode,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Jika kamar berstatus "Terisi" dan ada nama penghuni, tampilkan nama penghuni
                if (room.status.equals("Terisi", ignoreCase = true) && !room.tenantName.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        com.kosin.app.core.components.TenantAvatarBadge(
                            name = room.tenantName.orEmpty(),
                            avatarUrl = room.tenantAvatarUrl,
                            size = 18.dp,
                            backgroundColor = Color(0xFFFFEDD5),
                            borderColor = Color(0xFFF97316).copy(alpha = 0.45f),
                            borderWidth = 0.8.dp,
                            textColor = Color(0xFFD97706),
                            fontSize = 9.sp
                        )
                        Text(
                            text = "Dihuni: ${room.tenantName}",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFFD97706),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                } else if (room.status.equals("Perbaikan", ignoreCase = true)) {
                    Text(
                        text = "Fasilitas sedang diperbaiki",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = Color(0xFFB45309),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = CurrencyUtils.formatRupiah(room.priceMonthlyIdr),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C225B)
                    )
                    Text(
                        text = " / bln",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                }
            }

            // Sisi Kanan: Badge Status & Tombol Aksi (Pensil Edit & More)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Badge Status (Tersedia / Terisi / Perbaikan)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = room.status,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }

                // Baris Tombol Aksi: Pensil Edit & More
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SoftPurpleBg)
                            .clickable { onEditClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Edit Kamar",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Box {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleBg)
                                .clickable { showMoreMenu = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreHoriz,
                                contentDescription = "Pilihan Kamar",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Info & Kode Kamar", fontFamily = PlusJakartaSansFamily) },
                                onClick = {
                                    showMoreMenu = false
                                    onInfoClick()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Edit Kamar", fontFamily = PlusJakartaSansFamily) },
                                onClick = {
                                    showMoreMenu = false
                                    onEditClick()
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "Hapus Kamar",
                                        fontFamily = PlusJakartaSansFamily,
                                        color = Color(0xFFDC2626),
                                        fontWeight = FontWeight.SemiBold
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = null,
                                        tint = Color(0xFFDC2626),
                                        modifier = Modifier.size(18.dp)
                                    )
                                },
                                onClick = {
                                    showMoreMenu = false
                                    onDeleteClick()
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
