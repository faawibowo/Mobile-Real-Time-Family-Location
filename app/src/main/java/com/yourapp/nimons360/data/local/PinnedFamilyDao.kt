package com.yourapp.nimons360.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface PinnedFamilyDao {

    // 1. Perintah untuk mengambil semua data family yang di pin
    @Query("SELECT * FROM pinned_families")
    suspend fun getAllPinnedFamilies(): List<PinnedFamily>

    // 2. Perintah untuk menyimpan family (Pin). Replace berarti kalau id nya sudah ada, data lamanya akan ditimpa.
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun pinFamily(family: PinnedFamily)

    // 3. Perintah untuk menghapus family (Unpin)
    @Delete
    suspend fun unpinFamily(family: PinnedFamily)
    
    // (Tambahan) Perintah untuk mengecek apakah sebuah family sudah di pin atau belum
    @Query("SELECT EXISTS(SELECT 1 FROM pinned_families WHERE id = :familyId)")
    suspend fun isFamilyPinned(familyId: Int): Boolean
}