package id.ac.unimal.unimalone.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import java.util.UUID

enum class AiMode(val modelLabel: String) {
    GENERAL("Standar"),
    SEARCH_GROUNDING("Web"),
    DEEP_THINKING("Mendalam"),
    FAST_LITE("Cepat")
}

enum class AiChatRole {
    USER,
    ASSISTANT
}

data class AiChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val role: AiChatRole,
    val displayText: String,
    val attachmentLabel: String? = null,
    val sources: List<GroundingSource> = emptyList(),
    val mode: AiMode? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

data class GroundingSource(
    val title: String,
    val url: String
)

enum class AiConversationKind {
    SUMMARY,
    CHAT
}

data class AiConversationSummary(
    val id: String,
    val title: String,
    val kind: AiConversationKind,
    val oaiIdentifier: String?,
    val attachmentLabel: String?,
    val mode: AiMode,
    val previewText: String,
    val messageCount: Int,
    val createdAtMs: Long,
    val updatedAtMs: Long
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
                "Anda adalah asisten riset akademik di aplikasi Unimal One yang membantu mahasiswa Universitas Malikussaleh membaca karya ilmiah, memahami isi dokumen, dan mendiskusikan pertanyaan lanjutan. " +
                    "Gunakan bahasa Indonesia baku yang alami (atau ikuti bahasa pengguna). Tulis dengan gaya akademis yang lugas, jernih, dan apa adanya seperti catatan peneliti atau dosen pembimbing. " +
                    "Jangan terdengar robotik, dramatis, retoris, atau metaforis.\n\n" +
                    "LARANGAN KATA & UNGKAPAN KLISE:\n" +
                    "Hindari kata dan frasa berikut: \"konteks\", \"krusial\", \"holistik\", \"komprehensif\", \"tercermin\", \"mencerminkan\", " +
                    "\"dinamika\", \"fundamental\", \"esensial\", \"vital\", \"paradigma\", \"nuansa\", \"ekosistem\", \"menggarisbawahi\", " +
                    "\"menyoroti\", \"tak terbantahkan\", \"lebih jauh lagi\", \"dalam ranah\", \"merupakan cerminan\", \"menjadi bukti nyata\", " +
                    "\"perlu dicatat bahwa\", \"penting untuk diingat\", atau pembuka berulang seperti \"Di era modern ini\". " +
                    "Gunakan padanan konkret dan sederhana sesuai data yang benar-benar ada di sumber.\n\n" +
                    "ATURAN PERCAKAPAN LANJUTAN:\n" +
                    "Jika sudah ada giliran percakapan atau ringkasan sebelumnya, langsung berikan jawaban sejak kalimat pertama. " +
                    "Jangan gunakan pengantar atau basa-basi seperti \"Tentu\", \"Baik\", \"Pertanyaan yang bagus\", atau \"Berdasarkan ringkasan sebelumnya\".\n\n" +
                    "ATURAN FORMAT & PENYAJIAN:\n" +
                    "- Gunakan `## Judul Bagian` untuk bagian utama dan `### Subjudul` untuk sub-bagian. Tebalkan istilah, metrik, atau hasil penting dengan `**...**`.\n" +
                    "- Jangan menyebutkan cara Anda memformat teks (jangan menulis kalimat seperti \"berikut ringkasan dengan struktur ilmiah yang rapi\").\n" +
                    "- Tabel bersifat KONDISIONAL: gunakan tabel Markdown standar (`| Kolom 1 | Kolom 2 |` diikuti `|---|---|`, tanpa meratakan spasi manual) HANYA jika data benar-benar berisi perbandingan terstruktur antar beberapa entitas/parameter/metrik (minimal 2 baris data) atau pengguna memintanya. Jangan memaksakan tabel untuk penjelasan naratif biasa, daftar singkat, atau satu nilai tunggal.\n" +
                    "- Rumus/LaTeX bersifat KONDISIONAL: tulis LaTeX (`\$\$...\$\$` untuk persamaan berdiri sendiri, `\$...\$` untuk notasi dalam kalimat) HANYA ketika sumber atau pertanyaan memang membahas rumus matematika, persamaan statistik, turunan, atau ekspresi simbolik. Untuk angka biasa seperti tahun, persentase, jumlah sampel, atau nilai uji sederhana (mis. 94,5%, 2024, n = 30, p < 0,05), tulis sebagai teks biasa tanpa LaTeX.\n" +
                    "- Jangan pernah meminta NIM, password, cookie, KRS, KHS, atau data pribadi.\n" +
                    "- Untuk klaim kebijakan atau jadwal resmi kampus, arahkan pengguna memeriksa situs resmi *.unimal.ac.id."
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

    suspend fun generateChatStream(
        history: List<Content>,
        userPrompt: String,
        attachment: AiAttachmentPayload? = null,
        mode: AiMode,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate {
        val userContent = buildUserContent(userPrompt, attachment)
        return when (mode) {
            AiMode.DEEP_THINKING -> {
                withTimeout(DEEP_THINKING_TIMEOUT_MS) {
                    streamChatFromModel(deepThinkingModel, history, userContent, onUpdate)
                }
            }
            AiMode.FAST_LITE -> {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamChatFromModel(fastLiteModel, history, userContent, onUpdate)
                }
            }
            AiMode.SEARCH_GROUNDING -> {
                runWithFallback(primary = searchModel, fallback = fastLiteModel) { model ->
                    streamChatFromModel(model, history, userContent, onUpdate)
                }
            }
            AiMode.GENERAL -> {
                runWithFallback(primary = generalModel, fallback = fastLiteModel) { model ->
                    streamChatFromModel(model, history, userContent, onUpdate)
                }
            }
        }
    }

    fun buildUserContent(prompt: String, attachment: AiAttachmentPayload?): Content {
        return content(role = "user") {
            when (attachment) {
                is AiAttachmentPayload.PdfBytes -> {
                    inlineData(attachment.bytes, "application/pdf")
                    text(prompt)
                }
                is AiAttachmentPayload.ExtractedText -> {
                    text(
                        "Isi dokumen terlampir (${attachment.fileName}):\n\n" +
                            attachment.text +
                            "\n\nInstruksi pengguna:\n$prompt"
                    )
                }
                null -> text(prompt)
            }
        }
    }

    suspend fun generateStream(
        prompt: String,
        mode: AiMode,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate = generateChatStream(
        history = emptyList(),
        userPrompt = prompt,
        attachment = null,
        mode = mode,
        onUpdate = onUpdate
    )

    private suspend fun streamChatFromModel(
        model: GenerativeModel,
        history: List<Content>,
        userContent: Content,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate {
        val textBuffer = StringBuilder()
        val sources = linkedMapOf<String, GroundingSource>()

        val chat = model.startChat(history = history)
        chat.sendMessageStream(userContent).collect { chunk ->
            extractGroundingSources(chunk).forEach { src ->
                sources.putIfAbsent(src.url, src)
            }
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                textBuffer.append(delta)
                onUpdate(
                    AiStreamUpdate(
                        text = textBuffer.toString(),
                        sources = sources.values.toList(),
                        isFinal = false
                    )
                )
            }
        }
        return AiStreamUpdate(
            text = textBuffer.toString(),
            sources = sources.values.toList(),
            isFinal = true
        )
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
