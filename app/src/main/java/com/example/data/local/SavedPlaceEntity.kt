package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

object SavedPlaceRole {
    const val CUSTOM = "CUSTOM"
    const val HOME = "HOME"
    const val WORK = "WORK"
}

@Entity(tableName = "saved_places")
data class SavedPlaceEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val name: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val role: String = SavedPlaceRole.CUSTOM,
    val address: String? = null
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null

    val isHome: Boolean
        get() = role == SavedPlaceRole.HOME

    val isWork: Boolean
        get() = role == SavedPlaceRole.WORK

    val isSystemRole: Boolean
        get() = isHome || isWork
}
