package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DeviceDao {
    @Query("SELECT * FROM scanned_devices ORDER BY scannedAt DESC LIMIT 30")
    fun observeRecentDevices(): Flow<List<DeviceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDevice(device: DeviceEntity)

    @Query("DELETE FROM scanned_devices WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM scanned_devices")
    suspend fun clearAll()
}
