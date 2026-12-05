package com.kosin.app.presentation.owner

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PrimaryPurple = Color(0xFF6C5CE7)
private val SoftPurpleBg = Color(0xFFEBE8F7)
private val TextDark = Color(0xFF1B1736)
private val TextBody = Color(0xFF474554)
private val TextMuted = Color(0xFF6B6785)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Daftar Pengaduan Penghuni untuk Pemilik Kos.
 * Menampilkan filter status (Semua, Baru, Diproses, Selesai) dan ringkasan tiap laporan.
 */
@Composable
fun OwnerComplaintsScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val complaints by viewModel.complaintsList.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()
    var selectedFilter by remember { mutableStateOf("Semua") }

    LaunchedEffect(Unit) {
        viewModel.loadOwnerComplaints()
        viewModel.refreshOwnerContacts()
    }

    val countBaru = complaints.count { it.status == ComplaintStatus.BARU }
    val countDiproses = complaints.count { it.status == ComplaintStatus.DIPROSES }
    val countSelesai = complaints.count { it.status == ComplaintStatus.SELESAI }

    val filteredComplaints = remember(complaints, selectedFilter) {
        when (selectedFilter) {
            "Baru" -> complaints.filter { it.status == ComplaintStatus.BARU }
            "Diproses" -> complaints.filter { it.status == ComplaintStatus.DIPROSES }
            "Selesai" -> complaints.filter { it.status == ComplaintStatus.SELESAI }
            else -> complaints
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // 1. Header Top Bar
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
                    .background(SoftPurpleBg)
                    .clickable { onNavigateBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Color(0xFF2C225B),
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Text(
                text = "Pengaduan",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }

        // 2. Filter Chips (Semua, Baru, Diproses, Selesai)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ComplaintFilterChip(
                label = "Semua (${complaints.size})",
                isSelected = selectedFilter == "Semua",
                onClick = { selectedFilter = "Semua" }
            )
            ComplaintFilterChip(
                label = "Baru ($countBaru)",
                isSelected = selectedFilter == "Baru",
                onClick = { selectedFilter = "Baru" }
            )
            ComplaintFilterChip(
                label = "Diproses ($countDiproses)",
                isSelected = selectedFilter == "Diproses",
                onClick = { selectedFilter = "Diproses" }
            )
            ComplaintFilterChip(
                label = "Selesai ($countSelesai)",
                isSelected = selectedFilter == "Selesai",
                onClick = { selectedFilter = "Selesai" }
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 3. Daftar Kartu Pengaduan
        if (filteredComplaints.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, BorderCard)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (complaints.isEmpty()) "Belum Ada Pengaduan" else "Tidak Ada Pengaduan $selectedFilter",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (complaints.isEmpty()) {
                                "Laporan kendala fasilitas dari penghuni akan otomatis tampil di halaman ini."
                            } else {
                                "Belum ada pengaduan dengan status $selectedFilter saat ini."
                            },
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(filteredComplaints, key = { it.id }) { item ->
                    val tenantAvatarUrl = viewModel.resolveTenantAvatar(
                        directAvatarUrl = item.tenantAvatarUrl,
                        tenantUid = item.tenantUid,
                        roomId = item.roomId,
                        tenantName = item.tenantName,
                        rooms = roomsList
                    )
                    OwnerComplaintCard(
                        complaint = item,
                        avatarUrl = tenantAvatarUrl,
                        onDetailClick = { onNavigateToDetail(item.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ComplaintFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) PrimaryPurple else Color.White)
            .border(
                width = 1.dp,
                color = if (isSelected) PrimaryPurple else Color(0xFFE6E2FA),
                shape = RoundedCornerShape(50)
            )
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isSelected) Color.White else TextDark
        )
    }
}

@Composable
private fun OwnerComplaintCard(
    complaint: OwnerComplaintItem,
    avatarUrl: String? = null,
    onDetailClick: () -> Unit
) {
    val context = LocalContext.current
    val locationSubtitle = remember(complaint.roomName, complaint.kosName) {
        listOf(complaint.roomName, complaint.kosName)
            .filter { it.isNotBlank() }
            .joinToString(" - ")
            .ifBlank { "Penghuni Kos" }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = RoundedCornerShape(20.dp),
                spotColor = Color(0x161B1736)
            ),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Baris Identitas Penghuni + Badge Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple),
                    contentAlignment = Alignment.Center
                ) {
                    com.kosin.app.core.components.TenantAvatarBadge(
                        name = complaint.tenantName,
                        avatarUrl = avatarUrl,
                        size = 44.dp,
                        backgroundColor = PrimaryPurple,
                        borderColor = null,
                        textColor = Color.White,
                        fontSize = 17.sp
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = complaint.tenantName,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = locationSubtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                ComplaintStatusBadge(status = complaint.status)
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Konten Ringkasan Keluhan + Foto Bukti Opsional
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = complaint.title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = complaint.description,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        color = TextBody,
                        lineHeight = 17.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = formatComplaintTimestamp(complaint.createdAt),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }

                if (!complaint.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(complaint.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = complaint.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(82.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, BorderCard, RoundedCornerShape(14.dp))
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Tombol Lihat Detail
            Button(
                onClick = onDetailClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
            ) {
                Text(
                    text = "Lihat Detail",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
fun ComplaintStatusBadge(
    status: ComplaintStatus,
    modifier: Modifier = Modifier
) {
    val (bgColor, textColor) = when (status) {
        ComplaintStatus.BARU -> Color(0xFFFFE4E6) to Color(0xFFDC2626)
        ComplaintStatus.DIPROSES -> Color(0xFFEDE9FE) to Color(0xFF6C5CE7)
        ComplaintStatus.SELESAI -> Color(0xFFD9F7E8) to Color(0xFF15A06A)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = status.label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

fun formatComplaintTimestamp(timestampMillis: Long): String {
    if (timestampMillis <= 0L) return "-"
    val localeId = Locale("id", "ID")
    val targetCal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val nowCal = Calendar.getInstance()
    val timeStr = SimpleDateFormat("HH.mm", localeId).format(Date(timestampMillis))

    val sameYear = targetCal.get(Calendar.YEAR) == nowCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)

    return when {
        sameYear && dayDiff == 0 -> "Hari ini, $timeStr"
        sameYear && dayDiff == 1 -> "Kemarin, $timeStr"
        else -> {
            val dateStr = SimpleDateFormat("d MMM yyyy", localeId).format(Date(timestampMillis))
            "$dateStr, $timeStr"
        }
    }
}
