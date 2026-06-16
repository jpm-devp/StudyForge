package com.studyforge.app.domain.usecase

import com.studyforge.app.data.repository.FlashcardRepository
import com.studyforge.app.domain.model.Flashcard
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetFlashcardsUseCase @Inject constructor(
    private val flashcardRepository: FlashcardRepository
) {
    /** Returns all due flashcards across all documents, ordered by nextReviewDate. */
    fun getDueCards(): Flow<List<Flashcard>> = flashcardRepository.getDueCards()

    /** Returns all flashcards for a specific document. */
    fun getForDocument(documentId: Long): Flow<List<Flashcard>> =
        flashcardRepository.getFlashcardsForDocument(documentId)

    /** Returns due flashcards for a specific document. */
    fun getDueForDocument(documentId: Long): Flow<List<Flashcard>> =
        flashcardRepository.getDueCardsForDocument(documentId)

    /** Returns all flashcards. */
    fun getAll(): Flow<List<Flashcard>> = flashcardRepository.getAllFlashcards()
}
