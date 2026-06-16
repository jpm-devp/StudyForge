package com.studyforge.app.domain.usecase

import com.studyforge.app.data.repository.FlashcardRepository
import com.studyforge.app.data.repository.StudySessionRepository
import com.studyforge.app.domain.model.StudySession
import kotlinx.coroutines.flow.first
import java.util.Calendar
import javax.inject.Inject

data class StudyStats(
    val streak: Int,
    val totalCardsStudiedToday: Int,
    val totalCardsStudiedThisWeek: Int,
    val accuracyThisWeek: Int,
    val dueCardsCount: Int,
    val weeklyActivity: List<DayActivity>,
    val xpTotal: Int
)

data class DayActivity(
    val dayLabel: String,   // e.g. "Mon", "Tue"
    val cardsStudied: Int
)

class GetStudyStatsUseCase @Inject constructor(
    private val studySessionRepository: StudySessionRepository,
    private val flashcardRepository: FlashcardRepository
) {
    suspend operator fun invoke(): StudyStats {
        val streak = studySessionRepository.calculateStreak()
        val cardsToday = studySessionRepository.totalCardsStudiedToday()
        val cardsWeek = studySessionRepository.totalCardsStudiedThisWeek()
        val correctWeek = studySessionRepository.totalCorrectThisWeek()
        val accuracyWeek = if (cardsWeek == 0) 0 else (correctWeek * 100 / cardsWeek)
        val dueCount = flashcardRepository.countDue()

        val weeklyActivity = buildWeeklyActivity()

        // XP formula: 10 XP per card studied, streak bonus
        val xp = cardsWeek * 10 + streak * 5

        return StudyStats(
            streak = streak,
            totalCardsStudiedToday = cardsToday,
            totalCardsStudiedThisWeek = cardsWeek,
            accuracyThisWeek = accuracyWeek,
            dueCardsCount = dueCount,
            weeklyActivity = weeklyActivity,
            xpTotal = xp
        )
    }

    /**
     * Builds a list of DayActivity for the last 7 days (Sun-Sat or Mon-Sun depending on locale).
     */
    private suspend fun buildWeeklyActivity(): List<DayActivity> {
        val days = mutableListOf<DayActivity>()
        val dayLabels = listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
        val calendar = Calendar.getInstance()

        for (i in 6 downTo 0) {
            val cal = calendar.clone() as Calendar
            cal.add(Calendar.DAY_OF_YEAR, -i)
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val dayStart = cal.timeInMillis
            cal.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = cal.timeInMillis

            val sessions = studySessionRepository.getSessionsInRange(dayStart, dayEnd)
            val cardsStudied = sessions.sumOf { it.cardsStudied }

            val dayOfWeek = Calendar.getInstance().also { it.timeInMillis = dayStart }
                .get(Calendar.DAY_OF_WEEK) - 1
            days.add(DayActivity(dayLabels[dayOfWeek], cardsStudied))
        }

        return days
    }
}
