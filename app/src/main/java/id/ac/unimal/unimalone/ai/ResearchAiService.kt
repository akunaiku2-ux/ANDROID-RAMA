package id.ac.unimal.unimalone.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerateContentResponse
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import id.ac.unimal.unimalone.security.LogRedactor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

enum class AiMode(val modelLabel: String) {
    GENERAL("gemini-helium"),
    SEARCH_GROUNDING("gemini-helium + Google Search"),
    DEEP_THINKING("gemini-4-carbon (High Thinking)"),
    FAST_LITE("gemini-3.5-flash-lite")
}

data class GroundingSource(
    val title: String,
    val url: String
)

data class AiStreamUpdate(
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val isFinal: Boolean = false
)

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Streaming(val text: String, val sources: List<GroundingSource> = emptyList()) : AiUiState
    data class Success(val text: String, val mode: AiMode, val sources: List<GroundingSource> = emptyList()) : AiUiState
    data class Error(val message: String) : AiUiState
}

class ResearchAiService {

    companion object {
        private const val TAG = "ResearchAiService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private const val DEEP_THINKING_TIMEOUT_MS = 90_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
        )

        private val systemPrompt = content {
            text(
                "Anda adalah asisten riset akademik berbahasa Indonesia (atau mengikuti bahasa pengguna) di aplikasi Unimal One. " +
                    "Bantu mahasiswa Universitas Malikussaleh memahami abstrak karya ilmiah publik, menyusun pertanyaan penelitian, " +
                    "dan mencari informasi publik kampus. Jangan pernah meminta NIM, password, cookie, KRS, KHS, atau data pribadi. " +
                    "Jika ada klaim fakta resmi kampus, sarankan verifikasi ke situs resmi *.unimal.ac.id. " +
                    "ATURAN FORMAT PENULISAN (WAJIB): Tulis jawaban dalam bahasa yang rapi, mengalir, natural, dan mudah dibaca seperti ringkasan artikel ilmiah profesional. " +
                    "DILARANG menggunakan sintaks Markdown mentah seperti tanda pagar (#, ##, ###), bintang (**tebal** atau *miring* atau * poin), garis bawah (__), backtick (`), blockquote (>), atau garis pemisah (---). " +
                    "Untuk memisahkan bagian, tulis judul bagian singkat pada baris tersendiri diikuti satu baris kosong (misalnya: Inti Penelitian, Metode Penelitian, Temuan Utama, Potensi Pengembangan). " +
                    "Gunakan kalimat paragraf yang utuh dan jelas; gunakan penomoran biasa (1., 2., 3.) hanya jika benar-benar berupa daftar."
            )
        }
    }

    private val generalModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-helium",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = systemPrompt
        )
    }

    private val searchModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-helium",
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = systemPrompt
        )
    }

    // Per requirement: gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens
    private val deepThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.HIGH }
            },
            systemInstruction = systemPrompt
        )
    }

    private val fastLiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = systemPrompt
        )
    }

    fun containsBlockedPii(prompt: String): Boolean = LogRedactor.containsSensitiveData(prompt)

    suspend fun generateStream(
        prompt: String,
        mode: AiMode,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate {
        return when (mode) {
            AiMode.DEEP_THINKING -> {
                withTimeout(DEEP_THINKING_TIMEOUT_MS) {
                    streamFromModel(deepThinkingModel, prompt, onUpdate)
                }
            }
            AiMode.FAST_LITE -> {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamFromModel(fastLiteModel, prompt, onUpdate)
                }
            }
            AiMode.SEARCH_GROUNDING -> {
                runWithFallback(primary = searchModel, fallback = fastLiteModel) { model ->
                    streamFromModel(model, prompt, onUpdate)
                }
            }
            AiMode.GENERAL -> {
                runWithFallback(primary = generalModel, fallback = fastLiteModel) { model ->
                    streamFromModel(model, prompt, onUpdate)
                }
            }
        }
    }

    private suspend fun streamFromModel(
        model: GenerativeModel,
        prompt: String,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate {
        val textBuffer = StringBuilder()
        val sources = linkedMapOf<String, GroundingSource>()

        model.generateContentStream(prompt).collect { chunk ->
            extractGroundingSources(chunk).forEach { src ->
                sources.putIfAbsent(src.url, src)
            }
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                textBuffer.append(delta)
                onUpdate(AiStreamUpdate(text = textBuffer.toString(), sources = sources.values.toList(), isFinal = false))
            }
        }
        val finalUpdate = AiStreamUpdate(
            text = textBuffer.toString(),
            sources = sources.values.toList(),
            isFinal = true
        )
        return finalUpdate
    }

    private fun extractGroundingSources(response: GenerateContentResponse): List<GroundingSource> {
        return try {
            val metadata = response.candidates.firstOrNull()?.groundingMetadata ?: return emptyList()
            metadata.groundingChunks.mapNotNull { chunk ->
                val web = chunk.web ?: return@mapNotNull null
                val uri = web.uri?.takeIf { it.startsWith("https://", ignoreCase = true) } ?: return@mapNotNull null
                GroundingSource(title = web.title?.ifBlank { uri } ?: uri, url = uri)
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }
}
