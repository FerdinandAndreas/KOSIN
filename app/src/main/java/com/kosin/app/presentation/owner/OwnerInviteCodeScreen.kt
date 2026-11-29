package com.kosin.app.presentation.owner

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SoftPurpleBg = Color(0xFFF1EBFF)
private val LightPurpleBox = Color(0xFFF4F0FF)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Kode Undangan Penghuni (Figma Image #3 & Image #4)
 * - Menampilkan kode unik per kamar untuk mengundang calon penyewa masuk ke kos.
 * - Keadaan belum dibuat kode: Menampilkan box "Kode Belum Tersedia" & tombol "Dapatkan Kode" (Image #3).
 * - Keadaan sudah dibuat kode: Menampilkan kunci, kode unik (misal KOS-01-A7K9), tombol "Salin Kode" & "Bagikan" (Image #4).
 * - Tombol bawah "+ Buat Kode Undangan" untuk membuat kode untuk seluruh kamar.
 */
@Composable
fun OwnerInviteCodeScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rooms by viewModel.roomsList.collectAsState()
    val properties by viewModel.ownerProperties.collectAsState()
    val featuredProperty by viewModel.featuredProperty.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var selectedPropertyId by remember(properties) {
        mutableStateOf(properties.firstOrNull()?.id ?: featuredProperty.id)
    }
    var showPropertyFilterDropdown by remember { mutableStateOf(false) }
    var isGeneratingBulk by remember { mutableStateOf(false) }

    val currentSelectedProperty = properties.find { it.id == selectedPropertyId }
        ?: properties.firstOrNull()
        ?: featuredProperty

    // Filter kamar sesuai properti terpilih
    val currentPropertyRooms = remember(selectedPropertyId, rooms) {
        if (selectedPropertyId == "ALL") {
            rooms
        } else {
            val list = rooms.filter { it.propertyId == selectedPropertyId }
            if (list.isNotEmpty()) list
            else if (properties.size <= 1) rooms
            else rooms.filter { it.propertyId == "kos-putra-mandiri" || it.propertyId.isBlank() }
        }
    }

    // Filter berdasarkan query pencarian
    val cleanQuery = searchQuery.trim().lowercase()
    val queryDigits = cleanQuery.filter { it.isDigit() }

    val filteredRooms = currentPropertyRooms.filter { room ->
        if (cleanQuery.isEmpty()) true
        else {
            val nameMatches = room.name.lowercase().contains(cleanQuery) ||
                    (queryDigits.isNotEmpty() && room.name.filter { it.isDigit() }.contains(queryDigits))
            val codeMatches = room.roomCode.lowercase().contains(cleanQuery)
            val statusMatches = room.status.lowercase().contains(cleanQuery)
            val tenantMatches = room.tenantName?.lowercase()?.contains(cleanQuery) == true
            nameMatches || codeMatches || statusMatches || tenantMatches
        }
    }

    // Ilustrasi Rumah & Kartu ID Ungu di Bagian Header (Image #3)
    val headerIllustrationBitmap = remember {
        try {
            context.assets.open("iconregistrasi.webp").use { stream ->
                val options = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFBFBFE))
            .statusBarsPadding()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp)
        ) {
            // 1. Top Bar: Tombol Kembali + Judul Layar + Notifikasi Bell
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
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

                    Text(
                        text = "Kode Undangan Penghuni",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 17.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFF1EBFF)),
                        contentAlignment = Alignment.Center
                    ) {
                        IconButton(onClick = {
                            Toast.makeText(context, "Semua kode undangan aktif dan terenkripsi.", Toast.LENGTH_SHORT).show()
                        }) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = "Pemberitahuan",
                                tint = PrimaryPurple,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            // 2. Ilustrasi Header + Keterangan Subtitle (Image #3 & Image #4)
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    if (headerIllustrationBitmap != null) {
                        Image(
                            bitmap = headerIllustrationBitmap,
                            contentDescription = "Ilustrasi Kode Undangan",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth(0.55f)
                                .height(130.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Bagikan kode unik kamar untuk mengundang penyewa baru ke kos anda.",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryPurple,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }

            // 3. Search Bar ("Cari nama kamar") + Dropdown Properti ("Semua Properti" / nama kos)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search Bar
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(23.dp)),
                        shape = RoundedCornerShape(23.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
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
                                if (searchQuery.isEmpty()) {
                                    Text(
                                        text = "Cari nama kamar",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 12.5.sp,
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
                                        fontSize = 13.sp,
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
                                        .size(17.dp)
                                        .clip(CircleShape)
                                        .clickable { searchQuery = "" }
                                )
                            }
                        }
                    }

                    // Tombol Dropdown Pemilih Properti ("Semua Properti" / Nama Properti)
                    Box {
                        Box(
                            modifier = Modifier
                                .height(46.dp)
                                .clip(RoundedCornerShape(23.dp))
                                .background(Color.White)
                                .border(1.dp, PrimaryPurple.copy(alpha = 0.4f), RoundedCornerShape(23.dp))
                                .clickable { showPropertyFilterDropdown = true }
                                .padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.FilterList,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (selectedPropertyId == "ALL") "Semua Properti" else currentSelectedProperty.name.take(14) + if (currentSelectedProperty.name.length > 14) "…" else "",
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PrimaryPurple
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showPropertyFilterDropdown,
                            onDismissRequest = { showPropertyFilterDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Semua Properti",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontWeight = if (selectedPropertyId == "ALL") FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedPropertyId == "ALL") PrimaryPurple else TextDark
                                    )
                                },
                                onClick = {
                                    selectedPropertyId = "ALL"
                                    showPropertyFilterDropdown = false
                                }
                            )

                            properties.forEach { prop ->
                                val isSelected = prop.id == selectedPropertyId
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = prop.name,
                                            fontFamily = PlusJakartaSansFamily,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) PrimaryPurple else TextDark
                                        )
                                    },
                                    onClick = {
                                        selectedPropertyId = prop.id
                                        showPropertyFilterDropdown = false
                                    }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }

            // 4. Section Title: "Kode Kamar"
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Kode Kamar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Text(
                        text = "${filteredRooms.size} Kamar",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = PrimaryPurple
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // 5. Daftar Kartu Kamar (Sesuai Image #3 & Image #4)
            if (filteredRooms.isEmpty()) {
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
                                imageVector = Icons.Default.VpnKey,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Kamar tidak ditemukan",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Tidak ada kamar dengan nama atau nomor '$searchQuery'",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                }
            } else {
                items(filteredRooms, key = { it.id }) { room ->
                    val propertyName = properties.find { it.id == room.propertyId }?.name
                        ?: currentSelectedProperty.name

                    RoomInviteCodeCardItem(
                        room = room,
                        propertyName = propertyName,
                        onGenerateCode = {
                            val code = viewModel.generateRoomInviteCode(room.id)
                            Toast.makeText(context, "Kode $code berhasil dibuat untuk ${room.name}!", Toast.LENGTH_SHORT).show()
                        },
                        onCopyCode = { code ->
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clip = ClipData.newPlainText("Kode Kamar", code)
                            clipboard.setPrimaryClip(clip)
                            Toast.makeText(context, "Kode $code berhasil disalin ke clipboard!", Toast.LENGTH_SHORT).show()
                        },
                        onShareCode = { code ->
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Halo! Ini adalah kode undangan resmi untuk sewa kamar Anda di $propertyName (${room.name}):\n\n🔑 *$code*\n\nBuka aplikasi KOSIN dan masukkan kode ini pada menu 'Kos yang Saya Huni' untuk mengonfirmasi kamar Anda."
                                )
                            }
                            try {
                                context.startActivity(Intent.createChooser(shareIntent, "Bagikan Kode Undangan Kamar"))
                            } catch (_: ActivityNotFoundException) {
                                Toast.makeText(context, "Tidak ada aplikasi untuk membagikan kode.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }

            // 6. Banner Keamanan (Image #4)
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .border(1.dp, Color(0xFFE4DCFF), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFF2EFFF))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(PrimaryPurple),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Text(
                            text = "Kode hanya dapat digunakan untuk kamar terkait. Jangan bagikan kode kepada orang yang tidak dikenal.",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF382A88),
                            lineHeight = 17.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }

        // 7. Tombol Melayang Bawah: "+ Buat Kode Undangan" (Image #4)
        Button(
            enabled = !isGeneratingBulk,
            onClick = {
                isGeneratingBulk = true
                val targetScopeName = if (selectedPropertyId == "ALL") "semua properti" else currentSelectedProperty.name
                viewModel.generateAllInviteCodesForProperty(selectedPropertyId) { createdCount, errMsg ->
                    isGeneratingBulk = false
                    val toastText = when {
                        errMsg != null -> errMsg
                        createdCount > 0 -> "$createdCount kode kamar baru ($targetScopeName) berhasil dibuat!"
                        else -> "Semua kamar pada $targetScopeName sudah memiliki kode undangan."
                    }
                    Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(horizontal = 20.dp, vertical = 20.dp)
                .height(52.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(26.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(26.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isGeneratingBulk) "Membuat Kode..." else "Buat Kode Undangan",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }
}

/**
 * Kartu Item Kamar dengan Kode Undangan
 * Mendukung 2 Tampilan:
 * 1. Image #3: Keadaan "Kode Belum Tersedia" dengan tombol "Dapatkan Kode".
 * 2. Image #4: Keadaan Kode Tersedia dengan tombol "Salin Kode" & "Bagikan".
 */
@Composable
private fun RoomInviteCodeCardItem(
    room: OwnerRoomItem,
    propertyName: String,
    onGenerateCode: () -> Unit,
    onCopyCode: (String) -> Unit,
    onShareCode: (String) -> Unit
) {
    val context = LocalContext.current

    val (badgeBg, badgeText) = when (room.status.lowercase()) {
        "tersedia" -> Color(0xFFE8F8F0) to Color(0xFF10B981)
        "terisi" -> Color(0xFFFFF4EC) to Color(0xFFF97316)
        else -> Color(0xFFEDE8FF) to PrimaryPurple
    }

    val hasCode = room.roomCode.isNotBlank()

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
                .padding(14.dp)
        ) {
            // Baris Atas: Foto Kamar + Detail Nama Kamar & Properti + Badge Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 72.dp, height = 66.dp)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(room.imageUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = room.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.name,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "$propertyName - ${room.name}",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.5.sp,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = room.status,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeText
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ==========================================
            // KONDISI 1: KODE BELUM TERSEDIA (IMAGE #3)
            // ==========================================
            if (!hasCode) {
                // Box Kotak Ungu Muda dengan Ikon Gembok
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LightPurpleBox)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Column {
                            Text(
                                text = "Kode Belum Tersedia",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = "Klik tombol untuk mendapatkan kode",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Tombol "Dapatkan Kode"
                Button(
                    onClick = onGenerateCode,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                    shape = RoundedCornerShape(21.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(
                        text = "Dapatkan Kode",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            } else {
                // ==========================================
                // KONDISI 2: KODE SUDAH TERSEDIA (IMAGE #4)
                // ==========================================
                // Box Kotak Ungu Muda dengan Ikon Kunci & Kode Unik
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LightPurpleBox)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VpnKey,
                            contentDescription = null,
                            tint = PrimaryPurple,
                            modifier = Modifier.size(20.dp)
                        )

                        Text(
                            text = room.roomCode,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark,
                            letterSpacing = 1.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Dua Tombol Sejajar: "Salin Kode" & "Bagikan" (Image #4)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Tombol Outlined: "Salin Kode"
                    OutlinedButton(
                        onClick = { onCopyCode(room.roomCode) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(20.dp),
                        border = ButtonDefaults.outlinedButtonBorder().copy(
                            brush = SolidColor(PrimaryPurple)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = PrimaryPurple
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = PrimaryPurple,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Salin Kode",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryPurple
                            )
                        }
                    }

                    // Tombol Solid: "Bagikan"
                    Button(
                        onClick = { onShareCode(room.roomCode) },
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Bagikan",
                                fontFamily = PlusJakartaSansFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
