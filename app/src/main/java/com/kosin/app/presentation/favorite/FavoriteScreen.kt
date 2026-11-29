package com.kosin.app.presentation.favorite

import android.content.ActivityNotFoundException
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.kosin.app.core.components.EmptyStateView
import com.kosin.app.core.components.KosCard
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils

// Warna spesifik Figma Kos Favorit (Image #10)
private val FigmaPrimaryPurple = Color(0xFF5341CD)
private val FigmaActiveCountBg = Color(0xFF7050F5)
private val FigmaPillInactiveBg = Color(0xFFF1EBFF)
private val FigmaInactiveCountBg = Color(0xFFDDD6FE)
private val FigmaTextTitleDark = Color(0xFF1B1736)
private val FigmaTextMuted = Color(0xFF797587)
private val FigmaBackground = Color(0xFFFFFFFF)

@Composable
fun FavoriteScreen(
    onNavigateToCatalog: () -> Unit,
    onNavigateToDetail: (kosId: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FavoriteViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val selectedStatus by viewModel.selectedStatusFilter.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.refreshFavorites()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(FigmaBackground)
    ) {
        // 1. Search Bar Real-Time (Tetap di Halaman Favorit, Tidak Berpindah Halaman - Image #10)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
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
                    tint = FigmaTextMuted,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(10.dp))

                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Cari kos favorit...",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = FigmaTextMuted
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
                            color = FigmaTextTitleDark
                        ),
                        cursorBrush = SolidColor(FigmaPrimaryPurple),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { viewModel.onSearchQueryChange("") },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Hapus",
                            tint = FigmaTextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        when (val state = uiState) {
            is FavoriteUiState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(
                        color = FigmaPrimaryPurple,
                        modifier = Modifier.size(36.dp),
                        strokeWidth = 3.dp
                    )
                }
            }

            is FavoriteUiState.Success -> {
                // 2. Baris Filter Pills (Semua, Tersedia, Penuh) & Tombol Share (Image #10)
                val canShareFavorites = state.filteredFavorites.isNotEmpty()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusPillButton(
                            label = "Semua",
                            count = state.totalSemua,
                            isSelected = selectedStatus == "Semua",
                            onClick = { viewModel.onStatusFilterChange("Semua") }
                        )

                        StatusPillButton(
                            label = "Tersedia",
                            count = state.totalTersedia,
                            isSelected = selectedStatus == "Tersedia",
                            onClick = { viewModel.onStatusFilterChange("Tersedia") }
                        )

                        StatusPillButton(
                            label = "Penuh",
                            count = state.totalPenuh,
                            isSelected = selectedStatus == "Penuh",
                            onClick = { viewModel.onStatusFilterChange("Penuh") }
                        )
                    }

                    // Tombol Bagikan (Share) Kotak Membulat - nonaktif bila 0 item (UI-06)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .shadow(
                                elevation = if (canShareFavorites) 1.dp else 0.dp,
                                shape = RoundedCornerShape(12.dp),
                                spotColor = Color(0x1404164D)
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canShareFavorites) FigmaPillInactiveBg else Color(0xFFF3F4F6))
                            .clickable(enabled = canShareFavorites) {
                                val shareText = state.filteredFavorites.joinToString("\n\n") {
                                    "${it.name} - ${it.address} (${CurrencyUtils.formatRupiah(it.priceIdr)}/bln)"
                                }
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Daftar Kos Favorit KOSIN Madiun")
                                    putExtra(Intent.EXTRA_TEXT, "Daftar Kos Favorit Saya di KOSIN Madiun:\n\n$shareText")
                                }
                                try {
                                    context.startActivity(Intent.createChooser(intent, "Bagikan Kos Favorit"))
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "Tidak ada aplikasi untuk membagikan daftar.", Toast.LENGTH_SHORT).show()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = "Bagikan",
                            tint = if (canShareFavorites) FigmaTextTitleDark else FigmaTextMuted.copy(alpha = 0.45f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // 3. Daftar Kartu Kos Favorit atau Teks "Kos tidak ditemukan"
                if (state.filteredFavorites.isEmpty()) {
                    if (searchQuery.isNotBlank()) {
                        // Tampilan "Kos tidak ditemukan" sesuai instruksi
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp, start = 24.dp, end = 24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(FigmaPillInactiveBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SearchOff,
                                        contentDescription = null,
                                        tint = FigmaPrimaryPurple,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Kos tidak ditemukan",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FigmaTextTitleDark
                                )
                                Text(
                                    text = "Tidak ada kos favorit yang cocok dengan \"$searchQuery\".",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    color = FigmaTextMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    } else if (state.allFavorites.isEmpty()) {
                        EmptyStateView(
                            title = "Belum Ada Kos Favorit",
                            description = "Tandai kos impian Anda dengan menekan ikon hati di beranda atau katalog.",
                            actionButtonText = "Jelajahi Katalog Kos",
                            onActionClick = onNavigateToCatalog
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 60.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Kos tidak ditemukan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = FigmaTextTitleDark
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(
                            items = state.filteredFavorites,
                            key = { it.id }
                        ) { kos ->
                            KosCard(
                                kos = kos,
                                onClick = { onNavigateToDetail(kos.id) },
                                onFavoriteToggle = { viewModel.toggleFavorite(kos.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Komponen Pill Status Filter Sesuai Desain Figma (Semua 3 | Tersedia 2 | Penuh 1)
 */
@Composable
private fun StatusPillButton(
    label: String,
    count: Int,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val pillBg = if (isSelected) FigmaPrimaryPurple else FigmaPillInactiveBg
    val textColor = if (isSelected) Color.White else FigmaPrimaryPurple
    val countBg = if (isSelected) FigmaActiveCountBg else FigmaInactiveCountBg
    val countTextColor = if (isSelected) Color.White else FigmaPrimaryPurple

    Box(
        modifier = Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(pillBg)
            .clickable { onClick() }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = label,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = textColor
            )

            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(countBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$count",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = countTextColor
                )
            }
        }
    }
}
