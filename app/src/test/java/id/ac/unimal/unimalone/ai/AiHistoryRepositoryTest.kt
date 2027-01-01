/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Verifikasi simpan, muat ulang, filter, dan hapus riwayat chat AI di Room supaya percakapan user gak ketuker atau hilang.
 */

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.database.UnimalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AiHistoryRepositoryTest {

    private lateinit var db: UnimalDatabase
    private lateinit var repo: AiHistoryRepository

    @Before
    fun setup() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AiHistoryRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun saveLoadResumeAndDeleteSummaryConversation()  {
        runTest {
        val convId = "conv-summary-1"
        val user1 = AiChatMessage(
            id = "u1",
            role = AiChatRole.USER,
            displayText = "Ringkas: Analisis Kualitas Air Krueng Pase",
            attachmentLabel = "skripsi.pdf",
            timestampMs = 1_000L
        )
        val assistant1 = AiChatMessage(
            id = "a1",
            role = AiChatRole.ASSISTANT,
            displayText = "## Inti Penelitian\nKadar **pH rata-rata 7,2** memenuhi baku mutu.",
            sources = listOf(GroundingSource("RAMA Unimal", "https://rama.unimal.ac.id/1234/")),
            mode = AiMode.GENERAL,
            timestampMs = 2_000L
        )

        repo.saveTurn(
            conversationId = convId,
            title = "Analisis Kualitas Air Krueng Pase",
            kind = AiConversationKind.SUMMARY,
            oaiIdentifier = "oai:rama.unimal.ac.id:1234",
            attachmentLabel = "skripsi.pdf",
            mode = AiMode.GENERAL,
            userMessage = user1,
            hiddenUserPrompt = "METADATA LENGKAP DOKUMEN: Analisis Kualitas Air...",
            assistantMessage = assistant1,
            sequenceStart = 0,
            createdAtMs = 1_000L
        )

        val user2 = AiChatMessage(
            id = "u2",
            role = AiChatRole.USER,
            displayText = "Apa saran penelitian lanjutan?",
            timestampMs = 3_000L
        )
        val assistant2 = AiChatMessage(
            id = "a2",
            role = AiChatRole.ASSISTANT,
            displayText = "Pengukuran sebaiknya dilakukan pada musim hujan dan kemarau.",
            mode = AiMode.DEEP_THINKING,
            timestampMs = 4_000L
        )

        repo.saveTurn(
            conversationId = convId,
            title = "Analisis Kualitas Air Krueng Pase",
            kind = AiConversationKind.SUMMARY,
            oaiIdentifier = "oai:rama.unimal.ac.id:1234",
            attachmentLabel = "skripsi.pdf",
            mode = AiMode.DEEP_THINKING,
            userMessage = user2,
            hiddenUserPrompt = "Apa saran penelitian lanjutan?",
            assistantMessage = assistant2,
            sequenceStart = 2,
            createdAtMs = 1_000L
        )

        val list = repo.conversations.first()
        assertEquals(1, list.size)
        assertEquals(AiConversationKind.SUMMARY, list[0].kind)
        assertEquals(4, list[0].messageCount)
        assertTrue(list[0].previewText.contains("musim hujan"))

        val loaded = repo.loadConversation(convId)
        assertNotNull(loaded)
        assertEquals(4, loaded!!.messages.size)
        assertEquals(4, loaded.nextSequenceIndex)
        assertEquals(4, loaded.modelHistory.size)
        assertEquals("user", loaded.modelHistory[0].role)
        assertEquals("model", loaded.modelHistory[1].role)
        assertEquals(1, loaded.messages[1].sources.size)
        assertEquals("https://rama.unimal.ac.id/1234/", loaded.messages[1].sources[0].url)

        repo.deleteConversation(convId)
        assertNull(repo.loadConversation(convId))
        assertTrue(repo.conversations.first().isEmpty())
    }
    }
}
