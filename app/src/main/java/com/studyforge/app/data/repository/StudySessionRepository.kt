package com.studyforge.app.data.repository

import com.studyforge.app.data.local.dao.StudySessionDao
import com.studyforge.app.data.local.entity.toDomain
import com.studyforge.app.data.local.entity.toEntity
import com.studyforge.app.domain.model.StudySession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class StudySessionRepository @Inject constructor(
    private val studySessionDao: StudySessionDao
) {
    fun getAllSessions(): Flow<List<StudySession>> =
        studySessionDao.getAll().map { list -> list.map { it.toDomain() } }

    fun getSessionsSince(from: Long): Flow<List<StudySession>> =
        studySessionDao.getSessionsSince(from).map { list -> list.map { it.toDomain() } }

    suspend fun getSessionsInRange(from: Long, to: Long): List<StudySession> =
        studySessionDao.getSessionsInRange(from, to).map { it.toDomain() }

    suspend fun totalCardsStudiedToday(): Int {
        val startOfDay = getStartOfDay()
        return studySessionDao.totalCardsStudiedSince(startOfDay) ?: 0
    }

    suspend fun totalCardsStudiedThisWeek(): Int {
        val startOfWeek = getStartOfWeek()
        return studySessionDao.totalCardsStudiedSince(startOfWeek) ?: 0
    }

    suspend fun totalCorrectThisWeek(): Int {
        val startOfWeek = getStartOfWeek()
        return studySessionDao.totalCorrectSince(startOfWeek) ?: 0
    }

    suspend fun insert(session: StudySession): Long =
        studySessionDao.insert(session.toEntity())

    /**
     * Calculates consecutive day streak: counts backwards from today, checking
     * if at least one session exists on each calendar day.
     */
    suspend fun calculateStreak(): Int {
        var streak = 0
        val calendar = Calendar.getInstance()
        // Start from yesterday (today might still be in progress)
        calendar.add(Calendar.DAY_OF_YEAR, -1)

        // Check the last 365 days at most
        repeat(365) {
            val dayStart = getStartOfDay(calendar)
            calendar.add(Calendar.DAY_OF_YEAR, 1)
            val dayEnd = calendar.timeInMillis

            val sessions = studySessionDao.getSessionsInRange(dayStart, dayEnd)
            if (sessions.isNotEmpty()) {
                streak++
                // Move back again for next iteration
                calendar.add(Calendar.DAY_OF_YEAR, -2)
            } else {
                return streak
            }
        }
        return streak
    }

    private fun getStartOfDay(calendar: Calendar = Calendar.getInstance()): Long {
        val cal = calendar.clone() as Calendar
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun getStartOfWeek(): Long {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }
}
