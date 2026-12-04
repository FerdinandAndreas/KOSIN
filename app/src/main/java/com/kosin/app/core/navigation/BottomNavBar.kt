package com.kosin.app.core.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kosin.app.R
import com.kosin.app.core.theme.KosinBorder
import com.kosin.app.core.theme.KosinPrimary
import com.kosin.app.core.theme.KosinPrimaryGradientEnd
import com.kosin.app.core.theme.KosinTextSecondary
import com.kosin.app.core.theme.PlusJakartaSansFamily

/**
 * Navbar Utama Aplikasi KOSIN (Sliding Soft Lavender Oval Indicator)
 * - Bubble kapsul ungu-lavender lembut yang meluncur halus (spring physics)
 * - Ketika aktif: Ikon & teks berwarna PUTIH BERSIH di dalam oval ungu-lavender
 * - Ketika non-aktif: Ikon & teks berwarna abu-abu lavender di atas navbar putih
 */
@Composable
fun BottomNavBar(navController: NavController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val navItems = Screen.bottomNavItems
    val selectedIndex = remember(currentRoute) {
        val baseCurrent = currentRoute?.substringBefore("?")
        val idx = navItems.indexOfFirst { it.route.substringBefore("?") == baseCurrent }
        if (idx >= 0) idx else 0
    }

    // Floating Capsule Bar Container (diangkat di atas tombol Back / Home / Recents sistem)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(36.dp),
                spotColor = Color(0x246C5CE7)
            ),
        shape = RoundedCornerShape(36.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 5.dp)
        ) {
            val totalWidth = maxWidth
            val itemCount = navItems.size
            val itemWidth = totalWidth / itemCount
            val pillPadding = 2.dp
            val pillWidth = itemWidth - (pillPadding * 2)

            // Animasi pergeseran posisi horizontal (Sliding Spring Animation)
            val animatedPillOffset by animateDpAsState(
                targetValue = (itemWidth * selectedIndex) + pillPadding,
                animationSpec = spring(
                    dampingRatio = 0.74f, // Pantulan pegas natural yang hidup
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "sliding_pill_indicator"
            )

            // 1. OVAL UNGU-LAVENDER PEMBUNGKUS DENGAN HIGHLIGHT GLOSSY
            Box(
                modifier = Modifier
                    .offset(x = animatedPillOffset, y = 0.dp)
                    .width(pillWidth)
                    .height(56.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(28.dp),
                        spotColor = Color(0x4D6C5CE7)
                    )
                    .clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                KosinPrimaryGradientEnd, // #8B7BFF Lavender Cerah
                                KosinPrimary             // #6C5CE7 Ungu Lembut Utama
                            )
                        )
                    )
            ) {
                // Kilauan halus di atas kapsul agar berdimensi 3D
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(20.dp)
                        .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                )
            }

            // 2. LAYER 5 TAB MENU (Berada di atas indicator)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                navItems.forEachIndexed { index, screen ->
                    val isSelected = selectedIndex == index
                    val interactionSource = remember { MutableInteractionSource() }

                    // Warna konten: PUTIH saat di dalam bubble ungu-lavender, abu-abu lavender saat non-aktif
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) Color.White else KosinTextSecondary,
                        animationSpec = tween(durationMillis = 220),
                        label = "tab_content_color"
                    )

                    // Animasi scale bounce saat ikon terpilih (terasa lebih hidup)
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.14f else 1.0f,
                        animationSpec = spring(
                            dampingRatio = 0.6f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "tab_icon_scale"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) {
                                val currentBase = currentRoute?.substringBefore("?")
                                val targetBase = screen.route.substringBefore("?")
                                if (currentBase != targetBase) {
                                    if (screen.route == Screen.Home.route) {
                                        val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
                                        if (!popped) {
                                            navController.navigate(Screen.Home.route) {
                                                popUpTo(0) { inclusive = true }
                                                launchSingleTop = true
                                            }
                                        }
                                    } else {
                                        val targetRoute = if (screen is Screen.Catalog) {
                                            Screen.Catalog.createRoute(null)
                                        } else {
                                            screen.route
                                        }
                                        val hasHomeInBackStack = runCatching {
                                            navController.getBackStackEntry(Screen.Home.route)
                                            true
                                        }.getOrDefault(false)
                                        navController.navigate(targetRoute) {
                                            if (hasHomeInBackStack) {
                                                popUpTo(Screen.Home.route) {
                                                    saveState = true
                                                }
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Ikon Vektor Kustom HD dengan Animasi Scale
                            Icon(
                                painter = painterResource(id = getNavDrawableRes(screen.route)),
                                contentDescription = screen.title,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(23.dp)
                                    .scale(iconScale)
                            )

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = screen.title,
                                fontFamily = PlusJakartaSansFamily,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 11.sp,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

/**
 * Pemetaan Ikon Vektor Kustom Berkualitas Tinggi untuk Setiap Tab
 */
private fun getNavDrawableRes(route: String): Int {
    return when (route) {
        Screen.Home.route -> R.drawable.ic_nav_beranda
        Screen.Catalog.route -> R.drawable.ic_nav_katalog
        Screen.Map.route -> R.drawable.ic_nav_peta
        Screen.Favorites.route -> R.drawable.ic_nav_favorit
        Screen.Profile.route -> R.drawable.ic_nav_profil
        else -> R.drawable.ic_nav_beranda
    }
}
