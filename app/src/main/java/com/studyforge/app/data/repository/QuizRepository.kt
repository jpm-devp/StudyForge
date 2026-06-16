package com.studyforge.app.data.repository

import com.studyforge.app.data.local.dao.QuizDao
import com.studyforge.app.data.local.entity.toDomain
import com.studyforge.app.data.local.entity.toEntity
import com.studyforge.app.domain.model.QuizQuestion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuizRepository @Inject constructor(
    private val quizDao: QuizDao
) {
    fun getAllQuestions(): Flow<List<QuizQuestion>> =
        quizDao.getAll().map { list -> list.map { it.toDomain() } }

    fun getQuestionsForDocument(documentId: Long): Flow<List<QuizQuestion>> =
        quizDao.getByDocument(documentId).map { list -> list.map { it.toDomain() } }

    fun getQuestionsByTopic(topic: String): Flow<List<QuizQuestion>> =
        quizDao.getByTopic(topic).map { list -> list.map { it.toDomain() } }

    suspend fun getRandomQuestionsForDocument(documentId: Long, limit: Int): List<QuizQuestion> =
        quizDao.getRandomByDocument(documentId, limit).map { it.toDomain() }

    suspend fun insert(question: QuizQuestion): Long =
        quizDao.insert(question.toEntity())

    suspend fun insertAll(questions: List<QuizQuestion>) =
        quizDao.insertAll(questions.map { it.toEntity() })

    suspend fun update(question: QuizQuestion) =
        quizDao.update(question.toEntity())

    suspend fun delete(question: QuizQuestion) =
        quizDao.delete(question.toEntity())

    suspend fun deleteByDocument(documentId: Long) =
        quizDao.deleteByDocument(documentId)
}
