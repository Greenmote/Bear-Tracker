package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedPlaceDao {
    @Query(
        """
        SELECT * FROM saved_places
        ORDER BY
            CASE role
                WHEN 'HOME' THEN 0
                WHEN 'WORK' THEN 1
                ELSE 2
            END,
            createdAt DESC
        """
    )
    fun observeAllSavedPlaces(): Flow<List<SavedPlaceEntity>>

    @Query("SELECT * FROM saved_places WHERE role = :role LIMIT 1")
    suspend fun findByRole(role: String): SavedPlaceEntity?

    @Query("SELECT * FROM saved_places WHERE role = 'CUSTOM' AND LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findCustomByNameIgnoreCase(name: String): SavedPlaceEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedPlace(place: SavedPlaceEntity): Long

    @Delete
    suspend fun deleteSavedPlace(place: SavedPlaceEntity)

    @Query("DELETE FROM saved_places WHERE role = :role")
    suspend fun deleteByRole(role: String)
}
