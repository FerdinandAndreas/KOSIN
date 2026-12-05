package com.kosin.app.presentation.owner

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DetailPrimaryPurple = Color(0xFF6C5CE7)
private val DetailSoftPurpleBg = Color(0xFFEBE8F7)
private val DetailSoftButtonBg = Color(0xFFEDE9FE)
private val DetailTextDark = Color(0xFF1B1736)
private val DetailTextBody = Color(0xFF332E4D)
private val DetailTextMuted = Color(0xFF6B6785)
private val DetailBorderCard = Color(0xFFEDE8FF)

/**
 * Layar Detail Pengaduan untuk Pemilik Kos.
 * Mendukung aksi Hubungi Penghuni (WhatsApp), transisi status Baru -> Diproses -> Selesai,
 * serta dialog konfirmasi dengan ikon shield & centang beranimasi interaktif.
 */
@Composable
fun OwnerComplaintDetailScreen(
    complaintId: String,
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val complaints by viewModel.complaintsList.collectAsState()
    val tenantComplaints by viewModel.tenantComplaintsList.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()

    LaunchedEffect(complaintId) {
        if (viewModel.getComplaintById(complaintId) == null) {
            viewModel.fetchComplaintById(complaintId)
        }
        viewModel.refreshOwnerContacts()
    }

    val complaint = remember(complaintId, complaints, tenantComplaints) {
        viewModel.getComplaintById(complaintId)
    }
    val tenantAvatarUrl = remember(complaint, roomsList) {
        complaint?.let {
            viewModel.resolveTenantAvatar(
                directAvatarUrl = it.tenantAvatarUrl,
                tenantUid = it.tenantUid,
                roomId = it.roomId,
                tenantName = it.tenantName,
                rooms = roomsList
            )
        }
    }

    var showCompleteDialog by remember { mutableStateOf(false) }
    var isUpdatingStatus by remember { mutableStateOf(false) }
    var showPhotoPreview by remember { mutableStateOf(false) }

    if (showPhotoPreview && !complaint?.imageUrl.isNullOrBlank()) {
        Dialog(
            onDismissRequest = { showPhotoPreview = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.9f))
                    .clickable { showPhotoPreview = false },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(complaint?.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = "Preview Foto Bukti",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(20.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f))
                        .clickable { showPhotoPreview = false },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Tutup",
                        tint = Color.White
                    )
                }
            }
        }
    }

    if (showCompleteDialog && complaint != null) {
        CompleteComplaintConfirmDialog(
            onDismiss = {
                if (!isUpdatingStatus) showCompleteDialog = false
            },
            onConfirm = { markAnimSuccess ->
                isUpdatingStatus = true
                viewModel.updateComplaintStatus(
                    complaintId = complaint.id,
                    newStatus = ComplaintStatus.SELESAI,
                    onSuccess = {
                        markAnimSuccess()
                        isUpdatingStatus = false
                    },
                    onError = { errMsg ->
                        isUpdatingStatus = false
                        showCompleteDialog = false
                        Toast.makeText(context, errMsg, Toast.LENGTH_SHORT).show()
                    }
                )
            },
            onDialogFinished = {
                showCompleteDialog = false
                Toast.makeText(context, "Pengaduan berhasil ditandai selesai!", Toast.LENGTH_SHORT).show()
            }
        )
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD)),
        containerColor = Color(0xFFF9F8FD),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFF9F8FD))
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(DetailSoftPurpleBg)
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
                    text = "Detail Pengaduan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = DetailTextDark
                )
            }
        },
        bottomBar = {
            if (complaint != null) {
                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp,
                    border = BorderStroke(1.dp, DetailBorderCard)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Tombol Kiri: Hubungi Penghuni (WhatsApp)
                        Button(
                            onClick = {
                                openTenantWhatsApp(context, complaint)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DetailSoftButtonBg,
                                contentColor = DetailPrimaryPurple
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            Text(
                                text = "Hubungi Penghuni",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Tombol Kanan: Mulai Proses -> Tandai Selesai -> Selesai
                        val isCompleted = complaint.status == ComplaintStatus.SELESAI
                        Button(
                            onClick = {
                                when (complaint.status) {
                                    ComplaintStatus.BARU -> {
                                        isUpdatingStatus = true
                                        viewModel.updateComplaintStatus(
                                            complaintId = complaint.id,
                                            newStatus = ComplaintStatus.DIPROSES,
                                            onSuccess = {
                                                isUpdatingStatus = false
                                                Toast.makeText(
                                                    context,
                                                    "Status pengaduan diubah ke Diproses.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            },
                                            onError = { err ->
                                                isUpdatingStatus = false
                                                Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                                            }
                                        )
                                    }

                                    ComplaintStatus.DIPROSES -> {
                                        showCompleteDialog = true
                                    }

                                    ComplaintStatus.SELESAI -> Unit
                                }
                            },
                            enabled = !isUpdatingStatus && !isCompleted,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp),
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isCompleted) Color(0xFF15A06A) else DetailPrimaryPurple,
                                disabledContainerColor = if (isCompleted) Color(0xFFD9F7E8) else DetailPrimaryPurple.copy(alpha = 0.6f),
                                contentColor = Color.White,
                                disabledContentColor = if (isCompleted) Color(0xFF15A06A) else Color.White
                            ),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                        ) {
                            AnimatedContent(
                                targetState = complaint.status,
                                transitionSpec = { fadeIn() togetherWith fadeOut() },
                                label = "complaint_action_label"
                            ) { targetStatus ->
                                when {
                                    isUpdatingStatus && targetStatus == ComplaintStatus.BARU -> {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                    }

                                    targetStatus == ComplaintStatus.BARU -> {
                                        Text(
                                            text = "Mulai Proses",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    targetStatus == ComplaintStatus.DIPROSES -> {
                                        Text(
                                            text = "Tandai Selesai",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    else -> {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Check,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Selesai",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold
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
    ) { innerPadding ->
        if (complaint == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Data pengaduan tidak ditemukan.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    color = DetailTextMuted
                )
            }
        } else {
            val locationSubtitle = remember(complaint.roomName, complaint.kosName) {
                listOf(complaint.roomName, complaint.kosName)
                    .filter { it.isNotBlank() }
                    .joinToString(" - ")
                    .ifBlank { "Penghuni Kos" }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Kartu Komposit: Identitas Penghuni + Isi Pengaduan
                item {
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
                        border = BorderStroke(1.dp, DetailBorderCard)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            // Header Penghuni
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                com.kosin.app.core.components.TenantAvatarBadge(
                                    name = complaint.tenantName,
                                    avatarUrl = tenantAvatarUrl,
                                    size = 44.dp,
                                    backgroundColor = DetailSoftButtonBg,
                                    borderColor = DetailPrimaryPurple.copy(alpha = 0.25f),
                                    textColor = DetailPrimaryPurple,
                                    fontSize = 17.sp
                                )

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = complaint.tenantName,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DetailTextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = locationSubtitle,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.sp,
                                        color = DetailTextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                ComplaintStatusBadge(status = complaint.status)
                            }

                            // Kartu Isi Pengaduan di dalam Kartu Luar
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .shadow(
                                        elevation = 3.dp,
                                        shape = RoundedCornerShape(18.dp),
                                        spotColor = Color(0x141B1736)
                                    ),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = Color.White),
                                border = BorderStroke(1.dp, Color(0xFFF0ECFD))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Assignment,
                                            contentDescription = null,
                                            tint = DetailPrimaryPurple,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            text = "Isi pengaduan",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DetailTextDark
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    if (complaint.title.isNotBlank()) {
                                        Text(
                                            text = complaint.title,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DetailTextDark
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                    }

                                    Text(
                                        text = complaint.description,
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 13.5.sp,
                                        color = DetailTextBody,
                                        lineHeight = 20.sp
                                    )

                                    Spacer(modifier = Modifier.height(14.dp))

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Schedule,
                                            contentDescription = null,
                                            tint = DetailPrimaryPurple,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Column {
                                            Text(
                                                text = "Dilaporkan pada",
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.5.sp,
                                                color = DetailTextMuted
                                            )
                                            Spacer(modifier = Modifier.height(1.dp))
                                            Text(
                                                text = formatComplaintTimestamp(complaint.createdAt),
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = DetailTextBody
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Kartu Foto Bukti
                item {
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
                        border = BorderStroke(1.dp, DetailBorderCard)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = null,
                                    tint = DetailPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Foto bukti",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DetailTextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            if (!complaint.imageUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = ImageRequest.Builder(context)
                                        .data(complaint.imageUrl)
                                        .crossfade(true)
                                        .build(),
                                    contentDescription = "Foto bukti pengaduan",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(180.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, DetailBorderCard, RoundedCornerShape(14.dp))
                                        .clickable { showPhotoPreview = true }
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF6F4FD))
                                        .padding(16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Penghuni tidak melampirkan foto bukti.",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.5.sp,
                                        color = DetailTextMuted
                                    )
                                }
                            }
                        }
                    }
                }

                // 3. Kartu Informasi Properti
                item {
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
                        border = BorderStroke(1.dp, DetailBorderCard)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Home,
                                    contentDescription = null,
                                    tint = DetailPrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = "Informasi Properti",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DetailTextDark
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val propTypeLabel = when {
                                    complaint.kosType.equals("putra", true) -> "Putra"
                                    complaint.kosType.equals("putri", true) -> "Putri"
                                    else -> "Campur"
                                }

                                Box(
                                    modifier = Modifier
                                        .size(width = 96.dp, height = 84.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(DetailSoftButtonBg)
                                ) {
                                    if (complaint.kosImageUrl.isNotBlank()) {
                                        AsyncImage(
                                            model = ImageRequest.Builder(context)
                                                .data(complaint.kosImageUrl)
                                                .crossfade(true)
                                                .build(),
                                            contentDescription = complaint.kosName,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Apartment,
                                            contentDescription = null,
                                            tint = DetailPrimaryPurple,
                                            modifier = Modifier
                                                .align(Alignment.Center)
                                                .size(30.dp)
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(6.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.94f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = propTypeLabel,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DetailTextDark
                                        )
                                    }
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = complaint.kosName.ifBlank { "Properti Kos" },
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DetailTextDark,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(
                                            imageVector = Icons.Default.LocationOn,
                                            contentDescription = null,
                                            tint = DetailPrimaryPurple,
                                            modifier = Modifier
                                                .padding(top = 2.dp)
                                                .size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = complaint.kosAddress.ifBlank { complaint.roomName.ifBlank { "-" } },
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 12.sp,
                                            color = DetailTextMuted,
                                            lineHeight = 16.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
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
}

/**
 * Dialog konfirmasi "Tandai Pengaduan Selesai" dengan ikon shield & centang interaktif beranimasi.
 */
@Composable
private fun CompleteComplaintConfirmDialog(
    onDismiss: () -> Unit,
    onConfirm: (onSuccessCelebrate: () -> Unit) -> Unit,
    onDialogFinished: () -> Unit
) {
    var isSubmitting by remember { mutableStateOf(false) }
    var isCelebrationPhase by remember { mutableStateOf(false) }

    LaunchedEffect(isCelebrationPhase) {
        if (isCelebrationPhase) {
            delay(650)
            onDialogFinished()
        }
    }

    Dialog(
        onDismissRequest = {
            if (!isSubmitting && !isCelebrationPhase) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AnimatedCompletionShieldIcon(
                    isCompletedState = isCelebrationPhase
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = if (isCelebrationPhase) "Pengaduan Selesai!" else "Tandai Pengaduan Selesai",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = DetailTextDark,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (isCelebrationPhase) {
                        "Status pengaduan telah diperbarui dan dapat dilihat penghuni."
                    } else {
                        "Pengaduan akan ditandai prosesnya telah selesai, setelah dikonfirmasi."
                    },
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = DetailTextMuted,
                    lineHeight = 19.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(22.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        enabled = !isSubmitting && !isCelebrationPhase,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DetailSoftButtonBg,
                            contentColor = DetailPrimaryPurple
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        Text(
                            text = "Batal",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Button(
                        onClick = {
                            if (!isSubmitting && !isCelebrationPhase) {
                                isSubmitting = true
                                onConfirm {
                                    isSubmitting = false
                                    isCelebrationPhase = true
                                }
                            }
                        },
                        enabled = !isSubmitting && !isCelebrationPhase,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(22.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCelebrationPhase) Color(0xFF15A06A) else DetailPrimaryPurple,
                            disabledContainerColor = if (isCelebrationPhase) Color(0xFF15A06A) else DetailPrimaryPurple.copy(alpha = 0.7f),
                            contentColor = Color.White,
                            disabledContentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Text(
                                text = "Konfirmasi",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Ikon shield + centang beranimasi interaktif (spring bounce, stroke drawing PathMeasure,
 * halo berdenyut hidup, serta putar ulang animasi saat disentuh pengguna).
 */
@Composable
private fun AnimatedCompletionShieldIcon(
    isCompletedState: Boolean,
    modifier: Modifier = Modifier
) {
    var replayTrigger by remember { mutableIntStateOf(0) }
    val scaleAnim = remember { Animatable(0.35f) }
    val checkProgress = remember { Animatable(0f) }
    val sparkleProgress = remember { Animatable(0f) }

    val topGradientColor by animateColorAsState(
        targetValue = if (isCompletedState) Color(0xFF22C55E) else Color(0xFF6C5CE7),
        animationSpec = tween(durationMillis = 320),
        label = "shield_top_color"
    )
    val bottomGradientColor by animateColorAsState(
        targetValue = if (isCompletedState) Color(0xFF15803D) else Color(0xFF4A2CE0),
        animationSpec = tween(durationMillis = 320),
        label = "shield_bottom_color"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "shield_living_loop")
    val haloPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "halo_pulse"
    )
    val floatOffsetDp by infiniteTransition.animateFloat(
        initialValue = -2f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_offset"
    )

    LaunchedEffect(replayTrigger, isCompletedState) {
        scaleAnim.snapTo(if (isCompletedState) 0.72f else 0.35f)
        checkProgress.snapTo(0f)
        sparkleProgress.snapTo(0f)

        val bounceJob = launch {
            scaleAnim.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        delay(120)
        checkProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
        )
        sparkleProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        bounceJob.join()
    }

    val checkPathMeasure = remember { PathMeasure() }
    val fullCheckPath = remember { Path() }
    val partialCheckPath = remember { Path() }
    val shieldPath = remember { Path() }
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .size(92.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                replayTrigger++
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .size(84.dp)
                .graphicsLayer {
                    scaleX = scaleAnim.value
                    scaleY = scaleAnim.value
                    translationY = floatOffsetDp * density
                }
        ) {
            val w = size.width
            val h = size.height
            val center = Offset(w / 2f, h / 2f)

            // Halo berdenyut lembut di belakang shield
            val haloRadius = (w * 0.34f) + (w * 0.16f * haloPulse)
            val haloAlpha = 0.28f * (1f - haloPulse)
            drawCircle(
                color = topGradientColor.copy(alpha = haloAlpha),
                radius = haloRadius,
                center = center
            )

            // Percikan kecil saat centang selesai digambar
            val sparkAlpha = if (sparkleProgress.value in 0.01f..0.98f) {
                1f - sparkleProgress.value
            } else 0f
            if (sparkAlpha > 0f) {
                val angles = listOf(-45.0, -135.0, 45.0, 135.0)
                angles.forEach { deg ->
                    val rad = deg * (PI / 180.0)
                    val dist = w * (0.36f + 0.12f * sparkleProgress.value)
                    val sx = center.x + (dist * cos(rad)).toFloat()
                    val sy = center.y + (dist * sin(rad)).toFloat()
                    drawCircle(
                        color = topGradientColor.copy(alpha = sparkAlpha),
                        radius = 3.dp.toPx() * (1f - 0.35f * sparkleProgress.value),
                        center = Offset(sx, sy)
                    )
                }
            }

            // Bentuk shield membulat sesuai mockup
            val sw = w * 0.56f
            val sh = h * 0.62f
            val left = (w - sw) / 2f
            val top = (h - sh) / 2f
            val right = left + sw
            val bottom = top + sh

            shieldPath.reset()
            shieldPath.moveTo(center.x, top)
            shieldPath.lineTo(right - sw * 0.08f, top + sh * 0.11f)
            shieldPath.quadraticTo(right, top + sh * 0.13f, right, top + sh * 0.21f)
            shieldPath.lineTo(right, top + sh * 0.48f)
            shieldPath.cubicTo(
                right, top + sh * 0.74f,
                center.x + sw * 0.2f, bottom - sh * 0.06f,
                center.x, bottom
            )
            shieldPath.cubicTo(
                center.x - sw * 0.2f, bottom - sh * 0.06f,
                left, top + sh * 0.74f,
                left, top + sh * 0.48f
            )
            shieldPath.lineTo(left, top + sh * 0.21f)
            shieldPath.quadraticTo(left, top + sh * 0.13f, left + sw * 0.08f, top + sh * 0.11f)
            shieldPath.close()

            drawPath(
                path = shieldPath,
                brush = Brush.verticalGradient(
                    colors = listOf(topGradientColor, bottomGradientColor),
                    startY = top,
                    endY = bottom
                )
            )

            // Animasi gambar garis centang putih kiri -> tengah -> kanan atas
            fullCheckPath.reset()
            fullCheckPath.moveTo(left + sw * 0.27f, top + sh * 0.48f)
            fullCheckPath.lineTo(left + sw * 0.44f, top + sh * 0.63f)
            fullCheckPath.lineTo(left + sw * 0.74f, top + sh * 0.35f)

            checkPathMeasure.setPath(fullCheckPath, false)
            partialCheckPath.reset()
            if (checkProgress.value > 0f) {
                checkPathMeasure.getSegment(
                    startDistance = 0f,
                    stopDistance = checkPathMeasure.length * checkProgress.value,
                    destination = partialCheckPath,
                    startWithMoveTo = true
                )
                drawPath(
                    path = partialCheckPath,
                    color = Color.White,
                    style = Stroke(
                        width = 4.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}

private fun openTenantWhatsApp(context: Context, complaint: OwnerComplaintItem) {
    val cleanPhone = complaint.tenantPhone
        .replace("+", "")
        .replace("-", "")
        .replace(" ", "")
        .let { digits -> if (digits.startsWith("0")) "62" + digits.substring(1) else digits }

    if (cleanPhone.length < 9) {
        Toast.makeText(context, "Nomor WhatsApp penghuni tidak tersedia.", Toast.LENGTH_SHORT).show()
        return
    }

    val roomInfo = listOf(complaint.roomName, complaint.kosName)
        .filter { it.isNotBlank() }
        .joinToString(" - ")
    val message = buildString {
        append("Halo ${complaint.tenantName}, kami dari pengelola ")
        append(if (roomInfo.isNotBlank()) roomInfo else "KOSIN")
        append(" menindaklanjuti pengaduan Anda mengenai \"${complaint.title}\".")
    }

    val waIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://wa.me/$cleanPhone?text=${Uri.encode(message)}")
    )
    try {
        context.startActivity(waIntent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aplikasi WhatsApp tidak terpasang di perangkat.", Toast.LENGTH_SHORT).show()
    }
}
