package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bears")
data class BearEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateTime: Long,
    val bristolType: Int,
    val placeName: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null
}
