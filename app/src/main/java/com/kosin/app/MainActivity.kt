package com.kosin.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.kosin.app.core.navigation.BottomNavBar
import com.kosin.app.core.navigation.Screen
import com.kosin.app.core.theme.KosinTheme
import com.kosin.app.presentation.auth.AuthScreen
import com.kosin.app.presentation.catalog.CatalogScreen
import com.kosin.app.presentation.detail.DetailKosScreen
import com.kosin.app.presentation.favorite.FavoriteScreen
import com.kosin.app.presentation.home.HomeScreen
import com.kosin.app.presentation.map.MapScreen
import com.kosin.app.presentation.owner.AddPropertyStep1Screen
import com.kosin.app.presentation.owner.AddPropertyStep2Screen
import com.kosin.app.presentation.owner.OwnerHomeScreen
import com.kosin.app.presentation.owner.OwnerPropertiesScreen
import com.kosin.app.presentation.owner.OwnerRoomsScreen
import com.kosin.app.presentation.owner.PropertyFormData
import com.kosin.app.presentation.owner.PublishSuccessScreen
import com.kosin.app.presentation.owner.ValidatePublishScreen
import com.kosin.app.presentation.profile.ProfileScreen
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.hilt.navigation.compose.hiltViewModel
import com.kosin.app.presentation.owner.OwnerViewModel
import kotlinx.coroutines.launch
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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

    // Tampilkan Bottom Bar hanya pada 5 Tab Utama
    val isBottomBarVisible = currentRoute in Screen.bottomNavItems.map { it.route }

    // Shared form data untuk alur tambah properti hingga publikasi
    val propertyFormData = remember { PropertyFormData() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        bottomBar = {
            if (isBottomBarVisible) {
                BottomNavBar(navController = navController)
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(if (isBottomBarVisible) innerPadding else androidx.compose.foundation.layout.PaddingValues())
        ) {
            // 1. Frame Inti: Homepage / Beranda (Figma High Fidelity)
            composable(Screen.Home.route) {
                HomeScreen(
                    onNavigateToCatalog = { typeFilter ->
                        navController.navigate(Screen.Catalog.route) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToDetail = { kosId ->
                        navController.navigate(Screen.Detail.createRoute(kosId))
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
            composable(Screen.Catalog.route) {
                CatalogScreen(
                    onNavigateToDetail = { kosId ->
                        navController.navigate(Screen.Detail.createRoute(kosId))
                    }
                )
            }

            // 3. Frame Inti: Peta Kos Madiun (OpenStreetMap & High Fidelity Card)
            composable(Screen.Map.route) {
                MapScreen(
                    onNavigateToDetail = { kosId ->
                        navController.navigate(Screen.Detail.createRoute(kosId))
                    }
                )
            }

            // 4. Frame Inti: Favorit Kos
            composable(Screen.Favorites.route) {
                FavoriteScreen(
                    onNavigateToCatalog = {
                        navController.navigate(Screen.Catalog.route) {
                            popUpTo(Screen.Home.route) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onNavigateToDetail = { kosId ->
                        navController.navigate(Screen.Detail.createRoute(kosId))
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
                        navController.navigate(Screen.OwnerHome.route)
                    }
                )
            }

            // 6. Layar Detail Kos Lengkap (Figma High Fidelity)
            composable(
                route = Screen.Detail.route,
                arguments = listOf(navArgument("kosId") { type = NavType.StringType })
            ) { backStackEntry ->
                val kosId = backStackEntry.arguments?.getString("kosId") ?: ""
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

            // 8. Portal Pemilik Kos: Beranda (Figma Node: 356:562)
            composable(Screen.OwnerHome.route) {
                OwnerHomeScreen(
                    onNavigateToSeekerMode = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = false }
                        }
                    },
                    onNavigateToAddProperty = {
                        navController.navigate(Screen.OwnerAddStep1.route)
                    },
                    onNavigateToManageRooms = { _ ->
                        navController.navigate(Screen.OwnerRooms.route)
                    },
                    onNavigateToProperties = {
                        navController.navigate(Screen.OwnerProperties.route)
                    },
                    onNavigateToChat = {
                        // Dapat diarahkan ke WhatsApp atau chat
                    },
                    onNavigateToNotifications = {
                        // Dapat diarahkan ke halaman pemberitahuan
                    }
                )
            }

            // 9. Portal Pemilik Kos: Portofolio Properti (Figma Image #7: Properti.png)
            composable(Screen.OwnerProperties.route) {
                OwnerPropertiesScreen(
                    onNavigateToHome = {
                        navController.navigate(Screen.OwnerHome.route) {
                            popUpTo(Screen.OwnerHome.route) { inclusive = true }
                        }
                    },
                    onNavigateToChat = { /* Chat penghuni */ },
                    onNavigateToRooms = { _ ->
                        navController.navigate(Screen.OwnerRooms.route)
                    },
                    onNavigateToProfile = {
                        navController.navigate(Screen.Profile.route)
                    },
                    onNavigateToAddProperty = {
                        navController.navigate(Screen.OwnerAddStep1.route)
                    },
                    onEditProperty = { _ ->
                        navController.navigate(Screen.OwnerAddStep1.route)
                    }
                )
            }

            // 10. Portal Pemilik Kos: Kelola Kamar (Figma Image #6: Kamar.png)
            composable(Screen.OwnerRooms.route) {
                OwnerRoomsScreen(
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToHome = {
                        navController.navigate(Screen.OwnerHome.route) {
                            popUpTo(Screen.OwnerHome.route) { inclusive = true }
                        }
                    },
                    onNavigateToProperties = {
                        navController.navigate(Screen.OwnerProperties.route)
                    },
                    onNavigateToChat = { /* Chat */ },
                    onNavigateToProfile = {
                        navController.navigate(Screen.Profile.route)
                    },
                    onNavigateToAddRoom = {
                        // Dialog atau aksi tambah kamar
                    },
                    onEditRoom = { _ ->
                        // Edit kamar
                    },
                    onViewTenantDetail = { _ ->
                        // Detail penyewa
                    }
                )
            }

            // 11. Form Tambah Properti Langkah 1 dari 2 (Figma Image #8: Tambah Properti.png)
            composable(Screen.OwnerAddStep1.route) {
                AddPropertyStep1Screen(
                    formData = propertyFormData,
                    onNavigateBack = { navController.popBackStack() },
                    onNavigateToStep2 = { navController.navigate(Screen.OwnerAddStep2.route) },
                    onSaveDraft = { navController.popBackStack() }
                )
            }

            // 12. Form Tambah Properti Langkah 2 dari 2 (Figma Image #9: Isi Informasi Properti.png)
            composable(Screen.OwnerAddStep2.route) {
                AddPropertyStep2Screen(
                    formData = propertyFormData,
                    onNavigateBack = { navController.popBackStack() },
                    onSaveAndValidate = { navController.navigate(Screen.OwnerValidatePublish.route) },
                    onBackToStep1 = { navController.popBackStack() }
                )
            }

            // 13. Validasi Lokasi & Dokumen Publikasi (Figma Image #10: Validasi Data Lengkap.png)
            composable(Screen.OwnerValidatePublish.route) {
                val coroutineScope = rememberCoroutineScope()
                val ownerViewModel: OwnerViewModel = hiltViewModel()
                ValidatePublishScreen(
                    formData = propertyFormData,
                    onNavigateBack = { navController.popBackStack() },
                    onProceedPublish = {
                        coroutineScope.launch {
                            ownerViewModel.publishNewProperty(propertyFormData)
                            navController.navigate(Screen.OwnerPublishSuccess.route)
                        }
                    },
                    onEditBack = { navController.popBackStack() }
                )
            }

            // 14. Sukses Publikasi & Pratinjau Tampil di Katalog (Figma Image #11: Kos Tampil di Katalog.png)
            composable(Screen.OwnerPublishSuccess.route) {
                PublishSuccessScreen(
                    formData = propertyFormData,
                    onNavigateToRooms = {
                        navController.navigate(Screen.OwnerRooms.route) {
                            popUpTo(Screen.OwnerHome.route) { inclusive = false }
                        }
                    },
                    onNavigateToCatalogPreview = {
                        navController.navigate(Screen.Catalog.route)
                    },
                    onNavigateToProperties = {
                        navController.navigate(Screen.OwnerProperties.route) {
                            popUpTo(Screen.OwnerHome.route) { inclusive = false }
                        }
                    }
                )
            }
        }
    }
}
