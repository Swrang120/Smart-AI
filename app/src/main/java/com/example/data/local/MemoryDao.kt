package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.UserMemoryInsight
import kotlinx.coroutines.flow.Flow

@Dao
interface MemoryDao {
    @Query("SELECT * FROM user_memory_insights ORDER BY recordedAt DESC")
    fun getAllInsights(): Flow<List<UserMemoryInsight>>

    @Query("SELECT * FROM user_memory_insights WHERE userApproved = 1 ORDER BY recordedAt DESC")
    fun getApprovedInsights(): Flow<List<UserMemoryInsight>>

    @Query("SELECT * FROM user_memory_insights WHERE userApproved = 0 ORDER BY recordedAt DESC")
    fun getPendingCandidates(): Flow<List<UserMemoryInsight>>

    @Query("SELECT * FROM user_memory_insights WHERE userApproved = 1 ORDER BY recordedAt DESC LIMIT :limit")
    suspend fun getApprovedInsightsSnapshot(limit: Int): List<UserMemoryInsight>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInsight(insight: UserMemoryInsight): Long

    @Update
    suspend fun updateInsight(insight: UserMemoryInsight)

    @Query("UPDATE user_memory_insights SET userApproved = :approved, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setApprovalStatus(id: Long, approved: Boolean, updatedAt: Long)

    @Query("DELETE FROM user_memory_insights WHERE id = :id")
    suspend fun deleteInsight(id: Long)

    @Query("DELETE FROM user_memory_insights")
    suspend fun deleteAllInsights()

    @Query("SELECT COUNT(*) FROM user_memory_insights")
    suspend fun getInsightCount(): Int
}
