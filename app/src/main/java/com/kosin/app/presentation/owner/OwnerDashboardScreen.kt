package com.kosin.app.presentation.owner

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.R
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.CurrencyUtils
import com.kosin.app.data.remote.dto.KosUiModel

private val PrimaryPurple = Color(0xFF6C5CE7)
private val DarkPurple = Color(0xFF8B7BFF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)
private val SoftPurpleBg = Color(0xFFF1EBFF)

enum class OwnerSearchTab(val title: String) {
    ALL("Semua"),
    TENANTS("Penyewa"),
    PROPERTIES("Properti"),
    ROOMS("Kamar")
}

data class OwnerTenantSearchItem(
    val id: String,
    val name: String,
    val roomInfo: String,
    val status: String,
    val amountIdr: Int,
    val dueDate: String,
    val chatId: String? = null,
    val avatarUrl: String? = null
)

/**
 * Layar Dashboard Pemilik Kos
 */
@Composable
fun OwnerDashboardScreen(
    viewModel: OwnerViewModel,
    onSwitchToSeekerMode: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToChat: () -> Unit = {},
    onNavigateToProperties: () -> Unit = {},
    onNavigateToRooms: () -> Unit = {},
    onNavigateToAddRoom: () -> Unit = {},
    onNavigateToAddProperty: () -> Unit = {},
    onNavigateToInvoices: () -> Unit = {},
    onNavigateToComplaints: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    BackHandler {
        activity?.finish()
    }
    val registrationData by viewModel.registrationData.collectAsState()
    val currentProfile by viewModel.currentProfile.collectAsState()

    val totalProperties by viewModel.totalProperties.collectAsState()
    val availableRooms by viewModel.availableRooms.collectAsState()
    val occupiedRooms by viewModel.occupiedRooms.collectAsState()
    val overdueInvoices by viewModel.overdueInvoices.collectAsState()
    val featuredKos by viewModel.featuredProperty.collectAsState()
    val ownerProperties by viewModel.ownerProperties.collectAsState()
    val roomsList by viewModel.roomsList.collectAsState()
    val invoicesList by viewModel.invoicesList.collectAsState()
    val complaintsList by viewModel.complaintsList.collectAsState()
    val chatConversations by viewModel.chatConversations.collectAsState()
    val activities by viewModel.activities.collectAsState()

    val recentActivitySummaries = remember(invoicesList, complaintsList, roomsList, activities) {
        buildList {
            invoicesList
                .filter { it.status.equals("Menunggu", ignoreCase = true) }
                .take(2)
                .forEach { inv ->
                    add(
                        OwnerActivityItem(
                            title = "Verifikasi: ${inv.tenantName}",
                            time = "${inv.period} • Menunggu",
                            type = ActivityType.APPLICATION_APPROVED
                        ) to onNavigateToInvoices
                    )
                }

            complaintsList
                .filter { it.status != ComplaintStatus.SELESAI }
                .take(2)
                .forEach { comp ->
                    add(
                        OwnerActivityItem(
                            title = "Aduan: ${comp.title}",
                            time = "${comp.roomName.ifBlank { "Kamar" }} • ${comp.status.label}",
                            type = ActivityType.APPLICATION_APPROVED
                        ) to onNavigateToComplaints
                    )
                }

            invoicesList
                .filter { it.status.equals("Belum dibayar", ignoreCase = true) }
                .take(1)
                .forEach { inv ->
                    add(
                        OwnerActivityItem(
                            title = "Tagihan: ${inv.tenantName}",
                            time = "${inv.period} • Belum dibayar",
                            type = ActivityType.APPLICATION_APPROVED
                        ) to onNavigateToInvoices
                    )
                }

            invoicesList
                .filter { it.status.equals("Lunas", ignoreCase = true) }
                .take(1)
                .forEach { inv ->
                    add(
                        OwnerActivityItem(
                            title = "Lunas: ${inv.tenantName}",
                            time = "${inv.period} • Terverifikasi",
                            type = ActivityType.PAYMENT_RECEIVED
                        ) to onNavigateToInvoices
                    )
                }

            activities.take(2).forEach { act ->
                add(act to onNavigateToRooms)
            }

            if (roomsList.isNotEmpty()) {
                val occ = roomsList.count { com.kosin.app.core.util.RoomStatusUtils.isOccupied(it.status) }
                val avail = roomsList.count { com.kosin.app.core.util.RoomStatusUtils.isAvailable(it.status) }
                add(
                    OwnerActivityItem(
                        title = "$occ/${roomsList.size} kamar terisi",
                        time = "$avail kamar tersedia",
                        type = ActivityType.ROOM_ADDED
                    ) to onNavigateToRooms
                )
            }
        }.take(3)
    }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        viewModel.refreshOwnerInvoices()
        viewModel.refreshOwnerContacts()
    }

    // State pencarian
    var searchQuery by remember { mutableStateOf("") }
    var selectedSearchTab by remember { mutableStateOf(OwnerSearchTab.ALL) }

    // Kumpulan data seluruh penyewa dari invoice, kamar terisi, & percakapan chat
    val allTenants = remember(invoicesList, roomsList, chatConversations) {
        val list = invoicesList.map { inv ->
            OwnerTenantSearchItem(
                id = inv.id,
                name = inv.tenantName,
                roomInfo = inv.roomInfo,
                status = inv.status,
                amountIdr = inv.amountIdr,
                dueDate = inv.dueDate,
                chatId = inv.chatId,
                avatarUrl = viewModel.resolveTenantAvatar(
                    directAvatarUrl = inv.tenantAvatarUrl,
                    tenantUid = inv.tenantUid,
                    roomId = inv.roomId,
                    tenantName = inv.tenantName,
                    rooms = roomsList
                )
            )
        }.toMutableList()
        roomsList.forEach { room ->
            val occupied = com.kosin.app.core.util.RoomStatusUtils.isOccupied(room.status)
            val tenantName = room.tenantName?.trim().orEmpty()
            if (occupied && tenantName.isNotEmpty() && list.none {
                    it.name.equals(tenantName, ignoreCase = true)
                }
            ) {
                list.add(
                    OwnerTenantSearchItem(
                        id = room.id,
                        name = tenantName,
                        roomInfo = room.name,
                        status = "Aktif",
                        amountIdr = room.priceMonthlyIdr,
                        dueDate = "-",
                        avatarUrl = room.tenantAvatarUrl
                    )
                )
            }
        }

        chatConversations.filter { !it.isOfficial }.forEach { chat ->
            if (list.none { it.name.contains(chat.name, ignoreCase = true) || chat.name.contains(it.name, ignoreCase = true) }) {
                val fallbackPropName = featuredKos.name.ifBlank { ownerProperties.firstOrNull()?.name.orEmpty() }.ifBlank { "Properti Kos" }
                list.add(
                    OwnerTenantSearchItem(
                        id = "chat-${chat.id}",
                        name = chat.name,
                        roomInfo = "$fallbackPropName - ${chat.roomTag}",
                        status = "Sewa Aktif",
                        amountIdr = featuredKos.priceIdr,
                        dueDate = "-",
                        chatId = chat.id
                    )
                )
            }
        }
        list
    }

    val trimmedQuery = searchQuery.trim()

    // Filter pencarian berdasarkan nama penyewa, nama properti, dan nama kamar
    val matchingTenants = remember(trimmedQuery, allTenants) {
        if (trimmedQuery.isEmpty()) emptyList()
        else allTenants.filter {
            it.name.contains(trimmedQuery, ignoreCase = true) ||
            it.roomInfo.contains(trimmedQuery, ignoreCase = true) ||
            it.status.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val matchingProperties = remember(trimmedQuery, ownerProperties) {
        if (trimmedQuery.isEmpty()) emptyList()
        else ownerProperties.filter {
            it.name.contains(trimmedQuery, ignoreCase = true) ||
            it.address.contains(trimmedQuery, ignoreCase = true) ||
            it.propertyType.contains(trimmedQuery, ignoreCase = true) ||
            it.district.contains(trimmedQuery, ignoreCase = true)
        }
    }

    val matchingRooms = remember(trimmedQuery, roomsList) {
        if (trimmedQuery.isEmpty()) emptyList()
        else roomsList.filter {
            it.name.contains(trimmedQuery, ignoreCase = true) ||
            it.status.contains(trimmedQuery, ignoreCase = true) ||
            it.facilities.any { fac -> fac.contains(trimmedQuery, ignoreCase = true) }
        }
    }

    val totalResults = matchingTenants.size + matchingProperties.size + matchingRooms.size

    // Nama pemilik dari profil / pendaftaran
    val displayName = currentProfile?.fullName?.ifBlank { registrationData.fullName }
        ?: registrationData.fullName

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD)),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Header Ungu Gradien + Baris Profil & Tombol Aksi (Dengan Rounded Bottom Sesuai Gambar Figma)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(DarkPurple, PrimaryPurple)
                        )
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 16.dp, bottom = 44.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Sisi Kiri: Avatar Putih Bersih + Teks Selamat Datang + Chip Pemilik Kos
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(2.dp, Color.White, CircleShape)
                                .clickable { onNavigateToProfile() },
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentProfile?.avatarUrl.isNullOrBlank()) {
                                AsyncImage(
                                    model = currentProfile?.avatarUrl,
                                    contentDescription = displayName,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = PrimaryPurple.copy(alpha = 0.5f),
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Column {
                            Text(
                                text = "Selamat datang,",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Normal,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Text(
                                text = displayName,
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "Pemilik Kos",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryPurple
                                )
                            }
                        }
                    }

                    // Sisi Kanan: 3 Tombol Bulat Putih (Switch Mode, Chat, Profile)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeaderCircleButton(
                            icon = Icons.Default.SwapHoriz,
                            contentDescription = "Beralih ke Mode Pencari Kos",
                            onClick = onSwitchToSeekerMode
                        )
                        HeaderCircleButton(
                            painterRes = R.drawable.ic_whatsapp,
                            iconTint = Color(0xFF16A34A),
                            contentDescription = "WhatsApp Penghuni",
                            onClick = onNavigateToChat
                        )
                        HeaderCircleButton(
                            icon = Icons.Default.Person,
                            contentDescription = "Profil",
                            onClick = onNavigateToProfile
                        )
                    }
                }
            }
        }

        // 2. Floating Search Bar Interaktif (Menimpa Header Ungu, Rounded 26dp, Border Halus)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .offset(y = (-24).dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(
                            elevation = 6.dp,
                            shape = RoundedCornerShape(26.dp),
                            spotColor = Color(0x221B1736)
                        )
                        .border(1.5.dp, Color(0xFFC4B5FD), RoundedCornerShape(26.dp)),
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Cari",
                            tint = PrimaryPurple,
                            modifier = Modifier.size(22.dp)
                        )

                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari kamar, penghuni, atau properti...",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Normal,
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
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .clickable { searchQuery = "" }
                            )
                        }
                    }
                }
            }
        }

        // TAMPILKAN HASIL PENCARIAN JIKA USER MENGETIK PADA SEARCH BAR
        if (trimmedQuery.isNotEmpty()) {
            item {
                OwnerSearchResultsView(
                    query = trimmedQuery,
                    totalResults = totalResults,
                    selectedTab = selectedSearchTab,
                    onSelectTab = { selectedSearchTab = it },
                    matchingTenants = matchingTenants,
                    matchingProperties = matchingProperties,
                    matchingRooms = matchingRooms,
                    onNavigateToProperties = onNavigateToProperties,
                    onNavigateToRooms = onNavigateToRooms,
                    onNavigateToInvoices = onNavigateToInvoices,
                    onNavigateToChat = onNavigateToChat,
                    onClearQuery = { searchQuery = "" }
                )
            }
        } else {
            // TAMPILAN DASHBOARD REGULER SESUAI GAMBAR FIGMA SAAT TIDAK SEDANG MENCARI
            // 3. 4 Stat Cards (Grid 2x2 Seimbang Sempurna Sesuai Figma)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .offset(y = (-10).dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val effectiveTotalProps = totalProperties.coerceAtLeast(ownerProperties.size)
                    val effectiveAvailRooms = availableRooms
                    val effectiveOccRooms = occupiedRooms

                    // Baris 1: Total Properti (Kos Dimiliki) & Total Properti (Siap Dihuni)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardStatCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Total Properti",
                            count = effectiveTotalProps.toString(),
                            subtitle = "Kos dimiliki",
                            assetName = "iconkosdimiliki.png"
                        )

                        DashboardStatCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Kamar Tersedia",
                            count = effectiveAvailRooms.toString(),
                            subtitle = "Siap dihuni",
                            assetName = "iconsiaphuni.png"
                        )
                    }

                    // Baris 2: Kamar Terisi & Tunggakan Bayar (Tinggi & Lebar Sama Persis)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        DashboardStatCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Kamar Terisi",
                            count = effectiveOccRooms.toString(),
                            subtitle = "Sedang dihuni",
                            assetName = "iconterisi.png"
                        )

                        DashboardStatCard(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            title = "Tunggakan Bayar",
                            count = overdueInvoices.toString(),
                            subtitle = "Perlu tindakan",
                            assetName = "icontunggakanbayar.png"
                        )
                    }
                }
            }

            // 4. Section: Akses Cepat (4 Kartu Aksi Bergambar Webp)
            item {
                Spacer(modifier = Modifier.height(10.dp))
                SectionHeader(title = "Akses Cepat")
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    QuickActionCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = "Kelola\nProperti",
                        assetName = "kelolaproperti.webp",
                        onClick = onNavigateToProperties
                    )
                    QuickActionCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = "Kelola\nKamar",
                        assetName = "kelola kamar.webp",
                        onClick = onNavigateToRooms
                    )
                    QuickActionCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = "Kelola\nTagihan",
                        assetName = "kelolatagihan.webp",
                        onClick = onNavigateToInvoices
                    )
                    QuickActionCard(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        title = "Pengaduan",
                        assetName = "icondiframepengaduan.png",
                        onClick = onNavigateToComplaints
                    )
                }
            }

            // 5. Section: Properti Saya + Kartu Kos
            item {
                Spacer(modifier = Modifier.height(20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(PrimaryPurple)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Properti Saya",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                    }

                    Text(
                        text = "Lihat semua",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple,
                        modifier = Modifier.clickable { onNavigateToProperties() }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (ownerProperties.isEmpty() || featuredKos.name.isBlank()) {
                    // Card ketika pemilik kos belum mendaftarkan properti
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp, horizontal = 20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFEDE8FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Apartment,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = "Belum Ada Kos Terdaftar",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Daftarkan kos Anda untuk mulai mengelola kamar dan tagihan penyewa.",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onNavigateToAddProperty,
                                shape = RoundedCornerShape(19.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Text(
                                    text = "Tambah Kos Baru",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                } else {
                    // Kartu Properti Kos Sesuai Figma Image #7
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                // Foto Kos dengan Badge Tipe Kos
                                Box(
                                    modifier = Modifier
                                        .size(width = 115.dp, height = 110.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                ) {
                                    AsyncImage(
                                        model = ImageRequest.Builder(context)
                                            .data(featuredKos.imageUrl.ifBlank { "file:///android_asset/kos_omah_arunika.png" })
                                            .crossfade(true)
                                            .build(),
                                        contentDescription = featuredKos.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    // Chip Tipe (Kos Putra / Kos Putri / Kos Campur)
                                    val badgeText = when {
                                        featuredKos.propertyType.equals("putra", ignoreCase = true) || featuredKos.name.contains("Putra", ignoreCase = true) -> "Kos Putra"
                                        featuredKos.propertyType.equals("putri", ignoreCase = true) || featuredKos.name.contains("Putri", ignoreCase = true) -> "Kos Putri"
                                        featuredKos.propertyType.equals("campur", ignoreCase = true) -> "Kos Campur"
                                        else -> "Kos ${featuredKos.propertyType.replaceFirstChar { it.uppercase() }}"
                                    }
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(8.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.White.copy(alpha = 0.95f))
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryPurple
                                        )
                                    }
                                }

                                // Detail Info Kos
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(110.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = featuredKos.name,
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
                                                text = featuredKos.address.ifBlank { "Kota Madiun" },
                                                fontFamily = PlusJakartaSansFamily,
                                                fontSize = 11.5.sp,
                                                color = TextMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    val displayTotalRooms = featuredKos.totalRooms
                                    val displayAvailRooms = featuredKos.availableRooms
                                    val displayOccupiedRooms = viewModel.getOccupiedCountForProperty(featuredKos)

                                    // Baris 3 Stat Kamar (Total | Tersedia | Terisi) Sesuai Daftar Kamar Riil
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        RoomStatItem(value = displayTotalRooms.toString(), label = "Total Kamar")
                                        VerticalDivider(modifier = Modifier.height(20.dp), color = Color(0xFFE4DCFF))
                                        RoomStatItem(value = displayAvailRooms.toString(), label = "Tersedia")
                                        VerticalDivider(modifier = Modifier.height(20.dp), color = Color(0xFFE4DCFF))
                                        RoomStatItem(value = displayOccupiedRooms.toString(), label = "Terisi")
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Tombol Kelola
                            Button(
                                onClick = onNavigateToRooms,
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
                        }
                    }
                }
            }

            // 6. Section Bawah: Tagihan & Pembayaran + Aktivitas Terbaru (2 Kolom)
            item {
                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(IntrinsicSize.Max),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card Kiri: Tagihan & Pembayaran
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "Tagihan & Pembayaran",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(Color(0xFFEDE8FF)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ReceiptLong,
                                            contentDescription = null,
                                            tint = PrimaryPurple,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }

                                    Column {
                                        Text(
                                            text = overdueInvoices.toString(),
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = TextDark
                                        )
                                        Text(
                                            text = "Tagihan belum lunas",
                                            fontFamily = PlusJakartaSansFamily,
                                            fontSize = 10.5.sp,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            Button(
                                onClick = onNavigateToInvoices,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(36.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                            ) {
                                Text(
                                    text = "Lihat Detail",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Card Kanan: Aktivitas Terbaru
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "Aktivitas Terbaru",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            if (recentActivitySummaries.isEmpty()) {
                                Text(
                                    text = "Belum ada aktivitas terbaru.",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    color = TextMuted,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                recentActivitySummaries.forEach { (activity, onRowClick) ->
                                    ActivityRowItem(
                                        item = activity,
                                        onClick = onRowClick
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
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
private fun OwnerSearchResultsView(
    query: String,
    totalResults: Int,
    selectedTab: OwnerSearchTab,
    onSelectTab: (OwnerSearchTab) -> Unit,
    matchingTenants: List<OwnerTenantSearchItem>,
    matchingProperties: List<KosUiModel>,
    matchingRooms: List<OwnerRoomItem>,
    onNavigateToProperties: () -> Unit,
    onNavigateToRooms: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToChat: () -> Unit,
    onClearQuery: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .offset(y = (-10).dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Baris Header: Judul Hasil Pencarian & Badge Total Ditemukan
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(18.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(PrimaryPurple)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Hasil Pencarian",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFEDE8FF))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$totalResults ditemukan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )
            }
        }

        // Tab Filter Kategori (Semua, Penyewa, Properti, Kamar)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SearchFilterChip(
                label = "Semua ($totalResults)",
                isSelected = selectedTab == OwnerSearchTab.ALL,
                onClick = { onSelectTab(OwnerSearchTab.ALL) }
            )
            SearchFilterChip(
                label = "Penyewa (${matchingTenants.size})",
                isSelected = selectedTab == OwnerSearchTab.TENANTS,
                onClick = { onSelectTab(OwnerSearchTab.TENANTS) }
            )
            SearchFilterChip(
                label = "Properti (${matchingProperties.size})",
                isSelected = selectedTab == OwnerSearchTab.PROPERTIES,
                onClick = { onSelectTab(OwnerSearchTab.PROPERTIES) }
            )
            SearchFilterChip(
                label = "Kamar (${matchingRooms.size})",
                isSelected = selectedTab == OwnerSearchTab.ROOMS,
                onClick = { onSelectTab(OwnerSearchTab.ROOMS) }
            )
        }

        if (totalResults == 0) {
            // Tampilan Kosong / Tidak Ada Hasil
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, BorderCard, RoundedCornerShape(20.dp)),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp, horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFEDE8FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(30.dp)
                        )
                    }

                    Text(
                        text = "Tidak Ada Hasil",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Text(
                        text = "Tidak ditemukan penyewa, properti, atau kamar yang cocok dengan \"$query\".",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.5.sp,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onClearQuery,
                        modifier = Modifier.height(38.dp),
                        shape = RoundedCornerShape(19.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Text(
                            text = "Hapus Pencarian",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        } else {
            // 1. Kategori: Penyewa Kos
            if ((selectedTab == OwnerSearchTab.ALL || selectedTab == OwnerSearchTab.TENANTS) && matchingTenants.isNotEmpty()) {
                CategorySubHeader(title = "Penyewa Kos", count = matchingTenants.size)
                matchingTenants.forEach { tenant ->
                    TenantSearchResultCard(
                        tenant = tenant,
                        onChatClick = onNavigateToChat,
                        onInvoiceClick = onNavigateToInvoices
                    )
                }
            }

            // 2. Kategori: Properti Kos
            if ((selectedTab == OwnerSearchTab.ALL || selectedTab == OwnerSearchTab.PROPERTIES) && matchingProperties.isNotEmpty()) {
                CategorySubHeader(title = "Properti Kos", count = matchingProperties.size)
                matchingProperties.forEach { property ->
                    PropertySearchResultCard(
                        property = property,
                        onManageClick = onNavigateToRooms
                    )
                }
            }

            // 3. Kategori: Kamar Kos
            if ((selectedTab == OwnerSearchTab.ALL || selectedTab == OwnerSearchTab.ROOMS) && matchingRooms.isNotEmpty()) {
                CategorySubHeader(title = "Kamar Kos", count = matchingRooms.size)
                matchingRooms.forEach { room ->
                    RoomSearchResultCard(
                        room = room,
                        onManageClick = onNavigateToRooms
                    )
                }
            }
        }
    }
}

@Composable
private fun TenantSearchResultCard(
    tenant: OwnerTenantSearchItem,
    onChatClick: () -> Unit,
    onInvoiceClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Avatar Foto Profil Penghuni
                com.kosin.app.core.components.TenantAvatarBadge(
                    name = tenant.name,
                    avatarUrl = tenant.avatarUrl,
                    size = 46.dp,
                    backgroundColor = Color(0xFFEDE8FF),
                    borderColor = PrimaryPurple.copy(alpha = 0.25f),
                    textColor = PrimaryPurple,
                    fontSize = 17.sp
                )

                // Info Nama & Kamar
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tenant.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = tenant.roomInfo,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Status Pembayaran / Sewa
                val (statusBg, statusTextColor) = when (tenant.status.lowercase()) {
                    "lunas" -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
                    "menunggu" -> Color(0xFFFFF3E0) to Color(0xFFE65100)
                    else -> Color(0xFFFFEBEE) to Color(0xFFC62828)
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusBg)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = tenant.status,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = statusTextColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = Color(0xFFF1EBFF), thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            // Baris Tombol Aksi (Chat & Tagihan)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = CurrencyUtils.formatRupiah(tenant.amountIdr),
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onChatClick,
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDCFCE7)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.ic_whatsapp),
                            contentDescription = null,
                            tint = Color(0xFF16A34A),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "WhatsApp",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF15803D)
                        )
                    }

                    Button(
                        onClick = onInvoiceClick,
                        modifier = Modifier.height(32.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = "Tagihan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertySearchResultCard(
    property: KosUiModel,
    onManageClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Gambar Properti
            Box(
                modifier = Modifier
                    .size(width = 80.dp, height = 75.dp)
                    .clip(RoundedCornerShape(14.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(property.imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = property.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                val searchPropBadgeText = when {
                    property.propertyType.equals("putra", ignoreCase = true) || property.name.contains("Putra", ignoreCase = true) -> "Kos Putra"
                    property.propertyType.equals("putri", ignoreCase = true) || property.name.contains("Putri", ignoreCase = true) -> "Kos Putri"
                    property.propertyType.equals("campur", ignoreCase = true) -> "Kos Campur"
                    else -> "Kos ${property.propertyType.replaceFirstChar { it.uppercase() }}"
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.95f))
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        text = searchPropBadgeText,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryPurple
                    )
                }
            }

            // Info Properti
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = property.name,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = PrimaryPurple,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = property.address,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${property.totalRooms} Kamar • ${property.availableRooms} Tersedia",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryPurple
                )
            }

            Button(
                onClick = onManageClick,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Kelola",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun RoomSearchResultCard(
    room: OwnerRoomItem,
    onManageClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Ikon Kamar Tidur
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFEDE8FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Bed,
                    contentDescription = null,
                    tint = PrimaryPurple,
                    modifier = Modifier.size(24.dp)
                )
            }

            // Info Kamar
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = room.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    val (chipBg, chipTextColor) = when (room.status.lowercase()) {
                        "tersedia" -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
                        "terisi" -> Color(0xFFEDE8FF) to PrimaryPurple
                        else -> Color(0xFFFFF3E0) to Color(0xFFE65100)
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(chipBg)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = room.status,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = chipTextColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${CurrencyUtils.formatRupiah(room.priceMonthlyIdr)} / bulan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PrimaryPurple
                )

                if (room.facilities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = room.facilities.take(3).joinToString(" • "),
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Button(
                onClick = onManageClick,
                modifier = Modifier.height(34.dp),
                shape = RoundedCornerShape(17.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "Kelola",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun SearchFilterChip(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) PrimaryPurple else Color.White)
            .border(
                1.dp,
                if (isSelected) PrimaryPurple else BorderCard,
                RoundedCornerShape(16.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else TextDark
        )
    }
}

@Composable
private fun CategorySubHeader(
    title: String,
    count: Int
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Text(
            text = "$count item",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            color = TextMuted
        )
    }
}

@Composable
private fun HeaderCircleButton(
    icon: ImageVector? = null,
    painterRes: Int? = null,
    iconTint: Color = PrimaryPurple,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.White)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (painterRes != null) {
            Icon(
                painter = androidx.compose.ui.res.painterResource(id = painterRes),
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(19.dp)
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(18.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(PrimaryPurple)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
    }
}

@Composable
private fun DashboardStatCard(
    modifier: Modifier = Modifier,
    title: String,
    count: String,
    subtitle: String,
    assetName: String
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Icon langsung dari file asset PNG yang sudah memiliki rounded background rapi
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/$assetName")
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                modifier = Modifier.size(44.dp),
                contentScale = ContentScale.Fit
            )

            // Konten teks rapi 2 baris (Baris 1 Judul, Baris 2 Angka + Keterangan)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = count,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        lineHeight = 19.sp
                    )
                    Text(
                        text = subtitle,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(bottom = 1.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickActionCard(
    modifier: Modifier = Modifier,
    title: String,
    assetName: String,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .border(1.dp, Color(0xFFEDE8FF), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F1FF)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Top
        ) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/$assetName")
                    .crossfade(true)
                    .build(),
                contentDescription = title,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(46.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier.defaultMinSize(minHeight = 28.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF2C225B),
                    textAlign = TextAlign.Center,
                    lineHeight = 14.sp
                )
            }
        }
    }
}

@Composable
private fun RoomStatItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Text(
            text = label,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 10.sp,
            color = TextMuted
        )
    }
}

@Composable
private fun ActivityRowItem(
    item: OwnerActivityItem,
    onClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val (icon, color) = when (item.type) {
            ActivityType.PAYMENT_RECEIVED -> Icons.Default.CheckCircle to Color(0xFF10B981)
            ActivityType.ROOM_ADDED -> Icons.Default.CheckCircle to PrimaryPurple
            ActivityType.APPLICATION_APPROVED -> Icons.Default.Info to Color(0xFFF97316)
        }

        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp)
        )

        Column {
            Text(
                text = item.title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = item.time,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 9.5.sp,
                color = TextMuted
            )
        }
    }
}
