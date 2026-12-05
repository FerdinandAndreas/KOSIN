package com.kosin.app.presentation.profile

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.kosin.app.core.components.EmptyStateView
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosInquiryItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val HistoryBg = Color(0xFFF8F9FD)
private val HistoryPurple = Color(0xFF6C5CE7)
private val HistoryDark = Color(0xFF1B1736)
private val HistoryMuted = Color(0xFF6B6785)

@Composable
fun InquiryHistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (kosId: String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel(),
    modifier: Modifier = Modifier
) {
    val state by viewModel.inquiryHistoryState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadInquiries()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(HistoryBg)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onNavigateBack,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFF1EBFF))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = HistoryPurple,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Riwayat Pengajuan Kos",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = HistoryDark
            )
        }

        when (val current = state) {
            is InquiryHistoryUiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = HistoryPurple)
                }
            }

            is InquiryHistoryUiState.Error -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateView(
                        title = "Gagal Memuat Riwayat",
                        description = current.message,
                        actionButtonText = "Coba Lagi",
                        onActionClick = { viewModel.loadInquiries() }
                    )
                }
            }

            is InquiryHistoryUiState.Success -> {
                if (current.items.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyStateView(
                            title = "Belum Ada Pengajuan",
                            description = "Pengajuan minat kos yang Anda kirim dari halaman Detail Kos akan tercatat di sini.",
                            icon = Icons.AutoMirrored.Outlined.ReceiptLong
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(current.items, key = { it.id }) { inquiry ->
                            InquiryHistoryCard(
                                item = inquiry,
                                onClick = {
                                    if (inquiry.kosId.isNotBlank()) {
                                        onNavigateToDetail(inquiry.kosId)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InquiryHistoryCard(
    item: KosInquiryItem,
    onClick: () -> Unit
) {
    val dateLabel = if (item.createdAt > 0L) {
        SimpleDateFormat("d MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID")).format(Date(item.createdAt))
    } else {
        "Baru dikirim"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFF0ECFD))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1EBFF))
                ) {
                    if (item.kosImageUrl.isNotBlank()) {
                        AsyncImage(
                            model = item.kosImageUrl,
                            contentDescription = item.kosName,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = item.kosName.ifBlank { "Properti Kos" },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = HistoryDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(0xFFEDE9FE))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = item.status,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = HistoryPurple
                            )
                        }
                    }

                    if (item.kosAddress.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = HistoryMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = item.kosAddress,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = HistoryMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${CurrencyUtils.formatRupiah(item.priceMonthlyIdr)} /bln • $dateLabel",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = HistoryPurple
                    )
                }
            }

            if (item.message.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "\"${item.message}\"",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = HistoryMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
