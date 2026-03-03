package com.kanedasec.flashcards.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class FlashcardSourceDto(
    @SerialName("repo_name") val repoName: String,
    @SerialName("repo_path") val repoPath: String,
    @SerialName("file_path") val filePath: String,
    @SerialName("line_start") val lineStart: Int,
    @SerialName("line_end") val lineEnd: Int,
)

@Serializable
data class DedupeDto(
    @SerialName("canonical_id") val canonicalId: String,
    @SerialName("similarity_notes") val similarityNotes: String,
)

@Serializable
data class FlashcardDto(
    val id: String,
    val question: String,
    val answer: String,
    @SerialName("topic_primary") val topicPrimary: String,
    @SerialName("topic_secondary") val topicSecondary: List<String>,
    val roles: List<String>,
    val difficulty: String,
    val source: FlashcardSourceDto,
    @SerialName("original_text_snippet") val originalTextSnippet: String,
    @SerialName("is_answer_generated") val isAnswerGenerated: Boolean,
    @SerialName("needs_review") val needsReview: Boolean,
    @SerialName("review_notes") val reviewNotes: String,
    val dedupe: DedupeDto,
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey val id: String,
    val question: String,
    val answer: String,
    val topicPrimary: String,
    val topicSecondaryCsv: String,
    val rolesCsv: String,
    val difficulty: String,
    val sourceRepoName: String,
    val sourceRepoPath: String,
    val sourceFilePath: String,
    val sourceLineStart: Int,
    val sourceLineEnd: Int,
    val originalTextSnippet: String,
    val isAnswerGenerated: Boolean,
    val needsReview: Boolean,
    val reviewNotes: String,
    val canonicalId: String,
    val similarityNotes: String,
)

@Entity(tableName = "review_state")
data class ReviewStateEntity(
    @PrimaryKey val cardId: String,
    val dueAtEpochMs: Long,
    val intervalDays: Int,
    val easeFactor: Double,
    val repetitions: Int,
    val lapses: Int,
    val lastReviewedAtEpochMs: Long?,
    val masteryScore: Double,
    val totalReviews: Int,
    val correctReviews: Int,
)

data class SearchFilter(
    val query: String = "",
    val topic: String = "All",
    val role: String = "All",
)

data class ReviewCard(
    val flashcard: FlashcardEntity,
    val state: ReviewStateEntity,
)

data class DueCandidateRow(
    val cardId: String,
    val dueAtEpochMs: Long,
    val masteryScore: Double,
    val totalReviews: Int,
)

data class TopicScoreRow(
    val topic: String,
    val avgScore: Double,
    val reviewedCards: Int,
    val totalReviews: Int,
)

data class RoleScoreSourceRow(
    val rolesCsv: String,
    val masteryScore: Double,
    val totalReviews: Int,
)

data class RoleScoreRow(
    val role: String,
    val avgScore: Double,
    val reviewedCards: Int,
    val totalReviews: Int,
)

fun FlashcardDto.toEntity(): FlashcardEntity {
    return FlashcardEntity(
        id = id,
        question = question,
        answer = answer,
        topicPrimary = topicPrimary,
        topicSecondaryCsv = topicSecondary.joinToString(","),
        rolesCsv = roles.joinToString(","),
        difficulty = difficulty,
        sourceRepoName = source.repoName,
        sourceRepoPath = source.repoPath,
        sourceFilePath = source.filePath,
        sourceLineStart = source.lineStart,
        sourceLineEnd = source.lineEnd,
        originalTextSnippet = originalTextSnippet,
        isAnswerGenerated = isAnswerGenerated,
        needsReview = needsReview,
        reviewNotes = reviewNotes,
        canonicalId = dedupe.canonicalId,
        similarityNotes = dedupe.similarityNotes,
    )
}
