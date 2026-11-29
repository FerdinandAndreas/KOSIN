package com.kosin.app.presentation.onboarding

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.R
import com.kosin.app.core.theme.KosinBrandGradient
import com.kosin.app.core.theme.RubikFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Layar Pembuka / Onboarding KOSIN dengan Motion Animation 1 Frame Presisi Ultra HD:
 *
 * Sesuai Storyboard Figma Motion Pengguna:
 * 1. [Image #4 - #7]: Logo meluncur masuk dari luar frame atas, berputar anggun saat meluncur turun ke tengah.
 * 2. [Image #8]: Sampai di tengah, logo berputar santai 1 putaran penuh (total rotasi 720°).
 * 3. [Image #9 - #12]: Teks "KOSIN" meluncur mulus dari samping kiri dan mendarat rapi di bawah logo.
 * 4. Jeda Estetik: Waktu tenang untuk menikmati branding logo + teks di tengah frame.
 * 5. [Image #13 - #18]: Logo membesar masif (14.5x) hingga tersisa siluet lengkungan ungu di tepi frame,
 *    sementara teks "KOSIN" membesar megah (2.75x) tepat di dalam rongga putih tengah (persis Image #18).
 * 6. Transisi Halus: Tahan sejenak tampilan Image #18 lalu fade mulus masuk ke onboarding.
 */
@Composable
fun OnboardingScreen(
    onOnboardingFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Memuat aset bitmap dengan FilterQuality.High untuk rendering bicubic Ultra HD bebas blur saat di-zoom masif
    val logoBitmap = ImageBitmap.imageResource(id = R.drawable.logo_kosin)
    val ultraHdLogoPainter = remember(logoBitmap) {
        BitmapPainter(
            image = logoBitmap,
            filterQuality = FilterQuality.High
        )
    }

    // Parameter Animasi Logo (Dibuat lebih santai, stabil, dan anggun)
    val logoOffsetY = remember { Animatable(-500f) } // Mulai dari luar layar atas (dalam dp)
    val logoRotation = remember { Animatable(0f) }   // Rotasi berputar (0° -> 720°)
    val logoScale = remember { Animatable(1f) }      // Skala pembesaran akhir (1x -> 14.5x)

    // Parameter Animasi Teks "KOSIN"
    val textOffsetX = remember { Animatable(-350f) } // Mulai dari luar layar samping kiri (dalam dp)
    val textOffsetY = remember { Animatable(50f) }   // Posisi Y di bawah logo (50dp), lalu bergeser ke tengah (0dp) saat zoom
    val textScale = remember { Animatable(1f) }      // Teks membesar ekstra besar (1x -> 2.85x sesuai Image #19)
    val textAlpha = remember { Animatable(0f) }

    // Overlay Transisi Halus Menuju Halaman Berikutnya
    val fadeOverlayAlpha = remember { Animatable(0f) }
    var hasFinished by remember { mutableStateOf(false) }

    fun finishOnce() {
        if (!hasFinished) {
            hasFinished = true
            onOnboardingFinished()
        }
    }

    LaunchedEffect(Unit) {
        // --- FASE 1: Logo Masuk dari Atas & Berputar Menuju ke Tengah (0ms - 1700ms) ---
        // Durasi diperpanjang agar terasa meluncur dengan megah, tidak terburu-buru
        launch {
            // Meluncur dari luar atas (-500dp) ke posisi tengah atas (-40dp)
            logoOffsetY.animateTo(
                targetValue = -40f,
                animationSpec = tween(
                    durationMillis = 1100,
                    easing = CubicBezierEasing(0.2f, 0.9f, 0.3f, 1f)
                )
            )
        }
        launch {
            // Berputar 720° (2 putaran) secara tenang dan berbobot
            logoRotation.animateTo(
                targetValue = 720f,
                animationSpec = tween(
                    durationMillis = 1700,
                    easing = CubicBezierEasing(0.25f, 0.05f, 0.15f, 1f)
                )
            )
        }

        // --- FASE 2: Teks "KOSIN" Meluncur Masuk dari Samping Kiri (1150ms - 2200ms) ---
        delay(1150)
        textAlpha.snapTo(1f)
        launch {
            textOffsetX.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 1050,
                    easing = CubicBezierEasing(0.16f, 0.95f, 0.28f, 1f)
                )
            )
        }

        // --- FASE 3: Jeda Sejenak pada Komposisi Logo + Teks Sempurna (2200ms - 3800ms) ---
        // Memberi jeda santai ~1.6 detik agar user menikmati logo & teks utuh
        delay(1650) // Sekarang di ~3800ms

        // --- FASE 4: Logo Membesar Masif (14.5x) & Teks KOSIN Membesar Ekstra Besar (2.75x) Sesuai [Image #18] ---
        // Durasi 1500ms agar efek pembesarannya lembut dan sinematik
        launch {
            // Logo membesar masif hingga 14.5x lipat sampai hanya menyisakan lengkungan ungu di tepi frame
            logoScale.animateTo(
                targetValue = 14.5f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = CubicBezierEasing(0.35f, 0.0f, 0.18f, 1f)
                )
            )
        }
        launch {
            logoOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = CubicBezierEasing(0.35f, 0.0f, 0.18f, 1f)
                )
            )
        }
        launch {
            // Teks KOSIN membesar ekstra besar (2.85x) membentang megah di tengah frame (Image #19)
            textScale.animateTo(
                targetValue = 2.85f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = CubicBezierEasing(0.35f, 0.0f, 0.18f, 1f)
                )
            )
        }
        launch {
            textOffsetY.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = 1500,
                    easing = CubicBezierEasing(0.35f, 0.0f, 0.18f, 1f)
                )
            )
        }

        // --- FASE 5: Tahan Sejenak di Tampilan Image #18 Lalu Transisi Mulus ke Onboarding (5300ms - 7000ms) ---
        delay(1650) // Tahan tampilan Image #18 selama ~1.65 detik agar terlihat megah dan jelas

        // Transisi halus ke onboarding berikutnya
        fadeOverlayAlpha.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing)
        )

        finishOnce()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFFFCF8FF))
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Pengguna dapat mengetuk layar kapan saja untuk melewati animasi langsung
                finishOnce()
            },
        contentAlignment = Alignment.Center
    ) {
        // 1. Elemen Logo 3D KOSIN Ultra HD (Jatuh dari atas, berputar 720°, lalu membesar masif)
        Image(
            painter = ultraHdLogoPainter,
            contentDescription = "Logo KOSIN",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .size(130.dp)
                .graphicsLayer {
                    translationY = logoOffsetY.value.dp.toPx()
                    rotationZ = logoRotation.value
                    scaleX = logoScale.value
                    scaleY = logoScale.value
                }
        )

        // 2. Elemen Teks Brand "KOSIN" (Font Rubik Black ekstra tebal sesuai Image #19)
        Text(
            text = "KOSIN",
            style = TextStyle(
                fontFamily = RubikFamily,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp,
                lineHeight = 32.sp,
                letterSpacing = (-0.5).sp,
                brush = KosinBrandGradient
            ),
            modifier = Modifier
                .graphicsLayer {
                    translationX = textOffsetX.value.dp.toPx()
                    translationY = textOffsetY.value.dp.toPx()
                    scaleX = textScale.value
                    scaleY = textScale.value
                    alpha = textAlpha.value
                }
        )

        // 3. Overlay Transisi Halus Penutup (Menghindari perpindahan kasar saat navigasi)
        if (fadeOverlayAlpha.value > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fadeOverlayAlpha.value }
                    .background(Color(0xFFFCF8FF))
            )
        }
    }
}
