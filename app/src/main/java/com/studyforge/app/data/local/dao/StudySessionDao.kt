package com.studyforge.app.data.local.dao

import androidx.room.*
import com.studyforge.app.data.local.entity.StudySessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StudySessionDao {

    @Query("SELECT * FROM study_sessions ORDER BY startTime DESC")
    fun getAll(): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE startTime >= :from ORDER BY startTime ASC")
    fun getSessionsSince(from: Long): Flow<List<StudySessionEntity>>

    @Query("SELECT * FROM study_sessions WHERE startTime >= :from AND startTime < :to ORDER BY startTime ASC")
    suspend fun getSessionsInRange(from: Long, to: Long): List<StudySessionEntity>

    @Query("SELECT SUM(cardsStudied) FROM study_sessions WHERE startTime >= :from")
    suspend fun totalCardsStudiedSince(from: Long): Int?

    @Query("SELECT SUM(correctAnswers) FROM study_sessions WHERE startTime >= :from")
    suspend fun totalCorrectSince(from: Long): Int?

    @Query("SELECT COUNT(*) FROM study_sessions")
    suspend fun totalSessionCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(session: StudySessionEntity): Long

    @Delete
    suspend fun delete(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions WHERE startTime < :before")
    suspend fun deleteOlderThan(before: Long)
}
