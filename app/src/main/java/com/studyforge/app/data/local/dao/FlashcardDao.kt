package com.studyforge.app.data.local.dao

import androidx.room.*
import com.studyforge.app.data.local.entity.FlashcardEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {

    @Query("SELECT * FROM flashcards ORDER BY nextReviewDate ASC")
    fun getAll(): Flow<List<FlashcardEntity>>

    @Query("SELECT * FROM flashcards WHERE documentId = :documentId ORDER BY nextReviewDate ASC")
    fun getByDocument(documentId: Long): Flow<List<FlashcardEntity>>

    /**
     * Returns cards that are due for review (nextReviewDate is in the past or now).
     */
    @Query("SELECT * FROM flashcards WHERE nextReviewDate <= :now ORDER BY nextReviewDate ASC")
    fun getDueCards(now: Long = System.currentTimeMillis()): Flow<List<FlashcardEntity>>

    /**
     * Returns due cards for a specific document.
     */
    @Query(
        "SELECT * FROM flashcards WHERE documentId = :documentId AND nextReviewDate <= :now " +
            "ORDER BY nextReviewDate ASC"
    )
    fun getDueCardsByDocument(
        documentId: Long,
        now: Long = System.currentTimeMillis()
    ): Flow<List<FlashcardEntity>>

    @Query("SELECT COUNT(*) FROM flashcards WHERE documentId = :documentId")
    suspend fun countByDocument(documentId: Long): Int

    @Query("SELECT COUNT(*) FROM flashcards WHERE nextReviewDate <= :now")
    suspend fun countDue(now: Long = System.currentTimeMillis()): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(flashcard: FlashcardEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(flashcards: List<FlashcardEntity>)

    @Update
    suspend fun update(flashcard: FlashcardEntity)

    @Delete
    suspend fun delete(flashcard: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: Long)
}
