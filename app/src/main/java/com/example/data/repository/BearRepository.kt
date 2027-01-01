package com.example.data.repository

import com.example.data.local.BearDao
import com.example.data.local.BearEntity
import com.example.data.local.SavedPlaceDao
import com.example.data.local.SavedPlaceEntity
import com.example.data.local.SavedPlaceRole
import kotlinx.coroutines.flow.Flow

class BearRepository(
    private val bearDao: BearDao,
    private val savedPlaceDao: SavedPlaceDao
) {
    val allBears: Flow<List<BearEntity>> = bearDao.observeAllBears()
    val savedPlaces: Flow<List<SavedPlaceEntity>> = savedPlaceDao.observeAllSavedPlaces()

    suspend fun getBearById(id: Long): BearEntity? = bearDao.getBearById(id)

    suspend fun insertBear(bear: BearEntity): Long = bearDao.insertBear(bear)

    suspend fun insertBears(bears: List<BearEntity>): List<Long> = bearDao.insertBears(bears)

    suspend fun updateBear(bear: BearEntity) = bearDao.updateBear(bear)

    suspend fun deleteBear(bear: BearEntity) = bearDao.deleteBear(bear)

    suspend fun deleteBearById(id: Long) = bearDao.deleteBearById(id)

    suspend fun saveOrUpdatePlace(name: String, latitude: Double?, longitude: Double?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val existing = savedPlaceDao.findCustomByNameIgnoreCase(trimmed)
        val entity = if (existing != null) {
            existing.copy(
                name = trimmed,
                latitude = latitude ?: existing.latitude,
                longitude = longitude ?: existing.longitude,
                createdAt = System.currentTimeMillis()
            )
        } else {
            SavedPlaceEntity(
                name = trimmed,
                latitude = latitude,
                longitude = longitude,
                role = SavedPlaceRole.CUSTOM
            )
        }
        savedPlaceDao.insertSavedPlace(entity)
    }

    suspend fun setRoleLocation(
        role: String,
        displayName: String,
        address: String?,
        latitude: Double?,
        longitude: Double?
    ) {
        val existing = savedPlaceDao.findByRole(role)
        val cleanedAddress = address?.trim()?.takeIf { it.isNotEmpty() }
        val entity = if (existing != null) {
            existing.copy(
                name = displayName,
                address = cleanedAddress,
                latitude = latitude,
                longitude = longitude,
                createdAt = System.currentTimeMillis()
            )
        } else {
            SavedPlaceEntity(
                name = displayName,
                address = cleanedAddress,
                latitude = latitude,
                longitude = longitude,
                role = role
            )
        }
        savedPlaceDao.insertSavedPlace(entity)
    }

    suspend fun clearRoleLocation(role: String) {
        savedPlaceDao.deleteByRole(role)
    }

    suspend fun deleteSavedPlace(place: SavedPlaceEntity) {
        // Protect Home & Work from accidental deletion via regular deleteSavedPlace
        if (place.isSystemRole) return
        savedPlaceDao.deleteSavedPlace(place)
    }
}
