package com.example.data.local

import com.example.data.model.DeviceSpec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DeviceCacheRepository(private val deviceDao: DeviceDao) {
    val recentDevices: Flow<List<DeviceSpec>> = deviceDao.observeRecentDevices()
        .map { entities -> entities.map { it.toDomain() } }

    suspend fun saveDevice(spec: DeviceSpec) {
        deviceDao.upsertDevice(DeviceEntity.fromDomain(spec))
    }

    suspend fun deleteDevice(id: String) {
        deviceDao.deleteById(id)
    }

    suspend fun clearHistory() {
        deviceDao.clearAll()
    }
}
