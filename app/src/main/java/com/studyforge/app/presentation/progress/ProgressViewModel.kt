package com.studyforge.app.presentation.progress

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.studyforge.app.data.repository.DocumentRepository
import com.studyforge.app.data.repository.StudySessionRepository
import com.studyforge.app.domain.model.Document
import com.studyforge.app.domain.model.StudySession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Date
import javax.inject.Inject

data class DayActivity(
    val dayLabel: String,   // "Mon", "Tue", etc.
    val date: Long,
    val cardsStudied: Int,
    val accuracyPercent: Int,
    val hadSession: Boolean
)

data class DocumentProgress(
    val document: Document,
    val totalCards: Int,
    val masteredCards: Int   // cards with correctCount >= 3
) {
    val masteryPercent: Int get() = if (totalCards == 0) 0 else (masteredCards * 100 / totalCards)
}

data class ProgressUiState(
    val isLoading: Boolean = true,
    val totalCardsStudied: Int = 0,
    val overallAccuracy: Int = 0,
    val totalStudyMinutes: Int = 0,
    val currentStreak: Int = 0,
    val weeklyActivity: List<DayActivity> = emptyList(),
    val documentProgress: List<DocumentProgress> = emptyList(),
    val recentSessions: List<StudySession> = emptyList()
)

@HiltViewModel
class ProgressViewModel @Inject constructor(
    private val studySessionRepository: StudySessionRepository,
    private val documentRepository: DocumentRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProgressUiState())
    val uiState: StateFlow<ProgressUiState> = _uiState.asStateFlow()

    init {
        loadProgress()
    }

    private fun loadProgress() {
        viewModelScope.launch {
            val sessions = studySessionRepository.getAllSessions().first()
            val documents = documentRepository.getAllDocuments().first()

            val totalCards = sessions.sumOf { it.cardsStudied }
            val totalCorrect = sessions.sumOf { it.correctAnswers }
            val accuracy = if (totalCards == 0) 0 else (totalCorrect * 100 / totalCards)
            val totalMinutes = sessions.sumOf { it.durationMinutes }

            val weekly = buildWeeklyActivity(sessions)
            val streak = calculateStreak(sessions)

            _uiState.update {
                it.copy(
                    isLoading = false,
                    totalCardsStudied = totalCards,
                    overallAccuracy = accuracy,
                    totalStudyMinutes = totalMinutes,
                    currentStreak = streak,
                    weeklyActivity = weekly,
                    documentProgress = documents.map { doc ->
                        DocumentProgress(
                            document = doc,
                            totalCards = doc.flashcardCount + doc.quizQuestionCount,
                            masteredCards = ((doc.flashcardCount + doc.quizQuestionCount) *
                                    accuracy / 100)  // approximation
                        )
                    },
                    recentSessions = sessions.sortedByDescending { s -> s.startTime }.take(10)
                )
            }
        }
    }

    private fun buildWeeklyActivity(sessions: List<StudySession>): List<DayActivity> {
        val cal = Calendar.getInstance()
        val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        return (6 downTo 0).map { daysAgo ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
            val dayStart = cal.apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + 86_400_000L

            val daySessions = sessions.filter { it.startTime in dayStart until dayEnd }
            val cards = daySessions.sumOf { it.cardsStudied }
            val correct = daySessions.sumOf { it.correctAnswers }
            val acc = if (cards == 0) 0 else (correct * 100 / cards)

            DayActivity(
                dayLabel = dayLabels[cal.get(Calendar.DAY_OF_WEEK) - 1],
                date = dayStart,
                cardsStudied = cards,
                accuracyPercent = acc,
                hadSession = daySessions.isNotEmpty()
            )
        }
    }

    private fun calculateStreak(sessions: List<StudySession>): Int {
        if (sessions.isEmpty()) return 0
        val cal = Calendar.getInstance()
        var streak = 0
        var checkDay = System.currentTimeMillis()

        while (true) {
            cal.timeInMillis = checkDay
            val dayStart = cal.apply {
                set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            val dayEnd = dayStart + 86_400_000L
            if (sessions.any { it.startTime in dayStart until dayEnd }) {
                streak++
                checkDay -= 86_400_000L
            } else break
        }
        return streak
    }
}
