package com.kosin.app.core.navigation

import android.net.Uri
import androidx.compose.ui.graphics.vector.ImageVector
import com.kosin.app.core.theme.KosinIcons

sealed class Screen(
    val route: String,
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    // Layar Pembuka / Onboarding Utama (Figma Onboarding High Fidelity)
    object Onboarding : Screen("onboarding", "Onboarding", KosinIcons.NavHome, KosinIcons.NavHomeOutlined)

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

    // Alur Baru Registrasi Pemilik Kos & Dashboard (Figma High Fidelity)
    object OwnerOnboarding : Screen("owner_onboarding", "Registrasi Ulang", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)
    object OwnerRegisterStep1 : Screen("owner_register_step1", "Data Diri", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)
    object OwnerRegisterStep2 : Screen("owner_register_step2", "Informasi Kos", KosinIcons.NavMap, KosinIcons.NavMapOutlined)
    object OwnerRegisterStep3 : Screen("owner_register_step3", "Dokumen", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)
    object OwnerDashboard : Screen("owner_dashboard", "Dashboard Pemilik", KosinIcons.NavHome, KosinIcons.NavHomeOutlined)
    object OwnerProfile : Screen("owner_profile", "Profil Pemilik", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)
    object OwnerChatList : Screen("owner_chat_list", "Pesan", KosinIcons.Search, KosinIcons.SearchOutlined)
    object OwnerChatDetail : Screen("owner_chat_detail/{chatId}", "Percakapan", KosinIcons.Search, KosinIcons.SearchOutlined) {
        fun createRoute(chatId: String) = "owner_chat_detail/$chatId"
    }
    object OwnerProperties : Screen("owner_properties", "Kelola Properti", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerAddProperty : Screen("owner_add_property", "Tambah Properti", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerEditProperty : Screen("owner_edit_property/{propertyId}", "Edit Properti", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined) {
        fun createRoute(propertyId: String) = "owner_edit_property/$propertyId"
    }
    object OwnerRooms : Screen("owner_rooms?propertyId={propertyId}", "Kelola Kamar", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined) {
        fun createRoute(propertyId: String = "") = if (propertyId.isNotBlank()) "owner_rooms?propertyId=$propertyId" else "owner_rooms"
    }
    object OwnerInviteCodes : Screen("owner_invite_codes", "Kode Undangan", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined)
    object OwnerAddRoom : Screen("owner_add_room", "Tambah Kamar", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined)
    object OwnerEditRoom : Screen("owner_edit_room/{roomId}", "Edit Kamar", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined) {
        fun createRoute(roomId: String) = "owner_edit_room/$roomId"
    }
    object OwnerInvoices : Screen("owner_invoices", "Kelola Tagihan", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object OwnerPaymentVerification : Screen("owner_payment_verification/{invoiceId}", "Verifikasi Pembayaran", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined) {
        fun createRoute(invoiceId: String) = "owner_payment_verification/$invoiceId"
    }
    object OwnerComplaints : Screen("owner_complaints", "Pengaduan", KosinIcons.SupportAgent, KosinIcons.SupportAgentOutlined)
    object OwnerComplaintDetail : Screen("owner_complaint_detail/{complaintId}", "Detail Pengaduan", KosinIcons.SupportAgent, KosinIcons.SupportAgentOutlined) {
        fun createRoute(complaintId: String) = "owner_complaint_detail/${Uri.encode(complaintId)}"
    }

    // Mode Penghuni (Kos yang Dihuni)
    object TenantLogin : Screen("tenant_login", "Masuk Penyewa", KosinIcons.RoomDoor, KosinIcons.RoomDoorOutlined)
    object TenantDashboard : Screen("tenant_dashboard", "Dashboard Penghuni", KosinIcons.NavHome, KosinIcons.NavHomeOutlined)
    object TenantProfile : Screen("tenant_profile", "Profil Penghuni", KosinIcons.NavProfile, KosinIcons.NavProfileOutlined)
    object TenantInvoiceHistory : Screen("tenant_invoice_history", "Riwayat Tagihan", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object TenantBills : Screen("tenant_bills", "Tagihan Saya", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object TenantPaymentDetail : Screen("tenant_payment_detail", "Pembayaran Tagihan", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object TenantHousingInfo : Screen("tenant_housing_info", "Info Hunian", KosinIcons.PropertyApartment, KosinIcons.PropertyApartmentOutlined)
    object TenantComplaint : Screen("tenant_complaint", "Pengaduan", KosinIcons.Search, KosinIcons.SearchOutlined)

    companion object {
        val bottomNavItems = listOf(Home, Catalog, Map, Favorites, Profile)
    }
}
