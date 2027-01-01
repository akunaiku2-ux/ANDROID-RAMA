/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.ai

/**
 * Privasi AI (A-07): prompt berisi PII terblokir di semua jalur kirim, frasa error
 * permanen tidak lagi diklasifikasikan transient (retry lintas model percuma), dan
 * riwayat percakapan lokal dibatasi jumlahnya (retensi) di database.
 */

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.database.AiConversationEntity
import id.ac.unimal.unimalone.database.AiMessageEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class AiPrivacyRetentionTest {

    private val service = ResearchAiService()

    // ---- Gate PII ----

    @Test
    fun blocksNimEmailAndPasswordPrompts() {
        assertTrue(service.containsBlockedPii("NIM saya 210010101, tolong cek KRS saya"))
        assertTrue(service.containsBlockedPii("hubungi budi.santoso@students.unimal.ac.id soal ini"))
        assertTrue(service.containsBlockedPii("password: rahasia123"))
        assertTrue(service.containsBlockedPii("token=abc123def456"))
    }

    @Test
    fun allowsOrdinaryAcademicPrompts() {
        assertFalse(
            service.containsBlockedPii(
                "Jelaskan perbedaan regresi linear dan regresi logistik untuk skripsi saya"
            )
        )
        assertFalse(service.containsBlockedPii("Ringkaskan abstrak artikel ini dalam 5 poin"))
    }

    // ---- Klasifikasi transient ----

    @Test
    fun transientFailuresAreRetried() {
        assertTrue(service.isTransientAiFailure(Exception("503 Service Unavailable: overloaded")))
        assertTrue(service.isTransientAiFailure(Exception("429 Too Many Requests")))
        assertTrue(service.isTransientAiFailure(Exception("deadline exceeded after 30s")))
        assertTrue(service.isTransientAiFailure(Exception("500 internal error")))
    }

    @Test
    fun permanentFailuresAreNotRetried() {
        // A-07: frasa ini error permanen (konfigurasi/request) - retry tidak menyembuhkan.
        assertFalse(service.isTransientAiFailure(Exception("model not found")))
        assertFalse(service.isTransientAiFailure(Exception("unsupported operation for this model")))
        assertFalse(service.isTransientAiFailure(Exception("invalid argument: prompt is empty")))
        assertFalse(service.isTransientAiFailure(Exception("401 Unauthorized")))
        assertFalse(service.isTransientAiFailure(Exception("App Check token invalid")))
    }

    // ---- Retensi riwayat lokal ----

    @Test
    fun pruneKeepsOnlyNewestConversationsAndCascadesMessages() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val dao = db.aiHistoryDao()
            for (i in 0 until 105) {
                dao.upsertConversation(
                    AiConversationEntity(
                        id = "c$i",
                        title = "Percakapan $i",
                        kind = AiConversationKind.CHAT.name,
                        modeName = AiMode.GENERAL.name,
                        messageCount = 2,
                        createdAtMs = i.toLong(),
                        updatedAtMs = i.toLong()
                    )
                )
            }
            dao.upsertMessage(
                AiMessageEntity(
                    id = "m-oldest",
                    conversationId = "c0",
                    role = AiChatRole.USER.name,
                    displayText = "pesan lama",
                    modelText = "pesan lama",
                    attachmentLabel = null,
                    sourcesJson = "[]",
                    modeName = null,
                    isError = false,
                    createdAtMs = 0L,
                    sequenceIndex = 0
                )
            )

            dao.pruneConversations(100)

            assertEquals(100, dao.observeConversations().first().size)
            assertNull(dao.getConversationById("c0"))
            assertNull(dao.getConversationById("c4"))
            assertNotNull(dao.getConversationById("c5"))
            assertNotNull(dao.getConversationById("c104"))
            // FK CASCADE: pesan percakapan yang terbuang ikut hilang.
            assertTrue(dao.getMessages("c0").isEmpty())
        } finally {
            db.close()
        }
    }
}
