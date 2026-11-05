package com.kosin.app.presentation.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.R
import com.kosin.app.core.theme.KosinBrandGradient
import com.kosin.app.core.theme.OutfitFamily
import kotlinx.coroutines.delay

/**
 * Layar Pembuka / Onboarding KOSIN
 * Sesuai 100% presisi dengan desain Figma (Image #2):
 * - Background putih bersih (#FFFFFF)
 * - Logo 3D KOSIN di tengah layar
 * - Tipografi teks "KOSIN" menggunakan font Outfit ExtraBold
 * - Line-height: 32.sp
 * - Gradasi Linear (Left to Right):
 *   0%   -> #C2A9F7
 *   35%  -> #8156FA
 *   70%  -> #5423E6
 *   100% -> #4826AB
 */
@Composable
fun OnboardingScreen(
    onOnboardingFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Animasi transisi masuk (Fade-in & Scale-up yang halus dan elegan)
    var isVisible by remember { mutableStateOf(false) }

    val alphaAnim by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "onboarding_alpha"
    )

    val scaleAnim by animateFloatAsState(
        targetValue = if (isVisible) 1f else 0.88f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "onboarding_scale"
    )

    // Trigger animasi saat composable masuk ke komposisi
    LaunchedEffect(Unit) {
        isVisible = true
        // Tampilkan layar pembuka selama 2.5 detik lalu lanjut ke layar utama
        delay(2500)
        onOnboardingFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Pengguna dapat mengetuk layar kapan saja untuk melewati jeda waktu langsung
                onOnboardingFinished()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .alpha(alphaAnim)
                .scale(scaleAnim)
        ) {
            // Logo 3D Ikon KOSIN (Sesuai aset logo_kosin.webp pada Figma)
            Image(
                painter = painterResource(id = R.drawable.logo_kosin),
                contentDescription = "Logo KOSIN",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(130.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Teks Brand "KOSIN" dengan Font Outfit ExtraBold & Gradasi Linear Eksak
            Text(
                text = "KOSIN",
                style = TextStyle(
                    fontFamily = OutfitFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 32.sp,
                    lineHeight = 32.sp,
                    letterSpacing = 1.2.sp,
                    brush = KosinBrandGradient
                )
            )
        }
    }
}
