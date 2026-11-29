package com.kosin.app.presentation.owner

import android.widget.Toast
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import com.kosin.app.core.components.KosTypeBadge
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
import com.kosin.app.data.remote.dto.KosUiModel

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kelola Properti Pemilik Kos
 */
@Composable
fun OwnerPropertiesScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToAddProperty: () -> Unit,
    onNavigateToDetail: (String) -> Unit,
    onNavigateToRooms: (String) -> Unit = {},
    onNavigateToEditProperty: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val properties by viewModel.ownerProperties.collectAsState()
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableStateOf("Semua") }

    val cleanQuery = searchQuery.trim()
    val filteredProperties = properties.filter { kos ->
        val matchesSearch = cleanQuery.isEmpty() ||
                kos.name.contains(cleanQuery, ignoreCase = true) ||
                kos.address.contains(cleanQuery, ignoreCase = true) ||
                kos.propertyType.contains(cleanQuery, ignoreCase = true) ||
                kos.district.contains(cleanQuery, ignoreCase = true)

        val matchesFilter = when (selectedFilterTab) {
            "Putra" -> kos.propertyType.equals("putra", ignoreCase = true)
            "Putri" -> kos.propertyType.equals("putri", ignoreCase = true)
            "Campur" -> kos.propertyType.equals("campur", ignoreCase = true)
            else -> true
        }
        matchesSearch && matchesFilter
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
            // 1. Top Bar: Kembali + Judul Layar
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
                        text = "Kelola Properti",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }
            }

            // 2. Search Bar + Tombol Filter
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
                                        text = "Cari nama kos atau alamat...",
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

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selectedFilterTab != "Semua") SoftPurpleBg else Color.White)
                            .border(1.dp, Color(0xFFF0EBFD), RoundedCornerShape(16.dp))
                            .clickable {
                                val nextCycle = listOf("Semua", "Putra", "Putri", "Campur")
                                val currentIdx = nextCycle.indexOf(selectedFilterTab).coerceAtLeast(0)
                                selectedFilterTab = nextCycle[(currentIdx + 1) % nextCycle.size]
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Ganti Filter Tipe",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 3. Filter Chips Tipe Properti Nyata (Semua / Putra / Putri / Campur - hapus tab Draft statis)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PropertyFilterChip(
                        label = "Semua (${properties.size})",
                        isSelected = selectedFilterTab == "Semua",
                        onClick = { selectedFilterTab = "Semua" }
                    )
                    PropertyFilterChip(
                        label = "Putra (${properties.count { it.propertyType.equals("putra", ignoreCase = true) }})",
                        isSelected = selectedFilterTab == "Putra",
                        onClick = { selectedFilterTab = "Putra" }
                    )
                    PropertyFilterChip(
                        label = "Putri (${properties.count { it.propertyType.equals("putri", ignoreCase = true) }})",
                        isSelected = selectedFilterTab == "Putri",
                        onClick = { selectedFilterTab = "Putri" }
                    )
                    PropertyFilterChip(
                        label = "Campur (${properties.count { it.propertyType.equals("campur", ignoreCase = true) }})",
                        isSelected = selectedFilterTab == "Campur",
                        onClick = { selectedFilterTab = "Campur" }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // 4. Header Hasil Pencarian / Daftar Kos
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (cleanQuery.isEmpty()) "Daftar Kos Dimiliki (${filteredProperties.size})" else "Hasil Pencarian (${filteredProperties.size})",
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
                Spacer(modifier = Modifier.height(4.dp))
            }

            // 5. Daftar Kartu Properti (Figma Image #13)
            if (filteredProperties.isEmpty()) {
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
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        val emptyTitle = if (properties.isEmpty()) "Belum Ada Properti Kos" else "Kos Tidak Ditemukan"
                        val emptyBody = when {
                            properties.isEmpty() -> "Tambahkan kos pertama Anda agar tampil di daftar properti dan pencarian pencari kos."
                            cleanQuery.isNotEmpty() -> "Tidak ada kos yang sesuai dengan kata kunci '$cleanQuery'."
                            else -> "Tidak ada properti bertipe $selectedFilterTab saat ini."
                        }
                        Text(
                            text = emptyTitle,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = emptyBody,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredProperties, key = { it.id }) { kos ->
                    OwnerPropertyCardItem(
                        kos = kos,
                        occupiedCount = viewModel.getOccupiedCountForProperty(kos),
                        onManageClick = {
                            onNavigateToRooms(kos.id)
                        },
                        onEditClick = {
                            onNavigateToEditProperty(kos.id)
                        },
                        onDetailClick = {
                            onNavigateToDetail(kos.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }

        // 5. Tombol Melayang Bawah: "Tambah Properti Baru"
        Button(
            onClick = onNavigateToAddProperty,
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
                text = "Tambah Properti Baru",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun PropertyFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (isSelected) PrimaryPurple else Color.White)
            .border(
                width = 1.dp,
                color = if (isSelected) PrimaryPurple else Color(0xFFE4DCFF),
                shape = RoundedCornerShape(20.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else PrimaryPurple
        )
    }
}

@Composable
private fun OwnerPropertyCardItem(
    kos: KosUiModel,
    occupiedCount: Int,
    onManageClick: () -> Unit,
    onEditClick: () -> Unit,
    onDetailClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Bagian Atas: Foto + Info Kos + Tombol Kelola
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Foto dengan Chip Putra/Putri
                Box(
                    modifier = Modifier
                        .size(width = 115.dp, height = 110.dp)
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(kos.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Badge Chip (Kos Putra / Kos Putri / Kos Campur)
                    KosTypeBadge(
                        type = kos.propertyType,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                    )
                }

                // Info Teks Kos
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(110.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = kos.name,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = kos.address,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 3 Statistik Kamar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        StatCounter(value = kos.totalRooms.toString(), label = "Total Kamar")
                        VerticalDivider(modifier = Modifier.height(20.dp), color = Color(0xFFE4DCFF))
                        StatCounter(value = kos.availableRooms.toString(), label = "Tersedia")
                        VerticalDivider(modifier = Modifier.height(20.dp), color = Color(0xFFE4DCFF))
                        StatCounter(value = occupiedCount.toString(), label = "Terisi")
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Tombol "Kelola"
            Button(
                onClick = onManageClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp),
                shape = RoundedCornerShape(19.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Kelola",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Baris 2 Tombol Aksi Bawah: "✎ Edit" & "Detail >" (Figma Image #13)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tombol Edit
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(SoftPurpleBg)
                        .clickable { onEditClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = "Edit",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                }

                // Tombol Detail
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(RoundedCornerShape(19.dp))
                        .background(SoftPurpleBg)
                        .clickable { onDetailClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Detail",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatCounter(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 9.5.sp,
            color = TextMuted
        )
    }
}
