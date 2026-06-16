package com.studyforge.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.studyforge.app.domain.model.Document

@Entity(tableName = "documents")
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val filePath: String,
    val importedAt: Long = System.currentTimeMillis(),
    val lastStudied: Long? = null,
    val flashcardCount: Int = 0,
    val quizQuestionCount: Int = 0,
    val pageCount: Int = 0
)

fun DocumentEntity.toDomain() = Document(
    id = id,
    name = name,
    filePath = filePath,
    importedAt = importedAt,
    lastStudied = lastStudied,
    flashcardCount = flashcardCount,
    quizQuestionCount = quizQuestionCount,
    pageCount = pageCount
)

fun Document.toEntity() = DocumentEntity(
    id = id,
    name = name,
    filePath = filePath,
    importedAt = importedAt,
    lastStudied = lastStudied,
    flashcardCount = flashcardCount,
    quizQuestionCount = quizQuestionCount,
    pageCount = pageCount
)
