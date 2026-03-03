package com.kanedasec.flashcards.data

import android.content.Context
import com.kanedasec.flashcards.domain.ReviewRating
import com.kanedasec.flashcards.domain.ReviewMode
import com.kanedasec.flashcards.domain.Scheduler
import kotlin.math.roundToInt
import kotlin.random.Random
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

class FlashcardRepository(
    private val db: AppDatabase,
    private val json: Json = Json { ignoreUnknownKeys = true }
) {
    private val flashcards = db.flashcardDao()
    private val review = db.reviewStateDao()

    suspend fun importFromAssetsIfEmpty(context: Context, assetName: String = "flashcards.json") {
        withContext(Dispatchers.IO) {
            if (flashcards.count() > 0 && review.count() > 0) return@withContext
            val raw = context.assets.open(assetName).bufferedReader().use { it.readText() }
            val parsed = json.decodeFromString(ListSerializer(FlashcardDto.serializer()), raw)
            val entities = parsed.map { it.toEntity() }
            flashcards.upsertAll(entities)
            val now = System.currentTimeMillis()
            review.upsertAll(
                entities.map {
                    ReviewStateEntity(
                        cardId = it.id,
                        dueAtEpochMs = now,
                        intervalDays = 0,
                        easeFactor = 2.5,
                        repetitions = 0,
                        lapses = 0,
                        lastReviewedAtEpochMs = null,
                        masteryScore = 0.0,
                        totalReviews = 0,
                        correctReviews = 0,
                    )
                }
            )
        }
    }

    suspend fun normalizeUnansweredScores() {
        review.normalizeUnansweredScores()
    }

    suspend fun clearScores() {
        review.clearScores()
    }

    fun search(filter: SearchFilter): Flow<List<FlashcardEntity>> {
        return flashcards.search(filter.query.trim(), filter.topic, filter.role)
    }

    fun topics(): Flow<List<String>> = flashcards.topics()

    suspend fun roles(): List<String> {
        return flashcards
            .allRoleCsv()
            .flatMap { it.split(',') }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
            .sorted()
    }

    suspend fun dueCount(now: Long = System.currentTimeMillis()): Int = review.dueCount(now)

    suspend fun dueCount(topic: String, role: String, now: Long = System.currentTimeMillis()): Int {
        return review.dueCountFiltered(now, topic, role)
    }

    suspend fun nextDueCard(now: Long = System.currentTimeMillis()): ReviewCard? {
        val nextId = review.nextDueCardId(now) ?: return null
        val card = flashcards.getById(nextId) ?: return null
        val state = review.get(nextId) ?: return null
        return ReviewCard(card, state)
    }

    suspend fun nextDueCard(
        topic: String,
        role: String,
        mode: ReviewMode,
        now: Long = System.currentTimeMillis()
    ): ReviewCard? {
        val candidates = review.dueCandidatesFiltered(now, topic, role)
        if (candidates.isEmpty()) return null
        val picked = when (mode) {
            ReviewMode.FULL -> candidates.minBy { it.dueAtEpochMs }
            ReviewMode.RANDOM -> candidates[Random.nextInt(candidates.size)]
            ReviewMode.STRENGTHEN -> candidates
                .sortedWith(compareBy<DueCandidateRow> { it.masteryScore }.thenByDescending { it.totalReviews })
                .first()
        }
        val nextId = picked.cardId
        val card = flashcards.getById(nextId) ?: return null
        val state = review.get(nextId) ?: return null
        return ReviewCard(card, state)
    }

    suspend fun reviewCandidates(topic: String, role: String): List<DueCandidateRow> {
        return review.reviewCandidatesFiltered(topic, role)
    }

    suspend fun reviewCardById(cardId: String): ReviewCard? {
        val card = flashcards.getById(cardId) ?: return null
        val state = review.get(cardId) ?: return null
        return ReviewCard(card, state)
    }

    suspend fun addCustomCard(question: String, answer: String, topic: String, role: String) {
        val id = "custom_" + UUID.randomUUID().toString().replace("-", "").take(16)
        val now = System.currentTimeMillis()
        val entity = FlashcardEntity(
            id = id,
            question = question,
            answer = answer,
            topicPrimary = topic,
            topicSecondaryCsv = "",
            rolesCsv = role,
            difficulty = "junior",
            sourceRepoName = "User",
            sourceRepoPath = "local://user-created",
            sourceFilePath = "in-app",
            sourceLineStart = 0,
            sourceLineEnd = 0,
            originalTextSnippet = question,
            isAnswerGenerated = false,
            needsReview = false,
            reviewNotes = "",
            canonicalId = id,
            similarityNotes = "user_created",
        )
        flashcards.upsert(entity)
        review.upsert(
            ReviewStateEntity(
                cardId = id,
                dueAtEpochMs = now,
                intervalDays = 0,
                easeFactor = 2.5,
                repetitions = 0,
                lapses = 0,
                lastReviewedAtEpochMs = null,
                masteryScore = 0.0,
                totalReviews = 0,
                correctReviews = 0,
            )
        )
    }

    suspend fun editCard(cardId: String, question: String, answer: String, topic: String, role: String) {
        val existing = flashcards.getById(cardId) ?: return
        flashcards.upsert(
            existing.copy(
                question = question,
                answer = answer,
                topicPrimary = topic,
                rolesCsv = role,
                originalTextSnippet = question,
            )
        )
    }

    suspend fun review(cardId: String, rating: ReviewRating, now: Long = System.currentTimeMillis()) {
        val current = review.get(cardId) ?: return
        val scheduled = Scheduler.apply(current, rating, now)
        val delta = when (rating) {
            ReviewRating.AGAIN -> -18.0
            ReviewRating.HARD -> 4.0
            ReviewRating.GOOD -> 10.0
            ReviewRating.EASY -> 15.0
        }
        val updated = scheduled.copy(
            masteryScore = (scheduled.masteryScore + delta).coerceIn(0.0, 100.0),
            totalReviews = scheduled.totalReviews + 1,
            correctReviews = scheduled.correctReviews + if (rating == ReviewRating.AGAIN) 0 else 1,
        )
        review.upsert(updated)
    }

    suspend fun totalCards(): Int = flashcards.count()

    suspend fun defaultTopicOptions(): List<String> {
        val t = topics().first()
        return listOf("All") + t
    }

    suspend fun topicScores(): List<TopicScoreRow> = review.topicScores()

    suspend fun roleScores(): List<RoleScoreRow> {
        val rows = review.roleScoreSourceRows()
        val agg = linkedMapOf<String, Triple<Double, Int, Int>>() // scoreSum, reviewedCards, totalReviews
        for (row in rows) {
            val roles = row.rolesCsv.split(',').map { it.trim() }.filter { it.isNotBlank() }
            for (role in roles) {
                val current = agg[role] ?: Triple(0.0, 0, 0)
                val scoreSum = current.first + row.masteryScore
                val reviewedCards = current.second + if (row.totalReviews > 0) 1 else 0
                val totalReviews = current.third + row.totalReviews
                agg[role] = Triple(scoreSum, reviewedCards, totalReviews)
            }
        }
        return agg.map { (role, v) ->
            val avg = if (v.second == 0) 0.0 else v.first / v.second
            RoleScoreRow(role = role, avgScore = avg, reviewedCards = v.second, totalReviews = v.third)
        }.sortedBy { it.avgScore.roundToInt() }
    }
}
