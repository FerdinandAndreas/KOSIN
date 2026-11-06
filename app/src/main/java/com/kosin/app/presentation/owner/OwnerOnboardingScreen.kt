package com.kosin.app.presentation.owner

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.kosin.app.core.theme.PlusJakartaSansFamily

private val PrimaryPurple = Color(0xFF5B3CEE)
private val SubtitleColor = Color(0xFF7A7694)
private val CardBorderColor = Color(0xFFE4DCFF)
private val CardBgColor = Color(0xFFF9F7FF)

/**
 * Layar Pengantar Registrasi Ulang Sebagai Pemilik Kos (Figma Image #4)
 */
@Composable
fun OwnerOnboardingScreen(
    onNavigateBack: () -> Unit,
    onNavigateToRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()

    // Memuat aset gambar ilustrasi registrasi pemilik kos (Image #1) secara instan & tanpa jeda
    val illustrationBitmap = remember {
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .padding(horizontal = 24.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Top Bar: Tombol Kembali Bulat
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .shadow(elevation = 3.dp, shape = CircleShape, spotColor = Color(0x205B3CEE))
                    .clip(CircleShape)
                    .background(Color(0xFFF1EBFF))
            ) {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = Color(0xFF2C225B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Ilustrasi Registrasi Ulang (Gambar Rumah & ID Card - iconregistrasi.webp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(230.dp),
            contentAlignment = Alignment.Center
        ) {
            if (illustrationBitmap != null) {
                Image(
                    bitmap = illustrationBitmap,
                    contentDescription = "Ilustrasi Registrasi Ulang Pemilik Kos",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(220.dp)
                )
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("file:///android_asset/iconregistrasi.webp")
                        .crossfade(true)
                        .build(),
                    contentDescription = "Ilustrasi Registrasi Ulang Pemilik Kos",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .height(220.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // 3. Judul & Subjudul
        Text(
            text = "Registrasi Ulang\nSebagai Pemilik Kos",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = PrimaryPurple,
            textAlign = TextAlign.Center,
            lineHeight = 32.sp
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Akun Anda sudah terdaftar sebagai pengguna umum. Untuk mengelola kos, silakan lakukan registrasi ulang sebagai pemilik kos.",
            fontFamily = PlusJakartaSansFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            color = SubtitleColor,
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 12.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // 4. Kartu Keuntungan Menjadi Pemilik Kos
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, CardBorderColor, RoundedCornerShape(20.dp)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = CardBgColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                Text(
                    text = "Keuntungan Menjadi Pemilik Kos",
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryPurple
                )

                Spacer(modifier = Modifier.height(14.dp))

                BenefitItem(text = "Kelola informasi kos")
                Spacer(modifier = Modifier.height(10.dp))
                BenefitItem(text = "Kelola kamar & fasilitas")
                Spacer(modifier = Modifier.height(10.dp))
                BenefitItem(text = "Jangkau lebih banyak penyewa")
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        Spacer(modifier = Modifier.height(32.dp))

        // 5. Tombol Aksi: Lanjut Registrasi & Nanti Saja
        Button(
            onClick = onNavigateToRegister,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .shadow(elevation = 6.dp, shape = RoundedCornerShape(28.dp), spotColor = PrimaryPurple.copy(alpha = 0.4f)),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryPurple)
        ) {
            Text(
                text = "Lanjut Registrasi",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(
            onClick = onNavigateBack,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(28.dp),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color(0xFFF6F3FF),
                contentColor = Color(0xFF1B1736)
            ),
            border = ButtonDefaults.outlinedButtonBorder().copy(
                brush = androidx.compose.ui.graphics.SolidColor(Color(0xFFE4DCFF))
            )
        ) {
            Text(
                text = "Nanti Saja",
                fontFamily = PlusJakartaSansFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF1B1736)
            )
        }

        Spacer(modifier = Modifier.height(28.dp))
    }
}

@Composable
private fun BenefitItem(text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = null,
            tint = PrimaryPurple,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = text,
            fontFamily = PlusJakartaSansFamily,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF433E5C)
        )
    }
}
