/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Ngatur streaming respons Gemini lewat Firebase AI Logic, mode diskusi, grounding source, sampai state UI obrolan biar gak pernah freeze.
 */

import android.util.Log
import com.example.BuildConfig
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

enum class AiMode(val modelLabel: String, val helperText: String) {
    GENERAL("Standar", "Jawaban seimbang untuk diskusi akademik & ringkasan"),
    SEARCH_GROUNDING("Web", "Mencari informasi terbaru dari web disertai sumber"),
    DEEP_THINKING("Mendalam", "Analisis mendalam & kritis disertai kutipan sumber di akhir"),
    FAST_LITE("Cepat", "Respons ringkas dan langsung ke inti pertanyaan")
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
        private const val DEEP_PRIMARY_TIMEOUT_MS = 55_000L
        private const val DEEP_FALLBACK_TIMEOUT_MS = 45_000L

        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:404|429|500|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:401|403)\\b")
        // A-07: hanya kegagalan sementara yang boleh di-retry lintas model. Frasa permanen
        // ("not found", "unsupported", "invalid argument") SENGAJA tidak ada di sini:
        // itu error konfigurasi/request yang retry tidak akan sembuhkan.
        private val TRANSIENT_PHRASES = listOf(
            "unavailable", "overloaded", "high demand", "resource exhausted",
            "resource_exhausted", "quota", "rate limit", "too many requests",
            "deadline exceeded"
        )

        private const val BASE_SYSTEM_RULES =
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

        private val systemPrompt = content {
            text(BASE_SYSTEM_RULES)
        }

        private val searchSystemPrompt = content {
            text(
                BASE_SYSTEM_RULES + "\n\n" +
                    "MODE PENCARIAN WEB:\n" +
                    "- Gunakan hasil pencarian web terbaru untuk memverifikasi fakta, angka, jurnal, atau regulasi terkini.\n" +
                    "- Cantumkan sumber relevan secara ringkas pada akhir jawaban dengan judul dan tautan/penerbit yang jelas."
            )
        }

        private val deepSystemPrompt = content {
            text(
                BASE_SYSTEM_RULES + "\n\n" +
                    "MODE ANALISIS MENDALAM:\n" +
                    "- Lakukan telaah mendalam dari berbagai sudut pandang: metode, kekuatan bukti, keterbatasan, implikasi praktis, dan perbandingan dengan temuan/literatur terkait.\n" +
                    "- Gunakan pencarian web untuk memperkaya dan memverifikasi referensi ilmiah yang relevan.\n" +
                    "- Jangan mengarang kutipan, DOI, nama jurnal, atau URL. Sebutkan hanya sumber yang benar-benar berasal dari dokumen terlampir atau hasil pencarian web.\n" +
                    "- WAJIB tutup jawaban dengan bagian `## Sumber & Kutipan` berisi daftar bernomor sumber yang dirujuk (penulis/institusi, judul, tahun jika tersedia, dan tautan/bagian dokumen). Jika hanya berasal dari dokumen terlampir, sebutkan nama dokumen/bagian yang dikutip."
            )
        }

        private val fastSystemPrompt = content {
            text(
                BASE_SYSTEM_RULES + "\n\n" +
                    "MODE CEPAT:\n" +
                    "- Jawab secara padat, ringkas, dan langsung ke inti dalam beberapa poin singkat atau 1–2 paragraf."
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
            systemInstruction = searchSystemPrompt
        )
    }

    private val searchFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.LOW }
            },
            systemInstruction = searchSystemPrompt
        )
    }

    private val deepThinkingModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.HIGH }
            },
            systemInstruction = deepSystemPrompt
        )
    }

    private val deepThinkingFallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-helium",
            tools = listOf(Tool.googleSearch()),
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.HIGH }
            },
            systemInstruction = deepSystemPrompt
        )
    }

    private val fastLiteModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
            },
            systemInstruction = fastSystemPrompt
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
        val modePrompt = buildModeAugmentedPrompt(userPrompt, mode, attachment != null)
        val userContent = buildUserContent(modePrompt, attachment)
        return when (mode) {
            AiMode.DEEP_THINKING -> {
                runWithChain(
                    models = listOf(
                        deepThinkingModel to DEEP_PRIMARY_TIMEOUT_MS,
                        deepThinkingFallbackModel to DEEP_FALLBACK_TIMEOUT_MS,
                        searchFallbackModel to FALLBACK_TIMEOUT_MS
                    )
                ) { model ->
                    streamChatFromModel(model, history, userContent, onUpdate)
                }
            }
            AiMode.FAST_LITE -> {
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    streamChatFromModel(fastLiteModel, history, userContent, onUpdate)
                }
            }
            AiMode.SEARCH_GROUNDING -> {
                runWithChain(
                    models = listOf(
                        searchModel to PRIMARY_TIMEOUT_MS,
                        searchFallbackModel to FALLBACK_TIMEOUT_MS,
                        fastLiteModel to PRIMARY_TIMEOUT_MS
                    )
                ) { model ->
                    streamChatFromModel(model, history, userContent, onUpdate)
                }
            }
            AiMode.GENERAL -> {
                runWithChain(
                    models = listOf(
                        generalModel to PRIMARY_TIMEOUT_MS,
                        fastLiteModel to FALLBACK_TIMEOUT_MS
                    )
                ) { model ->
                    streamChatFromModel(model, history, userContent, onUpdate)
                }
            }
        }
    }

    private fun buildModeAugmentedPrompt(userPrompt: String, mode: AiMode, hasAttachment: Boolean): String {
        return when (mode) {
            AiMode.DEEP_THINKING -> {
                val scopeHint = if (hasAttachment) {
                    "Analisis isi dokumen terlampir secara mendalam serta verifikasi atau bandingkan dengan literatur relevan melalui pencarian web."
                } else {
                    "Lakukan analisis mendalam dengan memanfaatkan pencarian web untuk memverifikasi klaim dan referensi ilmiah."
                }
                "$userPrompt\n\n[Mode Mendalam: $scopeHint Tutup jawaban dengan bagian ## Sumber & Kutipan yang mencantumkan sumber yang benar-benar dirujuk.]"
            }
            AiMode.SEARCH_GROUNDING -> {
                "$userPrompt\n\n[Mode Pencarian Web: Verifikasi fakta terbaru lewat pencarian web dan cantumkan sumber relevan.]"
            }
            AiMode.FAST_LITE -> {
                "$userPrompt\n\n[Mode Cepat: Jawab ringkas, padat, langsung ke inti.]"
            }
            AiMode.GENERAL -> userPrompt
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

        // If grounding chunks were emitted on the final metadata-only chunk without text, push one final update
        return AiStreamUpdate(
            text = textBuffer.toString(),
            sources = sources.values.toList(),
            isFinal = true
        )
    }

    private fun extractGroundingSources(response: GenerateContentResponse): List<GroundingSource> {
        return try {
            val results = mutableListOf<GroundingSource>()
            response.candidates.forEach { candidate ->
                val metadata = candidate.groundingMetadata ?: return@forEach
                metadata.groundingChunks.forEach { chunk ->
                    val web = chunk.web ?: return@forEach
                    val uri = web.uri?.takeIf {
                        it.startsWith("https://", ignoreCase = true) || it.startsWith("http://", ignoreCase = true)
                    } ?: return@forEach
                    val cleanTitle = web.title?.trim().orEmpty().ifBlank {
                        runCatching { android.net.Uri.parse(uri).host }.getOrNull().orEmpty().ifBlank { uri }
                    }
                    results.add(GroundingSource(title = cleanTitle, url = uri))
                }
            }
            results
        } catch (_: Exception) {
            emptyList()
        }
    }

    internal fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        val genericMsg = e.message.orEmpty().lowercase()
        if ("app check" in genericMsg) return false
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(genericMsg) || TRANSIENT_PHRASES.any { it in genericMsg }
    }

    private suspend fun <T> runWithChain(
        models: List<Pair<GenerativeModel, Long>>,
        block: suspend (GenerativeModel) -> T
    ): T {
        var lastError: Exception? = null
        models.forEachIndexed { index, (model, timeoutMs) ->
            val isLast = index == models.lastIndex
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                if (isLast) throw e
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "AI model attempt #$index timed out; trying fallback", e)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                lastError = e
                if (isLast || !isTransientAiFailure(e)) throw e
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "AI model attempt #$index failed; trying fallback", e)
                }
            }
        }
        throw lastError ?: IllegalStateException("Tidak ada model AI yang tersedia.")
    }
}
