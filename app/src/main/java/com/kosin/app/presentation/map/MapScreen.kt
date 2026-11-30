package com.kosin.app.presentation.map

import android.Manifest
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.BindMapViewLifecycle
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.core.util.KosFilterUtils
import com.kosin.app.core.util.MapLocationHelper
import com.kosin.app.data.remote.dto.KosUiModel
import com.kosin.app.presentation.catalog.FilterBottomSheet
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.ITileSource
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

// ============================================================================
// Tile Sources Google Maps Asli + OpenStreetMap
// ============================================================================
private val GoogleMapsRoadmapSource = object : OnlineTileSourceBase(
    "GoogleMapsRoadmap",
    0, 20, 256, ".png",
    arrayOf(
        "https://mt0.google.com/vt/lyrs=m",
        "https://mt1.google.com/vt/lyrs=m",
        "https://mt2.google.com/vt/lyrs=m",
        "https://mt3.google.com/vt/lyrs=m"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl&x=$x&y=$y&z=$zoom"
    }
}

private val GoogleMapsSatelliteSource = object : OnlineTileSourceBase(
    "GoogleMapsSatellite",
    0, 20, 256, ".jpg",
    arrayOf(
        "https://mt0.google.com/vt/lyrs=y",
        "https://mt1.google.com/vt/lyrs=y",
        "https://mt2.google.com/vt/lyrs=y",
        "https://mt3.google.com/vt/lyrs=y"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl&x=$x&y=$y&z=$zoom"
    }
}

private val GoogleMapsTerrainSource = object : OnlineTileSourceBase(
    "GoogleMapsTerrain",
    0, 20, 256, ".png",
    arrayOf(
        "https://mt0.google.com/vt/lyrs=p",
        "https://mt1.google.com/vt/lyrs=p",
        "https://mt2.google.com/vt/lyrs=p",
        "https://mt3.google.com/vt/lyrs=p"
    )
) {
    override fun getTileURLString(pMapTileIndex: Long): String {
        val zoom = MapTileIndex.getZoom(pMapTileIndex)
        val x = MapTileIndex.getX(pMapTileIndex)
        val y = MapTileIndex.getY(pMapTileIndex)
        return "$baseUrl&x=$x&y=$y&z=$zoom"
    }
}

// Database Koordinat Lokasi Populer Madiun & Sekitarnya (Instan & Akurat)
private val KNOWN_LOCATIONS = mapOf(
    "magetan" to GeoPoint(-7.653400, 111.328300),
    "sarangan" to GeoPoint(-7.674400, 111.220600),
    "maospati" to GeoPoint(-7.594700, 111.439200),
    "kartoharjo" to GeoPoint(-7.618340, 111.512410),
    "taman" to GeoPoint(-7.635120, 111.534250),
    "manguharjo" to GeoPoint(-7.628900, 111.524500),
    "unipma" to GeoPoint(-7.634087, 111.541990),
    "pgri" to GeoPoint(-7.634087, 111.541990),
    "setia budi" to GeoPoint(-7.634087, 111.541990),
    "pnm" to GeoPoint(-7.647686, 111.526543),
    "politeknik" to GeoPoint(-7.647686, 111.526543),
    "pnm kampus 2" to GeoPoint(-7.612188, 111.510828),
    "ring road barat" to GeoPoint(-7.612188, 111.510828),
    "winongo" to GeoPoint(-7.612188, 111.510828),
    "unmer" to GeoPoint(-7.648129, 111.526415),
    "merdeka" to GeoPoint(-7.648129, 111.526415),
    "serayu" to GeoPoint(-7.647900, 111.526480),
    "bhakti hasta" to GeoPoint(-7.642198, 111.536414),
    "bhm" to GeoPoint(-7.642198, 111.536414),
    "taman praja" to GeoPoint(-7.642198, 111.536414),
    "widya mandala" to GeoPoint(-7.636935, 111.527938),
    "ukwms" to GeoPoint(-7.636935, 111.527938),
    "wima" to GeoPoint(-7.636935, 111.527938),
    "manggis" to GeoPoint(-7.636935, 111.527938),
    "muhammadiyah" to GeoPoint(-7.652252, 111.529398),
    "ummad" to GeoPoint(-7.652252, 111.529398),
    "panjaitan" to GeoPoint(-7.652252, 111.529398),
    "banjarejo" to GeoPoint(-7.652252, 111.529398),
    "ponorogo" to GeoPoint(-7.868700, 111.462300),
    "ngawi" to GeoPoint(-7.403900, 111.445200),
    "caruban" to GeoPoint(-7.545800, 111.660100),
    "jiwan" to GeoPoint(-7.621000, 111.488000),
    "alun" to GeoPoint(-7.628000, 111.523000),
    "stasiun" to GeoPoint(-7.619000, 111.524000),
    "pahlawan" to GeoPoint(-7.624000, 111.523000),
    "anggrek" to GeoPoint(-7.625120, 111.528410),
    "oro-oro" to GeoPoint(-7.632100, 111.529800),
    "diponegoro" to GeoPoint(-7.629000, 111.527000)
)

// Warna spesifik Figma Peta Kos (Node: 367:7590)
private val MapPurplePrimary = Color(0xFF5341CD)
private val MapPurpleGradientEnd = Color(0xFF7161E3)
private val MapTextDark = Color(0xFF1B1736)
private val MapTextMuted = Color(0xFF787586)
private val MapGreenAvailable = Color(0xFF008254)
private val MapGreenText = Color(0xFFE0FFE9)
private val MapChipBg = Color(0xFFF7F1FF)
private val MapBadgePurpleBg = Color(0xFFF1EBFF)

@Composable
private fun MapFilterFunnelIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color.White
) {
    androidx.compose.foundation.Canvas(modifier = modifier.size(18.dp)) {
        val w = size.width
        val h = size.height
        val strokeW = 2.4.dp.toPx()
        val cap = StrokeCap.Round

        drawLine(
            color = tint,
            start = Offset(w * 0.12f, h * 0.24f),
            end = Offset(w * 0.88f, h * 0.24f),
            strokeWidth = strokeW,
            cap = cap
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.28f, h * 0.50f),
            end = Offset(w * 0.72f, h * 0.50f),
            strokeWidth = strokeW,
            cap = cap
        )
        drawLine(
            color = tint,
            start = Offset(w * 0.42f, h * 0.76f),
            end = Offset(w * 0.58f, h * 0.76f),
            strokeWidth = strokeW,
            cap = cap
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapScreen(
    onNavigateToDetail: (kosId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MapViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val selectedDistrict by viewModel.selectedDistrict.collectAsState()
    val selectedType by viewModel.selectedType.collectAsState()
    val minPrice by viewModel.minPrice.collectAsState()
    val maxPrice by viewModel.maxPrice.collectAsState()
    val selectedFacilities by viewModel.selectedFacilities.collectAsState()
    val sortBy by viewModel.sortBy.collectAsState()

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val allProperties = when (val state = uiState) {
        is MapUiState.Success -> state.allProperties
        else -> emptyList()
    }
    val kosPins = when (val state = uiState) {
        is MapUiState.Success -> state.filteredProperties
        else -> emptyList()
    }

    var selectedKos by remember { mutableStateOf<KosUiModel?>(null) }
    var mapViewInstance by remember { mutableStateOf<MapView?>(null) }
    val markerBitmapCache = remember { mutableMapOf<String, BitmapDrawable>() }
    var selectedDistrictChip by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var showLayerSheet by remember { mutableStateOf(false) }

    // Lapisan Peta Aktif (Default: Google Maps Standar seperti semula)
    var currentTileSource by remember { mutableStateOf<ITileSource>(GoogleMapsRoadmapSource) }

    // Titik Pusat Default (Alun-alun / Pusat Kota Madiun)
    val defaultCenter = remember { GeoPoint(-7.625120, 111.528410) }

    BindMapViewLifecycle(mapViewInstance)

    fun moveToBestCurrentLocation(requestIfMissing: Boolean = false, launcher: (() -> Unit)? = null) {
        if (!MapLocationHelper.hasLocationPermission(context)) {
            if (requestIfMissing && launcher != null) {
                launcher()
            } else {
                mapViewInstance?.controller?.animateTo(defaultCenter)
                mapViewInstance?.controller?.setZoom(15.2)
            }
            return
        }
        val gpsPoint = MapLocationHelper.getBestLastKnownPoint(context)
        if (gpsPoint != null) {
            mapViewInstance?.controller?.animateTo(gpsPoint)
            mapViewInstance?.controller?.setZoom(16.0)
        } else {
            mapViewInstance?.controller?.animateTo(defaultCenter)
            mapViewInstance?.controller?.setZoom(15.2)
            Toast.makeText(context, "Lokasi GPS belum tersedia, menampilkan pusat Kota Madiun.", Toast.LENGTH_SHORT).show()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            moveToBestCurrentLocation()
        } else {
            mapViewInstance?.controller?.animateTo(defaultCenter)
            mapViewInstance?.controller?.setZoom(15.2)
            Toast.makeText(context, "Izin lokasi ditolak, menampilkan pusat Kota Madiun.", Toast.LENGTH_SHORT).show()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.loadProperties()
    }

    LaunchedEffect(kosPins, selectedKos, mapViewInstance) {
        val mapView = mapViewInstance ?: return@LaunchedEffect
        updateMapMarkers(
            context = context,
            mapView = mapView,
            kosList = kosPins,
            selectedKos = selectedKos,
            iconCache = markerBitmapCache
        ) { kos ->
            selectedKos = kos
            mapView.controller.animateTo(GeoPoint(kos.latitude, kos.longitude))
        }
    }

    // Sinkronkan pratinjau terpilih terhadap daftar pin yang lolos filter/urutkan
    LaunchedEffect(kosPins) {
        selectedKos = when {
            kosPins.isEmpty() -> null
            selectedKos == null -> kosPins.firstOrNull()
            kosPins.none { it.id == selectedKos?.id } -> kosPins.firstOrNull()
            else -> kosPins.firstOrNull { it.id == selectedKos?.id }
        }
    }

    // Fungsi Pencarian Lokasi Asinkron (Dispatchers.IO / GeocodeListener API 33+ agar tidak blokir Main Thread)
    fun performLocationSearch(query: String) {
        val q = query.trim().lowercase()
        if (q.isBlank()) return

        val matchingKos = kosPins.find {
            it.district.contains(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        } ?: allProperties.find {
            it.district.contains(q, ignoreCase = true) ||
                it.name.contains(q, ignoreCase = true) ||
                it.address.contains(q, ignoreCase = true)
        }

        val knownPoint = KNOWN_LOCATIONS.entries.firstOrNull { (key, _) -> q.contains(key) }?.value
        if (knownPoint != null) {
            val isRegional = q.contains("magetan") || q.contains("ngawi") || q.contains("ponorogo") || q.contains("caruban")
            mapViewInstance?.controller?.animateTo(knownPoint)
            mapViewInstance?.controller?.setZoom(if (isRegional) 14.0 else 15.8)
            if (matchingKos != null && kosPins.any { it.id == matchingKos.id }) {
                selectedKos = matchingKos
            }
            return
        }

        coroutineScope.launch {
            val geocodedPoint = MapLocationHelper.geocodeQuery(context, query)
                ?: matchingKos?.let { GeoPoint(it.latitude, it.longitude) }
            if (geocodedPoint != null) {
                val isRegional = q.contains("magetan") || q.contains("ngawi") || q.contains("ponorogo") || q.contains("caruban")
                mapViewInstance?.controller?.animateTo(geocodedPoint)
                mapViewInstance?.controller?.setZoom(if (isRegional) 14.0 else 15.8)
                if (matchingKos != null && kosPins.any { it.id == matchingKos.id }) {
                    selectedKos = matchingKos
                }
            }
        }
    }

    // Modal Filter Bottom Sheet jika dibuka dari Peta
    if (showFilterSheet) {
        FilterBottomSheet(
            currentMinPrice = minPrice,
            currentMaxPrice = maxPrice,
            currentType = selectedType,
            currentDistrict = selectedDistrict,
            currentFacilities = selectedFacilities,
            totalMatchingKos = kosPins.size,
            allProperties = allProperties,
            onDismiss = { showFilterSheet = false },
            onApplyFilter = { newMin, newMax, newType, newDistrict, newFacs ->
                viewModel.applyFilterSheet(newMin, newMax, newType, newDistrict, newFacs)
                selectedDistrictChip = newDistrict
                if (!newDistrict.equals("Semua", ignoreCase = true)) {
                    searchQuery = "$newDistrict, Madiun"
                    performLocationSearch(newDistrict)
                } else {
                    searchQuery = ""
                }
            },
            onResetFilter = {
                viewModel.resetFilters()
                selectedDistrictChip = "Semua"
                searchQuery = ""
                mapViewInstance?.controller?.animateTo(defaultCenter)
                mapViewInstance?.controller?.setZoom(14.8)
            }
        )
    }

    // Modal Bottom Sheet Pilihan Tampilan Peta Horisontal (Persis Image #19)
    if (showLayerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLayerSheet = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp, bottom = 4.dp)
                        .width(42.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFCBD5E1))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 28.dp)
            ) {
                // Header Bar: "Pilih Tampilan Peta" di kiri dan tombol Close (X) lingkaran di kanan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Pilih Tampilan Peta",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1B1736)
                    )

                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF3E8FF))
                            .clickable { showLayerSheet = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = Color(0xFF1F1B3A),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Baris Horizontal Kartu Peta yang Bisa Digeser ke Kanan & Kiri (LazyRow)
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 1. Standar (Google Maps Roadmap)
                    item {
                        MapStyleOptionCard(
                            title = "Standar",
                            assetFileName = "petastandar.webp",
                            isSelected = currentTileSource == GoogleMapsRoadmapSource,
                            onClick = {
                                currentTileSource = GoogleMapsRoadmapSource
                                mapViewInstance?.setTileSource(GoogleMapsRoadmapSource)
                                showLayerSheet = false
                            }
                        )
                    }

                    // 2. Satelit (Google Maps Hybrid)
                    item {
                        MapStyleOptionCard(
                            title = "Satelit",
                            assetFileName = "petasatelit.webp",
                            isSelected = currentTileSource == GoogleMapsSatelliteSource,
                            onClick = {
                                currentTileSource = GoogleMapsSatelliteSource
                                mapViewInstance?.setTileSource(GoogleMapsSatelliteSource)
                                showLayerSheet = false
                            }
                        )
                    }

                    // 3. Medan (Google Maps Terrain)
                    item {
                        MapStyleOptionCard(
                            title = "Medan (Terrain)",
                            assetFileName = "petamedan.webp",
                            isSelected = currentTileSource == GoogleMapsTerrainSource,
                            onClick = {
                                currentTileSource = GoogleMapsTerrainSource
                                mapViewInstance?.setTileSource(GoogleMapsTerrainSource)
                                showLayerSheet = false
                            }
                        )
                    }

                    // 4. OpenStreetMap (MAPNIK)
                    item {
                        MapStyleOptionCard(
                            title = "OpenStreetMap",
                            assetFileName = "petaopenstreet.webp",
                            isSelected = currentTileSource == TileSourceFactory.MAPNIK,
                            onClick = {
                                currentTileSource = TileSourceFactory.MAPNIK
                                mapViewInstance?.setTileSource(TileSourceFactory.MAPNIK)
                                showLayerSheet = false
                            }
                        )
                    }
                }
            }
        }
    }

    Box(modifier = modifier.fillMaxSize().background(Color.White)) {
        // 1. Layer Peta Fullscreen (Default: Google Maps Standar)
        AndroidView(
            factory = { ctx ->
                Configuration.getInstance().userAgentValue = ctx.packageName
                MapView(ctx).apply {
                    setTileSource(currentTileSource)
                    setMultiTouchControls(true)
                    zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
                    controller.setZoom(15.2)
                    controller.setCenter(defaultCenter)
                    mapViewInstance = this

                    val mapEventsOverlay = MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean {
                            selectedKos = null
                            return false
                        }
                        override fun longPressHelper(p: GeoPoint?): Boolean = false
                    })
                    overlays.add(0, mapEventsOverlay)
                }
            },
            update = { mapView ->
                mapViewInstance = mapView
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Floating Search Controls (Tanpa Topbar Kosin Peta Kos)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 10.dp)
        ) {
            // Floating Search Input & Filter Button Ungu
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Kolom Pencarian Floating Interaktif
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x1F1B1736))
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White)
                        .border(1.dp, Color(0xFFF1EBFF), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "Cari",
                        tint = MapPurplePrimary,
                        modifier = Modifier
                            .size(20.dp)
                            .clickable {
                                performLocationSearch(searchQuery)
                                keyboardController?.hide()
                            }
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Cari lokasi atau nama kos...",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                color = MapTextMuted
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { newQuery ->
                                searchQuery = newQuery
                                val q = newQuery.trim().lowercase()
                                if (KNOWN_LOCATIONS.keys.any { q == it || q.startsWith("$it ") || q.startsWith("$it,") }) {
                                    performLocationSearch(newQuery)
                                }
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = {
                                performLocationSearch(searchQuery)
                                keyboardController?.hide()
                            }),
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MapTextDark
                            ),
                            cursorBrush = SolidColor(MapPurplePrimary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                searchQuery = ""
                                selectedKos = null
                            },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus",
                                tint = MapTextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Tombol Buka Filter Kos Ungu dengan Ikon Funnel 3 Garis
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .shadow(elevation = 4.dp, shape = RoundedCornerShape(16.dp), spotColor = Color(0x3D5341CD))
                        .clip(RoundedCornerShape(16.dp))
                        .background(MapPurplePrimary)
                        .clickable { showFilterSheet = true },
                    contentAlignment = Alignment.Center
                ) {
                    MapFilterFunnelIcon(tint = Color.White)
                }
            }

            // Quick Location Pill Filter Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val chips = listOf(
                    "Semua" to defaultCenter,
                    "Kartoharjo" to GeoPoint(-7.618340, 111.512410),
                    "Taman" to GeoPoint(-7.635120, 111.534250),
                    "Manguharjo" to GeoPoint(-7.628900, 111.524500)
                ) + CampusLocationUtils.CAMPUSES.map { campus ->
                    "Dekat ${campus.shortName}" to GeoPoint(campus.latitude, campus.longitude)
                } + listOf(
                    "Magetan" to GeoPoint(-7.653400, 111.328300)
                )

                items(chips) { (label, geo) ->
                    val isSelected = selectedDistrictChip.equals(label, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .shadow(elevation = if (isSelected) 3.dp else 1.dp, shape = RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) MapPurplePrimary else Color.White.copy(alpha = 0.95f))
                            .clickable {
                                if (label == "Semua") {
                                    selectedDistrictChip = "Semua"
                                    searchQuery = ""
                                    viewModel.onDistrictFilter("Semua")
                                    mapViewInstance?.controller?.animateTo(defaultCenter)
                                    mapViewInstance?.controller?.setZoom(14.8)
                                } else if (label in listOf("Kartoharjo", "Taman", "Manguharjo")) {
                                    val nextChip = if (isSelected) "Semua" else label
                                    selectedDistrictChip = nextChip
                                    viewModel.onDistrictFilter(nextChip)
                                    if (nextChip == "Semua") {
                                        searchQuery = ""
                                        mapViewInstance?.controller?.animateTo(defaultCenter)
                                        mapViewInstance?.controller?.setZoom(14.8)
                                    } else {
                                        searchQuery = "$nextChip, Madiun"
                                        performLocationSearch(nextChip)
                                    }
                                } else {
                                    selectedDistrictChip = label
                                    viewModel.onDistrictFilter("Semua")
                                    searchQuery = if (label == "Magetan") "Magetan" else "$label, Madiun"
                                    mapViewInstance?.controller?.animateTo(geo)
                                    mapViewInstance?.controller?.setZoom(if (label == "Magetan") 14.0 else 15.6)
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                            Text(
                                text = label,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isSelected) Color.White else Color(0xFF474554)
                            )
                        }
                    }
                }
            }
        }

        // 3. Floating Map Tools Controls di Sisi Kanan
        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Tombol Lokasi Saya saat ini (Bulat)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(elevation = 4.dp, shape = CircleShape, spotColor = Color(0x1F1F1B3A))
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable {
                        moveToBestCurrentLocation(requestIfMissing = true) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.MyLocation,
                    contentDescription = "Lokasi Saya",
                    tint = MapPurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Card Zoom Controls Samping (+ dan -) Kapsul
            Column(
                modifier = Modifier
                    .width(44.dp)
                    .shadow(elevation = 4.dp, shape = RoundedCornerShape(22.dp), spotColor = Color(0x1F1F1B3A))
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.White),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                IconButton(
                    onClick = { mapViewInstance?.controller?.zoomIn() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Perbesar",
                        tint = MapTextDark,
                        modifier = Modifier.size(18.dp)
                    )
                }

                HorizontalDivider(
                    color = Color(0xFFEBE5FF),
                    thickness = 1.dp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                IconButton(
                    onClick = { mapViewInstance?.controller?.zoomOut() },
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Perkecil",
                        tint = MapTextDark,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Tombol Ganti Lapisan Peta (Layers: Google Maps, Satelit, Terrain, OSM) (Bulat)
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(elevation = 4.dp, shape = CircleShape, spotColor = Color(0x1F1F1B3A))
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { showLayerSheet = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = "Ganti Tampilan Peta",
                    tint = MapPurplePrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // 4. Persistent Counter/Sort Bar & Dynamic Compact Card Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Counter & Sorting Strip selalu tampil saat data selesai dimuat meski hasil 0
            if (uiState !is MapUiState.Loading) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .shadow(elevation = 2.dp, shape = RoundedCornerShape(50))
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (kosPins.isNotEmpty()) Color(0xFF008254) else Color(0xFF94A3B8))
                        )
                        Text(
                            text = if (uiState is MapUiState.Error) {
                                "Gagal memuat data peta"
                            } else {
                                "${kosPins.size} Kos tersedia di sekitar"
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MapTextDark
                        )
                    }

                    Box {
                        Row(
                            modifier = Modifier
                                .shadow(elevation = 2.dp, shape = RoundedCornerShape(50))
                                .clip(RoundedCornerShape(50))
                                .background(Color.White)
                                .clickable { showSortMenu = true }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Urutkan: $sortBy",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MapTextDark
                            )
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = "Urutkan",
                                tint = MapTextDark,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false },
                            containerColor = Color.White
                        ) {
                            KosFilterUtils.sortOptions.forEach { option ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = option,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            fontWeight = if (option == sortBy) FontWeight.Bold else FontWeight.Medium,
                                            color = if (option == sortBy) MapPurplePrimary else MapTextDark
                                        )
                                    },
                                    trailingIcon = if (option == sortBy) {
                                        {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                tint = MapPurplePrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else null,
                                    onClick = {
                                        viewModel.onSortChange(option)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (uiState is MapUiState.Error) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = (uiState as MapUiState.Error).message,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = MapTextDark,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = { viewModel.loadProperties(forceRefresh = true) },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MapPurplePrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "Muat Ulang",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            } else if (uiState is MapUiState.Success && kosPins.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (allProperties.isEmpty()) {
                                "Belum ada properti kos terdaftar di peta."
                            } else {
                                "Tidak ada kos yang cocok dengan filter aktif."
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = MapTextDark,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Button(
                            onClick = {
                                if (allProperties.isEmpty()) {
                                    viewModel.loadProperties()
                                } else {
                                    viewModel.resetFilters()
                                    selectedDistrictChip = "Semua"
                                    searchQuery = ""
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MapPurplePrimary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (allProperties.isEmpty()) "Segarkan" else "Reset Filter",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedKos != null,
                enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
            ) {
                selectedKos?.let { kos ->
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
                    val isRoomAvailable = kos.availableRooms > 0

                    // Card Kos Kompak & Elegan
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .shadow(
                                elevation = 6.dp,
                                shape = RoundedCornerShape(16.dp),
                                spotColor = Color(0x2E1F1B3A)
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onNavigateToDetail(kos.id) },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = CardDefaults.outlinedCardBorder().copy(
                            brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFF1EBFF))
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Thumbnail Kompak Bulat (84 x 84 dp) dengan badge status kamar dinamis (UI-08)
                                Box(
                                    modifier = Modifier
                                        .size(84.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFF1EBFF))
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
                                            model = ImageRequest.Builder(context)
                                                .data(kos.imageUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = kos.name,
                                            contentScale = ContentScale.Crop,
                                            filterQuality = FilterQuality.High,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopCenter)
                                            .padding(top = 4.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isRoomAvailable) MapGreenAvailable else Color(0xFFDC2626))
                                            .padding(horizontal = 6.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (isRoomAvailable) "Tersedia (${kos.availableRooms})" else "Penuh",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White,
                                            letterSpacing = 0.2.sp
                                        )
                                    }
                                }

                                // Kolom Informasi Utama
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Badge Kategori (KOS PUTRA / KOS PUTRI)
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .background(MapBadgePurpleBg)
                                                .padding(horizontal = 7.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "KOS ${kos.propertyType.uppercase()}",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MapPurplePrimary,
                                                letterSpacing = 0.4.sp
                                            )
                                        }

                                        // Rating
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = Color(0xFFF59E0B),
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = "%.1f".format(kos.rating),
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MapTextDark
                                            )
                                            Text(
                                                text = "(${kos.reviewCount})",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 10.sp,
                                                color = MapTextMuted
                                            )
                                        }
                                    }

                                    // Judul Kos
                                    Text(
                                        text = kos.name,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MapTextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // Alamat
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = MapTextMuted,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = kos.address,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = Color(0xFF474554),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    val campusMatch = remember(kos) {
                                        CampusLocationUtils.findNearestCampusMatch(kos)
                                    }
                                    if (campusMatch != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.School,
                                                contentDescription = null,
                                                tint = Color(0xFF059669),
                                                modifier = Modifier.size(11.dp)
                                            )
                                            Text(
                                                text = CampusLocationUtils.formatProximityLabel(campusMatch),
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = Color(0xFF047857),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    // Fasilitas Chips (WiFi, AC, KM Dlm)
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 1.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        kos.facilities.take(3).forEach { fac ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .background(MapChipBg)
                                                    .padding(horizontal = 6.dp, vertical = 1.dp)
                                            ) {
                                                Text(
                                                    text = fac,
                                                    fontFamily = PlusJakartaSansFamily,
                                                    fontSize = 9.sp,
                                                    color = Color(0xFF474554)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(
                                color = Color(0xFFF1EBFF).copy(alpha = 0.8f),
                                thickness = 1.dp
                            )

                            // Baris Harga & Tombol "Lihat Rincian"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Mulai dari",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MapTextMuted
                                    )
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            text = CurrencyUtils.formatRupiah(kos.priceIdr),
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MapPurplePrimary
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = "/bln",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 10.sp,
                                            color = MapTextMuted
                                        )
                                    }
                                }

                                // Tombol Gradien Ungu Kompak "Lihat Rincian"
                                Box(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .shadow(elevation = 2.dp, shape = RoundedCornerShape(50), spotColor = Color(0x336C5CE7))
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(MapPurplePrimary, MapPurpleGradientEnd)
                                            )
                                        )
                                        .clickable { onNavigateToDetail(kos.id) }
                                        .padding(horizontal = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                    text = "Lihat Rincian",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
            }
        }
    }
}

@Composable
private fun MapStyleOptionCard(
    title: String,
    assetFileName: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    // Pencarian nama file cerdas (mendukung petastandar.webp maupun standarpeta.webp)
    val resolvedFileName = remember(assetFileName) {
        try {
            val list = context.assets.list("")?.toSet() ?: emptySet()
            if (assetFileName in list) {
                assetFileName
            } else {
                val candidates = listOf(
                    assetFileName,
                    assetFileName.replace("peta", "") + "peta.webp",
                    "peta" + assetFileName.removeSuffix(".webp").removePrefix("peta") + ".webp",
                    assetFileName.replace("petastandar", "standarpeta")
                        .replace("petasatelit", "satelitpeta")
                        .replace("petamedan", "medanpeta")
                        .replace("petaopenstreet", "openstreetpeta")
                )
                candidates.firstOrNull { it in list } ?: assetFileName
            }
        } catch (e: Exception) {
            assetFileName
        }
    }

    // Decode langsung dari folder assets secara instan (0 ms, super tajam ARGB_8888)
    val assetBitmap = remember(resolvedFileName) {
        try {
            context.assets.open(resolvedFileName).use { stream ->
                val options = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }

    Card(
        modifier = Modifier
            .width(128.dp) // Lebih besar & jelas
            .shadow(
                elevation = if (isSelected) 6.dp else 1.5.dp,
                shape = RoundedCornerShape(18.dp),
                spotColor = if (isSelected) Color(0x335B3CEE) else Color(0x1A000000)
            )
            .clip(RoundedCornerShape(18.dp))
            .background(if (isSelected) Color(0xFFF8F5FF) else Color.White)
            .border(
                width = if (isSelected) 1.8.dp else 1.dp,
                color = if (isSelected) Color(0xFF5B3CEE) else Color(0xFFE2E8F0),
                shape = RoundedCornerShape(18.dp)
            )
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF8F5FF) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(3.5.dp), // Mepet frame kartu secara rapat & presisi
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Preview Thumbnail Mepet Frame & Tidak Kepotong
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(98.dp) // Lebih besar & tinggi
                    .clip(RoundedCornerShape(15.dp)), // Mengikuti lekukan sudut kartu 18.dp - 3.dp
                contentAlignment = Alignment.Center
            ) {
                if (assetBitmap != null) {
                    Image(
                        bitmap = assetBitmap,
                        contentDescription = title,
                        contentScale = ContentScale.FillBounds, // Mengisi penuh mepet frame tanpa celah/kepotong
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("file:///android_asset/$resolvedFileName")
                            .crossfade(true)
                            .size(coil.size.Size.ORIGINAL)
                            .build(),
                        contentDescription = title,
                        contentScale = ContentScale.FillBounds, // Mengisi penuh mepet frame tanpa celah/kepotong
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                // Badge Centang Ungu (✓) di pojok kanan atas thumbnail saat aktif
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(5.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF5B3CEE)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = "Dipilih",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(7.dp))

            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.5.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                color = if (isSelected) Color(0xFF1B1736) else Color(0xFF475569),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }
    }
}

/**
 * Memperbarui marker OsmDroid di peta dengan pin custom serta cache drawable agar tidak membuat ulang bitmap setiap recomposition (ERR-01).
 */
private fun updateMapMarkers(
    context: Context,
    mapView: MapView,
    kosList: List<KosUiModel>,
    selectedKos: KosUiModel?,
    iconCache: MutableMap<String, BitmapDrawable>,
    onSelect: (KosUiModel) -> Unit
) {
    val eventsOverlay = mapView.overlays.firstOrNull { it is MapEventsOverlay }
    mapView.overlays.clear()
    if (eventsOverlay != null) {
        mapView.overlays.add(eventsOverlay)
    }

    val placedCoordinates = mutableListOf<Pair<Double, Double>>()
    kosList.forEach { kos ->
        val overlappingCount = placedCoordinates.count { (lat, lon) ->
            abs(lat - kos.latitude) < 0.00018 && abs(lon - kos.longitude) < 0.00018
        }
        val (displayLat, displayLon) = if (overlappingCount > 0) {
            val angle = (overlappingCount - 1) * (PI / 3.0)
            val radius = 0.00028 * (1 + (overlappingCount - 1) / 6)
            Pair(
                kos.latitude + radius * sin(angle),
                kos.longitude + radius * cos(angle)
            )
        } else {
            Pair(kos.latitude, kos.longitude)
        }
        placedCoordinates.add(kos.latitude to kos.longitude)

        val isSelected = selectedKos?.id == kos.id
        val priceText = when {
            kos.priceIdr >= 1000000 -> "%.1fjt".format(kos.priceIdr / 1000000f).replace(".0", "")
            else -> "${kos.priceIdr / 1000}rb"
        }
        val cacheKey = "$priceText|$isSelected"
        val cachedDrawable = iconCache.getOrPut(cacheKey) {
            createPriceMarkerBitmap(context, priceText, isSelected)
        }

        val marker = Marker(mapView).apply {
            position = GeoPoint(displayLat, displayLon)
            title = kos.name
            snippet = CurrencyUtils.formatRupiah(kos.priceIdr)
            icon = cachedDrawable
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setOnMarkerClickListener { _, _ ->
                onSelect(kos)
                true
            }
        }
        mapView.overlays.add(marker)
    }
    mapView.invalidate()
}

/**
 * Menggambar pin harga custom dengan bentuk Pill & Pointer panah ke bawah sesuai mockup Figma
 */
private fun createPriceMarkerBitmap(
    context: Context,
    priceText: String,
    isSelected: Boolean
): BitmapDrawable {
    val density = context.resources.displayMetrics.density

    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) android.graphics.Color.WHITE else android.graphics.Color.parseColor("#1B1736")
        textSize = (if (isSelected) 13f else 11f) * density
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    val displayString = if (isSelected) "🛏 $priceText" else "• $priceText"
    val textBounds = Rect()
    textPaint.getTextBounds(displayString, 0, displayString.length, textBounds)
    val textWidth = textBounds.width()
    val textHeight = textBounds.height()

    val paddingH = (if (isSelected) 14f else 10f) * density
    val paddingV = (if (isSelected) 7f else 4f) * density
    val triangleHeight = (if (isSelected) 6f else 4f) * density

    val pillWidth = textWidth + (paddingH * 2)
    val pillHeight = textHeight + (paddingV * 2)
    val totalHeight = pillHeight + triangleHeight + (6f * density)
    val totalWidth = pillWidth + (8f * density)

    val bitmap = Bitmap.createBitmap(totalWidth.toInt(), totalHeight.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isSelected) android.graphics.Color.parseColor("#5341CD") else android.graphics.Color.WHITE
        style = Paint.Style.FILL
        if (!isSelected) {
            setShadowLayer(3f * density, 0f, 2f * density, android.graphics.Color.parseColor("#331F1B3A"))
        } else {
            setShadowLayer(6f * density, 0f, 4f * density, android.graphics.Color.parseColor("#665341CD"))
        }
    }

    val left = 4f * density
    val top = 2f * density
    val right = left + pillWidth
    val bottom = top + pillHeight
    val rectF = RectF(left, top, right, bottom)
    val cornerRadius = pillHeight / 2f
    canvas.drawRoundRect(rectF, cornerRadius, cornerRadius, bgPaint)

    val path = Path().apply {
        val centerX = left + (pillWidth / 2f)
        moveTo(centerX - (4f * density), bottom - (1f * density))
        lineTo(centerX + (4f * density), bottom - (1f * density))
        lineTo(centerX, bottom + triangleHeight)
        close()
    }
    canvas.drawPath(path, bgPaint)

    val centerX = left + (pillWidth / 2f)
    val centerY = top + (pillHeight / 2f) + (textHeight / 2f) - (1f * density)
    canvas.drawText(displayString, centerX, centerY, textPaint)

    return BitmapDrawable(context.resources, bitmap)
}
