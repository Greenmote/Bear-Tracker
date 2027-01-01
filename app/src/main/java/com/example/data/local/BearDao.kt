package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BearDao {
    @Query("SELECT * FROM bears ORDER BY dateTime DESC, createdAt DESC")
    fun observeAllBears(): Flow<List<BearEntity>>

    @Query("SELECT * FROM bears WHERE id = :id LIMIT 1")
    suspend fun getBearById(id: Long): BearEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBear(bear: BearEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBears(bears: List<BearEntity>): List<Long>

    @Update
    suspend fun updateBear(bear: BearEntity)

    @Delete
    suspend fun deleteBear(bear: BearEntity)

    @Query("DELETE FROM bears WHERE id = :id")
    suspend fun deleteBearById(id: Long)
}
