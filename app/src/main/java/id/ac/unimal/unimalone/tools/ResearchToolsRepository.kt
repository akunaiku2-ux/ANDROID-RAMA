/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.tools

/**
 * Repository persistence buat bookmark jurnal, screening SLR, codebook kualitatif, dan catatan workspace riset biar aman tersimpan di Room.
 */

import id.ac.unimal.unimalone.database.JointDisplayRowEntity
import id.ac.unimal.unimalone.database.QualCodeEntity
import id.ac.unimal.unimalone.database.QualParticipantEntity
import id.ac.unimal.unimalone.database.ResearchToolsDao
import id.ac.unimal.unimalone.database.SavedJournalBookmarkEntity
import id.ac.unimal.unimalone.database.SlrRecordEntity
import id.ac.unimal.unimalone.database.ThesisChecklistItemEntity
import id.ac.unimal.unimalone.security.ParticipantCrypto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Room-backed repository for all user-authored research tool records:
 * journal bookmarks, SLR screening list, qualitative codebook & anonymized participants (L7),
 * Mixed Methods Joint Display Matrix (M2), and Bab I–V thesis checklist.
 */
class ResearchToolsRepository(
    private val dao: ResearchToolsDao
) {
    val journalBookmarks: Flow<List<SavedJournalBookmarkEntity>> = dao.observeJournalBookmarks()

    val slrRecords: Flow<List<SlrRecord>> = dao.observeSlrRecords().map { rows ->
        rows.map { entity ->
            SlrRecord(
                id = entity.id,
                title = entity.title,
                authors = entity.authors,
                year = entity.year,
                abstractText = entity.abstractText,
                doi = entity.doi,
                decision = runCatching { ScreeningDecision.valueOf(entity.decision) }
                    .getOrDefault(ScreeningDecision.PENDING)
            )
        }
    }

    val qualParticipants: Flow<List<QualParticipantEntity>> = dao.observeQualParticipants()
    val qualCodes: Flow<List<QualCodeEntity>> = dao.observeQualCodes()
    val jointDisplayRows: Flow<List<JointDisplayRowEntity>> = dao.observeJointDisplayRows()
    val thesisChecklist: Flow<List<ThesisChecklistItemEntity>> = dao.observeThesisChecklist()

    suspend fun toggleJournalBookmark(article: MultiSourceArticle, currentlySaved: Boolean) {
        if (currentlySaved) {
            dao.deleteJournalBookmark(article.id)
        } else {
            dao.upsertJournalBookmark(
                SavedJournalBookmarkEntity(
                    id = article.id,
                    title = article.title,
                    authorsCsv = article.authors.joinToString("; "),
                    year = article.year,
                    journal = article.venue.orEmpty(),
                    doi = article.doi,
                    url = article.landingUrl,
                    pdfUrl = article.openAccessPdfUrl,
                    abstractText = article.abstractText,
                    sourceName = article.sourcesFoundIn.joinToString(", ") { it.label },
                    citationCount = article.citedByCount,
                    isOpenAccess = article.accessStatus == AccessStatus.OPEN_ACCESS,
                    savedAtMs = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveJournalBookmark(entity: SavedJournalBookmarkEntity) {
        dao.upsertJournalBookmark(entity)
    }

    suspend fun removeJournalBookmark(id: String) {
        dao.deleteJournalBookmark(id)
    }

    suspend fun upsertSlrRecord(record: SlrRecord, note: String = "") {
        dao.upsertSlrRecord(
            SlrRecordEntity(
                id = record.id,
                title = record.title,
                authors = record.authors,
                year = record.year,
                abstractText = record.abstractText,
                doi = record.doi,
                decision = record.decision.name,
                note = note,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun upsertSlrRecords(records: List<SlrRecord>) {
        val now = System.currentTimeMillis()
        dao.upsertSlrRecords(
            records.map { record ->
                SlrRecordEntity(
                    id = record.id,
                    title = record.title,
                    authors = record.authors,
                    year = record.year,
                    abstractText = record.abstractText,
                    doi = record.doi,
                    decision = record.decision.name,
                    note = "",
                    updatedAtMs = now
                )
            }
        )
    }

    suspend fun deleteSlrRecord(id: String) {
        dao.deleteSlrRecord(id)
    }

    suspend fun clearSlrRecords() {
        dao.clearSlrRecords()
    }

    suspend fun saveQualParticipant(
        id: Long = 0,
        aliasCode: String,
        role: String,
        interviewDate: String,
        consentSigned: Boolean,
        realNamePlain: String,
        existingEncryptedName: String = "",
        notes: String
    ): Boolean {
        val encryptedName = when {
            realNamePlain.isNotBlank() -> {
                val encrypted = ParticipantCrypto.encryptRealName(realNamePlain)
                // A-05: encryption failure must never overwrite the stored name with "".
                if (encrypted.isEmpty()) return false
                encrypted
            }
            else -> existingEncryptedName
        }
        dao.upsertQualParticipant(
            QualParticipantEntity(
                id = id,
                aliasCode = aliasCode.trim(),
                role = role.trim(),
                interviewDate = interviewDate.trim(),
                consentSigned = consentSigned,
                realNameEncrypted = encryptedName,
                notes = notes.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
        return realNamePlain.isBlank() || encryptedName.isNotBlank()
    }

    suspend fun deleteQualParticipant(id: Long) {
        dao.deleteQualParticipant(id)
    }

    suspend fun saveQualCode(
        id: Long = 0,
        codeName: String,
        definition: String,
        inclusionRule: String,
        example: String,
        theme: String
    ) {
        if (codeName.isBlank()) return
        dao.upsertQualCode(
            QualCodeEntity(
                id = id,
                codeName = codeName.trim(),
                definition = definition.trim(),
                inclusionRule = inclusionRule.trim(),
                example = example.trim(),
                theme = theme.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteQualCode(id: Long) {
        dao.deleteQualCode(id)
    }

    suspend fun saveJointDisplayRow(
        id: Long = 0,
        construct: String,
        quantResult: String,
        qualQuote: String,
        metaInference: String,
        status: String,
        sortOrder: Int = 0
    ) {
        if (construct.isBlank()) return
        dao.upsertJointDisplayRow(
            JointDisplayRowEntity(
                id = id,
                construct = construct.trim(),
                quantResult = quantResult.trim(),
                qualQuote = qualQuote.trim(),
                metaInference = metaInference.trim(),
                status = status,
                sortOrder = sortOrder,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteJointDisplayRow(id: Long) {
        dao.deleteJointDisplayRow(id)
    }

    suspend fun ensureDefaultChecklistSeeded(defaults: List<SkripsiChecklistItem>) {
        if (dao.countThesisChecklistItems() == 0 && defaults.isNotEmpty()) {
            val now = System.currentTimeMillis()
            dao.upsertThesisChecklistItems(
                defaults.mapIndexed { idx, item ->
                    ThesisChecklistItemEntity(
                        id = item.id,
                        chapter = item.chapter,
                        title = item.label,
                        isDone = false,
                        note = "",
                        sortOrder = idx,
                        updatedAtMs = now
                    )
                }
            )
        }
    }

    suspend fun setChecklistItemDone(item: ThesisChecklistItemEntity, isDone: Boolean) {
        dao.upsertThesisChecklistItem(
            item.copy(
                isDone = isDone,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    suspend fun setChecklistItemNote(item: ThesisChecklistItemEntity, note: String) {
        dao.upsertThesisChecklistItem(
            item.copy(
                note = note.trim(),
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }
}
