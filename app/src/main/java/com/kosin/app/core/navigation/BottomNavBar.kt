package com.kosin.app.core.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.TravelExplore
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import com.kosin.app.core.theme.KosinBorder
import com.kosin.app.core.theme.PlusJakartaSansFamily

// Warna signature Navbar Utama KOSIN sesuai Figma Image #12
private val NavPurplePrimary = Color(0xFF5B3CEE)
private val NavActivePillBg = Color(0xFFEDE9FE)
private val NavActivePillBorder = Color(0xFFD8CCFF)

/**
 * Navbar Utama Aplikasi KOSIN (Pencari Kos & Pengguna Umum)
 * Dirancang persis sesuai spesifikasi Figma Image #12 (Navbar utama.png):
 * - Kapsul rounded-pill ungu lavender pada item yang sedang aktif
 * - Ikon presisi: Home, TravelExplore (Katalog), Map + Search (Peta), Bookmark + Heart (Favorit), Person (Profil)
 * - Warna konsisten ungu modern pada teks dan ikon di setiap state
 */
@Composable
fun BottomNavBar(navController: NavController) {
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(elevation = 16.dp, spotColor = Color(0x1F1F1B3A)),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = CardDefaults.outlinedCardBorder().copy(
            brush = androidx.compose.ui.graphics.SolidColor(KosinBorder)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Screen.bottomNavItems.forEach { screen ->
                val isSelected = currentRoute == screen.route

                MainNavItem(
                    screen = screen,
                    isSelected = isSelected,
                    onClick = {
                        if (currentRoute != screen.route) {
                            if (screen.route == Screen.Home.route) {
                                val popped = navController.popBackStack(Screen.Home.route, inclusive = false)
                                if (!popped) {
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            } else {
                                navController.navigate(screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MainNavItem(
    screen: Screen,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    val containerBgColor by animateColorAsState(
        targetValue = if (isSelected) NavActivePillBg else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "nav_pill_bg"
    )

    val containerBorderColor by animateColorAsState(
        targetValue = if (isSelected) NavActivePillBorder else Color.Transparent,
        animationSpec = tween(durationMillis = 200),
        label = "nav_pill_border"
    )

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .background(containerBgColor)
            .border(
                width = if (isSelected) 1.5.dp else 0.dp,
                color = containerBorderColor,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) { onClick() }
            .padding(
                horizontal = if (isSelected) 16.dp else 10.dp,
                vertical = 6.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Render Ikon Spesifik Sesuai Figma Image #12
            MainNavIcon(screen = screen)

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = screen.title,
                fontFamily = PlusJakartaSansFamily,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
                color = NavPurplePrimary
            )
        }
    }
}

/**
 * Komponen Ikon Presisi Sesuai Figma Navbar Utama:
 * - Beranda: Outlined Home
 * - Katalog: Globe dengan Kaca Pembesar (TravelExplore)
 * - Peta: Peta Lipat (Tri-Fold) dengan Kaca Pembesar di Pojok Bawah
 * - Favorit: Bookmark Pita dengan Hati di Pojok Bawah
 * - Profil: Solid Person Avatar
 */
@Composable
private fun MainNavIcon(screen: Screen) {
    when (screen.route) {
        Screen.Home.route -> {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = "Beranda",
                tint = NavPurplePrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        Screen.Catalog.route -> {
            Icon(
                imageVector = Icons.Outlined.TravelExplore,
                contentDescription = "Katalog",
                tint = NavPurplePrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        Screen.Map.route -> {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = "Peta",
                    tint = NavPurplePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = null,
                    tint = NavPurplePrimary,
                    modifier = Modifier
                        .size(11.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 1.dp, y = 1.dp)
                )
            }
        }

        Screen.Favorites.route -> {
            Box(
                modifier = Modifier.size(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = "Favorit",
                    tint = NavPurplePrimary,
                    modifier = Modifier.size(22.dp)
                )
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = NavPurplePrimary,
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                )
            }
        }

        Screen.Profile.route -> {
            Icon(
                imageVector = Icons.Filled.Person,
                contentDescription = "Profil",
                tint = NavPurplePrimary,
                modifier = Modifier.size(24.dp)
            )
        }

        else -> {
            Icon(
                imageVector = Icons.Outlined.Home,
                contentDescription = null,
                tint = NavPurplePrimary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
