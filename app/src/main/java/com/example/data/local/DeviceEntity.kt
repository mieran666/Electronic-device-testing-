package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceSpec
import org.json.JSONArray

@Entity(tableName = "scanned_devices")
data class DeviceEntity(
    @PrimaryKey val id: String,
    val brand: String,
    val modelName: String,
    val category: String,
    val confidence: String,
    val cpu: String,
    val gpu: String,
    val ram: String,
    val storage: String,
    val display: String,
    val battery: String,
    val releaseDate: String,
    val estimatedPrice: String,
    val summary: String,
    val prosJson: String,
    val consJson: String,
    val imagePath: String?,
    val scannedAt: Long,
) {
    fun toDomain(): DeviceSpec = DeviceSpec(
        id = id,
        brand = brand,
        modelName = modelName,
        category = DeviceCategory.fromRaw(category),
        confidence = confidence,
        cpu = cpu,
        gpu = gpu,
        ram = ram,
        storage = storage,
        display = display,
        battery = battery,
        releaseDate = releaseDate,
        estimatedPrice = estimatedPrice,
        summary = summary,
        pros = jsonArrayToList(prosJson),
        cons = jsonArrayToList(consJson),
        imagePath = imagePath,
        scannedAt = scannedAt,
    )

    companion object {
        fun fromDomain(spec: DeviceSpec): DeviceEntity = DeviceEntity(
            id = spec.id,
            brand = spec.brand,
            modelName = spec.modelName,
            category = spec.category.name,
            confidence = spec.confidence,
            cpu = spec.cpu,
            gpu = spec.gpu,
            ram = spec.ram,
            storage = spec.storage,
            display = spec.display,
            battery = spec.battery,
            releaseDate = spec.releaseDate,
            estimatedPrice = spec.estimatedPrice,
            summary = spec.summary,
            prosJson = listToJsonArray(spec.pros),
            consJson = listToJsonArray(spec.cons),
            imagePath = spec.imagePath,
            scannedAt = spec.scannedAt,
        )

        private fun listToJsonArray(items: List<String>): String {
            val array = JSONArray()
            items.forEach { array.put(it) }
            return array.toString()
        }

        private fun jsonArrayToList(json: String): List<String> {
            return runCatching {
                val array = JSONArray(json)
                List(array.length()) { idx -> array.optString(idx) }.filter { it.isNotBlank() }
            }.getOrDefault(emptyList())
        }
    }
}
