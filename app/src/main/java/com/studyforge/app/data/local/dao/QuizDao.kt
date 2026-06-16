package com.studyforge.app.data.local.dao

import androidx.room.*
import com.studyforge.app.data.local.entity.QuizQuestionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizDao {

    @Query("SELECT * FROM quiz_questions ORDER BY id ASC")
    fun getAll(): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE documentId = :documentId ORDER BY id ASC")
    fun getByDocument(documentId: Long): Flow<List<QuizQuestionEntity>>

    @Query("SELECT * FROM quiz_questions WHERE topic = :topic ORDER BY id ASC")
    fun getByTopic(topic: String): Flow<List<QuizQuestionEntity>>

    @Query("SELECT COUNT(*) FROM quiz_questions WHERE documentId = :documentId")
    suspend fun countByDocument(documentId: Long): Int

    /**
     * Returns a random subset of questions from a document for an exam/quiz session.
     */
    @Query(
        "SELECT * FROM quiz_questions WHERE documentId = :documentId " +
            "ORDER BY RANDOM() LIMIT :limit"
    )
    suspend fun getRandomByDocument(documentId: Long, limit: Int): List<QuizQuestionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(question: QuizQuestionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(questions: List<QuizQuestionEntity>)

    @Update
    suspend fun update(question: QuizQuestionEntity)

    @Delete
    suspend fun delete(question: QuizQuestionEntity)

    @Query("DELETE FROM quiz_questions WHERE documentId = :documentId")
    suspend fun deleteByDocument(documentId: Long)
}
