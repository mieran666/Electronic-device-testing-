package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.ChatMessage
import com.example.data.model.ComparisonRow
import com.example.data.model.DeviceCategory
import com.example.data.model.DeviceComparisonResult
import com.example.data.model.DeviceSpec
import com.example.data.model.WinnerSide
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

private const val TAG = "DeviceAiRepository"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

class DeviceAiRepository {

    private val deviceSpecSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "brand" to Schema.string(description = "Manufacturer brand name, e.g. Apple, Samsung, ASUS, Lenovo, Dell"),
                "modelName" to Schema.string(description = "Exact full model name including variant/year if visible"),
                "category" to Schema.enumeration(
                    values = listOf("SMARTPHONE", "LAPTOP", "DESKTOP_PC", "TABLET", "ACCESSORY"),
                    description = "Hardware category"
                ),
                "confidence" to Schema.string(description = "Identification confidence label such as High (95%) or Medium (75%)"),
                "cpu" to Schema.string(description = "Processor / SoC model and core details"),
                "gpu" to Schema.string(description = "Graphics processor / integrated or discrete GPU"),
                "ram" to Schema.string(description = "Memory capacity and type"),
                "storage" to Schema.string(description = "Typical storage options / NVMe or UFS type"),
                "display" to Schema.string(description = "Screen size, resolution, panel type, refresh rate"),
                "battery" to Schema.string(description = "Battery capacity in mAh or Wh and charging speed, or PSU/Power for Desktop PC"),
                "releaseDate" to Schema.string(description = "Release month/year"),
                "estimatedPrice" to Schema.string(description = "Estimated market price range in USD (and IQD equivalent if helpful)"),
                "summary" to Schema.string(description = "Concise 2-sentence hardware overview"),
                "pros" to Schema.array(
                    items = Schema.string(),
                    description = "3 key strengths"
                ),
                "cons" to Schema.array(
                    items = Schema.string(),
                    description = "3 notable limitations or trade-offs"
                ),
            )
        )
    }

    private val comparisonSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "verdict" to Schema.string(description = "Clear 2-3 sentence buying verdict comparing both devices"),
                "rows" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "metricLabel" to Schema.string(description = "Specification category label"),
                            "primaryValue" to Schema.string(description = "Concise spec value for Device A"),
                            "secondaryValue" to Schema.string(description = "Concise spec value for Device B"),
                            "winner" to Schema.enumeration(
                                values = listOf("PRIMARY", "SECONDARY", "TIE"),
                                description = "Which device wins this metric"
                            ),
                        )
                    ),
                    description = "Structured comparison rows covering CPU, GPU, RAM, Storage, Display, Battery, Release Date, and Price"
                ),
            )
        )
    }

    private fun specConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = deviceSpecSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun comparisonConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = comparisonSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun chatConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primarySpecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = specConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackSpecModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = specConfig(ThinkingLevel.MINIMAL)
        )
    }

    private val primaryCompareModel by lazy {
        Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = comparisonConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackCompareModel by lazy {
        Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = comparisonConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun createChatModels(systemText: String): Pair<GenerativeModel, GenerativeModel> {
        val sysInstruction = content { text(systemText) }
        val primary = Firebase.ai.generativeModel(
            modelName = PRIMARY_MODEL,
            generationConfig = chatConfig(ThinkingLevel.LOW),
            systemInstruction = sysInstruction
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = FALLBACK_MODEL,
            generationConfig = chatConfig(ThinkingLevel.MINIMAL),
            systemInstruction = sysInstruction
        )
        return primary to fallback
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun identifyDeviceFromImage(
        bitmap: Bitmap,
        savedImagePath: String?,
        language: AppLanguage,
    ): DeviceSpec {
        val langDirective = if (language == AppLanguage.ARABIC) {
            "Write summary, pros, cons, confidence, and descriptive notes in clear Arabic, while keeping official hardware chip/model names (like Snapdragon 8 Gen 3, RTX 4070, OLED 120Hz) readable."
        } else {
            "Write all fields in clear, concise English."
        }

        val prompt = content {
            image(bitmap)
            text(
                """
                Identify the exact electronic device (smartphone, laptop, desktop PC, tablet, or accessory) shown in this image.
                Analyze chassis design, camera bump layout, ports, logos, keyboard/trackpad, or display bezels carefully.
                Return accurate, complete technical specifications matching the JSON schema.
                $langDirective
                """.trimIndent()
            )
        }

        val jsonText = runWithFallback(primarySpecModel, fallbackSpecModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty device response.")
        }

        return parseDeviceSpec(jsonText, savedImagePath)
    }

    suspend fun lookupDeviceByName(
        deviceQuery: String,
        language: AppLanguage,
    ): DeviceSpec {
        val langDirective = if (language == AppLanguage.ARABIC) {
            "Write summary, pros, cons, confidence, and descriptive notes in clear Arabic, while keeping official hardware chip/model names readable."
        } else {
            "Write all fields in clear, concise English."
        }

        val promptText = """
            Provide complete, accurate technical specifications for this electronic device: "$deviceQuery".
            If multiple variants exist, choose the standard flagship or most common configuration and note options concisely.
            $langDirective
        """.trimIndent()

        val jsonText = runWithFallback(primarySpecModel, fallbackSpecModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty specification response.")
        }

        return parseDeviceSpec(jsonText, null)
    }

    suspend fun compareDevices(
        primaryDevice: DeviceSpec,
        secondaryDevice: DeviceSpec,
        language: AppLanguage,
    ): DeviceComparisonResult {
        val langDirective = if (language == AppLanguage.ARABIC) {
            "Write metricLabel, values, and verdict in clear Arabic (keeping technical chip/spec terms readable)."
        } else {
            "Write metricLabel, values, and verdict in clear English."
        }

        val prompt = """
            Compare these two electronic devices side-by-side:
            Device A (PRIMARY): ${primaryDevice.brand} ${primaryDevice.modelName} | CPU: ${primaryDevice.cpu} | GPU: ${primaryDevice.gpu} | RAM: ${primaryDevice.ram} | Storage: ${primaryDevice.storage} | Display: ${primaryDevice.display} | Battery: ${primaryDevice.battery} | Price: ${primaryDevice.estimatedPrice}
            Device B (SECONDARY): ${secondaryDevice.brand} ${secondaryDevice.modelName} | CPU: ${secondaryDevice.cpu} | GPU: ${secondaryDevice.gpu} | RAM: ${secondaryDevice.ram} | Storage: ${secondaryDevice.storage} | Display: ${secondaryDevice.display} | Battery: ${secondaryDevice.battery} | Price: ${secondaryDevice.estimatedPrice}

            Return 8 structured comparison rows (CPU, GPU, RAM, Storage, Display, Battery, Release Date, Estimated Price) with winner ("PRIMARY", "SECONDARY", or "TIE") and a sharp buying verdict.
            $langDirective
        """.trimIndent()

        val jsonText = runWithFallback(primaryCompareModel, fallbackCompareModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("AI returned an empty comparison response.")
        }

        val json = JSONObject(jsonText)
        val verdict = json.optString("verdict")
        val rowsArray = json.optJSONArray("rows")
        val rows = if (rowsArray != null) {
            List(rowsArray.length()) { index ->
                val item = rowsArray.getJSONObject(index)
                ComparisonRow(
                    metricLabel = item.optString("metricLabel"),
                    primaryValue = item.optString("primaryValue"),
                    secondaryValue = item.optString("secondaryValue"),
                    winner = WinnerSide.fromRaw(item.optString("winner")),
                )
            }
        } else {
            emptyList()
        }

        return DeviceComparisonResult(
            primaryDevice = primaryDevice,
            secondaryDevice = secondaryDevice,
            rows = rows,
            verdict = verdict,
        )
    }

    fun streamAssistantReply(
        activeDevice: DeviceSpec?,
        activeComparison: DeviceComparisonResult?,
        history: List<ChatMessage>,
        userMessage: String,
        language: AppLanguage,
    ): Flow<String> = flow {
        val deviceContext = buildString {
            if (activeDevice != null) {
                appendLine("Active Scanned Device:")
                appendLine("- Model: ${activeDevice.brand} ${activeDevice.modelName} (${activeDevice.category})")
                appendLine("- CPU: ${activeDevice.cpu}")
                appendLine("- GPU: ${activeDevice.gpu}")
                appendLine("- RAM: ${activeDevice.ram}")
                appendLine("- Storage: ${activeDevice.storage}")
                appendLine("- Display: ${activeDevice.display}")
                appendLine("- Battery: ${activeDevice.battery}")
                appendLine("- Release Date: ${activeDevice.releaseDate}")
                appendLine("- Estimated Price: ${activeDevice.estimatedPrice}")
            }
            if (activeComparison != null) {
                appendLine("Active Comparison:")
                appendLine("- Device A: ${activeComparison.primaryDevice.brand} ${activeComparison.primaryDevice.modelName}")
                appendLine("- Device B: ${activeComparison.secondaryDevice.brand} ${activeComparison.secondaryDevice.modelName}")
                appendLine("- Verdict: ${activeComparison.verdict}")
            }
            if (activeDevice == null && activeComparison == null) {
                appendLine("No device is currently selected; answer general smartphone, laptop, and PC hardware questions helpfully.")
            }
        }

        val languageGuidance = if (language == AppLanguage.ARABIC) {
            "Respond naturally in friendly, accurate Arabic (adapt warmly if the user speaks in Iraqi dialect like 'شلون', 'ببجي', 'يستاهل', 'شكد فريمات', keeping replies concise and voice-friendly without heavy markdown)."
        } else {
            "Respond clearly and concisely in English without heavy markdown so replies sound natural when spoken aloud."
        }

        val systemInstructionText = """
            You are an expert Hardware Engineer and Tech Buying Advisor inside the app "معرف الأجهزة الإلكترونية".
            $languageGuidance
            Give realistic gaming FPS expectations (PUBG Mobile, Warzone, Cyberpunk, etc.), thermal/battery advice, and honest value recommendations.
            $deviceContext
        """.trimIndent()

        val (primaryChat, fallbackChat) = createChatModels(systemInstructionText)
        val sdkHistory: List<Content> = history
            .filter { !it.isStreaming && it.text.isNotBlank() }
            .takeLast(12)
            .map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

        val accumulated = StringBuilder()
        runWithFallback(primaryChat, fallbackChat) { model ->
            accumulated.clear()
            val chat = model.startChat(history = sdkHistory)
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    emit(accumulated.toString())
                }
            }
        }
    }

    private fun parseDeviceSpec(jsonString: String, imagePath: String?): DeviceSpec {
        val json = JSONObject(jsonString)
        val prosArray = json.optJSONArray("pros")
        val consArray = json.optJSONArray("cons")
        val pros = if (prosArray != null) {
            List(prosArray.length()) { prosArray.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()
        val cons = if (consArray != null) {
            List(consArray.length()) { consArray.optString(it) }.filter { it.isNotBlank() }
        } else emptyList()

        return DeviceSpec(
            id = UUID.randomUUID().toString(),
            brand = json.optString("brand", "Unknown"),
            modelName = json.optString("modelName", "Unknown Device"),
            category = DeviceCategory.fromRaw(json.optString("category", "SMARTPHONE")),
            confidence = json.optString("confidence", "High"),
            cpu = json.optString("cpu", "-"),
            gpu = json.optString("gpu", "-"),
            ram = json.optString("ram", "-"),
            storage = json.optString("storage", "-"),
            display = json.optString("display", "-"),
            battery = json.optString("battery", "-"),
            releaseDate = json.optString("releaseDate", "-"),
            estimatedPrice = json.optString("estimatedPrice", "-"),
            summary = json.optString("summary", ""),
            pros = pros,
            cons = cons,
            imagePath = imagePath,
            scannedAt = System.currentTimeMillis(),
        )
    }
}
