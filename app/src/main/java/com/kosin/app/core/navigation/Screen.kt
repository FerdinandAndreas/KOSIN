package com.kosin.app.core.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import com.kosin.app.core.theme.KosinIcons

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    object Home : Screen("home", "Beranda", KosinIcons.NavHome, KosinIcons.NavHomeOutlined)
    object Catalog : Screen("catalog", "Katalog", KosinIcons.Search, KosinIcons.SearchOutlined)
    object Map : Screen("map", "Peta", KosinIcons.NavMap, KosinIcons.NavMapOutlined)
    object Favorites : Screen("favorites", "Favorit", KosinIcons.NavFavorite, KosinIcons.NavFavoriteOutlined)
    object Profile : Screen("profile", "Profil", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)

    // Layar Tambahan Non-BottomNav
    object Detail : Screen("detail/{kosId}", "Detail Kos", KosinIcons.NavHome, KosinIcons.NavHomeOutlined) {
        fun createRoute(kosId: String) = "detail/$kosId"
    }

    object Auth : Screen("auth?isRegister={isRegister}", "Autentikasi", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined) {
        fun createRoute(isRegister: Boolean = false) = "auth?isRegister=$isRegister"
    }

    // Portal Pemilik Kos (Figma High Fidelity)
    object OwnerHome : Screen("owner_home", "Portal Pemilik", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerProperties : Screen("owner_properties", "Daftar Properti", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerRooms : Screen("owner_rooms", "Kelola Kamar", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined)
    object OwnerAddStep1 : Screen("owner_add_step1", "Tambah Properti 1", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerAddStep2 : Screen("owner_add_step2", "Tambah Properti 2", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerValidatePublish : Screen("owner_validate_publish", "Validasi Publikasi", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerPublishSuccess : Screen("owner_publish_success", "Publikasi Berhasil", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)

    companion object {
        val bottomNavItems = listOf(Home, Catalog, Map, Favorites, Profile)
    }
}
