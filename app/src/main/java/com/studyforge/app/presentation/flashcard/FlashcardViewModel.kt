package com.studyforge.app.presentation.flashcard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyforge.app.data.repository.DocumentRepository
import com.studyforge.app.data.repository.StudySessionRepository
import com.studyforge.app.domain.model.Flashcard
import com.studyforge.app.domain.model.SessionType
import com.studyforge.app.domain.model.StudySession
import com.studyforge.app.domain.usecase.GetFlashcardsUseCase
import com.studyforge.app.domain.usecase.UpdateCardProgressUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FlashcardUiState(
    val isLoading: Boolean = true,
    val cards: List<Flashcard> = emptyList(),
    val currentIndex: Int = 0,
    val isFlipped: Boolean = false,
    val sessionComplete: Boolean = false,
    val correctCount: Int = 0,
    val sessionStartTime: Long = System.currentTimeMillis(),
    val error: String? = null
) {
    val currentCard: Flashcard? get() = cards.getOrNull(currentIndex)
    val progress: Float get() = if (cards.isEmpty()) 0f else currentIndex.toFloat() / cards.size
    val remaining: Int get() = (cards.size - currentIndex).coerceAtLeast(0)
}

@HiltViewModel
class FlashcardViewModel @Inject constructor(
    private val getFlashcardsUseCase: GetFlashcardsUseCase,
    private val updateCardProgressUseCase: UpdateCardProgressUseCase,
    private val studySessionRepository: StudySessionRepository,
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FlashcardUiState())
    val uiState: StateFlow<FlashcardUiState> = _uiState.asStateFlow()

    fun loadCards(documentId: Long? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val flow = if (documentId != null) {
                getFlashcardsUseCase.getDueForDocument(documentId)
                    .map { if (it.isEmpty()) getFlashcardsUseCase.getForDocument(documentId).first() else it }
            } else {
                getFlashcardsUseCase.getDueCards()
                    .map { if (it.isEmpty()) getFlashcardsUseCase.getAll().first() else it }
            }

            flow.take(1).collect { cards ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        cards = cards.shuffled(),
                        currentIndex = 0,
                        isFlipped = false,
                        sessionComplete = false,
                        correctCount = 0,
                        sessionStartTime = System.currentTimeMillis()
                    )
                }
            }
        }
    }

    fun flipCard() {
        _uiState.update { it.copy(isFlipped = !it.isFlipped) }
    }

    fun gradeCard(grade: UpdateCardProgressUseCase.Grade) {
        val state = _uiState.value
        val card = state.currentCard ?: return

        viewModelScope.launch {
            updateCardProgressUseCase(card, grade)

            val newCorrectCount = state.correctCount + if (grade == UpdateCardProgressUseCase.Grade.EASY) 1 else 0
            val nextIndex = state.currentIndex + 1
            val isComplete = nextIndex >= state.cards.size

            _uiState.update {
                it.copy(
                    currentIndex = nextIndex,
                    isFlipped = false,
                    sessionComplete = isComplete,
                    correctCount = newCorrectCount
                )
            }

            if (isComplete) {
                saveSession(state.cards.size, newCorrectCount, state.sessionStartTime)
                // Update last-studied on documents
                card.documentId.let { docId ->
                    documentRepository.updateLastStudied(docId)
                }
            }
        }
    }

    private suspend fun saveSession(cardsStudied: Int, correct: Int, startTime: Long) {
        studySessionRepository.insert(
            StudySession(
                startTime = startTime,
                endTime = System.currentTimeMillis(),
                cardsStudied = cardsStudied,
                correctAnswers = correct,
                sessionType = SessionType.FLASHCARD
            )
        )
    }

    fun restartSession() {
        _uiState.update {
            it.copy(
                currentIndex = 0,
                isFlipped = false,
                sessionComplete = false,
                correctCount = 0,
                cards = it.cards.shuffled(),
                sessionStartTime = System.currentTimeMillis()
            )
        }
    }
}
