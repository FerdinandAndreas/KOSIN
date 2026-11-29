package com.kosin.app.presentation.owner

import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Help
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.PlusJakartaSansFamily
import com.kosin.app.core.util.PhoneValidator
import com.kosin.app.core.util.WhatsAppHelper

private val PrimaryPurple = Color(0xFF5B3CEE)
private val DarkPurple = Color(0xFF4C2DD9)
private val TextDark = Color(0xFF1B1736)
private val TextMuted = Color(0xFF7A7694)
private val BorderCard = Color(0xFFEDE8FF)

/**
 * Layar Profil Pemilik Kos (Figma Image #10)
 */
@Composable
fun OwnerProfileScreen(
    viewModel: OwnerViewModel,
    onNavigateBack: () -> Unit,
    onLogoutSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val registrationData by viewModel.registrationData.collectAsState()
    val currentProfile by viewModel.currentProfile.collectAsState()

    var showLogoutDialog by remember { mutableStateOf(false) }
    var showFaqDialog by remember { mutableStateOf(false) }
    var showEditAccountDialog by remember { mutableStateOf(false) }

    val ownerName = currentProfile?.fullName?.ifBlank { registrationData.fullName } ?: registrationData.fullName
    val rawNik = registrationData.nik.trim()
    val ownerNik = when {
        rawNik.isBlank() -> "NIK belum diisi"
        rawNik.length > 8 -> "${rawNik.take(4)}${"•".repeat(rawNik.length - 8)}${rawNik.takeLast(4)}"
        else -> "•".repeat(rawNik.length)
    }
    val ownerPhone = if (currentProfile?.phone?.isNotBlank() == true) currentProfile!!.phone else registrationData.whatsapp
    val ownerAddress = registrationData.domicileAddress.ifBlank {
        registrationData.kosAddress.ifBlank { "Alamat belum diisi" }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = {
                Text(
                    text = "Keluar Akun",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Apakah Anda yakin ingin keluar dari akun pemilik kos KOSIN?",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        onLogoutSuccess()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) {
                    Text("Keluar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Batal", color = TextDark)
                }
            }
        )
    }

    if (showFaqDialog) {
        AlertDialog(
            onDismissRequest = { showFaqDialog = false },
            title = {
                Text(
                    text = "Cara Menambahkan Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "Untuk menambahkan atau memperbarui properti kos baru, Anda dapat menggunakan tombol 'Kelola Properti' pada Beranda Pemilik Kos atau menghubungi tim CS KOSIN.",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = { showFaqDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text("Mengerti", color = Color.White)
                }
            }
        )
    }

    if (showEditAccountDialog) {
        var editName by remember(ownerName) { mutableStateOf(ownerName) }
        var editPhone by remember(ownerPhone) { mutableStateOf(ownerPhone) }
        var editError by remember { mutableStateOf<String?>(null) }
        var isSavingAccount by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { if (!isSavingAccount) showEditAccountDialog = false },
            title = {
                Text("Ubah Informasi Akun", fontFamily = PlusJakartaSansFamily, fontWeight = FontWeight.Bold, color = TextDark)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it; editError = null },
                        label = { Text("Nama Lengkap") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editPhone,
                        onValueChange = { editPhone = it; editError = null },
                        label = { Text("Nomor WhatsApp") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!editError.isNullOrBlank()) {
                        Text(
                            text = editError!!,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 12.sp,
                            color = Color(0xFFDC2626)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isSavingAccount,
                    onClick = {
                        val trimmedName = editName.trim()
                        val phoneCheck = PhoneValidator.validateIndonesianPhone(editPhone)
                        when {
                            trimmedName.length < 3 -> editError = "Nama lengkap minimal 3 karakter."
                            !phoneCheck.isValid -> editError = phoneCheck.errorMessage ?: "Masukkan nomor WhatsApp Indonesia yang valid."
                            else -> {
                                isSavingAccount = true
                                viewModel.updateUserProfile(
                                    fullName = trimmedName,
                                    phone = phoneCheck.normalizedE164 ?: editPhone.trim(),
                                    email = currentProfile?.email ?: registrationData.email
                                ) {
                                    isSavingAccount = false
                                    showEditAccountDialog = false
                                    Toast.makeText(context, "Informasi akun berhasil diperbarui.", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
                ) {
                    Text(if (isSavingAccount) "Menyimpan..." else "Simpan", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(enabled = !isSavingAccount, onClick = { showEditAccountDialog = false }) {
                    Text("Batal", color = TextDark)
                }
            },
            containerColor = Color.White
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFF9F8FD))
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Top Bar: Tombol Kembali + Judul + Lonceng Notifikasi
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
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

                    Spacer(modifier = Modifier.width(14.dp))

                    Text(
                        text = "Profil Pemilik Kos",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                }

                IconButton(
                    onClick = {
                        Toast.makeText(context, "Tidak ada notifikasi baru", Toast.LENGTH_SHORT).show()
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsNone,
                        contentDescription = "Pemberitahuan",
                        tint = PrimaryPurple,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 2. Kartu Profil Ungu Utama dengan Kotak Informasi Akun Nested (Figma Image #10)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp)
                    .shadow(elevation = 6.dp, shape = RoundedCornerShape(26.dp), spotColor = PrimaryPurple.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(PrimaryPurple, DarkPurple))
                        )
                        .padding(18.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        // Avatar + Nama + Chip Pemilik Kos
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = PrimaryPurple,
                                    modifier = Modifier.size(36.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = ownerName,
                                    fontFamily = PlusJakartaSansFamily,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White)
                                        .padding(horizontal = 10.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "Pemilik Kos",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryPurple
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Kotak Putih: Informasi Akun
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Informasi Akun",
                                        fontFamily = PlusJakartaSansFamily,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextDark
                                    )

                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Akun",
                                        tint = PrimaryPurple,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { showEditAccountDialog = true }
                                    )
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                // Item 1: Nama Lengkap
                                InfoRow(icon = Icons.Default.Person, text = ownerName)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Item 2: NIK
                                InfoRow(icon = Icons.Default.Badge, text = ownerNik)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Item 3: No WhatsApp
                                InfoRow(icon = Icons.Default.Phone, text = ownerPhone)
                                Spacer(modifier = Modifier.height(10.dp))

                                // Item 4: Alamat Domisili / Kos
                                InfoRow(icon = Icons.Default.LocationOn, text = ownerAddress)
                            }
                        }
                    }
                }
            }
        }

        // 3. Section FAQ & Bantuan
        item {
            Spacer(modifier = Modifier.height(16.dp))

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
                    text = "FAQ",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Menu 1: Bagaimana cara menambahkan properti kos?
                OwnerMenuRowCard(
                    icon = Icons.Default.Help,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Bagaimana cara menambahkan properti kos?",
                    subtitle = null,
                    onClick = { showFaqDialog = true }
                )

                // Menu 2: Pusat Bantuan
                OwnerMenuRowCard(
                    icon = Icons.Default.HeadsetMic,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Pusat Bantuan",
                    subtitle = "Hubungi kami jika ada kendala",
                    onClick = {
                        WhatsAppHelper.openWhatsApp(
                            context = context,
                            phone = "6287757771142",
                            message = "Halo Admin KOSIN, saya pemilik kos butuh bantuan."
                        )
                    }
                )

                // Menu 3: Tentang Aplikasi KOSIN
                OwnerMenuRowCard(
                    icon = Icons.Default.Info,
                    iconBg = Color(0xFFEDE8FF),
                    iconTint = PrimaryPurple,
                    title = "Tentang Aplikasi KOSIN",
                    subtitle = "Versi 1.0.0 Madiun",
                    onClick = {
                        Toast.makeText(context, "KOSIN Madiun v1.0.0", Toast.LENGTH_SHORT).show()
                    }
                )

                // Menu 4: Keluar Akun
                OwnerMenuRowCard(
                    icon = Icons.AutoMirrored.Filled.Logout,
                    iconBg = Color(0xFFFFECEC),
                    iconTint = Color(0xFFDC2626),
                    title = "Keluar Akun",
                    subtitle = "Logout dari aplikasi",
                    onClick = { showLogoutDialog = true }
                )
            }
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = PrimaryPurple,
            modifier = Modifier.size(17.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            color = Color(0xFF2C225B)
        )
    }
}

@Composable
private fun OwnerMenuRowCard(
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String?,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onClick() }
            .border(1.dp, BorderCard, RoundedCornerShape(18.dp)),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column {
                    Text(
                        text = title,
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (subtitle != null) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 11.5.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF9E9AB0),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
