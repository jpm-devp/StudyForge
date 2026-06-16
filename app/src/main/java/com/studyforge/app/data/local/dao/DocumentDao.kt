package com.studyforge.app.data.local.dao

import androidx.room.*
import com.studyforge.app.data.local.entity.DocumentEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DocumentDao {

    @Query("SELECT * FROM documents ORDER BY importedAt DESC")
    fun getAll(): Flow<List<DocumentEntity>>

    @Query("SELECT * FROM documents WHERE id = :id")
    suspend fun getById(id: Long): DocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(document: DocumentEntity): Long

    @Update
    suspend fun update(document: DocumentEntity)

    @Delete
    suspend fun delete(document: DocumentEntity)

    @Query("DELETE FROM documents WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE documents SET flashcardCount = :count WHERE id = :id")
    suspend fun updateFlashcardCount(id: Long, count: Int)

    @Query("UPDATE documents SET quizQuestionCount = :count WHERE id = :id")
    suspend fun updateQuizQuestionCount(id: Long, count: Int)

    @Query("UPDATE documents SET lastStudied = :timestamp WHERE id = :id")
    suspend fun updateLastStudied(id: Long, timestamp: Long)
}
