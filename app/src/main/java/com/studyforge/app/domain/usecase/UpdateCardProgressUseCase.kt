package com.studyforge.app.domain.usecase

import com.studyforge.app.data.repository.FlashcardRepository
import com.studyforge.app.domain.model.Flashcard
import javax.inject.Inject
import kotlin.math.pow

/**
 * SM-2 inspired spaced-repetition scheduling algorithm.
 *
 * Response grades:
 *  - AGAIN: Card failed — reschedule for 10 minutes from now
 *  - HARD:  Card was difficult — reschedule for 1 day from now
 *  - EASY:  Card was easy — reschedule for 2^reviewCount days from now (min 1 day)
 *
 * Difficulty levels: 0=new, 1=easy, 2=medium, 3=hard
 */
class UpdateCardProgressUseCase @Inject constructor(
    private val flashcardRepository: FlashcardRepository
) {

    enum class Grade { AGAIN, HARD, EASY }

    suspend operator fun invoke(flashcard: Flashcard, grade: Grade): Flashcard {
        val now = System.currentTimeMillis()
        val newReviewCount = flashcard.reviewCount + 1
        val newCorrectCount = if (grade == Grade.EASY) flashcard.correctCount + 1
                              else flashcard.correctCount

        // SM-2 variant interval calculation
        val nextReviewDate: Long
        val newDifficulty: Int

        when (grade) {
            Grade.AGAIN -> {
                // Failed: show again in 10 minutes, reset difficulty to hard
                nextReviewDate = now + TEN_MINUTES_MS
                newDifficulty = DIFFICULTY_HARD
            }

            Grade.HARD -> {
                // Struggled: show in 1 day, bump difficulty
                nextReviewDate = now + ONE_DAY_MS
                newDifficulty = DIFFICULTY_MEDIUM
            }

            Grade.EASY -> {
                // Correct: use exponential interval — 2^reviewCount days, min 1 day
                // e.g. review 0: 1 day, review 1: 2 days, review 2: 4 days, review 3: 8 days...
                val intervalDays = (2.0.pow(flashcard.reviewCount.toDouble())).toLong()
                    .coerceAtLeast(1L)
                    .coerceAtMost(MAX_INTERVAL_DAYS)
                nextReviewDate = now + (intervalDays * ONE_DAY_MS)
                newDifficulty = DIFFICULTY_EASY
            }
        }

        val updated = flashcard.copy(
            reviewCount = newReviewCount,
            correctCount = newCorrectCount,
            nextReviewDate = nextReviewDate,
            difficulty = newDifficulty
        )

        flashcardRepository.update(updated)
        return updated
    }

    companion object {
        private const val TEN_MINUTES_MS = 10 * 60 * 1000L
        private const val ONE_DAY_MS = 24 * 60 * 60 * 1000L
        private const val MAX_INTERVAL_DAYS = 365L

        const val DIFFICULTY_NEW = 0
        const val DIFFICULTY_EASY = 1
        const val DIFFICULTY_MEDIUM = 2
        const val DIFFICULTY_HARD = 3
    }
}
