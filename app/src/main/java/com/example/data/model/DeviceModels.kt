package com.example.data.model

enum class AppLanguage(val code: String, val speechLocale: String, val ttsLocale: String) {
    ARABIC(code = "ar", speechLocale = "ar-IQ", ttsLocale = "ar"),
    ENGLISH(code = "en", speechLocale = "en-US", ttsLocale = "en-US"),
}

enum class DeviceCategory {
    SMARTPHONE,
    LAPTOP,
    DESKTOP_PC,
    TABLET,
    ACCESSORY;

    companion object {
        fun fromRaw(raw: String): DeviceCategory {
            val normalized = raw.trim().uppercase()
            return when {
                "LAPTOP" in normalized || "NOTEBOOK" in normalized || "MACBOOK" in normalized -> LAPTOP
                "DESKTOP" in normalized || "PC" in normalized || "TOWER" in normalized || "WORKSTATION" in normalized -> DESKTOP_PC
                "TABLET" in normalized || "IPAD" in normalized -> TABLET
                "ACCESSORY" in normalized || "WATCH" in normalized || "EARBUD" in normalized -> ACCESSORY
                else -> SMARTPHONE
            }
        }
    }
}

data class DeviceSpec(
    val id: String,
    val brand: String,
    val modelName: String,
    val category: DeviceCategory,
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
    val pros: List<String>,
    val cons: List<String>,
    val imagePath: String? = null,
    val scannedAt: Long = System.currentTimeMillis(),
)

enum class WinnerSide {
    PRIMARY,
    SECONDARY,
    TIE;

    companion object {
        fun fromRaw(raw: String): WinnerSide {
            return when (raw.trim().uppercase()) {
                "PRIMARY", "FIRST", "A", "DEVICE_A" -> PRIMARY
                "SECONDARY", "SECOND", "B", "DEVICE_B" -> SECONDARY
                else -> TIE
            }
        }
    }
}

data class ComparisonRow(
    val metricLabel: String,
    val primaryValue: String,
    val secondaryValue: String,
    val winner: WinnerSide,
)

data class DeviceComparisonResult(
    val primaryDevice: DeviceSpec,
    val secondaryDevice: DeviceSpec,
    val rows: List<ComparisonRow>,
    val verdict: String,
)

data class ChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)
