package com.kanedasec.flashcards.domain

import com.kanedasec.flashcards.data.ReviewStateEntity
import kotlin.math.roundToInt

enum class ReviewRating { AGAIN, HARD, GOOD, EASY }

object Scheduler {
    private const val MIN_EASE = 1.3

    fun apply(state: ReviewStateEntity, rating: ReviewRating, nowEpochMs: Long): ReviewStateEntity {
        var ease = state.easeFactor
        var interval = state.intervalDays
        var reps = state.repetitions
        var lapses = state.lapses

        when (rating) {
            ReviewRating.AGAIN -> {
                ease = (ease - 0.2).coerceAtLeast(MIN_EASE)
                interval = 1
                reps = 0
                lapses += 1
            }
            ReviewRating.HARD -> {
                ease = (ease - 0.15).coerceAtLeast(MIN_EASE)
                interval = nextInterval(interval, reps, ease, 0.85)
                reps += 1
            }
            ReviewRating.GOOD -> {
                interval = nextInterval(interval, reps, ease, 1.0)
                reps += 1
            }
            ReviewRating.EASY -> {
                ease += 0.15
                interval = nextInterval(interval, reps, ease, 1.3)
                reps += 1
            }
        }

        val dueAt = nowEpochMs + interval * 24L * 60L * 60L * 1000L
        return state.copy(
            dueAtEpochMs = dueAt,
            intervalDays = interval,
            easeFactor = ease,
            repetitions = reps,
            lapses = lapses,
            lastReviewedAtEpochMs = nowEpochMs,
        )
    }

    private fun nextInterval(current: Int, reps: Int, ease: Double, multiplier: Double): Int {
        if (reps <= 0) return 1
        if (reps == 1) return 3
        return (current * ease * multiplier).roundToInt().coerceAtLeast(1)
    }
}
