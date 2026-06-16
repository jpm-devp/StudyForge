package com.studyforge.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.studyforge.app.domain.model.QuizQuestion

@Entity(
    tableName = "quiz_questions",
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
data class QuizQuestionEntity(
    @PrimaryKey(autoGenerate = true)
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
)

fun QuizQuestionEntity.toDomain() = QuizQuestion(
    id = id,
    question = question,
    optionA = optionA,
    optionB = optionB,
    optionC = optionC,
    optionD = optionD,
    correctAnswer = correctAnswer,
    explanation = explanation,
    documentId = documentId,
    topic = topic,
    timesAnswered = timesAnswered,
    timesCorrect = timesCorrect
)

fun QuizQuestion.toEntity() = QuizQuestionEntity(
    id = id,
    question = question,
    optionA = optionA,
    optionB = optionB,
    optionC = optionC,
    optionD = optionD,
    correctAnswer = correctAnswer,
    explanation = explanation,
    documentId = documentId,
    topic = topic,
    timesAnswered = timesAnswered,
    timesCorrect = timesCorrect
)
