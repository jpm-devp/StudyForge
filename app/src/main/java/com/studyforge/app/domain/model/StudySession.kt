package com.studyforge.app.domain.model

/**
 * Domain model for a completed study session.
 */
data class StudySession(
    val id: Long = 0,
    val startTime: Long,
    val endTime: Long,
    val cardsStudied: Int,
    val correctAnswers: Int,
    val sessionType: SessionType
) {
    val durationMinutes: Int
        get() = ((endTime - startTime) / 60_000).toInt().coerceAtLeast(0)

    val accuracyPercent: Int
        get() = if (cardsStudied == 0) 0 else (correctAnswers * 100 / cardsStudied)
}

enum class SessionType {
    FLASHCARD,
    QUIZ,
    EXAM
}
