package com.studyforge.app.domain.model

/**
 * Domain model for a multiple-choice quiz question.
 */
data class QuizQuestion(
    val id: Long = 0,
    val question: String,
    val optionA: String,
    val optionB: String,
    val optionC: String,
    val optionD: String,
    /** The correct answer letter: "A", "B", "C", or "D" */
    val correctAnswer: String,
    val explanation: String = "",
    val documentId: Long,
    val topic: String = "",
    val timesAnswered: Int = 0,
    val timesCorrect: Int = 0
) {
    val accuracyPercent: Int
        get() = if (timesAnswered == 0) 0 else (timesCorrect * 100 / timesAnswered)

    fun isCorrect(chosen: String): Boolean = chosen.uppercase() == correctAnswer.uppercase()
}
