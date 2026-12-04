package com.kosin.app.core.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryLighter
import com.kosin.app.core.theme.KosinTextPrimary
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class CelebrationParticle(
    val angleDeg: Float,
    val radiusFactor: Float,
    val dotSizeDp: Float,
    val color: Color
)

private val celebrationParticles = listOf(
    CelebrationParticle(25f, 1.0f, 7f, Color(0xFF22C55E)),
    CelebrationParticle(78f, 0.92f, 5.5f, Color(0xFF8B7BFF)),
    CelebrationParticle(138f, 1.04f, 6.5f, Color(0xFFF59E0B)),
    CelebrationParticle(205f, 0.96f, 6f, Color(0xFF6C5CE7)),
    CelebrationParticle(262f, 1.05f, 7f, Color(0xFF15A06A)),
    CelebrationParticle(320f, 0.94f, 5.5f, Color(0xFFA78BFA))
)

/**
 * Overlay centang melayang interaktif dengan animasi spring pop, ripple halo, path centang tergambar hidup,
 * partikel selebrasi, dan auto-lanjut yang bisa langsung diketuk oleh pengguna.
 */
@Composable
fun AnimatedSuccessOverlay(
    title: String,
    subtitle: String,
    actionLabel: String = "Lanjutkan",
    autoContinueDelayMs: Long = 1350L,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdropAlpha = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.84f) }
    val badgeScale = remember { Animatable(0.35f) }
    val checkProgress = remember { Animatable(0f) }
    val rippleProgress = remember { Animatable(0f) }
    val sparkleProgress = remember { Animatable(0f) }

    val continuedFlag = remember { AtomicBoolean(false) }
    fun triggerContinueOnce() {
        if (continuedFlag.compareAndSet(false, true)) {
            onContinue()
        }
    }

    LaunchedEffect(Unit) {
        launch {
            backdropAlpha.animateTo(1f, animationSpec = tween(durationMillis = 220))
        }
        launch {
            cardScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = 0.68f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(60L)
            badgeScale.animateTo(
                1f,
                animationSpec = spring(
                    dampingRatio = 0.52f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(170L)
            checkProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(140L)
            rippleProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 760, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(190L)
            sparkleProgress.animateTo(
                1f,
                animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
            )
        }
        delay(autoContinueDelayMs)
        triggerContinueOnce()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0x661B1736).copy(alpha = 0.44f * backdropAlpha.value))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { triggerContinueOnce() }
            .padding(horizontal = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .scale(cardScale.value)
                .alpha(backdropAlpha.value)
                .shadow(
                    elevation = 18.dp,
                    shape = RoundedCornerShape(28.dp),
                    spotColor = Color(0x456C5CE7)
                )
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { triggerContinueOnce() },
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color(0xFFEAE5FC))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Visual Centang Melayang + Ripple + Partikel Selebrasi
                Box(
                    modifier = Modifier.size(126.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension / 2f

                        // Ripple Halo mengembang halus
                        val rProg = rippleProgress.value
                        if (rProg > 0f && rProg < 1f) {
                            val ringRadius = (size.minDimension * 0.30f) + (maxRadius * 0.66f * rProg)
                            drawCircle(
                                color = Color(0xFF22C55E).copy(alpha = (1f - rProg) * 0.42f),
                                radius = ringRadius,
                                center = center,
                                style = Stroke(width = (3.5.dp.toPx()) * (1f - rProg * 0.6f))
                            )
                        }

                        // Partikel selebrasi melingkar
                        val sProg = sparkleProgress.value
                        if (sProg > 0f) {
                            val particleAlpha = if (sProg < 0.7f) 1f else (1f - sProg) / 0.3f
                            celebrationParticles.forEach { p ->
                                val rad = (p.angleDeg * PI / 180.0).toFloat()
                                val dist = (size.minDimension * 0.28f) + (maxRadius * 0.56f * p.radiusFactor * sProg)
                                val pos = Offset(
                                    x = center.x + cos(rad) * dist,
                                    y = center.y + sin(rad) * dist
                                )
                                drawCircle(
                                    color = p.color.copy(alpha = particleAlpha.coerceIn(0f, 1f)),
                                    radius = p.dotSizeDp.dp.toPx() * 0.5f * (1f - 0.25f * sProg),
                                    center = pos
                                )
                            }
                        }
                    }

                    // Halo Lavender/Hijau Lembut
                    Box(
                        modifier = Modifier
                            .size(94.dp)
                            .scale(badgeScale.value)
                            .clip(CircleShape)
                            .background(Color(0xFFDCFCE7))
                    )

                    // Lingkaran Utama Centang dengan Gradient Hijau Modern
                    Box(
                        modifier = Modifier
                            .size(74.dp)
                            .scale(badgeScale.value)
                            .shadow(
                                elevation = 10.dp,
                                shape = CircleShape,
                                spotColor = Color(0x5516A34A)
                            )
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF34D399), Color(0xFF15A06A))
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(36.dp)) {
                            val fullCheck = Path().apply {
                                moveTo(size.width * 0.20f, size.height * 0.53f)
                                lineTo(size.width * 0.42f, size.height * 0.74f)
                                lineTo(size.width * 0.82f, size.height * 0.28f)
                            }
                            val pathMeasure = PathMeasure().apply { setPath(fullCheck, false) }
                            val animatedSegment = Path()
                            pathMeasure.getSegment(
                                startDistance = 0f,
                                stopDistance = pathMeasure.length * checkProgress.value,
                                destination = animatedSegment,
                                startWithMoveTo = true
                            )
                            drawPath(
                                path = animatedSegment,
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

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = title,
                    fontFamily = PlusJakartaSansFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = KosinTextPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = subtitle,
                    fontFamily = PlusJakartaSansFamily,
                    fontSize = 13.sp,
                    color = KosinTextSecondary,
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(KosinPrimaryLighter)
                        .clickable { triggerContinueOnce() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = actionLabel,
                        fontFamily = PlusJakartaSansFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = KosinPrimary
                    )
                }
            }
        }
    }
}
