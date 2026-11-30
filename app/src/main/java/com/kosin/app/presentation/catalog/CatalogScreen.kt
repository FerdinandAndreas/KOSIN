package com.kosin.app.presentation.catalog

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.DoorSliding
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import com.kosin.app.core.components.EmptyStateView
import com.kosin.app.core.theme.BadgeCampurBg
import com.kosin.app.core.theme.BadgeCampurText
import com.kosin.app.core.theme.BadgeOccupiedBg
import com.kosin.app.core.theme.BadgeOccupiedText
import com.kosin.app.core.theme.BadgePutraBg
import com.kosin.app.core.theme.BadgePutraText
import com.kosin.app.core.theme.BadgePutriBg
import com.kosin.app.core.theme.BadgePutriText
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosUiModel

// Warna spesifik Figma Katalog Kos (Node: 1669:162202 / 367:7233)
private val CatalogBg = Color(0xFFFBFBFE)
private val CatalogPurplePrimary = Color(0xFF5341CD)
private val CatalogPurpleDark = Color(0xFF5341CD)
private val CatalogTextDark = Color(0xFF1B1736)
private val CatalogTextMuted = Color(0xFF797587)
private val CatalogChipLavender = Color(0xFFF2EEFD)
private val CatalogChipTextPurple = Color(0xFF5341CD)
private val CatalogGreenAvailable = Color(0xFF007E5D)
private val CatalogGreenText = Color(0xFFFFFFFF)
private val CatalogStarGold = Color(0xFFF59E0B)

@Composable
fun FilterFunnelIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = 2.4.dp.toPx()
        val cap = StrokeCap.Round

        // Baris 1 (atas)
        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.24f),
            end = Offset(w * 0.88f, h * 0.24f),
            strokeWidth = strokeW,
            cap = cap
        )
        // Baris 2 (tengah)
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.50f),
            end = Offset(w * 0.72f, h * 0.50f),
            strokeWidth = strokeW,
            cap = cap
        )
        // Baris 3 (bawah)
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.76f),
            end = Offset(w * 0.58f, h * 0.76f),
            strokeWidth = strokeW,
            cap = cap
        )
    }
}

@Composable
fun CatalogScreen(
    initialTypeFilter: String? = null,
    onNavigateToDetail: (kosId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CatalogViewModel = hiltViewModel()
) {
    LaunchedEffect(initialTypeFilter) {
        viewModel.setInitialTypeFilter(initialTypeFilter)
        viewModel.loadCatalog()
    }

    val uiState by viewModel.uiState.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val selectedDistrict by viewModel.selectedDistrict.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val minPrice by viewModel.minPrice.collectAsState()
    val maxPrice by viewModel.maxPrice.collectAsState()
    val selectedFacilities by viewModel.selectedFacilities.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()

    var showFilterSheet by remember { mutableStateOf(false) }

    val filteredKosList = when (val state = uiState) {
        is CatalogUiState.Success -> state.filteredProperties
        else -> emptyList()
    }

    val allKosList = when (val state = uiState) {
        is CatalogUiState.Success -> state.allProperties
        else -> emptyList()
    }

    // Modal Filter Bottom Sheet (Figma Node: 367:8442)
    if (showFilterSheet) {
        FilterBottomSheet(
            currentMinPrice = minPrice,
            currentMaxPrice = maxPrice,
            currentType = selectedType,
            currentDistrict = selectedDistrict,
            currentFacilities = selectedFacilities,
            totalMatchingKos = filteredKosList.size,
            allProperties = allKosList,
            onDismiss = { showFilterSheet = false },
            onApplyFilter = { newMin, newMax, newType, newDistrict, newFacs ->
                viewModel.onPriceRangeChange(newMin, newMax)
                viewModel.onTypeChange(newType)
                viewModel.onDistrictChange(newDistrict)
                viewModel.onFacilitiesChange(newFacs)
            },
            onResetFilter = {
                viewModel.resetFilters()
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(CatalogBg),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // 1. Search Bar & Tombol Filter Ungu (Figma Katalog Kos - Tanpa Topbar)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Input Box
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(
                            elevation = 2.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = Color(0x1404164D)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF1EBFF), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari",
                        tint = CatalogTextMuted,
                        modifier = Modifier.size(20.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari kos, lokasi, atau fasilitas...",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Normal,
                                color = CatalogTextMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { viewModel.onSearchQueryChange(it) },
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = CatalogTextDark
                            ),
                            cursorBrush = SolidColor(CatalogPurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Tombol Filter Ungu Kotak dengan Funnel 3 Garis
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(
                            elevation = 4.dp,
                            shape = RoundedCornerShape(16.dp),
                            spotColor = Color(0x3D5341CD)
                        )
                        .clip(RoundedCornerShape(16.dp))
                        .background(CatalogPurplePrimary)
                        .clickable { showFilterSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    FilterFunnelIcon(tint = Color.White)
                }
            }
        }

        // 3. Dropdown Quick Filter Pills (Lokasi ▾, Harga ▾, Tipe ▾, Fasilitas ▾ - Figma Node: 367:7284)
        item {
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    DropdownFilterPill(
                        label = if (selectedDistrict == "Semua") "Lokasi" else selectedDistrict,
                        isActive = selectedDistrict != "Semua",
                        onClick = { showFilterSheet = true }
                    )
                }

                item {
                    val isPriceFiltered = minPrice > 350000 || maxPrice != 2000000
                    DropdownFilterPill(
                        label = if (isPriceFiltered) "${CurrencyUtils.formatRupiah(minPrice)} - ${CurrencyUtils.formatRupiah(maxPrice)}" else "Harga",
                        isActive = isPriceFiltered,
                        onClick = { showFilterSheet = true }
                    )
                }

                item {
                    DropdownFilterPill(
                        label = if (selectedType == "Semua") "Tipe" else selectedType.replaceFirstChar { it.uppercase() },
                        isActive = selectedType != "Semua",
                        onClick = { showFilterSheet = true }
                    )
                }

                item {
                    DropdownFilterPill(
                        label = if (selectedFacilities.isNotEmpty()) "${selectedFacilities.size} Fasilitas" else "Fasilitas",
                        isActive = selectedFacilities.isNotEmpty(),
                        onClick = { showFilterSheet = true }
                    )
                }
            }
        }

        // 4. Gender Category Segmented Pills (Semua | ♂ Putra | ♀ Putri | 👥 Campur - Figma Node: 367:7306)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CategoryPillButton(
                    label = "Semua",
                    isSelected = selectedType.equals("Semua", ignoreCase = true),
                    onClick = { viewModel.onTypeChange("Semua") },
                    modifier = Modifier.weight(1f)
                )

                CategoryPillButton(
                    label = "♂ Putra",
                    isSelected = selectedType.equals("putra", ignoreCase = true),
                    onClick = { viewModel.onTypeChange("putra") },
                    modifier = Modifier.weight(1f)
                )

                CategoryPillButton(
                    label = "♀ Putri",
                    isSelected = selectedType.equals("putri", ignoreCase = true),
                    onClick = { viewModel.onTypeChange("putri") },
                    modifier = Modifier.weight(1f)
                )

                CategoryPillButton(
                    label = "👥 Campur",
                    isSelected = selectedType.equals("campur", ignoreCase = true),
                    onClick = { viewModel.onTypeChange("campur") },
                    modifier = Modifier.weight(1.1f)
                )
            }
        }

        // 5. Results Count & Sorting Bar (Figma Node: 367:7325)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Menampilkan ${filteredKosList.size} kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CatalogTextDark
                    )
                    Text(
                        text = "di Madiun",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Normal,
                        color = CatalogTextMuted
                    )
                }

                // Tombol Sortir (Terbaru ⇅)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .semantics { contentDescription = "Urutkan Katalog: $sortBy" }
                        .clickable { viewModel.onSortToggle() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = sortBy,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CatalogPurpleDark
                    )
                    Icon(
                        imageVector = Icons.Default.SwapVert,
                        contentDescription = "Urutkan",
                        tint = CatalogPurpleDark,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // 6. Kos Listing Feed (Horizontal Cards 1, 2, 3, 4 - Figma Node: 367:7334)
        if (uiState is CatalogUiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = CatalogPurplePrimary,
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp
                    )
                }
            }
        } else if (uiState is CatalogUiState.Error) {
            item {
                EmptyStateView(
                    title = "Gagal Memuat Katalog",
                    description = (uiState as CatalogUiState.Error).message,
                    actionButtonText = "Muat Ulang",
                    onActionClick = { viewModel.loadCatalog(forceRefresh = true) },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                )
            }
        } else if (filteredKosList.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Kos Tidak Ditemukan",
                    description = if (allKosList.isEmpty()) "Belum ada properti kos terdaftar di Madiun." else "Tidak ada kos yang cocok dengan kriteria filter Anda. Coba setel ulang filter untuk melihat seluruh kos di Madiun.",
                    actionButtonText = if (allKosList.isEmpty()) "Segarkan" else "Reset Filter",
                    onActionClick = {
                        if (allKosList.isEmpty()) viewModel.loadCatalog(forceRefresh = true) else viewModel.resetFilters()
                    },
                    modifier = Modifier.fillMaxWidth().padding(top = 20.dp)
                )
            }
        } else {
            items(
                items = filteredKosList,
                key = { it.id }
            ) { kos ->
                CatalogHorizontalCard(
                    kos = kos,
                    onClick = { onNavigateToDetail(kos.id) },
                    onFavoriteToggle = { viewModel.toggleFavorite(kos.id) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Kartu Horizontal Kos Sesuai Figma Katalog Kos (Node: 367:7335)
 */
@Composable
private fun CatalogHorizontalCard(
    kos: KosUiModel,
    onClick: () -> Unit,
    onFavoriteToggle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .shadow(
                elevation = 2.dp,
                shape = RoundedCornerShape(16.dp),
                spotColor = Color(0x0A04164D)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF1EBFF))
        )
    ) {
        val context = LocalContext.current
        val assetBitmap = remember(kos.imageUrl) {
            if (kos.imageUrl.startsWith("file:///android_asset/")) {
                val filename = kos.imageUrl.removePrefix("file:///android_asset/")
                try {
                    context.assets.open(filename).use { stream ->
                        val options = BitmapFactory.Options().apply {
                            inPreferredConfig = Bitmap.Config.ARGB_8888
                        }
                        BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
                    }
                } catch (e: Exception) {
                    null
                }
            } else null
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Sisi Kiri: Foto Thumbnail (112 x 112 dp) dengan Badge Overlay
            Box(
                modifier = Modifier
                    .size(112.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(CatalogChipLavender)
            ) {
                if (assetBitmap != null) {
                    Image(
                        bitmap = assetBitmap,
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = kos.imageUrl,
                        contentDescription = kos.name,
                        contentScale = ContentScale.Crop,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Badges di Sudut Kiri Atas Thumbnail (Tipe Kos & Status Ketersediaan)
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val (typeLabel, typeBg, typeFg) = when {
                        kos.propertyType.equals("putra", ignoreCase = true) -> Triple("Putra", BadgePutraBg, BadgePutraText)
                        kos.propertyType.equals("putri", ignoreCase = true) -> Triple("Putri", BadgePutriBg, BadgePutriText)
                        kos.propertyType.equals("campur", ignoreCase = true) -> Triple("Campur", BadgeCampurBg, BadgeCampurText)
                        else -> Triple("Campur", BadgeCampurBg, BadgeCampurText)
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(typeBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = typeLabel,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = typeFg
                        )
                    }

                    val isRoomAvailable = kos.availableRooms > 0
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (isRoomAvailable) CatalogGreenAvailable else BadgeOccupiedBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (isRoomAvailable) "Tersedia" else "Penuh",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isRoomAvailable) CatalogGreenText else BadgeOccupiedText
                        )
                    }
                }
            }

            // Sisi Kanan: Detail Informasi Kos
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // Baris Rating & Tombol Favorit
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Rating",
                            tint = CatalogStarGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "%.1f".format(kos.rating),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = CatalogTextDark
                        )
                        Text(
                            text = "(${kos.reviewCount})",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            color = CatalogTextMuted
                        )
                    }

                    // Tombol Hati Favorit
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3F2FF))
                            .clickable { onFavoriteToggle() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (kos.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Simpan Favorit",
                            tint = if (kos.isFavorite) CatalogPurplePrimary else CatalogTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Nama Kos
                Text(
                    text = kos.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CatalogTextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                // Alamat Kos
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = CatalogTextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = kos.address,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = CatalogTextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val campusMatch = remember(kos) {
                    CampusLocationUtils.findNearestCampusMatch(kos)
                }
                if (campusMatch != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFECFDF5))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.School,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = CampusLocationUtils.formatProximityLabel(
                                result = campusMatch,
                                useFullCampusName = true
                            ),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF047857),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Fasilitas Chips Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    kos.facilities.take(3).forEach { fac ->
                        CatalogSmallFacilityChip(name = fac)
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                // Baris Harga
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = CurrencyUtils.formatRupiah(kos.priceIdr),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CatalogPurpleDark
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "/bulan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        color = CatalogTextMuted
                    )
                }
            }
        }
    }
}

@Composable
private fun CatalogSmallFacilityChip(name: String) {
    val icon: ImageVector = when {
        name.contains("WiFi", ignoreCase = true) -> Icons.Default.Wifi
        name.contains("AC", ignoreCase = true) -> Icons.Default.AcUnit
        name.contains("KM", ignoreCase = true) -> Icons.Default.Bathtub
        name.contains("Parkir", ignoreCase = true) -> Icons.Default.DirectionsCar
        name.contains("Springbed", ignoreCase = true) || name.contains("Kasur", ignoreCase = true) -> Icons.Default.Bed
        name.contains("TV", ignoreCase = true) -> Icons.Default.Tv
        name.contains("Meja", ignoreCase = true) -> Icons.Default.DoorSliding
        else -> Icons.Default.Wifi
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(CatalogChipLavender)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CatalogChipTextPurple,
                modifier = Modifier.size(10.dp)
            )
            Text(
                text = name,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = CatalogChipTextPurple
            )
        }
    }
}

/**
 * Dropdown Quick Filter Pill Sesuai Figma Node: 367:7285
 */
@Composable
private fun DropdownFilterPill(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .shadow(elevation = 1.dp, shape = RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(if (isActive) Color(0xFFEDE9FE) else Color.White)
            .border(
                width = 1.dp,
                color = if (isActive) CatalogPurplePrimary else Color(0xFFF1EBFF),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) CatalogPurplePrimary else CatalogTextDark
            )
            Icon(
                imageVector = Icons.Default.ArrowDropDown,
                contentDescription = null,
                tint = if (isActive) CatalogPurplePrimary else CatalogTextDark,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

/**
 * Pill Kategori Gender Sesuai Figma Node: 367:7307
 */
@Composable
private fun CategoryPillButton(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .shadow(
                elevation = if (isSelected) 2.dp else 1.dp,
                shape = RoundedCornerShape(50)
            )
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) CatalogPurpleDark else Color.White)
            .border(
                width = 1.dp,
                color = if (isSelected) CatalogPurpleDark else Color(0xFFF1EBFF),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else CatalogTextDark
        )
    }
}
