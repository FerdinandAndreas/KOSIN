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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kelola Kamar Kos (Figma Image #15)
 */
@Composable
fun OwnerRoomsScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddRoom: () -> Unit,
    onNavigateToEditRoom: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rooms by viewModel.roomsList.collectAsState()
    val properties by viewModel.ownerProperties.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterStatus by remember { mutableStateOf("Semua") }
    var selectedKosName by remember { mutableStateOf("Kos Putra Mandiri") }

    val filteredRooms = rooms.filter { room ->
        val matchesSearch = searchQuery.isBlank() || room.name.contains(searchQuery, ignoreCase = true)
        val matchesFilter = when (selectedFilterStatus) {
            "Tersedia" -> room.status.equals("Tersedia", true)
            "Terisi" -> room.status.equals("Terisi", true)
            "Perbaikan" -> room.status.equals("Perbaikan", true)
            else -> true
        }
        matchesSearch && matchesFilter
    }

    val totalRooms = rooms.size
    val occupiedRooms = rooms.count { it.status.equals("Terisi", true) }
    val availableRooms = rooms.count { it.status.equals("Tersedia", true) }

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

            // 2. Dropdown Pemilih Properti Kos (Figma Image #15)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            Toast.makeText(context, "Pilih properti kos", Toast.LENGTH_SHORT).show()
                        }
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
                                    .data("file:///android_asset/kos_putra_madiun_jaya.png")
                                    .crossfade(true)
                                    .build(),
                                contentDescription = selectedKosName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Text(
                            text = selectedKosName,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            modifier = Modifier.weight(1f)
                        )

                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Pilih",
                            tint = Color(0xFF1B1736),
                            modifier = Modifier.size(24.dp)
                        )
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
                            .border(1.dp, Color(0xFFF0EBFD), RoundedCornerShape(24.dp)),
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
                                        text = "Cari nomor kamar",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.sp,
                                        color = TextMuted
                                    )
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.sp,
                                        color = TextDark
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFF0EBFD), RoundedCornerShape(16.dp))
                            .clickable {
                                Toast.makeText(context, "Filter kamar", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filter",
                            tint = PrimaryPurple,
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
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = filterText,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else PrimaryPurple
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // 5. 3 Stat Summary Cards (Terisi [Orange] | Tersedia [Hijau] | Total [Ungu])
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
                        count = occupiedRooms.toString(),
                        label = "Terisi",
                        containerColor = Color(0xFFFFF7F2),
                        borderColor = Color(0xFFFFDEC9)
                    )

                    // Card 2: Tersedia (Hijau)
                    RoomSummaryStatCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        assetName = "iconsiaphuni.png",
                        count = availableRooms.toString(),
                        label = "Tersedia",
                        containerColor = Color(0xFFF2FBF6),
                        borderColor = Color(0xFFCEF2DE)
                    )

                    // Card 3: Total (Ungu)
                    RoomSummaryStatCard(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        assetName = "iconkosdimiliki.png",
                        count = totalRooms.toString(),
                        label = "Total",
                        containerColor = Color(0xFFF7F4FF),
                        borderColor = Color(0xFFE4DCFF)
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            // 6. Daftar Kartu Kamar (Figma Image #15)
            items(filteredRooms) { room ->
                RoomCardRowItem(
                    room = room,
                    onEditClick = { onNavigateToEditRoom(room.id) },
                    onMoreClick = {
                        Toast.makeText(context, "Pilihan kamar ${room.name}", Toast.LENGTH_SHORT).show()
                    }
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
        }

        // 7. Tombol Melayang Bawah: "Tambah Kamar"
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
    onMoreClick: () -> Unit
) {
    val context = LocalContext.current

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

            // Nama & Harga
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = CurrencyUtils.formatRupiah(room.priceMonthlyIdr),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF2C225B)
                    )
                    Text(
                        text = " / bulan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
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

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(SoftPurpleBg)
                            .clickable { onMoreClick() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreHoriz,
                            contentDescription = "Pilihan Kamar",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}
