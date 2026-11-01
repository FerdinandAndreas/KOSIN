package com.kosin.app.presentation.profile

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.PlusJakartaSansFamily

// Warna spesifik Figma Profile non-login (Image 3)
private val ProfilePurplePrimary = Color(0xFF5341CD)
private val ProfilePurpleSoftBg = Color(0xFFF1EBFF)
private val ProfileHeadline = Color(0xFF31258B)
private val ProfileTextDark = Color(0xFF1B1736)
private val ProfileTextMuted = Color(0xFF6B6785)
private val ProfileBg = Color(0xFFFFFFFF)

@Composable
fun GuestProfileScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onDemoLogin: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val homeIllustrationBitmap = remember {
        try {
            context.assets.open("iconhomenologin.png").use { stream ->
                val options = BitmapFactory.Options().apply {
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                BitmapFactory.decodeStream(stream, null, options)?.asImageBitmap()
            }
        } catch (e: Exception) {
            null
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ProfileBg),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Bar Minimalis (Akses Terbatas Pill + Lonceng & Avatar Tamu)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Pill Akses Terbatas (Kiri)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(ProfilePurpleSoftBg)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Security,
                        contentDescription = null,
                        tint = ProfilePurplePrimary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Akses Terbatas",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = ProfilePurplePrimary
                    )
                }

                // Aksi Kanan (Lonceng Notifikasi & Avatar Profil Tamu)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onNavigateToLogin,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Pemberitahuan",
                            tint = ProfilePurplePrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(ProfilePurplePrimary)
                            .clickable { onNavigateToLogin() },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Avatar Pengguna",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // 2. Ilustrasi Rumah KOSIN (iconhomenologin.png)
        item {
            Spacer(modifier = Modifier.height(10.dp))
            if (homeIllustrationBitmap != null) {
                Image(
                    bitmap = homeIllustrationBitmap,
                    contentDescription = "Ilustrasi KOSIN",
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    modifier = Modifier
                        .size(140.dp)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(ProfilePurpleSoftBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Storefront,
                        contentDescription = null,
                        tint = ProfilePurplePrimary,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(20.dp))
        }

        // 3. Judul Headline
        item {
            Text(
                text = "Temukan kos impianmu atau\nkelola properti kos dengan\nlebih mudah",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = ProfileHeadline,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(24.dp))
        }

        // 4. Tombol Aksi: Masuk ke Akun & Daftar Akun Baru
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tombol 1: Masuk ke Akun (Ungu Solid)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .shadow(elevation = 3.dp, shape = RoundedCornerShape(50), spotColor = Color(0x3D5341CD))
                        .clip(RoundedCornerShape(50))
                        .background(ProfilePurplePrimary)
                        .clickable { onNavigateToLogin() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Masuk ke Akun",
                        fontFamily = PlusJakartaSansFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                // Tombol 2: Daftar Akun Baru (Lavender Pill)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(50))
                        .background(ProfilePurpleSoftBg)
                        .clickable { onNavigateToRegister() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PersonAdd,
                            contentDescription = null,
                            tint = ProfilePurplePrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Daftar Akun Baru",
                            fontFamily = PlusJakartaSansFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProfilePurplePrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }

        // 5. Teks Keterangan Subtitle
        item {
            Text(
                text = "Masuk untuk melihat profil, menyimpan favorit, mengajukan sewa, dan mengelola kos Anda secara mudah.",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = ProfileTextMuted,
                textAlign = TextAlign.Center,
                lineHeight = 18.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
        }

        // 6. Section "Keuntungan Masuk Akun"
        item {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = "Keuntungan Masuk Akun",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileTextDark
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Item 1: Favorit Tanpa Batas
                BenefitItemRow(
                    icon = Icons.Default.Favorite,
                    title = "Favorit Tanpa Batas",
                    description = "Simpan kos impian Anda dan pantau ketersediaan kamar terbaru di seluruh area Madiun."
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Item 2: Chat Pemilik Kos
                BenefitItemRow(
                    icon = Icons.Default.ChatBubble,
                    title = "Chat Pemilik Kos",
                    description = "Tanya fasilitas, janjian survei lokasi kamar, dan nego langsung dengan aman tanpa perantara."
                )

                Spacer(modifier = Modifier.height(18.dp))

                // Item 3: Mode Juragan Kos
                BenefitItemRow(
                    icon = Icons.Default.Storefront,
                    title = "Mode Juragan Kos",
                    description = "Iklankan properti kos & kelola tagihan sewa penyewa di Madiun dengan praktis dan otomatis."
                )
            }
        }
    }
}

@Composable
private fun BenefitItemRow(
    icon: ImageVector,
    title: String,
    description: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(ProfilePurpleSoftBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ProfilePurplePrimary,
                modifier = Modifier.size(20.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = ProfileTextDark
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                fontFamily = PlusJakartaSansFamily,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = ProfileTextMuted,
                lineHeight = 17.sp
            )
        }
    }
}
