/**
 * @license
 * Copyright 2027 Sikik AAAA x CPPxCBBxADB
 * SPDX-License-Identifier: Apache-2.0
 */
package id.ac.unimal.unimalone.feature

/**
 * ViewModel khusus workspace riset biar state bookmark jurnal, screening SLR, codebook kualitatif, dan checklist skripsi tetap nempel meski ganti tab.
 */

import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import id.ac.unimal.unimalone.database.JointDisplayRowEntity
import id.ac.unimal.unimalone.database.QualCodeEntity
import id.ac.unimal.unimalone.database.QualParticipantEntity
import id.ac.unimal.unimalone.database.SavedJournalBookmarkEntity
import id.ac.unimal.unimalone.database.ThesisChecklistItemEntity
import id.ac.unimal.unimalone.tools.DataDoctorEngine
import id.ac.unimal.unimalone.tools.MultiSourceArticle
import id.ac.unimal.unimalone.tools.ResearchToolsRepository
import id.ac.unimal.unimalone.tools.SlrRecord
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

val LocalResearchToolsViewModel = compositionLocalOf<ResearchToolsViewModel?> { null }

/**
 * Dedicated ViewModel managing Room v3 persistence for research tool user data,
 * isolated from UnimalViewModel to keep responsibilities modular.
 */
class ResearchToolsViewModel(
    private val repository: ResearchToolsRepository
) : ViewModel() {

    val journalBookmarks: StateFlow<List<SavedJournalBookmarkEntity>> =
        repository.journalBookmarks.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val slrRecords: StateFlow<List<SlrRecord>> =
        repository.slrRecords.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val qualParticipants: StateFlow<List<QualParticipantEntity>> =
        repository.qualParticipants.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val qualCodes: StateFlow<List<QualCodeEntity>> =
        repository.qualCodes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val jointDisplayRows: StateFlow<List<JointDisplayRowEntity>> =
        repository.jointDisplayRows.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val thesisChecklist: StateFlow<List<ThesisChecklistItemEntity>> =
        repository.thesisChecklist.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            repository.ensureDefaultChecklistSeeded(DataDoctorEngine.defaultSkripsiChecklist)
        }
    }

    fun toggleJournalBookmark(article: MultiSourceArticle, currentlySaved: Boolean) {
        viewModelScope.launch {
            repository.toggleJournalBookmark(article, currentlySaved)
        }
    }

    fun removeJournalBookmark(id: String) {
        viewModelScope.launch {
            repository.removeJournalBookmark(id)
        }
    }

    fun upsertSlrRecord(record: SlrRecord) {
        viewModelScope.launch {
            repository.upsertSlrRecord(record)
        }
    }

    fun upsertSlrRecords(records: List<SlrRecord>) {
        viewModelScope.launch {
            repository.upsertSlrRecords(records)
        }
    }

    fun deleteSlrRecord(id: String) {
        viewModelScope.launch {
            repository.deleteSlrRecord(id)
        }
    }

    fun saveQualParticipant(
        id: Long = 0,
        aliasCode: String,
        role: String,
        interviewDate: String,
        consentSigned: Boolean,
        realNamePlain: String,
        existingEncryptedName: String = "",
        notes: String,
        onResult: (encryptedOk: Boolean) -> Unit = {}
    ) {
        viewModelScope.launch {
            val ok = repository.saveQualParticipant(
                id = id,
                aliasCode = aliasCode,
                role = role,
                interviewDate = interviewDate,
                consentSigned = consentSigned,
                realNamePlain = realNamePlain,
                existingEncryptedName = existingEncryptedName,
                notes = notes
            )
            onResult(ok)
        }
    }

    fun deleteQualParticipant(id: Long) {
        viewModelScope.launch {
            repository.deleteQualParticipant(id)
        }
    }

    fun saveQualCode(
        id: Long = 0,
        codeName: String,
        definition: String,
        inclusionRule: String,
        example: String,
        theme: String
    ) {
        viewModelScope.launch {
            repository.saveQualCode(id, codeName, definition, inclusionRule, example, theme)
        }
    }

    fun deleteQualCode(id: Long) {
        viewModelScope.launch {
            repository.deleteQualCode(id)
        }
    }

    fun saveJointDisplayRow(
        id: Long = 0,
        construct: String,
        quantResult: String,
        qualQuote: String,
        metaInference: String,
        status: String,
        sortOrder: Int = 0
    ) {
        viewModelScope.launch {
            repository.saveJointDisplayRow(id, construct, quantResult, qualQuote, metaInference, status, sortOrder)
        }
    }

    fun deleteJointDisplayRow(id: Long) {
        viewModelScope.launch {
            repository.deleteJointDisplayRow(id)
        }
    }

    fun toggleChecklistItem(item: ThesisChecklistItemEntity, isDone: Boolean) {
        viewModelScope.launch {
            repository.setChecklistItemDone(item, isDone)
        }
    }

    fun updateChecklistNote(item: ThesisChecklistItemEntity, note: String) {
        viewModelScope.launch {
            repository.setChecklistItemNote(item, note)
        }
    }

    class Factory(private val repository: ResearchToolsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ResearchToolsViewModel::class.java)) {
                return ResearchToolsViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
