package com.studyforge.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.studyforge.app.domain.model.SessionType
import com.studyforge.app.domain.model.StudySession

@Entity(tableName = "study_sessions")
data class StudySessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val cardsStudied: Int,
    val correctAnswers: Int,
    /** Stored as string name of SessionType enum: FLASHCARD, QUIZ, EXAM */
    val sessionType: String
)

fun StudySessionEntity.toDomain() = StudySession(
    id = id,
    startTime = startTime,
    endTime = endTime,
    cardsStudied = cardsStudied,
    correctAnswers = correctAnswers,
    sessionType = SessionType.valueOf(sessionType)
)

fun StudySession.toEntity() = StudySessionEntity(
    id = id,
    startTime = startTime,
    endTime = endTime,
    cardsStudied = cardsStudied,
    correctAnswers = correctAnswers,
    sessionType = sessionType.name
)
