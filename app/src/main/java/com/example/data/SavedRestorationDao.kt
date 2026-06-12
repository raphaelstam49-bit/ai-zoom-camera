package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedRestorationDao {
    @Query("SELECT * FROM saved_restorations ORDER BY timestamp DESC")
    fun getAllRestorations(): Flow<List<SavedRestoration>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRestoration(restoration: SavedRestoration)

    @Query("DELETE FROM saved_restorations WHERE id = :id")
    suspend fun deleteRestorationById(id: Int)
}
