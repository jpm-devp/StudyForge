package com.studyforge.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.studyforge.app.domain.model.Flashcard

@Entity(
    tableName = "flashcards",
    foreignKeys = [
        ForeignKey(
            entity = DocumentEntity::class,
            parentColumns = ["id"],
            childColumns = ["documentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("documentId")]
)
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val question: String,
    val answer: String,
    val explanation: String = "",
    val documentId: Long,
    /** 0=new, 1=easy, 2=medium, 3=hard */
    val difficulty: Int = 0,
    /** Unix timestamp (ms) when this card is next due for review */
    val nextReviewDate: Long = System.currentTimeMillis(),
    val reviewCount: Int = 0,
    val correctCount: Int = 0
)

fun FlashcardEntity.toDomain() = Flashcard(
    id = id,
    question = question,
    answer = answer,
    explanation = explanation,
    documentId = documentId,
    difficulty = difficulty,
    nextReviewDate = nextReviewDate,
    reviewCount = reviewCount,
    correctCount = correctCount
)

fun Flashcard.toEntity() = FlashcardEntity(
    id = id,
    question = question,
    answer = answer,
    explanation = explanation,
    documentId = documentId,
    difficulty = difficulty,
    nextReviewDate = nextReviewDate,
    reviewCount = reviewCount,
    correctCount = correctCount
)
