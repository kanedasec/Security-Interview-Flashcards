package com.kanedasec.flashcards.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FlashcardDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(card: FlashcardEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(cards: List<FlashcardEntity>)

    @Query("SELECT COUNT(*) FROM flashcards")
    suspend fun count(): Int

    @Query(
        """
        SELECT * FROM flashcards
        WHERE (:query = '' OR question LIKE '%' || :query || '%' OR answer LIKE '%' || :query || '%')
        AND (:topic = 'All' OR topicPrimary = :topic)
        AND (:role = 'All' OR rolesCsv LIKE '%' || :role || '%')
        ORDER BY topicPrimary ASC, question ASC
        """
    )
    fun search(query: String, topic: String, role: String): Flow<List<FlashcardEntity>>

    @Query("SELECT DISTINCT topicPrimary FROM flashcards ORDER BY topicPrimary")
    fun topics(): Flow<List<String>>

    @Query("SELECT rolesCsv FROM flashcards")
    suspend fun allRoleCsv(): List<String>

    @Query("SELECT * FROM flashcards WHERE id = :id")
    suspend fun getById(id: String): FlashcardEntity?
}
