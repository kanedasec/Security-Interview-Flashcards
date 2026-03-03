package com.kanedasec.flashcards.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface ReviewStateDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(states: List<ReviewStateEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: ReviewStateEntity)

    @Query("SELECT * FROM review_state WHERE cardId = :cardId")
    suspend fun get(cardId: String): ReviewStateEntity?

    @Query("SELECT cardId FROM review_state WHERE dueAtEpochMs <= :now ORDER BY dueAtEpochMs ASC LIMIT 1")
    suspend fun nextDueCardId(now: Long): String?

    @Query(
        """
        SELECT rs.cardId
        FROM review_state rs
        INNER JOIN flashcards f ON f.id = rs.cardId
        WHERE rs.dueAtEpochMs <= :now
        AND (:topic = 'All' OR f.topicPrimary = :topic)
        AND (:role = 'All' OR f.rolesCsv LIKE '%' || :role || '%')
        ORDER BY rs.dueAtEpochMs ASC
        LIMIT 1
        """
    )
    suspend fun nextDueCardIdFiltered(now: Long, topic: String, role: String): String?

    @Query(
        """
        SELECT rs.cardId, rs.dueAtEpochMs, rs.masteryScore, rs.totalReviews
        FROM review_state rs
        INNER JOIN flashcards f ON f.id = rs.cardId
        WHERE rs.dueAtEpochMs <= :now
        AND (:topic = 'All' OR f.topicPrimary = :topic)
        AND (:role = 'All' OR f.rolesCsv LIKE '%' || :role || '%')
        ORDER BY rs.dueAtEpochMs ASC
        """
    )
    suspend fun dueCandidatesFiltered(now: Long, topic: String, role: String): List<DueCandidateRow>

    @Query(
        """
        SELECT rs.cardId, rs.dueAtEpochMs, rs.masteryScore, rs.totalReviews
        FROM review_state rs
        INNER JOIN flashcards f ON f.id = rs.cardId
        WHERE (:topic = 'All' OR f.topicPrimary = :topic)
        AND (:role = 'All' OR f.rolesCsv LIKE '%' || :role || '%')
        """
    )
    suspend fun reviewCandidatesFiltered(topic: String, role: String): List<DueCandidateRow>

    @Query("SELECT COUNT(*) FROM review_state WHERE dueAtEpochMs <= :now")
    suspend fun dueCount(now: Long): Int

    @Query(
        """
        SELECT COUNT(*)
        FROM review_state rs
        INNER JOIN flashcards f ON f.id = rs.cardId
        WHERE rs.dueAtEpochMs <= :now
        AND (:topic = 'All' OR f.topicPrimary = :topic)
        AND (:role = 'All' OR f.rolesCsv LIKE '%' || :role || '%')
        """
    )
    suspend fun dueCountFiltered(now: Long, topic: String, role: String): Int

    @Query("SELECT COUNT(*) FROM review_state")
    suspend fun count(): Int

    @Query("UPDATE review_state SET masteryScore = 0 WHERE totalReviews = 0")
    suspend fun normalizeUnansweredScores()

    @Query("UPDATE review_state SET masteryScore = 0, totalReviews = 0, correctReviews = 0")
    suspend fun clearScores()

    @Query(
        """
        SELECT f.topicPrimary AS topic,
               AVG(rs.masteryScore) AS avgScore,
               SUM(CASE WHEN rs.totalReviews > 0 THEN 1 ELSE 0 END) AS reviewedCards,
               SUM(rs.totalReviews) AS totalReviews
        FROM flashcards f
        INNER JOIN review_state rs ON rs.cardId = f.id
        GROUP BY f.topicPrimary
        ORDER BY avgScore ASC, f.topicPrimary ASC
        """
    )
    suspend fun topicScores(): List<TopicScoreRow>

    @Query(
        """
        SELECT f.rolesCsv AS rolesCsv, rs.masteryScore AS masteryScore, rs.totalReviews AS totalReviews
        FROM flashcards f
        INNER JOIN review_state rs ON rs.cardId = f.id
        """
    )
    suspend fun roleScoreSourceRows(): List<RoleScoreSourceRow>
}
