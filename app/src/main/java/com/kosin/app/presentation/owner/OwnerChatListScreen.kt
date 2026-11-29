package com.kosin.app.presentation.owner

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MarkChatUnread
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.R
import com.kosin.app.core.theme.PlusJakartaSansFamily

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFEDE8FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Daftar Pesan / Obrolan Pemilik Kos (Figma Image #11)
 * Dilengkapi dengan filter pop-up interaktif (Semua, Belum Dibaca, Sudah Dibaca, Pengaduan)
 * dan kontak penghuni kos untuk tombol "Chat Penghuni".
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerChatListScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onNavigateToChatDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val conversations by viewModel.chatConversations.collectAsState()
    val chatMessagesMap by viewModel.chatMessagesMap.collectAsState()
    val allContacts = viewModel.allTenantContacts

    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableStateOf("Semua") }

    // State untuk BottomSheet Filter & BottomSheet Chat Penghuni
    var showFilterSheet by remember { mutableStateOf(false) }
    var showContactSheet by remember { mutableStateOf(false) }
    var contactSearchQuery by remember { mutableStateOf("") }

    val filterSheetState = rememberModalBottomSheetState()
    val contactSheetState = rememberModalBottomSheetState()

    val unreadCountTotal = conversations.count { it.unreadCount > 0 }
    val readCountTotal = conversations.count { it.unreadCount == 0 }
    val complaintCountTotal = conversations.count {
        it.id in listOf("iqbal", "cs") ||
        it.lastMessage.contains("lampu", ignoreCase = true) ||
        it.lastMessage.contains("mati", ignoreCase = true) ||
        it.lastMessage.contains("rusak", ignoreCase = true) ||
        it.roomTag.contains("Pengaduan", ignoreCase = true)
    }

    val cleanQuery = searchQuery.trim().lowercase()
    val queryDigits = cleanQuery.filter { it.isDigit() }

    val filteredConversations = conversations.filter { conv ->
        val matchesTab = when (selectedFilterTab) {
            "Belum Dibaca" -> conv.unreadCount > 0
            "Sudah Dibaca" -> conv.unreadCount == 0
            "Pengaduan" -> conv.id in listOf("iqbal", "cs") ||
                    conv.lastMessage.contains("lampu", ignoreCase = true) ||
                    conv.lastMessage.contains("mati", ignoreCase = true) ||
                    conv.lastMessage.contains("rusak", ignoreCase = true) ||
                    conv.roomTag.contains("Pengaduan", ignoreCase = true)
            else -> true
        }

        if (!matchesTab) return@filter false

        if (cleanQuery.isEmpty()) return@filter true

        val nameMatches = conv.name.lowercase().contains(cleanQuery)
        val roomMatches = conv.roomTag.lowercase().contains(cleanQuery) ||
                (queryDigits.isNotEmpty() && conv.roomTag.filter { it.isDigit() }.contains(queryDigits))
        val phoneMatches = conv.phoneNumber.filter { it.isDigit() }.contains(queryDigits.ifEmpty { cleanQuery })
        val lastMsgMatches = conv.lastMessage.lowercase().contains(cleanQuery)

        // Cari juga di seluruh isi riwayat pesan dalam percakapan tersebut
        val historyMatches = chatMessagesMap[conv.id]?.any { msg ->
            msg.text.lowercase().contains(cleanQuery)
        } ?: false

        nameMatches || roomMatches || phoneMatches || lastMsgMatches || historyMatches
    }

    // Kontak penghuni lainnya yang cocok dengan pencarian dan belum ada di riwayat chat aktif
    val matchingExtraContacts = remember(cleanQuery, allContacts, conversations) {
        if (cleanQuery.isEmpty()) {
            emptyList()
        } else {
            val existingChatIds = conversations.map { it.id }.toSet()
            allContacts.filter { contact ->
                contact.id !in existingChatIds && (
                    contact.name.lowercase().contains(cleanQuery) ||
                    contact.roomTag.lowercase().contains(cleanQuery) ||
                    (queryDigits.isNotEmpty() && contact.roomTag.filter { it.isDigit() }.contains(queryDigits)) ||
                    contact.phoneNumber.filter { it.isDigit() }.contains(queryDigits.ifEmpty { cleanQuery })
                )
            }
        }
    }

    // Filter daftar kontak penghuni di bottom sheet (berdasarkan nama, nomor kamar, atau nomor telepon/WA)
    val filteredContacts = remember(contactSearchQuery, allContacts) {
        val query = contactSearchQuery.trim().lowercase()
        if (query.isEmpty()) {
            allContacts
        } else {
            val queryDigits = query.filter { it.isDigit() }
            allContacts.filter { contact ->
                val nameMatches = contact.name.lowercase().contains(query)
                val roomMatches = contact.roomTag.lowercase().contains(query) ||
                        (queryDigits.isNotEmpty() && contact.roomTag.filter { it.isDigit() }.contains(queryDigits))
                val phoneMatches = contact.phoneNumber.filter { it.isDigit() }.contains(queryDigits.ifEmpty { query })

                nameMatches || roomMatches || phoneMatches
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // 1. Top Bar: Kembali + Judul "Pesan"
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

                    Spacer(modifier = Modifier.weight(1f))

                    Text(
                        text = "Pesan",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    Spacer(modifier = Modifier.size(40.dp))
                }
            }

            // 2. Search Bar + Tombol Pop-up Filter (Sebelah Kanan)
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
                                        text = "Cari pesan, nama penghuni, atau kamar...",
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

                    // Tombol Icon Pop-up Filter (Berwarna ungu jika ada filter aktif selain Semua)
                    val isFilterActive = selectedFilterTab != "Semua"
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (isFilterActive) PrimaryPurple else Color.White)
                            .border(
                                width = 1.dp,
                                color = if (isFilterActive) PrimaryPurple else Color(0xFFF0EBFD),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable {
                                showFilterSheet = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filter Pesan",
                            tint = if (isFilterActive) Color.White else PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // 3. Filter Chips Horizontal (Semua, Belum Dibaca, Sudah Dibaca, Pengaduan)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChipTab(
                        label = "Semua (${conversations.size})",
                        isSelected = selectedFilterTab == "Semua",
                        onClick = { selectedFilterTab = "Semua" }
                    )
                    FilterChipTab(
                        label = "Belum Dibaca ($unreadCountTotal)",
                        isSelected = selectedFilterTab == "Belum Dibaca",
                        onClick = { selectedFilterTab = "Belum Dibaca" }
                    )
                    FilterChipTab(
                        label = "Sudah Dibaca ($readCountTotal)",
                        isSelected = selectedFilterTab == "Sudah Dibaca",
                        onClick = { selectedFilterTab = "Sudah Dibaca" }
                    )
                    FilterChipTab(
                        label = "Pengaduan ($complaintCountTotal)",
                        isSelected = selectedFilterTab == "Pengaduan",
                        onClick = { selectedFilterTab = "Pengaduan" }
                    )
                }
            }

            // 4. Section Header: Pesan Terbaru / Hasil Pencarian
            item {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (cleanQuery.isEmpty()) "Pesan Terbaru (${filteredConversations.size})" else "Hasil Pencarian (${filteredConversations.size})",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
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
                    } else {
                        Text(
                            text = "Diperbarui otomatis",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }

            // 5. Daftar Item Percakapan
            if (filteredConversations.isEmpty() && matchingExtraContacts.isEmpty()) {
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
                        Text(
                            text = if (cleanQuery.isEmpty()) "Tidak ada pesan" else "Tidak ada pesan ditemukan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (cleanQuery.isEmpty()) "Belum ada riwayat pesan dalam kategori ini." else "Tidak ada pesan, penghuni, atau kamar yang cocok dengan '$searchQuery'",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            color = TextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                items(filteredConversations, key = { it.id }) { item ->
                    ConversationCardItem(
                        item = item,
                        onClick = {
                            viewModel.markChatAsRead(item.id)
                            onNavigateToChatDetail(item.id)
                        }
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // 5b. Kontak Penghuni Terkait yang Belum Ada Chat (Muncul saat Pencarian)
            if (matchingExtraContacts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Kontak Penghuni Terkait (${matchingExtraContacts.size})",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        modifier = Modifier.padding(horizontal = 20.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                items(matchingExtraContacts, key = { it.id }) { contact ->
                    Box(modifier = Modifier.padding(horizontal = 20.dp)) {
                        TenantContactRowItem(
                            contact = contact,
                            onClick = {
                                val chatId = viewModel.startOrGetChat(contact)
                                onNavigateToChatDetail(chatId)
                            }
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            // 6. Banner Keamanan Privasi Percakapan (Figma Image #11)
            item {
                Spacer(modifier = Modifier.height(14.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, Color(0xFFEDE8FF), RoundedCornerShape(18.dp)),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF6F3FF))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFEDE7FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Privasi Percakapan Terjaga",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Semua riwayat pengaduan dan komunikasi penghuni tercatat resmi demi kenyamanan pengelolaan kos.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.5.sp,
                                color = TextMuted,
                                lineHeight = 17.sp
                            )
                        }
                    }
                }
            }
        }

        // 7. Floating Action Button: "Chat Penghuni" (Membuka Kontak Penghuni Kos)
        FloatingActionButton(
            onClick = {
                contactSearchQuery = ""
                showContactSheet = true
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 24.dp)
                .height(48.dp),
            shape = RoundedCornerShape(24.dp),
            containerColor = PrimaryPurple,
            contentColor = Color.White
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "WhatsApp Penghuni",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    // ==========================================
    // POP-UP 1: MODAL BOTTOM SHEET FILTER PESAN
    // ==========================================
    if (showFilterSheet) {
        ModalBottomSheet(
            onDismissRequest = { showFilterSheet = false },
            sheetState = filterSheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 32.dp)
            ) {
                // Header Pop-up
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Filter Percakapan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pilih kategori status pesan yang ingin ditampilkan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    IconButton(
                        onClick = { showFilterSheet = false },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF4F2FA))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = Color(0xFFF1EBFF), thickness = 1.dp)
                Spacer(modifier = Modifier.height(14.dp))

                // 4 Opsi Filter Lengkap Sesuai Permintaan
                FilterOptionRow(
                    title = "Semua Pesan",
                    description = "Tampilkan seluruh riwayat percakapan masuk",
                    count = conversations.size,
                    isSelected = selectedFilterTab == "Semua",
                    icon = Icons.AutoMirrored.Filled.Chat,
                    onClick = {
                        selectedFilterTab = "Semua"
                        showFilterSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterOptionRow(
                    title = "Belum Dibaca",
                    description = "Percakapan dengan pesan baru yang belum Anda buka",
                    count = unreadCountTotal,
                    isSelected = selectedFilterTab == "Belum Dibaca",
                    icon = Icons.Default.MarkChatUnread,
                    highlightColor = Color(0xFFEF4444),
                    onClick = {
                        selectedFilterTab = "Belum Dibaca"
                        showFilterSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterOptionRow(
                    title = "Sudah Dibaca",
                    description = "Percakapan yang telah selesai dibaca dan direspons",
                    count = readCountTotal,
                    isSelected = selectedFilterTab == "Sudah Dibaca",
                    icon = Icons.Default.DoneAll,
                    onClick = {
                        selectedFilterTab = "Sudah Dibaca"
                        showFilterSheet = false
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                FilterOptionRow(
                    title = "Pengaduan & Kendala",
                    description = "Laporan fasilitas kamar rusak, lampu mati, atau keluhan",
                    count = complaintCountTotal,
                    isSelected = selectedFilterTab == "Pengaduan",
                    icon = Icons.Default.ReportProblem,
                    highlightColor = Color(0xFFF59E0B),
                    onClick = {
                        selectedFilterTab = "Pengaduan"
                        showFilterSheet = false
                    }
                )
            }
        }
    }

    // ==========================================
    // POP-UP 2: MODAL BOTTOM SHEET "CHAT PENGHUNI"
    // (Daftar Kontak Penghuni Kos)
    // ==========================================
    if (showContactSheet) {
        ModalBottomSheet(
            onDismissRequest = { showContactSheet = false },
            sheetState = contactSheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 28.dp)
            ) {
                // Header Pop-up
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Hubungi Penghuni Kos",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Pilih penghuni kos untuk membuka atau memulai chat",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }

                    IconButton(
                        onClick = { showContactSheet = false },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF4F2FA))
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Search Bar Kontak Penghuni (Dapat mencari berdasarkan Nama, Nomor Kamar, atau Nomor HP)
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(24.dp)),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF9F8FD)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(18.dp)
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (contactSearchQuery.isEmpty()) {
                                Text(
                                    text = "Cari nama, kamar (02), atau nomor WA...",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = contactSearchQuery,
                                onValueChange = { contactSearchQuery = it },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                textStyle = TextStyle(
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = TextDark
                                ),
                                cursorBrush = SolidColor(PrimaryPurple),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
                            )
                        }
                        if (contactSearchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus",
                                tint = TextMuted,
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .clickable { contactSearchQuery = "" }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "DAFTAR PENGHUNI KOS",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextMuted,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        text = "${filteredContacts.size} kontak",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryPurple
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Daftar Kontak Penghuni
                if (filteredContacts.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(SoftPurpleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Penghuni tidak ditemukan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Tidak ada kontak dengan nama atau nomor '$contactSearchQuery'",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(340.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredContacts, key = { it.id }) { contact ->
                            TenantContactRowItem(
                                contact = contact,
                                onClick = {
                                    val chatId = viewModel.startOrGetChat(contact)
                                    showContactSheet = false
                                    onNavigateToChatDetail(chatId)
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
private fun FilterOptionRow(
    title: String,
    description: String,
    count: Int,
    isSelected: Boolean,
    icon: ImageVector,
    highlightColor: Color = PrimaryPurple,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) PrimaryPurple else Color(0xFFEDE8FF),
                shape = RoundedCornerShape(16.dp)
            ),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) Color(0xFFF7F4FF) else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) PrimaryPurple else Color(0xFFF1EBFF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (isSelected) Color.White else highlightColor,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isSelected) PrimaryPurple else TextDark
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) PrimaryPurple.copy(alpha = 0.15f) else Color(0xFFF1EBFF))
                            .padding(horizontal = 7.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = count.toString(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(PrimaryPurple),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Terpilih",
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TenantContactRowItem(
    contact: OwnerTenantContactItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(1.dp, Color(0xFFF0EBFD), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar Initial / Icon
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (contact.isOfficial) Color(0xFFEDE8FF) else Color(0xFFF1EBFF))
                    .border(1.dp, PrimaryPurple.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                if (contact.isOfficial) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Text(
                        text = contact.name.take(1).uppercase(),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }

            // Info Kontak Penghuni
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = contact.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (contact.isOfficial) Color(0xFFEDE7FF) else SoftPurpleBg)
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    ) {
                        Text(
                            text = contact.roomTag,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = contact.phoneNumber,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = TextMuted
                    )
                }
            }

            // Tombol WhatsApp Hijau
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDCFCE7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                    contentDescription = "WhatsApp Penghuni",
                    tint = Color(0xFF16A34A),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun FilterChipTab(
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
            .padding(horizontal = 14.dp, vertical = 8.dp)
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
private fun ConversationCardItem(
    item: ChatConversationItem,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar dengan status online hijau
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(if (item.isOfficial) Color(0xFFEDE8FF) else Color(0xFFF1EBFF))
                    .border(1.5.dp, if (item.isOfficial) PrimaryPurple else Color(0xFF5B3CEE), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isOfficial) Icons.Default.VerifiedUser else Icons.Default.Person,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(24.dp)
                )

                if (item.isOnline) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(12.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF10B981))
                            .border(2.dp, Color.White, CircleShape)
                    )
                }
            }

            // Konten Tengah: Nama + Tag Kamar + Pesan Terakhir
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (item.isOfficial) Color(0xFFEDE7FF) else SoftPurpleBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = item.roomTag,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryPurple
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = item.lastMessage,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Sisi Kanan: Waktu & Badge Belum Dibaca
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = item.time,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    color = if (item.unreadCount > 0) PrimaryPurple else TextMuted,
                    fontWeight = if (item.unreadCount > 0) FontWeight.Bold else FontWeight.Normal
                )

                if (item.unreadCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(PrimaryPurple),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.unreadCount.toString(),
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}
