/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 *
 * Catatan dev: test ini ngunci perbaikan bug localPath — resync RAMA nggak boleh lagi mutusin tautan file yang udah terunduh cuma gara-gara parser OAI nggak pernah ngisi localPath.
 */
package id.ac.unimal.unimalone.rama

import id.ac.unimal.unimalone.database.RamaAttachmentEntity
import id.ac.unimal.unimalone.domain.AccessRights
import id.ac.unimal.unimalone.domain.AttachmentCategory
import id.ac.unimal.unimalone.domain.RamaAttachment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RamaAttachmentPreservationTest {

    private fun incoming(url: String) = RamaAttachment(
        remoteId = null,
        docSlot = null,
        url = url,
        fileName = url.substringAfterLast('/'),
        extension = "pdf",
        category = AttachmentCategory.OTHER,
        accessRights = AccessRights.UNKNOWN
    )

    private fun existing(url: String, localPath: String?) = RamaAttachmentEntity(
        recordId = 7L,
        remoteId = null,
        docSlot = null,
        url = url,
        fileName = url.substringAfterLast('/'),
        extension = "pdf",
        category = AttachmentCategory.OTHER.name,
        accessRights = AccessRights.UNKNOWN.name,
        localPath = localPath,
        localSizeBytes = if (localPath == null) null else 1234L
    )

    @Test
    fun downloadedStateSurvivesResyncByUrl() {
        val merged = mergePreservedAttachmentState(
            incoming = listOf(incoming("https://rama/x.pdf"), incoming("https://rama/y.pdf")),
            existing = listOf(
                existing("https://rama/x.pdf", "/data/files/x.pdf"),
                existing("https://rama/y.pdf", null)
            )
        )
        assertEquals("/data/files/x.pdf", merged[0].localPath)
        assertNull(merged[1].localPath)
    }

    @Test
    fun unknownUrlIsLeftAlone() {
        val merged = mergePreservedAttachmentState(
            incoming = listOf(incoming("https://rama/new.pdf")),
            existing = listOf(existing("https://rama/old.pdf", "/data/files/old.pdf"))
        )
        assertNull(merged.single().localPath)
    }
}
