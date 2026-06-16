package com.studyforge.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.studyforge.app.data.local.dao.DocumentDao
import com.studyforge.app.data.local.dao.FlashcardDao
import com.studyforge.app.data.local.dao.QuizDao
import com.studyforge.app.data.local.dao.StudySessionDao
import com.studyforge.app.data.local.entity.DocumentEntity
import com.studyforge.app.data.local.entity.FlashcardEntity
import com.studyforge.app.data.local.entity.QuizQuestionEntity
import com.studyforge.app.data.local.entity.StudySessionEntity

@Database(
    entities = [
        FlashcardEntity::class,
        QuizQuestionEntity::class,
        DocumentEntity::class,
        StudySessionEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class StudyForgeDatabase : RoomDatabase() {
    abstract fun flashcardDao(): FlashcardDao
    abstract fun quizDao(): QuizDao
    abstract fun documentDao(): DocumentDao
    abstract fun studySessionDao(): StudySessionDao

    companion object {
        const val DATABASE_NAME = "studyforge_db"
    }
}
