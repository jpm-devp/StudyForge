package com.studyforge.app.data.repository

import com.studyforge.app.data.local.dao.FlashcardDao
import com.studyforge.app.data.local.entity.toEntity
import com.studyforge.app.data.local.entity.toDomain
import com.studyforge.app.domain.model.Flashcard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FlashcardRepository @Inject constructor(
    private val flashcardDao: FlashcardDao
) {
    fun getAllFlashcards(): Flow<List<Flashcard>> =
        flashcardDao.getAll().map { list -> list.map { it.toDomain() } }

    fun getFlashcardsForDocument(documentId: Long): Flow<List<Flashcard>> =
        flashcardDao.getByDocument(documentId).map { list -> list.map { it.toDomain() } }

    fun getDueCards(): Flow<List<Flashcard>> =
        flashcardDao.getDueCards().map { list -> list.map { it.toDomain() } }

    fun getDueCardsForDocument(documentId: Long): Flow<List<Flashcard>> =
        flashcardDao.getDueCardsByDocument(documentId).map { list -> list.map { it.toDomain() } }

    suspend fun countDue(): Int = flashcardDao.countDue()

    suspend fun insert(flashcard: Flashcard): Long =
        flashcardDao.insert(flashcard.toEntity())

    suspend fun insertAll(flashcards: List<Flashcard>) =
        flashcardDao.insertAll(flashcards.map { it.toEntity() })

    suspend fun update(flashcard: Flashcard) =
        flashcardDao.update(flashcard.toEntity())

    suspend fun delete(flashcard: Flashcard) =
        flashcardDao.delete(flashcard.toEntity())

    suspend fun deleteByDocument(documentId: Long) =
        flashcardDao.deleteByDocument(documentId)
}
