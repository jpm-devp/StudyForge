package com.studyforge.app.domain.model

/**
 * Domain model for an imported study document (PDF).
 */
data class Document(
    val id: Long = 0,
    val name: String,
    val filePath: String,
    val importedAt: Long = System.currentTimeMillis(),
    val lastStudied: Long? = null,
    val flashcardCount: Int = 0,
    val quizQuestionCount: Int = 0,
    val pageCount: Int = 0
)
