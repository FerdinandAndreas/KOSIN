package com.kosin.app.presentation.owner

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlinx.coroutines.delay

private val PrimaryPurple = Color(0xFF5341CD)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val GreenOnline = Color(0xFF008254)

/**
 * Layar Percakapan Detail / Chat Room Pemilik dengan Penghuni (Figma Image #12)
 * Dilengkapi fitur Pesan Suara (Voice Note / VN) interaktif dan Lampiran File/Foto sungguhan (+)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerChatDetailScreen(
    chatId: String,
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val chatMap by viewModel.chatMessagesMap.collectAsState()
    val conversations by viewModel.chatConversations.collectAsState()
    val featuredProperty by viewModel.featuredProperty.collectAsState()

    val currentChat = remember(chatId, conversations) {
        viewModel.getChatConversation(chatId) ?: ChatConversationItem(
            id = chatId,
            name = "Penghuni Kos",
            roomTag = "-",
            lastMessage = "",
            time = "-",
            phoneNumber = ""
        )
    }

    val messages = chatMap[chatId] ?: emptyList()
    val listState = rememberLazyListState()

    var inputMessageText by remember { mutableStateOf("") }
    var isRecordingVN by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var showAttachmentSheet by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState()

    // State untuk memutar audio/VN
    val playingAudioIds = remember { mutableStateMapOf<String, Boolean>() }

    // Otomatis scroll ke pesan terbawah saat pesan baru bertambah
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Timer penghitung detik saat merekam Voice Note (VN)
    LaunchedEffect(isRecordingVN) {
        if (isRecordingVN) {
            recordingSeconds = 0
            while (isRecordingVN) {
                delay(1000)
                recordingSeconds++
            }
        }
    }

    // Photo Picker untuk fitur lampiran foto (+)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.sendChatMessage(
                chatId = chatId,
                type = MessageType.IMAGE,
                mediaUri = uri
            )
            Toast.makeText(context, "Foto berhasil dikirim ke chat", Toast.LENGTH_SHORT).show()
        }
    }

    // Document Picker untuk fitur lampiran dokumen (+)
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "Dokumen_Kamar.pdf"
            viewModel.sendChatMessage(
                chatId = chatId,
                type = MessageType.DOCUMENT,
                mediaUri = uri,
                mediaName = fileName
            )
            Toast.makeText(context, "Dokumen berhasil dikirim ke chat", Toast.LENGTH_SHORT).show()
        }
    }

    val quickResponses = remember {
        listOf(
            "Silakan survei besok ya",
            "Kamar masih tersedia",
            "Pembayaran sudah kami cek",
            "Tata Tertib Kos 📋"
        )
    }

    // Modal Bottom Sheet untuk Lampiran (+)
    if (showAttachmentSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAttachmentSheet = false },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Kirim Lampiran ke Penghuni",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    // Pilihan 1: Kirim Foto dari Galeri / Kamera
                    AttachmentOptionItem(
                        icon = Icons.Default.Image,
                        iconBg = Color(0xFFE8F8F0),
                        iconTint = Color(0xFF10B981),
                        label = "Foto / Galeri",
                        onClick = {
                            showAttachmentSheet = false
                            photoPickerLauncher.launch("image/*")
                        }
                    )

                    // Pilihan 2: Kirim Dokumen / Berkas
                    AttachmentOptionItem(
                        icon = Icons.Default.Description,
                        iconBg = Color(0xFFF1EBFF),
                        iconTint = PrimaryPurple,
                        label = "Dokumen / PDF",
                        onClick = {
                            showAttachmentSheet = false
                            docPickerLauncher.launch("*/*")
                        }
                    )

                    // Pilihan 3: Bagikan Lokasi Kos
                    AttachmentOptionItem(
                        icon = Icons.Default.LocationOn,
                        iconBg = Color(0xFFFFF0F3),
                        iconTint = Color(0xFFE11D48),
                        label = "Lokasi Kos",
                        onClick = {
                            showAttachmentSheet = false
                            val propTitle = featuredProperty.name.ifBlank { "Kos KOSIN" }
                            val propAddr = featuredProperty.address.ifBlank { "Alamat belum diatur" }
                            viewModel.sendChatMessage(
                                chatId = chatId,
                                text = "Lokasi $propTitle: $propAddr",
                                type = MessageType.LOCATION
                            )
                        }
                    )
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCF8FF))
            .statusBarsPadding()
    ) {
        // 1. Top Bar Detail Chat (Figma Image #12)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Tombol Kembali
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(SoftPurpleBg),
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

            Spacer(modifier = Modifier.width(10.dp))

            // Avatar Penghuni dengan Status Online Hijau
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(2.dp, PrimaryPurple, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(24.dp)
                )

                if (currentChat.isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(GreenOnline)
                            .border(2.dp, Color(0xFFFCF8FF), CircleShape)
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Info Lawan Bicara
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = currentChat.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextDark
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF006641))
                    )
                    Text(
                        text = "Online",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF006641)
                    )
                    Text(
                        text = "•",
                        fontSize = 11.sp,
                        color = Color(0xFFC8C4D7)
                    )
                    Text(
                        text = "${featuredProperty.name.ifBlank { "Properti KOSIN" }} - ${currentChat.roomTag}",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = Color(0xFF474554)
                    )
                }
            }

            // Tombol Telepon & Profil di Sisi Kanan
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(SoftPurpleBg)
                        .clickable {
                            if (currentChat.phoneNumber.isBlank()) {
                                Toast.makeText(context, "Nomor telepon penghuni belum tersedia.", Toast.LENGTH_SHORT).show()
                            } else {
                                try {
                                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${currentChat.phoneNumber}"))
                                    context.startActivity(intent)
                                } catch (_: ActivityNotFoundException) {
                                    Toast.makeText(context, "Aplikasi telepon tidak tersedia di perangkat ini.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Telepon",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple)
                        .clickable {
                            Toast.makeText(context, "Profil Penghuni: ${currentChat.name}", Toast.LENGTH_SHORT).show()
                        },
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

        // 2. Timeline Chat Stream
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            // Separator Tanggal: "Hari ini"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color(0xFFEBE5FF))
                            .padding(horizontal = 14.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "Hari ini",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF474554)
                        )
                    }
                }
            }

            // Pesan-pesan interaktif (Teks, Foto, Dokumen, Voice Note, Lokasi)
            items(messages, key = { it.id }) { msg ->
                val isPlaying = playingAudioIds[msg.id] == true
                if (msg.isOutgoing) {
                    OutgoingChatBubble(
                        message = msg,
                        isPlaying = isPlaying,
                        onTogglePlay = {
                            playingAudioIds[msg.id] = !isPlaying
                        }
                    )
                } else {
                    IncomingChatBubble(
                        message = msg,
                        isPlaying = isPlaying,
                        onTogglePlay = {
                            playingAudioIds[msg.id] = !isPlaying
                        }
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }

        // 3. Quick Response Pill Carousel (Klik untuk langsung mengirim)
        LazyRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(quickResponses, key = { it }) { responseText ->
                val isSelected = responseText.contains("Jadwalkan")
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (isSelected) PrimaryPurple else SoftPurpleBg)
                        .clickable {
                            viewModel.sendChatMessage(chatId = chatId, text = responseText)
                        }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = responseText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (isSelected) Color.White else PrimaryPurple
                    )
                }
            }
        }

        // 4. Panel Input Bar Pesan ATAU Panel Perekaman Pesan Suara (Voice Note)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(elevation = 8.dp, spotColor = Color(0x1F1F1B3A)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFAF8FFFF)),
            shape = RoundedCornerShape(0.dp)
        ) {
            if (isRecordingVN) {
                // PANEL MEREKAM SUARA (VN) AKTIF
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Tombol Batalkan Rekaman (✕)
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFFFECEC))
                            .clickable {
                                isRecordingVN = false
                                Toast.makeText(context, "Rekaman suara dibatalkan", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Batal",
                            tint = Color(0xFFDC2626),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Indikator Durasi & Gelombang Suara (Waveform)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFDC2626))
                        )

                        Text(
                            text = String.format("00:%02d", recordingSeconds),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFDC2626)
                        )

                        VoiceWaveformBar()
                    }

                    // Tombol Kirim Pesan Suara (VN)
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple)
                            .shadow(4.dp, CircleShape, spotColor = PrimaryPurple)
                            .clickable {
                                isRecordingVN = false
                                val durationText = "0:${String.format("%02d", kotlin.math.max(1, recordingSeconds))}"
                                viewModel.sendChatMessage(
                                    chatId = chatId,
                                    type = MessageType.VOICE_NOTE,
                                    voiceDuration = durationText
                                )
                                Toast.makeText(context, "Pesan suara terkirim", Toast.LENGTH_SHORT).show()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Kirim VN",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            } else {
                // PANEL INPUT STANDAR (TEKS + ATTACHMENT + MIC)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Tombol Lampiran (+)
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(SoftPurpleBg)
                            .clickable { showAttachmentSheet = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Lampiran",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    // Input Field Bar Putih Melengkung
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(Color.White)
                            .border(1.dp, Color(0xFFF0EBFD), RoundedCornerShape(22.dp))
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = inputMessageText,
                                onValueChange = { inputMessageText = it },
                                modifier = Modifier.weight(1f),
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.5.sp,
                                    color = TextDark
                                ),
                                decorationBox = { innerTextField ->
                                    if (inputMessageText.isEmpty()) {
                                        Text(
                                            text = "Tulis pesan untuk ${currentChat.name}...",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 13.sp,
                                            color = Color(0xFFC8C4D7)
                                        )
                                    }
                                    innerTextField()
                                }
                            )

                            // Tombol Mikrofon: Menekan ini mengaktifkan Voice Note (VN)
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        isRecordingVN = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = "Rekam Pesan Suara",
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // Tombol Kirim Ungu
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple)
                            .shadow(4.dp, CircleShape, spotColor = PrimaryPurple)
                            .clickable {
                                if (inputMessageText.isNotBlank()) {
                                    viewModel.sendChatMessage(
                                        chatId = chatId,
                                        text = inputMessageText,
                                        type = MessageType.TEXT
                                    )
                                    inputMessageText = ""
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Kirim",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AttachmentOptionItem(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.clickable { onClick() }
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = iconTint,
                modifier = Modifier.size(26.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = TextDark
        )
    }
}

@Composable
private fun VoiceWaveformBar() {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val waveScale by infiniteTransition.animateFloat(
        initialValue = 0.4f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        listOf(14.dp, 24.dp, 18.dp, 28.dp, 16.dp, 22.dp).forEach { baseHeight ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(baseHeight * waveScale)
                    .clip(RoundedCornerShape(2.dp))
                    .background(PrimaryPurple)
            )
        }
    }
}

@Composable
private fun IncomingChatBubble(
    message: MessageBubbleItem,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        // Avatar Inisial
        Box(
            modifier = Modifier
                .padding(top = 4.dp)
                .size(32.dp)
                .clip(CircleShape)
                .background(PrimaryPurple),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = message.senderName.take(1).uppercase(),
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Bubble Putih
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .shadow(elevation = 2.dp, shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp), spotColor = Color(0x14000000)),
            shape = RoundedCornerShape(topStart = 4.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = message.senderName,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )

                    if (message.senderRole != null) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x26008254))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = message.senderRole,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF006641)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Render sesuai tipe pesan
                when (message.messageType) {
                    MessageType.VOICE_NOTE -> {
                        VoiceNoteBubbleContent(
                            duration = message.voiceDuration ?: "0:14",
                            isPlaying = isPlaying,
                            isOutgoing = false,
                            onTogglePlay = onTogglePlay
                        )
                    }
                    MessageType.IMAGE -> {
                        if (message.mediaUri != null) {
                            AsyncImage(
                                model = message.mediaUri,
                                contentDescription = "Foto",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    MessageType.DOCUMENT -> {
                        DocumentBubbleContent(
                            fileName = message.mediaName ?: "Dokumen.pdf",
                            isOutgoing = false
                        )
                    }
                    MessageType.LOCATION -> {
                        LocationBubbleContent(text = message.text, isOutgoing = false)
                    }
                    else -> {
                        Text(
                            text = message.text,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            color = TextDark,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message.time,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 10.5.sp,
                    color = TextMuted,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
private fun OutgoingChatBubble(
    message: MessageBubbleItem,
    isPlaying: Boolean,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.85f)
                .shadow(elevation = 4.dp, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 4.dp, bottomStart = 20.dp), spotColor = PrimaryPurple.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 4.dp, bottomStart = 20.dp),
            colors = CardDefaults.cardColors(containerColor = PrimaryPurple)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                // Render sesuai tipe pesan
                when (message.messageType) {
                    MessageType.VOICE_NOTE -> {
                        VoiceNoteBubbleContent(
                            duration = message.voiceDuration ?: "0:08",
                            isPlaying = isPlaying,
                            isOutgoing = true,
                            onTogglePlay = onTogglePlay
                        )
                    }
                    MessageType.IMAGE -> {
                        if (message.mediaUri != null) {
                            AsyncImage(
                                model = message.mediaUri,
                                contentDescription = "Foto Terkirim",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                    MessageType.DOCUMENT -> {
                        DocumentBubbleContent(
                            fileName = message.mediaName ?: "Dokumen.pdf",
                            isOutgoing = true
                        )
                    }
                    MessageType.LOCATION -> {
                        LocationBubbleContent(text = message.text, isOutgoing = true)
                    }
                    else -> {
                        Text(
                            text = message.text,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 13.5.sp,
                            color = Color.White,
                            lineHeight = 20.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = message.time,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )

                    Icon(
                        imageVector = Icons.Default.DoneAll,
                        contentDescription = "Terkirim",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteBubbleContent(
    duration: String,
    isPlaying: Boolean,
    isOutgoing: Boolean,
    onTogglePlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Tombol Play / Pause bulat
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (isOutgoing) Color.White else PrimaryPurple)
                .clickable { onTogglePlay() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                contentDescription = "Putar Pesan Suara",
                tint = if (isOutgoing) PrimaryPurple else Color.White,
                modifier = Modifier.size(24.dp)
            )
        }

        // Waveform Visualizer
        Column(modifier = Modifier.weight(1f)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.5.dp)
            ) {
                listOf(8, 16, 12, 22, 18, 26, 14, 20, 10, 24, 16, 12, 18, 8, 14, 20).forEach { barH ->
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(barH.dp)
                            .clip(RoundedCornerShape(1.dp))
                            .background(if (isOutgoing) Color.White.copy(alpha = 0.85f) else PrimaryPurple.copy(alpha = 0.85f))
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (isPlaying) "Memutar audio..." else duration,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = if (isOutgoing) Color.White.copy(alpha = 0.9f) else TextMuted
            )
        }
    }
}

@Composable
private fun DocumentBubbleContent(
    fileName: String,
    isOutgoing: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isOutgoing) Color.White.copy(alpha = 0.15f) else Color(0xFFF1EBFF))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = if (isOutgoing) Color.White else PrimaryPurple,
            modifier = Modifier.size(30.dp)
        )
        Column {
            Text(
                text = fileName,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = if (isOutgoing) Color.White else TextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Dokumen PDF • 1.2 MB",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 10.5.sp,
                color = if (isOutgoing) Color.White.copy(alpha = 0.8f) else TextMuted
            )
        }
    }
}

@Composable
private fun LocationBubbleContent(
    text: String,
    isOutgoing: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (isOutgoing) Color.White.copy(alpha = 0.15f) else Color(0xFFFFF0F3))
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = Icons.Default.LocationOn,
            contentDescription = null,
            tint = if (isOutgoing) Color.White else Color(0xFFE11D48),
            modifier = Modifier.size(24.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.5.sp,
            color = if (isOutgoing) Color.White else TextDark,
            lineHeight = 17.sp
        )
    }
}
