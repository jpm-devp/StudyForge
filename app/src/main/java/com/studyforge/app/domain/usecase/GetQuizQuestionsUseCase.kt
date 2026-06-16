package com.studyforge.app.domain.usecase

import com.studyforge.app.data.repository.QuizRepository
import com.studyforge.app.domain.model.QuizQuestion
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetQuizQuestionsUseCase @Inject constructor(
    private val quizRepository: QuizRepository
) {
    /** Returns all quiz questions as a Flow. */
    fun getAll(): Flow<List<QuizQuestion>> = quizRepository.getAllQuestions()

    /** Returns quiz questions for a specific document as a Flow. */
    fun getForDocument(documentId: Long): Flow<List<QuizQuestion>> =
        quizRepository.getQuestionsForDocument(documentId)

    /** Returns a random subset of questions from a document (used for exam/quiz sessions). */
    suspend fun getRandomForDocument(documentId: Long, limit: Int = 10): List<QuizQuestion> =
        quizRepository.getRandomQuestionsForDocument(documentId, limit)
}
