package com.kosin.app.presentation.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.Spring
import androidx.compose.ui.draw.scale
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.R
import com.kosin.app.core.components.KosGridCard
import com.kosin.app.core.components.KosinLogo
import com.kosin.app.core.components.KosinNotificationItem
import com.kosin.app.core.components.NotificationCenterFullFrame
import com.kosin.app.core.components.NotificationVisualType
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CampusLocationUtils
import com.kosin.app.core.util.CurrencyUtils
import kotlinx.coroutines.delay

// Warna spesifik Figma Homepage (Node: 454:49)
private val FigmaPrimaryPurple = Color(0xFF5341CD)
private val FigmaBrandTitle = Color(0xFF333B5D)
private val FigmaTextTitleDark = Color(0xFF1B1736)
private val FigmaCardShadow = Color(0xFFE5DEFF)
private val FigmaCardBorder = Color(0xFFF1EBFF)
private val FigmaBackground = Color(0xFFFFFFFF)
private val FigmaDotActive = Color(0xFF7050F5)
private val FigmaDotInactive = Color(0xFFC4B5FD)

private data class PromoBannerItem(
    val id: Int,
    val candidateFiles: List<String>,
    val title: String
)

private val promoBanners = listOf(
    PromoBannerItem(1, listOf("CardPromosi1.webp", "CardPromosi1.jpg", "CardPromosi1.png"), "Bingung Cari Kos Murah?"),
    PromoBannerItem(2, listOf("CardPromosi2.jpg", "CardPromosi2.webp", "CardPromosi2.png"), "Punya Kos? Kelola di KOSIN!"),
    PromoBannerItem(3, listOf("CardPromosi3.jpg.jpg", "CardPromosi3.jpg", "CardPromosi3.webp", "CardPromosi3.png"), "Kelola Kos Sesuai Kebutuhanmu"),
    PromoBannerItem(4, listOf("CardPromosi4.jpg.jpg", "CardPromosi4.jpg", "CardPromosi4.webp", "CaordPromosi4.png"), "Pilih Kos, Jangan Asal!"),
    PromoBannerItem(5, listOf("CardPromosi5.jpg.jpg", "CardPromosi5.jpg", "CardPromosi5.webp", "CardPromosi5.png"), "Cari Kos Dekat Kampus?"),
    PromoBannerItem(6, listOf("CaordPromosi6.webp", "CardPromosi6.webp", "CardPromosi6.jpg", "CardPromosi6.png"), "Informasi Kos Lebih Transparan")
)

private data class QuickCategoryItem(
    val filterKey: String,
    val line1: String,
    val line2: String,
    val assetName: String
)

private val quickCategories = listOf(
    QuickCategoryItem("Lagi Populer", "Lagi", "Populer", "lagipopuler.webp"),
    QuickCategoryItem("Dekat Kampus", "Dekat", "Kampus", "dekatkampus.webp"),
    QuickCategoryItem("Harga Bersahabat", "Harga", "Bersahabat", "hargabersahabat.webp"),
    QuickCategoryItem("Baru Ditambah", "Baru", "Ditambah", "baruditambah.webp")
)

@Composable
fun HomeScreen(
    onNavigateToCatalog: (typeFilter: String?) -> Unit,
    onNavigateToDetail: (kosId: String) -> Unit,
    onNavigateToProfile: () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val selectedFeature by viewModel.selectedFeatureFilter.collectAsState()
    val selectedCampusIds by viewModel.selectedCampusIds.collectAsState()
    val campusRadiusMeters by viewModel.campusRadiusMeters.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadProperties()
    }

    // State untuk kontrol "Lihat Semua": tetap di homepage dan menampilkan ke-6 kos
    var showAllKos by remember { mutableStateOf(false) }

    val allKosList = when (val state = uiState) {
        is HomeUiState.Success -> state.allProperties
        else -> emptyList()
    }

    val fullKosList = when (val state = uiState) {
        is HomeUiState.Success -> state.filteredProperties
        else -> emptyList()
    }

    // Tampilkan 4 kos jika belum "Lihat Semua" dan tidak sedang memfilter; jika "Lihat Semua" aktif tampilkan seluruh 6 kos
    val displayedKos = if (showAllKos || selectedFeature != null) {
        fullKosList
    } else {
        fullKosList.take(4)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { promoBanners.size }
    )

    // Auto-scroll banner setiap 4 detik dengan transisi halus
    val resolvedBannerAssets by produceState<Map<Int, String>>(
        initialValue = promoBanners.associate { it.id to it.candidateFiles.first() },
        key1 = context
    ) {
        value = withContext(Dispatchers.IO) {
            val assetList = try {
                context.assets.list("")?.toSet() ?: emptySet()
            } catch (_: Exception) {
                emptySet()
            }
            promoBanners.associate { b ->
                b.id to (b.candidateFiles.firstOrNull { it in assetList } ?: b.candidateFiles.first())
            }
        }
    }

    LaunchedEffect(pagerState) {
        while (true) {
            delay(4000)
            if (promoBanners.isNotEmpty()) {
                val next = (pagerState.currentPage + 1) % promoBanners.size
                pagerState.animateScrollToPage(
                    page = next,
                    animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    var showNotificationsDialog by remember { mutableStateOf(false) }
    var readNotificationIds by remember { mutableStateOf(setOf<String>()) }

    val availableCount = allKosList.count { it.availableRooms > 0 }
    val notificationItems = remember(allKosList, availableCount) {
        buildList {
            if (allKosList.isNotEmpty()) {
                add(
                    KosinNotificationItem(
                        id = "notif-avail-${allKosList.size}-$availableCount",
                        category = "Ketersediaan",
                        title = "Pembaruan Kamar Kos Madiun",
                        message = "Saat ini terdapat $availableCount dari ${allKosList.size} kos terdaftar di Madiun yang memiliki kamar kosong siap huni.",
                        timeLabel = "Baru saja",
                        visualType = NotificationVisualType.HOUSING,
                        actionLabel = "Lihat di Katalog",
                        onClickAction = {
                            showNotificationsDialog = false
                            onNavigateToCatalog(null)
                        }
                    )
                )
                allKosList.filter { it.availableRooms > 0 }.take(2).forEach { kos ->
                    val priceText = if (kos.priceIdr > 0) CurrencyUtils.formatRupiah(kos.priceIdr) else "Lihat detail"
                    add(
                        KosinNotificationItem(
                            id = "notif-kos-${kos.id}",
                            category = "Rekomendasi",
                            title = "${kos.name} • ${kos.availableRooms} Kamar Kosong",
                            message = "${kos.address.ifBlank { kos.district }} • Mulai $priceText/bln. Klik untuk memeriksa fasilitas dan lokasi.",
                            timeLabel = "Tersedia",
                            visualType = NotificationVisualType.CAMPUS,
                            actionLabel = "Buka Detail Kos",
                            onClickAction = {
                                showNotificationsDialog = false
                                onNavigateToDetail(kos.id)
                            }
                        )
                    )
                }
            } else {
                add(
                    KosinNotificationItem(
                        id = "notif-empty-catalog",
                        category = "Ketersediaan",
                        title = "Menyiapkan Daftar Kos Madiun",
                        message = "Belum ada listing kos aktif terbaru saat ini. Ketuk segarkan secara berkala untuk melihat pembaruan properti.",
                        timeLabel = "Hari ini",
                        visualType = NotificationVisualType.HOUSING
                    )
                )
            }
            add(
                KosinNotificationItem(
                    id = "notif-campus-filter",
                    category = "Info",
                    title = "Filter Cepat Dekat 7 Kampus Madiun",
                    message = "Cari kos dalam radius 100 m – 3.000 m dari UNIPMA, PNM, UNMER, Univ. Bhakti Hasta Mulia, UKWMS Madiun, dan UMMAD.",
                    timeLabel = "Tips",
                    visualType = NotificationVisualType.CAMPUS,
                    actionLabel = "Coba Filter Kampus",
                    onClickAction = {
                        showNotificationsDialog = false
                        viewModel.onSelectAllCampuses()
                    }
                )
            )
            add(
                KosinNotificationItem(
                    id = "notif-safe-contact",
                    category = "Info",
                    title = "Hubungi Pemilik Langsung via WhatsApp",
                    message = "Pastikan meninjau fasilitas, ketersediaan kamar, serta titik lokasi peta sebelum menghubungi pemilik melalui tombol resmi.",
                    timeLabel = "Info KOSIN",
                    visualType = NotificationVisualType.SECURITY
                )
            )
        }
    }
    val hasUnreadNotifications = notificationItems.any { it.id !in readNotificationIds }

    if (showNotificationsDialog) {
        NotificationCenterFullFrame(
            headerTitle = "Notifikasi",
            items = notificationItems,
            readIds = readNotificationIds,
            onMarkAsRead = { id -> readNotificationIds = readNotificationIds + id },
            onMarkAllAsRead = { readNotificationIds = notificationItems.map { it.id }.toSet() },
            onDismiss = { showNotificationsDialog = false }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaBackground),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // 1. Top Bar Header (Logo Kosin Madiun, Cari Kos dan Kelola Properti, Notifikasi & Avatar)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KosinLogo(size = 38.dp)

                    Column {
                        Text(
                            text = "KOSIN MADIUN",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = FigmaBrandTitle,
                            letterSpacing = 1.sp,
                            lineHeight = 14.sp
                        )
                        Text(
                            text = "Cari Kos dan Kelola Properti",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = FigmaBrandTitle,
                            letterSpacing = 0.5.sp,
                            lineHeight = 16.sp
                        )
                    }
                }

                // Action Icons (Notifikasi Ungu & Profil Avatar)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(modifier = Modifier.size(36.dp), contentAlignment = Alignment.Center) {
                        IconButton(
                            onClick = { showNotificationsDialog = true },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Pemberitahuan",
                                tint = FigmaPrimaryPurple,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        if (hasUnreadNotifications) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEF4444))
                                    .border(1.2.dp, Color.White, CircleShape)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(FigmaPrimaryPurple)
                            .clickable { onNavigateToProfile() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Profil",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. Banner Slider Promosi (HorizontalPager)
        item {
            Spacer(modifier = Modifier.height(4.dp))
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(165.dp),
                contentPadding = PaddingValues(horizontal = 20.dp),
                pageSpacing = 12.dp
            ) { page ->
                val banner = promoBanners[page]
                val resolvedFileName = resolvedBannerAssets[banner.id] ?: banner.candidateFiles.first()
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data("file:///android_asset/$resolvedFileName")
                            .crossfade(true)
                            .size(coil.size.Size.ORIGINAL) // Muat 100% resolusi penuh HD tanpa kompresi
                            .build(),
                        contentDescription = banner.title,
                        contentScale = ContentScale.Crop, // Crop proporsional menjaga rasio gambar asli
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        // 3. Dots Indicator Carousel (Tengah)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(promoBanners.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(if (isSelected) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(9999.dp))
                            .background(if (isSelected) FigmaDotActive else FigmaDotInactive)
                    )
                    if (index < promoBanners.size - 1) {
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                }
            }
        }

        // 4. Baris 4 Kategori Cepat (Lagi Populer, Dekat Kampus, Harga Bersahabat, Baru Ditambah)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max)
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                quickCategories.forEach { cat ->
                    val isSelected = selectedFeature == cat.filterKey

                    val cardScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.05f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = 0.6f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "category_card_scale"
                    )

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .heightIn(min = 92.dp)
                            .scale(cardScale)
                            .shadow(
                                elevation = if (isSelected) 5.dp else 2.dp,
                                shape = RoundedCornerShape(16.dp),
                                spotColor = FigmaCardShadow
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isSelected) Color(0xFFF8F5FF) else Color.White)
                            .border(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) FigmaPrimaryPurple else FigmaCardBorder,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                viewModel.onFeatureFilterSelect(cat.filterKey)
                            },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color(0xFFF8F5FF) else Color.White
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data("file:///android_asset/${cat.assetName}")
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "${cat.line1} ${cat.line2}",
                                modifier = Modifier.size(44.dp),
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.High
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${cat.line1}\n${cat.line2}",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) FigmaPrimaryPurple else Color.Black,
                                textAlign = TextAlign.Center,
                                lineHeight = 13.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 4B. Panel Filter Pilihan Kampus (Aktif saat tab "Dekat Kampus" dipilih)
        item(key = "campus_radius_filter_panel") {
            AnimatedVisibility(visible = selectedFeature == "Dekat Kampus") {
                CampusFilterPanel(
                    selectedCampusIds = selectedCampusIds,
                    onSelectAllCampuses = { viewModel.onSelectAllCampuses() },
                    onToggleCampus = { id -> viewModel.onCampusToggle(id) }
                )
            }
        }

        // 5. Section Heading: "Kos Populer di Madiun" dengan Ikon Flame dan Link "Lihat Semua" di Sisi Kanan
        item {
            val isCampusMode = selectedFeature == "Dekat Kampus"
            val isShowingAll = showAllKos && selectedFeature == null
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_flame_populer),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(width = 14.dp, height = 19.dp)
                    )

                    Text(
                        text = if (isCampusMode) {
                            "Kos Dekat Kampus (${displayedKos.size})"
                        } else {
                            "Kos Populer di Madiun"
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = FigmaTextTitleDark
                    )
                }

                // Link "Lihat Semua" / "Reset Filter" di sebelah kanan heading
                Text(
                    text = when {
                        isCampusMode -> "Reset Filter"
                        isShowingAll -> "Tampilkan Sedikit"
                        else -> "Lihat Semua"
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = FigmaPrimaryPurple,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        if (isCampusMode) {
                            showAllKos = false
                            viewModel.clearFilters()
                        } else if (isShowingAll) {
                            showAllKos = false
                        } else {
                            showAllKos = true
                            viewModel.clearFilters()
                        }
                    }
                )
            }
        }

        // 6. Grid 2 Kolom Kartu Kos
        if (uiState is HomeUiState.Loading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = FigmaPrimaryPurple,
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp
                    )
                }
            }
        } else if (uiState is HomeUiState.Error) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = (uiState as HomeUiState.Error).message,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = Color(0xFF787586),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = { viewModel.loadProperties(forceRefresh = true) },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = FigmaPrimaryPurple)
                    ) {
                        Text(
                            text = "Muat Ulang",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else if (displayedKos.isEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = when {
                            allKosList.isEmpty() -> "Belum ada kos terdaftar di Madiun.\nDaftarkan kos Anda sekarang!"
                            selectedFeature == "Dekat Kampus" -> "Tidak ada kos yang terdeteksi dekat kampus yang dipilih.\nCoba pilih Semua Kampus atau kampus lain."
                            else -> "Tidak ada kos yang cocok dengan kriteria filter."
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        color = Color(0xFF787586),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = {
                            if (allKosList.isEmpty()) {
                                viewModel.loadProperties(forceRefresh = true)
                            } else {
                                showAllKos = false
                                viewModel.clearFilters()
                            }
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(containerColor = FigmaPrimaryPurple)
                    ) {
                        Text(
                            text = if (allKosList.isEmpty()) "Segarkan" else "Reset Filter",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            val activeCampusTargetIds = if (selectedFeature == "Dekat Kampus") selectedCampusIds else emptySet()
            val activeCampusMaxMeters = if (selectedFeature == "Dekat Kampus") {
                campusRadiusMeters
            } else {
                CampusLocationUtils.PASSIVE_CARD_BADGE_MAX_METERS
            }
            val chunked = displayedKos.chunked(2)
            items(
                items = chunked,
                key = { row -> row.map { it.id }.joinToString("-") }
            ) { rowItems ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max)
                        .padding(horizontal = 20.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    rowItems.forEach { kos ->
                        KosGridCard(
                            kos = kos,
                            onClick = { onNavigateToDetail(kos.id) },
                            onFavoriteToggle = { viewModel.toggleFavorite(kos.id) },
                            targetCampusIds = activeCampusTargetIds,
                            maxCampusRadiusMeters = activeCampusMaxMeters,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CampusFilterPanel(
    selectedCampusIds: Set<String>,
    onSelectAllCampuses: () -> Unit,
    onToggleCampus: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFAF8FF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        tint = FigmaPrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Pilih Kampus di Madiun",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = FigmaTextTitleDark
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFEDE9FE))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = if (selectedCampusIds.isEmpty()) {
                            "Semua (${CampusLocationUtils.CAMPUSES.size})"
                        } else {
                            "${selectedCampusIds.size} dipilih"
                        },
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = FigmaPrimaryPurple
                    )
                }
            }

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "all_campuses") {
                    val isAllSelected = selectedCampusIds.isEmpty()
                    CampusChipItem(
                        label = "Semua Kampus",
                        selected = isAllSelected,
                        onClick = onSelectAllCampuses
                    )
                }
                items(CampusLocationUtils.CAMPUSES, key = { it.id }) { campus ->
                    CampusChipItem(
                        label = campus.shortName,
                        selected = campus.id in selectedCampusIds,
                        onClick = { onToggleCampus(campus.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun CampusChipItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) FigmaPrimaryPurple else Color.White)
            .border(
                width = 1.dp,
                color = if (selected) FigmaPrimaryPurple else Color(0xFFDDD6FE),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(13.dp)
            )
        }
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) Color.White else FigmaTextTitleDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
