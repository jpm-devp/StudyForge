package com.studyforge.app.domain.model

/**
 * Domain model representing a flashcard in the spaced-repetition system.
 * Difficulty levels: 0=new, 1=easy, 2=medium, 3=hard
 */
data class Flashcard(
    val id: Long = 0,
    val question: String,
    val answer: String,
    val explanation: String = "",
    val documentId: Long,
    val difficulty: Int = 0,
    val nextReviewDate: Long = System.currentTimeMillis(),
    val reviewCount: Int = 0,
    val correctCount: Int = 0
) {
    val accuracyPercent: Int
        get() = if (reviewCount == 0) 0 else (correctCount * 100 / reviewCount)

    val isDue: Boolean
        get() = nextReviewDate <= System.currentTimeMillis()
}
