/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Nyimpan dan narik ulang riwayat obrolan AI dari database lokal biar ide skripsi atau hasil diskusi gak lenyap begitu layar ditutup.
 */

import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import id.ac.unimal.unimalone.database.AiConversationEntity
import id.ac.unimal.unimalone.database.AiMessageEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

data class LoadedAiConversation(
    val summary: AiConversationSummary,
    val messages: List<AiChatMessage>,
    val modelHistory: List<Content>,
    val nextSequenceIndex: Int
)

class AiHistoryRepository(private val database: UnimalDatabase) {
    private val dao = database.aiHistoryDao()

    val conversations: Flow<List<AiConversationSummary>> = dao.observeConversations().map { rows ->
        rows.map { it.toSummary() }
    }

    suspend fun saveTurn(
        conversationId: String,
        title: String,
        kind: AiConversationKind,
        oaiIdentifier: String?,
        attachmentLabel: String?,
        mode: AiMode,
        userMessage: AiChatMessage,
        hiddenUserPrompt: String,
        assistantMessage: AiChatMessage,
        sequenceStart: Int,
        createdAtMs: Long
    ) {
        val now = System.currentTimeMillis()
        val existing = dao.getConversationById(conversationId)
        val preview = buildPreview(assistantMessage.displayText)
        val convCreatedAt = existing?.createdAtMs ?: createdAtMs
        val totalMessages = (sequenceStart + 2).coerceAtLeast(existing?.messageCount ?: 0)

        dao.upsertConversation(
            AiConversationEntity(
                id = conversationId,
                title = existing?.title?.takeIf { it.isNotBlank() } ?: title.take(140),
                kind = existing?.kind ?: kind.name,
                oaiIdentifier = existing?.oaiIdentifier ?: oaiIdentifier,
                attachmentLabel = existing?.attachmentLabel ?: attachmentLabel,
                modeName = mode.name,
                previewText = preview,
                messageCount = totalMessages,
                createdAtMs = convCreatedAt,
                updatedAtMs = now
            )
        )

        dao.upsertMessage(
            AiMessageEntity(
                id = userMessage.id,
                conversationId = conversationId,
                role = AiChatRole.USER.name,
                displayText = userMessage.displayText,
                modelText = hiddenUserPrompt.take(MAX_MODEL_TEXT_CHARS),
                attachmentLabel = userMessage.attachmentLabel,
                sourcesJson = "[]",
                modeName = null,
                isError = false,
                createdAtMs = userMessage.timestampMs,
                sequenceIndex = sequenceStart
            )
        )

        dao.upsertMessage(
            AiMessageEntity(
                id = assistantMessage.id,
                conversationId = conversationId,
                role = AiChatRole.ASSISTANT.name,
                displayText = assistantMessage.displayText,
                modelText = assistantMessage.displayText.take(MAX_MODEL_TEXT_CHARS),
                attachmentLabel = null,
                sourcesJson = encodeSources(assistantMessage.sources),
                modeName = assistantMessage.mode?.name ?: mode.name,
                isError = assistantMessage.isError,
                createdAtMs = assistantMessage.timestampMs,
                sequenceIndex = sequenceStart + 1
            )
        )

        // A-07 retensi: riwayat lokal dibatasi agar data percakapan lama tidak menumpuk tanpa batas.
        dao.pruneConversations(MAX_CONVERSATIONS)
    }

    suspend fun loadConversation(conversationId: String): LoadedAiConversation? {
        val convEntity = dao.getConversationById(conversationId) ?: return null
        val messageEntities = dao.getMessages(conversationId)

        val messages = messageEntities.map { entity ->
            AiChatMessage(
                id = entity.id,
                role = if (entity.role == AiChatRole.USER.name) AiChatRole.USER else AiChatRole.ASSISTANT,
                displayText = entity.displayText,
                attachmentLabel = entity.attachmentLabel,
                sources = decodeSources(entity.sourcesJson),
                mode = entity.modeName?.let { name -> AiMode.entries.firstOrNull { it.name == name } },
                isStreaming = false,
                isError = entity.isError,
                timestampMs = entity.createdAtMs
            )
        }

        val modelHistory = mutableListOf<Content>()
        for (entity in messageEntities) {
            if (entity.isError || entity.modelText.isBlank()) continue
            val role = if (entity.role == AiChatRole.USER.name) "user" else "model"
            modelHistory += content(role = role) { text(entity.modelText) }
        }

        val nextSeq = (messageEntities.maxOfOrNull { it.sequenceIndex } ?: -1) + 1
        return LoadedAiConversation(
            summary = convEntity.toSummary(),
            messages = messages,
            modelHistory = modelHistory,
            nextSequenceIndex = nextSeq
        )
    }

    suspend fun deleteConversation(conversationId: String) {
        dao.deleteConversation(conversationId)
    }

    suspend fun clearAll() {
        dao.clearAllConversations()
    }

    private fun AiConversationEntity.toSummary(): AiConversationSummary {
        val parsedKind = if (kind == AiConversationKind.SUMMARY.name) {
            AiConversationKind.SUMMARY
        } else {
            AiConversationKind.CHAT
        }
        val parsedMode = AiMode.entries.firstOrNull { it.name == modeName } ?: AiMode.GENERAL
        return AiConversationSummary(
            id = id,
            title = title,
            kind = parsedKind,
            oaiIdentifier = oaiIdentifier,
            attachmentLabel = attachmentLabel,
            mode = parsedMode,
            previewText = previewText,
            messageCount = messageCount,
            createdAtMs = createdAtMs,
            updatedAtMs = updatedAtMs
        )
    }

    private fun buildPreview(rawAssistantText: String): String {
        return AiResponseFormatter.toCleanPlainText(rawAssistantText)
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(180)
    }

    companion object {
        private const val MAX_MODEL_TEXT_CHARS = 16_000
        private const val MAX_CONVERSATIONS = 100

        fun encodeSources(sources: List<GroundingSource>): String {
            if (sources.isEmpty()) return "[]"
            val arr = JSONArray()
            sources.forEach { src ->
                val obj = JSONObject()
                obj.put("title", src.title)
                obj.put("url", src.url)
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeSources(rawJson: String): List<GroundingSource> {
            if (rawJson.isBlank() || rawJson == "[]") return emptyList()
            return try {
                val arr = JSONArray(rawJson)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val url = obj.optString("url").trim()
                        if (url.isNotEmpty()) {
                            add(
                                GroundingSource(
                                    title = obj.optString("title", url).ifBlank { url },
                                    url = url
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
