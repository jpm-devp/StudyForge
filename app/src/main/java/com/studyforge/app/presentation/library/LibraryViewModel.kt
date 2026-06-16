package com.studyforge.app.presentation.library

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyforge.app.data.repository.DocumentRepository
import com.studyforge.app.data.repository.FlashcardRepository
import com.studyforge.app.data.repository.QuizRepository
import com.studyforge.app.domain.model.Document
import com.studyforge.app.domain.usecase.ImportPdfUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed class ImportState {
    object Idle : ImportState()
    object Loading : ImportState()
    data class Success(val message: String) : ImportState()
    data class Error(val message: String) : ImportState()
}

data class LibraryUiState(
    val isLoading: Boolean = true,
    val documents: List<Document> = emptyList(),
    val importState: ImportState = ImportState.Idle,
    val showDeleteDialog: Boolean = false,
    val documentToDelete: Document? = null
)

@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val documentRepository: DocumentRepository,
    private val importPdfUseCase: ImportPdfUseCase,
    private val flashcardRepository: FlashcardRepository,
    private val quizRepository: QuizRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LibraryUiState())
    val uiState: StateFlow<LibraryUiState> = _uiState.asStateFlow()

    init {
        observeDocuments()
    }

    private fun observeDocuments() {
        viewModelScope.launch {
            documentRepository.getAllDocuments()
                .onStart { _uiState.update { it.copy(isLoading = true) } }
                .catch { _uiState.update { it.copy(isLoading = false) } }
                .collect { docs ->
                    _uiState.update { it.copy(isLoading = false, documents = docs) }
                }
        }
    }

    fun importPdf(context: Context, uri: Uri) {
        val displayName = resolveFileName(context, uri) ?: "Untitled Document"
        viewModelScope.launch {
            _uiState.update { it.copy(importState = ImportState.Loading) }
            try {
                val result = importPdfUseCase(uri, displayName)
                val msg = "Imported \"$displayName\": ${result.flashcardCount} flashcards, " +
                        "${result.quizQuestionCount} quiz questions (${result.pageCount} pages)"
                _uiState.update { it.copy(importState = ImportState.Success(msg)) }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(importState = ImportState.Error(e.message ?: "Import failed"))
                }
            }
        }
    }

    fun clearImportState() {
        _uiState.update { it.copy(importState = ImportState.Idle) }
    }

    fun showDeleteConfirmation(document: Document) {
        _uiState.update { it.copy(showDeleteDialog = true, documentToDelete = document) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(showDeleteDialog = false, documentToDelete = null) }
    }

    fun deleteDocument() {
        val doc = _uiState.value.documentToDelete ?: return
        viewModelScope.launch {
            flashcardRepository.deleteByDocument(doc.id)
            quizRepository.deleteByDocument(doc.id)
            documentRepository.delete(doc)
            _uiState.update { it.copy(showDeleteDialog = false, documentToDelete = null) }
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String? {
        return context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            cursor.moveToFirst()
            if (nameIndex >= 0) cursor.getString(nameIndex) else null
        } ?: uri.lastPathSegment
    }
}
