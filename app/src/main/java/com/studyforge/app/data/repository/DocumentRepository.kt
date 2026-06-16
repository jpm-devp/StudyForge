package com.studyforge.app.data.repository

import com.studyforge.app.data.local.dao.DocumentDao
import com.studyforge.app.data.local.entity.toDomain
import com.studyforge.app.data.local.entity.toEntity
import com.studyforge.app.domain.model.Document
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DocumentRepository @Inject constructor(
    private val documentDao: DocumentDao
) {
    fun getAllDocuments(): Flow<List<Document>> =
        documentDao.getAll().map { list -> list.map { it.toDomain() } }

    suspend fun getDocumentById(id: Long): Document? =
        documentDao.getById(id)?.toDomain()

    suspend fun insert(document: Document): Long =
        documentDao.insert(document.toEntity())

    suspend fun update(document: Document) =
        documentDao.update(document.toEntity())

    suspend fun delete(document: Document) =
        documentDao.delete(document.toEntity())

    suspend fun deleteById(id: Long) =
        documentDao.deleteById(id)

    suspend fun updateFlashcardCount(id: Long, count: Int) =
        documentDao.updateFlashcardCount(id, count)

    suspend fun updateQuizQuestionCount(id: Long, count: Int) =
        documentDao.updateQuizQuestionCount(id, count)

    suspend fun updateLastStudied(id: Long) =
        documentDao.updateLastStudied(id, System.currentTimeMillis())
}
