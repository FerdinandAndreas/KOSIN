package com.kosin.app

import android.app.Activity
import android.graphics.Color as AndroidColor
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import kotlinx.coroutines.launch
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kosin.app.core.navigation.BottomNavBar
import com.kosin.app.core.navigation.Screen
import com.kosin.app.core.theme.KosinTheme
import com.kosin.app.data.local.AppMode
import com.kosin.app.presentation.auth.AuthScreen
import com.kosin.app.presentation.catalog.CatalogScreen
import com.kosin.app.presentation.detail.DetailKosScreen
import com.kosin.app.presentation.favorite.FavoriteScreen
import com.kosin.app.presentation.home.HomeScreen
import com.kosin.app.presentation.map.MapScreen
import com.kosin.app.presentation.onboarding.OnboardingScreen
import com.kosin.app.presentation.owner.OwnerAddPropertyScreen
import com.kosin.app.presentation.owner.OwnerAddRoomScreen
import com.kosin.app.presentation.owner.OwnerChatDetailScreen
import com.kosin.app.presentation.owner.OwnerChatListScreen
import com.kosin.app.presentation.owner.OwnerComplaintDetailScreen
import com.kosin.app.presentation.owner.OwnerComplaintsScreen
import com.kosin.app.presentation.owner.OwnerDashboardScreen
import com.kosin.app.presentation.owner.OwnerEditPropertyScreen
import com.kosin.app.presentation.owner.OwnerEditRoomScreen
import com.kosin.app.presentation.owner.OwnerInviteCodeScreen
import com.kosin.app.presentation.owner.OwnerInvoicesScreen
import com.kosin.app.presentation.owner.OwnerOnboardingScreen
import com.kosin.app.presentation.owner.OwnerPaymentVerificationScreen
import com.kosin.app.presentation.owner.OwnerProfileScreen
import com.kosin.app.presentation.owner.OwnerPropertiesScreen
import com.kosin.app.presentation.owner.OwnerRegisterStep1Screen
import com.kosin.app.presentation.owner.OwnerRegisterStep2Screen
import com.kosin.app.presentation.owner.OwnerRegisterStep3Screen
import com.kosin.app.presentation.owner.OwnerRoomsScreen
import com.kosin.app.presentation.owner.OwnerViewModel
import com.kosin.app.presentation.profile.InquiryHistoryScreen
import com.kosin.app.presentation.profile.ProfileScreen
import com.kosin.app.presentation.tenant.TenantBillsScreen
import com.kosin.app.presentation.tenant.TenantComplaintScreen
import com.kosin.app.presentation.tenant.TenantDashboardScreen
import com.kosin.app.presentation.tenant.TenantHousingInfoScreen
import com.kosin.app.presentation.tenant.TenantInvoiceHistoryScreen
import com.kosin.app.presentation.tenant.TenantLoginScreen
import com.kosin.app.presentation.tenant.TenantPaymentDetailScreen
import com.kosin.app.presentation.tenant.TenantProfileScreen
import androidx.hilt.navigation.compose.hiltViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                AndroidColor.TRANSPARENT,
                AndroidColor.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                AndroidColor.WHITE,
                AndroidColor.WHITE
            )
        )
        setContent {
            KosinTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val view = LocalView.current

    if (!view.isInEditMode) {
        val useLightStatusBarIcons = currentRoute !in setOf(
            Screen.OwnerDashboard.route,
            Screen.TenantDashboard.route,
            Screen.TenantLogin.route
        )
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = useLightStatusBarIcons
                controller.isAppearanceLightNavigationBars = true
            }
        }
    }

    // ViewModel Pemilik Kos Shared untuk Alur Registrasi & Dashboard
    val ownerViewModel: OwnerViewModel = hiltViewModel()
    val coroutineScope = rememberCoroutineScope()
    val appContext = LocalContext.current
    val tenantKickedNotice by ownerViewModel.tenantKickedNotice.collectAsState()

    val tenantRoutes = remember {
        setOf(
            Screen.TenantDashboard.route,
            Screen.TenantProfile.route,
            Screen.TenantBills.route,
            Screen.TenantPaymentDetail.route,
            Screen.TenantInvoiceHistory.route,
            Screen.TenantHousingInfo.route,
            Screen.TenantComplaint.route
        )
    }

    LaunchedEffect(tenantKickedNotice, currentRoute) {
        val notice = tenantKickedNotice
        if (!notice.isNullOrBlank()) {
            if (currentRoute in tenantRoutes) {
                Toast.makeText(appContext, notice, Toast.LENGTH_LONG).show()
                ownerViewModel.clearTenantKickedNotice()
                navController.navigate(Screen.Home.route) {
                    popUpTo(0) { inclusive = true }
                    launchSingleTop = true
                }
            } else {
                ownerViewModel.clearTenantKickedNotice()
            }
        }
    }

    // Tampilkan Bottom Bar hanya pada 5 Tab Utama Pencari Kos (Onboarding tidak menampilkan bottom bar)
    val isBottomBarVisible = Screen.matchesBottomNavRoute(currentRoute)

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = ComposeColor.White,
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavBar(navController = navController)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Onboarding.route,
            enterTransition = {
                val fromBottomNav = Screen.matchesBottomNavRoute(initialState.destination.route)
                val toBottomNav = Screen.matchesBottomNavRoute(targetState.destination.route)
                when {
                    initialState.destination.route == Screen.Onboarding.route -> {
                        fadeIn(animationSpec = tween(420, easing = FastOutSlowInEasing))
                    }
                    fromBottomNav && toBottomNav -> {
                        fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing)) +
                            scaleIn(initialScale = 0.985f, animationSpec = tween(240, easing = FastOutSlowInEasing))
                    }
                    else -> {
                        slideIntoContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                            initialOffset = { it / 4 }
                        ) + fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing))
                    }
                }
            },
            exitTransition = {
                val fromBottomNav = Screen.matchesBottomNavRoute(initialState.destination.route)
                val toBottomNav = Screen.matchesBottomNavRoute(targetState.destination.route)
                when {
                    initialState.destination.route == Screen.Onboarding.route -> {
                        fadeOut(animationSpec = tween(300, easing = FastOutSlowInEasing))
                    }
                    fromBottomNav && toBottomNav -> {
                        fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                    }
                    else -> {
                        slideOutOfContainer(
                            towards = AnimatedContentTransitionScope.SlideDirection.Start,
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                            targetOffset = { it / 8 }
                        ) + fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
                    }
                }
            },
            popEnterTransition = {
                val fromBottomNav = Screen.matchesBottomNavRoute(initialState.destination.route)
                val toBottomNav = Screen.matchesBottomNavRoute(targetState.destination.route)
                if (fromBottomNav && toBottomNav) {
                    fadeIn(animationSpec = tween(240, easing = FastOutSlowInEasing))
                } else {
                    slideIntoContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                        initialOffset = { it / 8 }
                    ) + fadeIn(animationSpec = tween(260, easing = FastOutSlowInEasing))
                }
            },
            popExitTransition = {
                val fromBottomNav = Screen.matchesBottomNavRoute(initialState.destination.route)
                val toBottomNav = Screen.matchesBottomNavRoute(targetState.destination.route)
                if (fromBottomNav && toBottomNav) {
                    fadeOut(animationSpec = tween(180, easing = FastOutSlowInEasing))
                } else {
                    slideOutOfContainer(
                        towards = AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = tween(300, easing = FastOutSlowInEasing),
                        targetOffset = { it / 4 }
                    ) + fadeOut(animationSpec = tween(220, easing = FastOutSlowInEasing))
                }
            },
            modifier = if (isBottomBarVisible) {
                Modifier.padding(innerPadding)
            } else {
                Modifier
                    .navigationBarsPadding()
                    .consumeWindowInsets(WindowInsets.navigationBars)
            }
        ) {
            // 0. Layar Pembuka / Onboarding KOSIN (Figma High Fidelity Image #2)
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    onOnboardingFinished = {
                        coroutineScope.launch {
                            val lastMode = ownerViewModel.getLastAppModeOnce()
                            when (lastMode) {
                                AppMode.OWNER -> {
                                    val isOwner = ownerViewModel.isOwner()
                                    if (isOwner) {
                                        navController.navigate(Screen.OwnerDashboard.route) {
                                            popUpTo(0) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                AppMode.TENANT -> {
                                    val isConnected = ownerViewModel.hasAuthenticatedUser() &&
                                        ownerViewModel.verifyActiveTenantConnection()
                                    if (isConnected) {
                                        navController.navigate(Screen.TenantDashboard.route) {
                                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    } else {
                                        navController.navigate(Screen.Home.route) {
                                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                                            launchSingleTop = true
                                        }
                                    }
                                }
                                else -> {
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                                        launchSingleTop = true
                                    }
                                }
                            }
                        }
                    }
                )
            }

            // 1. Frame Inti: Homepage / Beranda (Figma High Fidelity)
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToCatalog = { typeFilter ->
                        val hasTypeFilter = !typeFilter.isNullOrBlank()
                        navController.navigate(Screen.Catalog.createRoute(typeFilter)) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = !hasTypeFilter
                        }
                    },
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.Profile.route) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }

            // 2. Frame Inti: Katalog Kos (Figma High Fidelity)
            composable(
                route = Screen.Catalog.route,
                arguments = listOf(
                    navArgument("typeFilter") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val rawTypeFilter = backStackEntry.arguments?.getString("typeFilter")
                val initialTypeFilter = rawTypeFilter?.let { android.net.Uri.decode(it) }
                CatalogScreen(
                    initialTypeFilter = initialTypeFilter,
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    }
                )
            }

            // 3. Frame Inti: Peta Kos Madiun (OpenStreetMap & High Fidelity Card)
            composable(Screen.Map.route) {
                MapScreen(
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    }
                )
            }

            // 4. Frame Inti: Favorit Kos
            composable(Screen.Favorites.route) {
                FavoriteScreen(
                    onNavigateToCatalog = {
                        navController.navigate(Screen.Catalog.createRoute(null)) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    }
                )
            }

            // 5. Frame Inti: Profil (Tamu / Pengguna Login Figma High Fidelity)
            composable(Screen.Profile.route) {
                ProfileScreen(
                    onNavigateToLogin = {
                        navController.navigate(Screen.Auth.createRoute(false))
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Auth.createRoute(true))
                    },
                    onNavigateToOwnerMode = {
                        ownerViewModel.switchToOwnerMode(
                            onAlreadyOwner = {
                                navController.navigate(Screen.OwnerDashboard.route) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            onNeedsRegistration = {
                                navController.navigate(Screen.OwnerOnboarding.route)
                            },
                            onRequiresAuth = {
                                navController.navigate(Screen.Auth.createRoute(isRegister = false))
                            }
                        )
                    },
                    onNavigateToOccupiedKos = {
                        coroutineScope.launch {
                            if (!ownerViewModel.hasAuthenticatedUser()) {
                                navController.navigate(Screen.Auth.createRoute(isRegister = false))
                                return@launch
                            }
                            val wasLocallyConnected = ownerViewModel.isTenantConnected()
                            val isConnected = ownerViewModel.verifyActiveTenantConnection()
                            if (isConnected) {
                                ownerViewModel.switchToTenantMode {
                                    navController.navigate(Screen.TenantDashboard.route) {
                                        launchSingleTop = true
                                    }
                                }
                            } else {
                                if (wasLocallyConnected) {
                                    Toast.makeText(
                                        appContext,
                                        "Kamar Anda sebelumnya telah dihapus atau dilepas oleh pengelola kos.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                                navController.navigate(Screen.TenantLogin.route) {
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    onNavigateToInquiries = {
                        navController.navigate(Screen.InquiryHistory.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Screen.InquiryHistory.route) {
                InquiryHistoryScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    }
                )
            }

            // 6. Layar Detail Kos Lengkap (Figma High Fidelity)
            composable(
                route = Screen.Detail.route,
                arguments = listOf(navArgument("kosId") { type = NavType.StringType })
            ) { backStackEntry ->
                val kosId = android.net.Uri.decode(backStackEntry.arguments?.getString("kosId") ?: "")
                DetailKosScreen(
                    kosId = kosId,
                    onNavigateBack = {
                        navController.popBackStack()
                    }
                )
            }

            // 7. Layar Autentikasi (Masuk & Daftar dengan Role Selector)
            composable(
                route = Screen.Auth.route,
                arguments = listOf(
                    navArgument("isRegister") {
                        type = NavType.BoolType
                        defaultValue = false
                    }
                )
            ) { backStackEntry ->
                val isRegister = backStackEntry.arguments?.getBoolean("isRegister") ?: false
                AuthScreen(
                    initialIsRegister = isRegister,
                    onNavigateBack = {
                        navController.popBackStack()
                    },
                    onAuthSuccess = {
                        navController.popBackStack()
                    }
                )
            }

            // 8. Registrasi Ulang Sebagai Pemilik Kos (Figma Image #4)
            composable(Screen.OwnerOnboarding.route) {
                OwnerOnboardingScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToRegister = {
                        navController.navigate(Screen.OwnerRegisterStep1.route)
                    }
                )
            }

            // 9. Registrasi Pemilik Kos - Step 1: Data Diri (Figma Image #5)
            composable(Screen.OwnerRegisterStep1.route) {
                OwnerRegisterStep1Screen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToStep2 = {
                        navController.navigate(Screen.OwnerRegisterStep2.route)
                    }
                )
            }

            // 10. Registrasi Pemilik Kos - Step 2: Informasi Kos & Peta (Figma Image #6)
            composable(Screen.OwnerRegisterStep2.route) {
                OwnerRegisterStep2Screen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToStep3 = {
                        navController.navigate(Screen.OwnerRegisterStep3.route)
                    }
                )
            }

            // 11. Registrasi Pemilik Kos - Step 3: Dokumen & Rekening
            composable(Screen.OwnerRegisterStep3.route) {
                OwnerRegisterStep3Screen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onRegistrationSuccess = {
                        navController.navigate(Screen.OwnerDashboard.route) {
                            popUpTo(0) {
                                inclusive = true
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 12. Dashboard Pemilik Kos (Figma Image #7)
            composable(Screen.OwnerDashboard.route) {
                OwnerDashboardScreen(
                    viewModel = ownerViewModel,
                    onSwitchToSeekerMode = {
                        ownerViewModel.switchToSeekerMode {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.OwnerDashboard.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.OwnerProfile.route)
                    },
                    onNavigateToChat = {
                        navController.navigate(Screen.OwnerChatList.route)
                    },
                    onNavigateToProperties = {
                        navController.navigate(Screen.OwnerProperties.route)
                    },
                    onNavigateToRooms = {
                        navController.navigate(Screen.OwnerRooms.route)
                    },
                    onNavigateToAddRoom = {
                        navController.navigate(Screen.OwnerAddRoom.route)
                    },
                    onNavigateToAddProperty = {
                        navController.navigate(Screen.OwnerAddProperty.route)
                    },
                    onNavigateToInvoices = {
                        navController.navigate(Screen.OwnerInvoices.route)
                    },
                    onNavigateToComplaints = {
                        navController.navigate(Screen.OwnerComplaints.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 13. Profil Pemilik Kos (Figma Image #10)
            composable(Screen.OwnerProfile.route) {
                OwnerProfileScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onLogoutSuccess = {
                        ownerViewModel.logout {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onNavigateToInvoices = {
                        navController.navigate(Screen.OwnerInvoices.route)
                    },
                    onNavigateToComplaints = {
                        navController.navigate(Screen.OwnerComplaints.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToRooms = {
                        navController.navigate(Screen.OwnerRooms.createRoute())
                    }
                )
            }

            // 14. Pesan / Obrolan Pemilik Kos (Figma Image #11)
            composable(Screen.OwnerChatList.route) {
                OwnerChatListScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToChatDetail = { chatId ->
                        navController.navigate(Screen.OwnerChatDetail.createRoute(chatId))
                    }
                )
            }

            // 15. Detail Percakapan dengan Penghuni (Figma Image #12)
            composable(
                route = Screen.OwnerChatDetail.route,
                arguments = listOf(navArgument("chatId") { type = NavType.StringType })
            ) { backStackEntry ->
                val chatId = android.net.Uri.decode(backStackEntry.arguments?.getString("chatId") ?: "iqbal")
                OwnerChatDetailScreen(
                    chatId = chatId,
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 16. Kelola Properti Pemilik Kos (Figma Image #13)
            composable(Screen.OwnerProperties.route) {
                OwnerPropertiesScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddProperty = {
                        navController.navigate(Screen.OwnerAddProperty.route)
                    },
                    onNavigateToDetail = { kosId ->
                        if (kosId.isNotBlank()) {
                            navController.navigate(Screen.Detail.createRoute(kosId))
                        }
                    },
                    onNavigateToRooms = { kosId ->
                        navController.navigate(Screen.OwnerRooms.createRoute(kosId))
                    },
                    onNavigateToEditProperty = { propertyId ->
                        if (propertyId.isNotBlank()) {
                            navController.navigate(Screen.OwnerEditProperty.createRoute(propertyId))
                        }
                    }
                )
            }

            // 17. Tambah Properti Baru (Figma Image #14)
            composable(Screen.OwnerAddProperty.route) {
                OwnerAddPropertyScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = {
                        navController.popBackStack()
                    }
                )
            }

            // 17b. Edit Properti Kos
            composable(
                route = Screen.OwnerEditProperty.route,
                arguments = listOf(navArgument("propertyId") { type = NavType.StringType })
            ) { backStackEntry ->
                val propertyId = android.net.Uri.decode(backStackEntry.arguments?.getString("propertyId") ?: "")
                OwnerEditPropertyScreen(
                    propertyId = propertyId,
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = {
                        navController.popBackStack()
                    },
                    onDeleteSuccess = {
                        navController.popBackStack()
                    }
                )
            }

            // 18. Kelola Kamar (Figma Image #15)
            composable(
                route = Screen.OwnerRooms.route,
                arguments = listOf(navArgument("propertyId") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { backStackEntry ->
                val propertyId = backStackEntry.arguments?.getString("propertyId")?.let { android.net.Uri.decode(it) }
                OwnerRoomsScreen(
                    viewModel = ownerViewModel,
                    initialPropertyId = propertyId,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToAddRoom = {
                        navController.navigate(Screen.OwnerAddRoom.route)
                    },
                    onNavigateToEditRoom = { roomId ->
                        if (roomId.isNotBlank()) {
                            navController.navigate(Screen.OwnerEditRoom.createRoute(roomId))
                        }
                    },
                    onNavigateToInviteCodes = {
                        navController.navigate(Screen.OwnerInviteCodes.route)
                    }
                )
            }

            // 18b. Kode Undangan Penghuni (Figma Image #3 & Image #4)
            composable(Screen.OwnerInviteCodes.route) {
                OwnerInviteCodeScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 19. Tambah Kamar Baru (Figma Image #16)
            composable(Screen.OwnerAddRoom.route) {
                OwnerAddRoomScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = {
                        navController.popBackStack()
                    }
                )
            }

            // 20. Edit Kamar (Figma Image #18)
            composable(
                route = Screen.OwnerEditRoom.route,
                arguments = listOf(navArgument("roomId") { type = NavType.StringType })
            ) { backStackEntry ->
                val roomId = android.net.Uri.decode(backStackEntry.arguments?.getString("roomId") ?: "room-01")
                OwnerEditRoomScreen(
                    roomId = roomId,
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveSuccess = {
                        navController.popBackStack()
                    }
                )
            }

            // 21. Kelola Tagihan Sewa (Figma Image #19)
            composable(Screen.OwnerInvoices.route) {
                OwnerInvoicesScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToVerification = { invoiceId ->
                        if (invoiceId.isNotBlank()) {
                            navController.navigate(Screen.OwnerPaymentVerification.createRoute(invoiceId))
                        }
                    },
                    onNavigateToChat = { chatId ->
                        if (chatId.isNotBlank()) {
                            navController.navigate(Screen.OwnerChatDetail.createRoute(chatId))
                        }
                    }
                )
            }

            // 21b. Verifikasi Pembayaran Tagihan (Figma Image #9 & Image #10)
            composable(
                route = Screen.OwnerPaymentVerification.route,
                arguments = listOf(navArgument("invoiceId") { type = NavType.StringType })
            ) { backStackEntry ->
                val invoiceId = android.net.Uri.decode(backStackEntry.arguments?.getString("invoiceId") ?: "")
                OwnerPaymentVerificationScreen(
                    invoiceId = invoiceId,
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToChat = { chatId ->
                        navController.navigate(Screen.OwnerChatDetail.createRoute(chatId))
                    }
                )
            }

            // 21b2. Pengaduan Penghuni Kos
            composable(Screen.OwnerComplaints.route) {
                OwnerComplaintsScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToDetail = { complaintId ->
                        navController.navigate(Screen.OwnerComplaintDetail.createRoute(complaintId))
                    }
                )
            }

            // 21b3. Detail Pengaduan Penghuni Kos
            composable(
                route = Screen.OwnerComplaintDetail.route,
                arguments = listOf(navArgument("complaintId") { type = NavType.StringType })
            ) { backStackEntry ->
                val encodedId = backStackEntry.arguments?.getString("complaintId") ?: ""
                val complaintId = android.net.Uri.decode(encodedId)
                OwnerComplaintDetailScreen(
                    complaintId = complaintId,
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 21c. Masuk sebagai Penyewa (Hubungkan Kode Kamar Real)
            composable(Screen.TenantLogin.route) {
                TenantLoginScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = {
                        val popped = navController.popBackStack()
                        if (!popped) {
                            ownerViewModel.switchToSeekerMode {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                    launchSingleTop = true
                                }
                            }
                        }
                    },
                    onLoginSuccess = {
                        navController.navigate(Screen.TenantDashboard.route) {
                            popUpTo(Screen.TenantLogin.route) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 22. Dashboard Penghuni Kos (Kos yang Saya Huni)
            composable(Screen.TenantDashboard.route) {
                TenantDashboardScreen(
                    viewModel = ownerViewModel,
                    onSwitchToSeekerMode = {
                        ownerViewModel.switchToSeekerMode {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.TenantDashboard.route) { inclusive = true }
                                launchSingleTop = true
                            }
                        }
                    },
                    onNavigateBack = {
                        ownerViewModel.switchToSeekerMode {
                            val popped = navController.popBackStack()
                            if (!popped) {
                                navController.navigate(Screen.Home.route) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        }
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.TenantProfile.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToInvoiceHistory = {
                        navController.navigate(Screen.TenantInvoiceHistory.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToBills = {
                        navController.navigate(Screen.TenantBills.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToHousingInfo = {
                        navController.navigate(Screen.TenantHousingInfo.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToComplaint = {
                        navController.navigate(Screen.TenantComplaint.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 23. Profil Penghuni Kos (Figma High Fidelity Image #3)
            composable(Screen.TenantProfile.route) {
                TenantProfileScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onSwitchToSeekerMode = {
                        ownerViewModel.switchToSeekerMode {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    },
                    onLogoutSuccess = {
                        ownerViewModel.logout {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(0) { inclusive = true }
                            }
                        }
                    }
                )
            }

            // 24. Riwayat Tagihan Penghuni Kos (Figma High Fidelity Image #4)
            composable(Screen.TenantInvoiceHistory.route) {
                TenantInvoiceHistoryScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 25. Tagihan Saya Penghuni Kos (Figma High Fidelity Image #6)
            composable(Screen.TenantBills.route) {
                TenantBillsScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToInvoiceHistory = {
                        navController.navigate(Screen.TenantInvoiceHistory.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToPaymentDetail = {
                        navController.navigate(Screen.TenantPaymentDetail.route) {
                            launchSingleTop = true
                        }
                    }
                )
            }

            // 25b. Frame Detail Pembayaran Tagihan Sisi Penghuni Kos (Mockup Full Frame)
            composable(Screen.TenantPaymentDetail.route) {
                TenantPaymentDetailScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() },
                    onPaymentSuccess = { navController.popBackStack() }
                )
            }

            // 26. Info Hunian Penghuni Kos
            composable(Screen.TenantHousingInfo.route) {
                TenantHousingInfoScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }

            // 27. Pengaduan Fasilitas Penghuni Kos
            composable(Screen.TenantComplaint.route) {
                TenantComplaintScreen(
                    viewModel = ownerViewModel,
                    onNavigateBack = { navController.popBackStack() }
                )
            }
        }
    }
}
