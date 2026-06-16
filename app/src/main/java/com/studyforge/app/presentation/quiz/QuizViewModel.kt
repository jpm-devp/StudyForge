package com.studyforge.app.presentation.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyforge.app.data.repository.QuizRepository
import com.studyforge.app.data.repository.StudySessionRepository
import com.studyforge.app.domain.model.QuizQuestion
import com.studyforge.app.domain.model.SessionType
import com.studyforge.app.domain.model.StudySession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

data class QuizUiState(
    val isLoading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val currentIndex: Int = 0,
    val selectedAnswer: String? = null,
    val isAnswerRevealed: Boolean = false,
    val score: Int = 0,
    val timerSeconds: Int = 30,
    val timerProgress: Float = 1f,
    val sessionComplete: Boolean = false,
    val sessionStartTime: Long = System.currentTimeMillis(),
    val error: String? = null
) {
    val currentQuestion: QuizQuestion? get() = questions.getOrNull(currentIndex)
    val isCorrect: Boolean
        get() = selectedAnswer != null && currentQuestion?.isCorrect(selectedAnswer!!) == true
}

@HiltViewModel
class QuizViewModel @Inject constructor(
    private val quizRepository: QuizRepository,
    private val studySessionRepository: StudySessionRepository
) : ViewModel() {

    companion object {
        const val QUESTION_TIME_SECONDS = 30
        const val MAX_QUESTIONS = 10
    }

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    fun loadQuiz(documentId: Long? = null) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            try {
                val questions = if (documentId != null) {
                    val random = quizRepository.getRandomQuestionsForDocument(documentId, MAX_QUESTIONS)
                    random.ifEmpty {
                        quizRepository.getQuestionsForDocument(documentId)
                            .first()
                            .shuffled()
                            .take(MAX_QUESTIONS)
                    }
                } else {
                    quizRepository.getAllQuestions()
                        .first()
                        .shuffled()
                        .take(MAX_QUESTIONS)
                }

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        questions = questions,
                        currentIndex = 0,
                        selectedAnswer = null,
                        isAnswerRevealed = false,
                        score = 0,
                        timerSeconds = QUESTION_TIME_SECONDS,
                        timerProgress = 1f,
                        sessionComplete = false,
                        sessionStartTime = System.currentTimeMillis()
                    )
                }

                if (questions.isNotEmpty()) startTimer()
            } catch (e: Exception) {
                _uiState.update { it.copy(isLoading = false, error = e.message) }
            }
        }
    }

    fun selectAnswer(answer: String) {
        if (_uiState.value.isAnswerRevealed) return

        timerJob?.cancel()
        val isCorrect = _uiState.value.currentQuestion?.isCorrect(answer) == true

        _uiState.update {
            it.copy(
                selectedAnswer = answer,
                isAnswerRevealed = true,
                score = if (isCorrect) it.score + 1 else it.score,
                timerProgress = 0f
            )
        }

        // Update quiz question statistics
        viewModelScope.launch {
            val question = _uiState.value.currentQuestion ?: return@launch
            quizRepository.update(
                question.withUpdatedStats(
                    timesAnswered = question.timesAnswered + 1,
                    timesCorrect = question.timesCorrect + if (isCorrect) 1 else 0
                )
            )
        }
    }

    fun nextQuestion() {
        val state = _uiState.value
        val nextIndex = state.currentIndex + 1
        val isComplete = nextIndex >= state.questions.size

        _uiState.update {
            it.copy(
                currentIndex = nextIndex,
                selectedAnswer = null,
                isAnswerRevealed = false,
                timerSeconds = QUESTION_TIME_SECONDS,
                timerProgress = 1f,
                sessionComplete = isComplete
            )
        }

        if (!isComplete) {
            startTimer()
        } else {
            viewModelScope.launch { saveSession(state) }
        }
    }

    private fun startTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            var remaining = QUESTION_TIME_SECONDS
            while (remaining > 0) {
                delay(1000)
                remaining--
                _uiState.update {
                    it.copy(
                        timerSeconds = remaining,
                        timerProgress = remaining.toFloat() / QUESTION_TIME_SECONDS
                    )
                }
            }
            // Time's up — auto-reveal (no answer selected)
            if (!_uiState.value.isAnswerRevealed) {
                _uiState.update { it.copy(isAnswerRevealed = true, timerProgress = 0f) }
            }
        }
    }

    private suspend fun saveSession(state: QuizUiState) {
        studySessionRepository.insert(
            StudySession(
                startTime = state.sessionStartTime,
                endTime = System.currentTimeMillis(),
                cardsStudied = state.questions.size,
                correctAnswers = state.score,
                sessionType = SessionType.QUIZ
            )
        )
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}

/** Helper to create a copy of QuizQuestion with updated stats fields only. */
private fun QuizQuestion.withUpdatedStats(
    timesAnswered: Int,
    timesCorrect: Int
) = QuizQuestion(
    id = id,
    question = question,
    optionA = optionA,
    optionB = optionB,
    optionC = optionC,
    optionD = optionD,
    correctAnswer = correctAnswer,
    explanation = explanation,
    documentId = documentId,
    topic = topic,
    timesAnswered = timesAnswered,
    timesCorrect = timesCorrect
)
