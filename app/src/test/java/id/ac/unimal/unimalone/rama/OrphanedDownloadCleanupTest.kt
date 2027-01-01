/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.rama

/**
 * Pembersihan unduhan yatim (A-06.4): file + baris downloaded_files yang record
 * induknya hilang atau sudah tombstone (is_deleted) dibersihkan; unduhan milik
 * record aktif tidak tersentuh.
 */

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import id.ac.unimal.unimalone.database.DownloadedFileEntity
import id.ac.unimal.unimalone.database.DiagnosticLogger
import id.ac.unimal.unimalone.database.RamaRecordEntity
import id.ac.unimal.unimalone.database.UnimalDatabase
import id.ac.unimal.unimalone.network.HttpClientFactory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

@RunWith(RobolectricTestRunner::class)
class OrphanedDownloadCleanupTest {

    private fun record(oai: String, deleted: Boolean) = RamaRecordEntity(
        oaiIdentifier = oai,
        eprintId = 1L,
        datestampUtc = "2026-12-01T00:00:00Z",
        isDeleted = deleted,
        status = "live",
        qualificationLevel = null,
        qualificationName = null,
        prodiCode = null,
        prodiName = null,
        titleRaw = "Judul $oai",
        titleClean = "Judul $oai",
        abstractRaw = null,
        abstractClean = null,
        dateRaw = null,
        issuedRaw = null,
        publicationYear = null,
        eprintUrl = null,
        attachmentTier = "public",
        metadataSource = "OAI",
        updatedAtUtc = "2026-12-01T00:00:00Z"
    )

    private fun downloaded(oai: String, url: String, path: String) = DownloadedFileEntity(
        url = url,
        oaiIdentifier = oai,
        fileName = File(path).name,
        localPath = path,
        sizeBytes = 10L,
        sha256 = null,
        downloadedAtUtc = "2026-12-01T00:00:00Z",
        lastAccessedAtUtc = "2026-12-01T00:00:00Z"
    )

    @Test
    fun cleanupRemovesOrphanAndTombstoneDownloadsButKeepsLiveOnes()  {
        runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, UnimalDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val tempFiles = mutableListOf<File>()
        fun tempDownload(name: String): File =
            File.createTempFile(name, ".pdf", context.cacheDir)
                .apply { writeBytes(byteArrayOf(1, 2, 3)); tempFiles += this }

        try {
            val liveFile = tempDownload("live")
            val tombstoneFile = tempDownload("tombstone")
            val orphanFile = tempDownload("orphan")

            db.ramaDao().upsertRecord(record("oai:live", deleted = false))
            db.ramaDao().upsertRecord(record("oai:dead", deleted = true))
            val storage = db.storageDao()
            storage.upsertDownloadedFile(downloaded("oai:live", "https://rama.unimal.ac.id/eprint/1/1.pdf", liveFile.absolutePath))
            storage.upsertDownloadedFile(downloaded("oai:dead", "https://rama.unimal.ac.id/eprint/2/1.pdf", tombstoneFile.absolutePath))
            storage.upsertDownloadedFile(downloaded("oai:missing", "https://rama.unimal.ac.id/eprint/3/1.pdf", orphanFile.absolutePath))

            val manager = AttachmentDownloadManager(
                context, db, HttpClientFactory(), DiagnosticLogger(db.storageDao())
            )
            val cleaned = manager.cleanupOrphanedDownloads()

            assertEquals(2, cleaned)
            assertTrue("live download file must survive", liveFile.exists())
            assertFalse("tombstone download file must be deleted", tombstoneFile.exists())
            assertFalse("orphan download file must be deleted", orphanFile.exists())

            val remaining = storage.getOrphanedDownloadedFiles()
            assertTrue(remaining.isEmpty())
            assertTrue(storage.getDownloadedFileByUrl("https://rama.unimal.ac.id/eprint/1/1.pdf") != null)
            assertTrue(storage.getDownloadedFileByUrl("https://rama.unimal.ac.id/eprint/2/1.pdf") == null)
            assertTrue(storage.getDownloadedFileByUrl("https://rama.unimal.ac.id/eprint/3/1.pdf") == null)

            // Idempotent: sapuan kedua tidak melakukan apa-apa.
            assertEquals(0, manager.cleanupOrphanedDownloads())
            Unit
        } finally {
            tempFiles.forEach { runCatching { it.delete() } }
            db.close()
        }
    }
    }
}
