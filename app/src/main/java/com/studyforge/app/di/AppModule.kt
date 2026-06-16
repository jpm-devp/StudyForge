package com.studyforge.app.di

import android.content.Context
import androidx.room.Room
import com.studyforge.app.data.local.StudyForgeDatabase
import com.studyforge.app.data.local.dao.DocumentDao
import com.studyforge.app.data.local.dao.FlashcardDao
import com.studyforge.app.data.local.dao.QuizDao
import com.studyforge.app.data.local.dao.StudySessionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideStudyForgeDatabase(
        @ApplicationContext context: Context
    ): StudyForgeDatabase =
        Room.databaseBuilder(
            context,
            StudyForgeDatabase::class.java,
            StudyForgeDatabase.DATABASE_NAME
        )
            .fallbackToDestructiveMigration() // For development; replace with proper migrations in production
            .build()

    @Provides
    @Singleton
    fun provideFlashcardDao(database: StudyForgeDatabase): FlashcardDao =
        database.flashcardDao()

    @Provides
    @Singleton
    fun provideQuizDao(database: StudyForgeDatabase): QuizDao =
        database.quizDao()

    @Provides
    @Singleton
    fun provideDocumentDao(database: StudyForgeDatabase): DocumentDao =
        database.documentDao()

    @Provides
    @Singleton
    fun provideStudySessionDao(database: StudyForgeDatabase): StudySessionDao =
        database.studySessionDao()

    @Provides
    @Singleton
    fun provideContext(
        @ApplicationContext context: Context
    ): Context = context
}
