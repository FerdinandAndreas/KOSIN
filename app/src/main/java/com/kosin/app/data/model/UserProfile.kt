package com.kosin.app.data.model

import kotlinx.serialization.Serializable

@Serializable
data class UserProfile(
    val id: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val gender: String = "Laki-laki",
    val avatarUrl: String? = null,
    val isOwner: Boolean = false,
    val isAdmin: Boolean = false,
    val currentKosName: String? = null,
    val currentRoomName: String? = null
) {
    val displayOccupancy: String
        get() = when {
            !currentKosName.isNullOrBlank() && !currentRoomName.isNullOrBlank() ->
                "$currentKosName $currentRoomName"
            !currentKosName.isNullOrBlank() -> currentKosName
            else -> "Belum ada kos yang dihuni"
        }
}
