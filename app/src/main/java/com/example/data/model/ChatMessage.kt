package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "chat_messages")
data class ChatMessage(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val sender: String, // "user", "aura", "system"
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val mediaUri: String? = null,
    val mediaType: String? = null, // "image", "video", "payment"
    val videoLink: String? = null,
    val detectedEmotion: String? = null, // Preserved for backward compatibility
    val empathyReflection: String? = null,
    val isPaymentVerification: Boolean = false, // Preserved for backward compatibility
    val utrNumber: String? = null,
    val paymentAmount: String? = null,
    val paymentDate: String? = null,
    val paymentReceiver: String? = null,
    val isClientEncrypted: Boolean = false, // Kept in schema for backward compatibility, false by default
    val messageStatus: String = "SENT", // "SENDING", "SENT", "FAILED", "QUEUED"
    val errorMessage: String? = null,
    val retryCount: Int = 0,
    val clientMessageId: String = UUID.randomUUID().toString(),
    val paymentStatus: String = "NONE", // Referencing PaymentStatus enum string
    val updatedAt: Long = System.currentTimeMillis()
)
