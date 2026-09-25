package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_memory_insights")
data class UserMemoryInsight(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val category: String, // "Personal Goal", "Value", "Life Milestone", "Preference", "Reflection"
    val insightText: String,
    val recordedAt: Long = System.currentTimeMillis(),
    val source: String = "user_approved", // "user_stated", "user_approved", "ai_candidate"
    val confidence: Float = 1.0f,
    val userApproved: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)
