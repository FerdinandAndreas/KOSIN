package com.kosin.app.core.theme

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoorFront
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.FamilyRestroom
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.DoorFront
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Kumpulan Icon Helper Resmi KOSIN
 * Dipetakan langsung dari layer icon Figma:
 * - akar-icons:search
 * - flat-color-icons:like
 * - basil:share-box-outline
 * - carbon:chat
 * - ic:twotone-support-agent
 * - boxicons:apartment
 * - glyphs:door-open-bold
 * Serta icon fasilitas, status, dan bottom navigation.
 */
object KosinIcons {
    // ------------------------------------------------------------------------
    // Navigasi Utama & Header
    // ------------------------------------------------------------------------
    val Search: ImageVector = Icons.Filled.Search
    val SearchOutlined: ImageVector = Icons.Outlined.Search
    val Filter: ImageVector = Icons.Filled.Tune
    val Back: ImageVector = Icons.AutoMirrored.Filled.ArrowBack
    val Close: ImageVector = Icons.Filled.Close
    val Share: ImageVector = Icons.Filled.Share
    val Notification: ImageVector = Icons.Filled.Notifications
    val NotificationOutlined: ImageVector = Icons.Outlined.Notifications
    val ChevronRight: ImageVector = Icons.Filled.KeyboardArrowRight
    val ArrowForward: ImageVector = Icons.AutoMirrored.Filled.ArrowForward

    // ------------------------------------------------------------------------
    // Kategori Filter Kos (Pills di Homepage & Filter)
    // ------------------------------------------------------------------------
    val CategoryAll: ImageVector = Icons.Filled.Home
    val CategoryPutra: ImageVector = Icons.Filled.Male
    val CategoryPutri: ImageVector = Icons.Filled.Female
    val CategoryCampur: ImageVector = Icons.Filled.FamilyRestroom
    val CategoryCampus: ImageVector = Icons.Filled.School

    // ------------------------------------------------------------------------
    // Bottom Navigation Bar (5 Tab Utama)
    // ------------------------------------------------------------------------
    val NavHome: ImageVector = Icons.Filled.Home
    val NavHomeOutlined: ImageVector = Icons.Outlined.Home

    val NavMap: ImageVector = Icons.Filled.Map
    val NavMapOutlined: ImageVector = Icons.Outlined.Map

    val NavFavorite: ImageVector = Icons.Filled.Favorite
    val NavFavoriteOutlined: ImageVector = Icons.Outlined.FavoriteBorder

    val NavChat: ImageVector = Icons.AutoMirrored.Filled.Chat
    val NavChatOutlined: ImageVector = Icons.AutoMirrored.Outlined.Chat

    val NavProfile: ImageVector = Icons.Filled.Person
    val NavProfileOutlined: ImageVector = Icons.Outlined.Person

    // ------------------------------------------------------------------------
    // Kartu Kos & Detail Interaksi (Figma: like, star, location)
    // ------------------------------------------------------------------------
    val Favorite: ImageVector = Icons.Filled.Favorite
    val FavoriteBorder: ImageVector = Icons.Outlined.FavoriteBorder
    val StarRating: ImageVector = Icons.Filled.Star
    val Location: ImageVector = Icons.Filled.LocationOn

    // ------------------------------------------------------------------------
    // Fasilitas Kos (Facility Amenities)
    // ------------------------------------------------------------------------
    val Wifi: ImageVector = Icons.Filled.Wifi
    val Bed: ImageVector = Icons.Filled.Bed
    val Bathroom: ImageVector = Icons.Filled.Bathtub
    val Security: ImageVector = Icons.Filled.Lock

    // ------------------------------------------------------------------------
    // Portal Penghuni (Tenant) & Pengaduan (Complaints)
    // ------------------------------------------------------------------------
    val SupportAgent: ImageVector = Icons.Filled.SupportAgent
    val SupportAgentOutlined: ImageVector = Icons.Outlined.SupportAgent
    val Bill: ImageVector = Icons.Filled.Receipt
    val BillHistory: ImageVector = Icons.Filled.ReceiptLong
    val BillHistoryOutlined: ImageVector = Icons.Outlined.ReceiptLong
    val UploadProof: ImageVector = Icons.Filled.UploadFile

    // ------------------------------------------------------------------------
    // Portal Pemilik Kos (Landlord)
    // (Figma: boxicons:apartment, glyphs:door-open-bold)
    // ------------------------------------------------------------------------
    val PropertyApartment: ImageVector = Icons.Filled.Apartment
    val PropertyApartmentOutlined: ImageVector = Icons.Outlined.Apartment
    val RoomDoor: ImageVector = Icons.Filled.DoorFront
    val RoomDoorOutlined: ImageVector = Icons.Outlined.DoorFront
    val RoomMeeting: ImageVector = Icons.Filled.MeetingRoom

    // ------------------------------------------------------------------------
    // Status & Feedback Dialog
    // ------------------------------------------------------------------------
    val Success: ImageVector = Icons.Filled.CheckCircle
    val Warning: ImageVector = Icons.Filled.Warning
    val Error: ImageVector = Icons.Filled.Error
    val Info: ImageVector = Icons.Filled.Info
}
