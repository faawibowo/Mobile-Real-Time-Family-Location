package com.yourapp.nimons360.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface FavoriteLocationDao {

    @Query("SELECT * FROM favorite_locations")
    suspend fun getAll(): List<FavoriteLocation>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(location: FavoriteLocation): Long

    @Delete
    suspend fun delete(location: FavoriteLocation)

    @Query("DELETE FROM favorite_locations WHERE id = :id")
    suspend fun deleteById(id: Int)
}