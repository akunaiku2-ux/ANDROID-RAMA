/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Penghubung konteks real-time antara alat riset sama asisten AI, lengkap sama flag isSampleData biar AI gak kecele nganggep data latihan sebagai riset asli.
 */

import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import com.google.firebase.ai.type.content
import java.util.concurrent.ConcurrentHashMap

/**
 * Shared structured context payload passed from any tool into the universal AiToolBridge.
 * Strictly separates aggregate computed outputs from optional raw text/excerpt snippets
 * so users explicitly control privacy before sending data to Firebase AI Logic.
 */
@Immutable
data class AiContextPayload(
    val toolId: String,
    val toolTitle: String,
    val category: String,
    val structuredInputs: String,
    val computedOutputs: String,
    val warnings: List<String> = emptyList(),
    val suggestedActions: List<String> = emptyList(),
    val rawTextSnippet: String? = null,
    val isSampleData: Boolean = false
) {
    fun buildPromptBlock(userQuestion: String, includeRawText: Boolean): String {
        return buildString {
            appendLine("[KONTEKS ALAT RISET — DATA NYATA]")
            if (isSampleData) {
                appendLine("Catatan: data yang dianalisis ini adalah data contoh sintetis (bukan data riset nyata).")
            }
            appendLine("Alat: $toolTitle ($category)")
            if (structuredInputs.isNotBlank()) {
                appendLine("Parameter / Input: $structuredInputs")
            }
            if (computedOutputs.isNotBlank()) {
                appendLine("Hasil Terhitung Aktual:\n$computedOutputs")
            } else {
                appendLine("Hasil Terhitung Aktual: (belum ada hasil; bantu jelaskan cara memakai atau panduan metodologis).")
            }
            if (warnings.isNotEmpty()) {
                appendLine("Peringatan / Asumsi: ${warnings.joinToString("; ")}")
            }
            if (includeRawText && !rawTextSnippet.isNullOrBlank()) {
                appendLine("Teks / Kutipan Mentah (atas izin pengguna):\n${rawTextSnippet.take(3500)}")
            } else if (!rawTextSnippet.isNullOrBlank()) {
                appendLine("(Catatan privasi: teks/kutipan mentah disembunyikan oleh pengguna.)")
            }
            appendLine()
            appendLine("[ATURAN ANTI-HALUSINASI]")
            appendLine("- Gunakan hanya angka, statistik, judul, DOI, atau sumber yang tercantum di atas.")
            appendLine("- Jangan menghitung ulang atau mengarang angka statistik, p-value, DOI, atau nomor halaman buku.")
            appendLine("- Jika data belum tersedia/abstrak kosong, katakan jujur.")
            appendLine()
            appendLine("Pertanyaan Pengguna: $userQuestion")
        }
    }
}

/**
 * In-memory registry letting each active research tool publish its real-time AiContextPayload
 * (inputs, computed outputs, assumption warnings, and optional rawTextSnippet) without forcing
 * heavy state lifting up into AcademicToolsScreen.
 */
class ToolAiContextRegistry {
    private val providers = ConcurrentHashMap<String, () -> AiContextPayload>()

    fun register(toolId: String, provider: () -> AiContextPayload) {
        providers[toolId] = provider
    }

    fun unregister(toolId: String) {
        providers.remove(toolId)
    }

    fun get(toolId: String): AiContextPayload? = providers[toolId]?.invoke()

    fun hasProvider(toolId: String): Boolean = providers.containsKey(toolId)

    fun snapshotAll(): Map<String, AiContextPayload> = providers.mapValues { it.value.invoke() }
}

val LocalToolAiContextRegistry = compositionLocalOf<ToolAiContextRegistry?> { null }

/**
 * Registers a live AiContextPayload for the given toolId while this composable is in composition.
 * Always keeps the latest computed state available when the user presses "AI" in ToolScaffold.
 */
@Composable
fun PublishAiContext(payload: AiContextPayload) {
    val registry = LocalToolAiContextRegistry.current ?: return
    val currentRef = androidx.compose.runtime.remember { arrayOf(payload) }
    currentRef[0] = payload
    SideEffect {
        currentRef[0] = payload
        registry.register(payload.toolId) { currentRef[0] }
    }
    DisposableEffect(registry, payload.toolId) {
        registry.register(payload.toolId) { currentRef[0] }
        onDispose {
            registry.unregister(payload.toolId)
        }
    }
}

/**
 * Lazy, offline-safe bridge wrapping the existing ResearchAiService (Firebase AI Logic).
 * Never holds background connections; degrades gracefully when network or Firebase is unavailable.
 */
object AiToolBridge {
    fun createService(): ResearchAiService = ResearchAiService()

    suspend fun ask(
        service: ResearchAiService,
        payload: AiContextPayload,
        userQuestion: String,
        includeRawText: Boolean,
        history: List<AiChatMessage>,
        mode: AiMode = AiMode.GENERAL
    ): AiStreamUpdate {
        // A-07: pertanyaan sheet alat belum melewati gate PII seperti chat umum - gate di sini
        // agar NIM/email/password tidak pernah terkirim ke layanan AI dari jalur mana pun.
        if (service.containsBlockedPii(userQuestion)) {
            return AiStreamUpdate(
                text = "Hapus data sensitif (NIM, email, atau password) sebelum mengirim.",
                isFinal = true
            )
        }
        return try {
            val prompt = payload.buildPromptBlock(userQuestion, includeRawText)
            // A-07: pindai prompt gabungan termasuk snippet mentah (bila pengguna mengizinkan)
            // dan input terstruktur alat sebelum benar-benar dikirim ke layanan AI.
            if (service.containsBlockedPii(prompt)) {
                return AiStreamUpdate(
                    text = "Hapus data sensitif (NIM, email, atau password) sebelum mengirim.",
                    isFinal = true
                )
            }
            val historyContents = history
                .filter {
                    it.displayText.isNotBlank() && !it.isError &&
                        !service.containsBlockedPii(it.displayText)
                }
                .map { msg ->
                    content(role = if (msg.role == AiChatRole.USER) "user" else "model") {
                        text(msg.displayText)
                    }
                }
            var latest = AiStreamUpdate(text = "", isFinal = false)
            service.generateChatStream(
                history = historyContents,
                userPrompt = prompt,
                attachment = null,
                mode = mode,
                onUpdate = { upd -> latest = upd }
            )
            if (latest.text.isBlank()) {
                AiStreamUpdate(
                    text = "AI tidak tersedia saat ini. Periksa koneksi internet atau coba lagi nanti. Seluruh perhitungan lokal tetap berjalan normal.",
                    isFinal = true
                )
            } else {
                latest.copy(isFinal = true)
            }
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            AiStreamUpdate(
                text = "AI tidak tersedia saat ini (koneksi terputus). Seluruh perhitungan lokal tetap berfungsi 100%.",
                isFinal = true
            )
        }
    }
}
