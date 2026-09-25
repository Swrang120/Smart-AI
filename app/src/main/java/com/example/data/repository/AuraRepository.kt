package com.example.data.repository

import com.example.data.local.ChatDao
import com.example.data.local.MemoryDao
import com.example.data.model.ChatMessage
import com.example.data.model.MessageStatus
import com.example.data.model.PaymentStatus
import com.example.data.model.UserMemoryInsight
import com.example.data.network.AiError
import com.example.data.network.AiProvider
import com.example.data.network.AiRequest
import com.example.data.network.AiResult
import com.example.data.network.ConversationTurn
import com.example.data.network.GeminiAiProvider
import com.example.data.util.SafeLogger
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AuraRepository(
    private val chatDao: ChatDao,
    private val memoryDao: MemoryDao,
    private val aiProvider: AiProvider = GeminiAiProvider()
) {
    val allMessages: Flow<List<ChatMessage>> = chatDao.getAllMessages()
    val allInsights: Flow<List<UserMemoryInsight>> = memoryDao.getAllInsights()
    val approvedInsights: Flow<List<UserMemoryInsight>> = memoryDao.getApprovedInsights()
    val pendingCandidates: Flow<List<UserMemoryInsight>> = memoryDao.getPendingCandidates()
    val paymentVerifications: Flow<List<ChatMessage>> = chatDao.getPaymentVerifications()

    var isMemorySystemEnabled: Boolean = true

    suspend fun initializeWithWelcomeIfEmpty() {
        if (chatDao.getMessageCount() == 0) {
            val welcomeMessage = ChatMessage(
                sender = "aura",
                text = "Hello, dear friend. I'm Aura—your companion and gentle mentor.\n\nWhether your day feels light, heavy, or somewhere quietly in between, I am here without judgment. Your messages and memories are stored locally in your private space on this device.\n\nTake a slow breath. What is resting on your heart today?",
                timestamp = System.currentTimeMillis(),
                detectedEmotion = "Open & Welcoming",
                empathyReflection = "Holding a gentle, safe space for your heart",
                isClientEncrypted = false,
                messageStatus = MessageStatus.SENT.name
            )
            chatDao.insertMessage(welcomeMessage)

            val initialInsight = UserMemoryInsight(
                category = "Personal Goal",
                insightText = "Began companion journey with Aura seeking thoughtful, safe personal mentorship.",
                recordedAt = System.currentTimeMillis(),
                source = "user_approved",
                userApproved = true
            )
            memoryDao.insertInsight(initialInsight)
        }
    }

    /**
     * Sends a message, builds a controlled context window, queries the AI provider,
     * updates message delivery states, and saves memory candidates for user approval.
     */
    suspend fun sendMessage(
        userText: String,
        mediaUri: String? = null,
        mediaType: String? = null,
        videoLink: String? = null,
        isPaymentHint: Boolean = false,
        imageBytes: ByteArray? = null,
        imageMimeType: String? = null
    ): Result<ChatMessage> {
        val clientMessageId = UUID.randomUUID().toString()

        // 1. Insert user message with SENDING status
        val userMessage = ChatMessage(
            sender = "user",
            text = userText,
            timestamp = System.currentTimeMillis(),
            mediaUri = mediaUri,
            mediaType = mediaType,
            videoLink = videoLink,
            isPaymentVerification = isPaymentHint,
            paymentStatus = if (isPaymentHint) PaymentStatus.UPLOADED.name else PaymentStatus.NONE.name,
            isClientEncrypted = false,
            messageStatus = MessageStatus.SENDING.name,
            clientMessageId = clientMessageId
        )
        val userMsgId = chatDao.insertMessage(userMessage)

        // 2. Controlled context: only last 6 messages, capped length
        val recentList = chatDao.getRecentMessages(6).reversed()
        val historyTurns = recentList
            .filter { it.id != userMsgId } // exclude currently pending turn
            .map {
                ConversationTurn(
                    role = if (it.sender == "user") "user" else "model",
                    content = it.text.take(500)
                )
            }

        // 3. Controlled context: user-approved memories only (up to 5 most recent)
        val memories = if (isMemorySystemEnabled) {
            memoryDao.getApprovedInsightsSnapshot(5).map { it.insightText.take(200) }
        } else {
            emptyList()
        }

        // 4. Build AI request
        val request = AiRequest(
            prompt = userText,
            recentHistory = historyTurns,
            approvedMemories = memories,
            imageBytes = imageBytes,
            imageMimeType = imageMimeType,
            mediaLink = videoLink,
            isPaymentDocument = isPaymentHint
        )

        // 5. Query AI provider
        return when (val aiResult = aiProvider.generateEmpatheticResponse(request)) {
            is AiResult.Success -> {
                val auraResponse = aiResult.response

                // Mark user message as SENT
                chatDao.updateMessageStatus(userMsgId, MessageStatus.SENT.name, null, System.currentTimeMillis())

                // If memory candidate was generated and memory system is enabled, save as PENDING candidate
                if (isMemorySystemEnabled && auraResponse.memoryCandidate != null) {
                    val cand = auraResponse.memoryCandidate
                    if (cand.text.isNotBlank()) {
                        memoryDao.insertInsight(
                            UserMemoryInsight(
                                category = cand.category,
                                insightText = cand.text,
                                recordedAt = System.currentTimeMillis(),
                                source = "ai_candidate",
                                confidence = cand.confidence,
                                userApproved = false // MUST be approved by user before becoming a fact!
                            )
                        )
                    }
                }

                // Payment extraction metadata (OCR extracted, NOT verified!)
                val extraction = auraResponse.paymentExtraction
                val paymentStatus = if (extraction != null && !extraction.utrNumber.isNullOrBlank()) {
                    PaymentStatus.OCR_EXTRACTED.name
                } else if (isPaymentHint) {
                    PaymentStatus.PENDING_VERIFICATION.name
                } else {
                    PaymentStatus.NONE.name
                }

                // Insert Aura's reply
                val auraMessage = ChatMessage(
                    sender = "aura",
                    text = auraResponse.replyText,
                    timestamp = System.currentTimeMillis(),
                    detectedEmotion = auraResponse.possibleEmotion,
                    empathyReflection = auraResponse.possibleEmotion?.let { "Reflected mood: $it" },
                    isPaymentVerification = isPaymentHint || (extraction != null && !extraction.utrNumber.isNullOrBlank()),
                    paymentStatus = paymentStatus,
                    utrNumber = extraction?.utrNumber,
                    paymentAmount = extraction?.amount,
                    paymentDate = extraction?.date,
                    paymentReceiver = extraction?.receiver,
                    isClientEncrypted = false,
                    messageStatus = MessageStatus.SENT.name
                )
                chatDao.insertMessage(auraMessage)
                Result.success(auraMessage)
            }
            is AiResult.Failure -> {
                val errorMsg = aiResult.error.message
                SafeLogger.w("Aura repository failed to generate AI reply: $errorMsg")
                chatDao.updateMessageStatus(
                    id = userMsgId,
                    status = MessageStatus.FAILED.name,
                    error = errorMsg,
                    updatedAt = System.currentTimeMillis()
                )
                Result.failure(Exception(errorMsg, aiResult.error.cause))
            }
        }
    }

    suspend fun retryMessage(failedMessageId: Long): Result<ChatMessage> {
        val msg = chatDao.getMessageById(failedMessageId) ?: return Result.failure(IllegalArgumentException("Message not found"))
        chatDao.updateMessageStatus(failedMessageId, MessageStatus.SENDING.name, null, System.currentTimeMillis())

        val recentList = chatDao.getRecentMessages(6).reversed()
        val historyTurns = recentList
            .filter { it.id != failedMessageId }
            .map {
                ConversationTurn(
                    role = if (it.sender == "user") "user" else "model",
                    content = it.text.take(500)
                )
            }

        val memories = if (isMemorySystemEnabled) {
            memoryDao.getApprovedInsightsSnapshot(5).map { it.insightText.take(200) }
        } else {
            emptyList()
        }

        val request = AiRequest(
            prompt = msg.text,
            recentHistory = historyTurns,
            approvedMemories = memories,
            mediaLink = msg.videoLink,
            isPaymentDocument = msg.isPaymentVerification
        )

        return when (val aiResult = aiProvider.generateEmpatheticResponse(request)) {
            is AiResult.Success -> {
                val auraResponse = aiResult.response
                chatDao.updateMessageStatus(failedMessageId, MessageStatus.SENT.name, null, System.currentTimeMillis())

                if (isMemorySystemEnabled && auraResponse.memoryCandidate != null) {
                    val cand = auraResponse.memoryCandidate
                    if (cand.text.isNotBlank()) {
                        memoryDao.insertInsight(
                            UserMemoryInsight(
                                category = cand.category,
                                insightText = cand.text,
                                recordedAt = System.currentTimeMillis(),
                                source = "ai_candidate",
                                confidence = cand.confidence,
                                userApproved = false
                            )
                        )
                    }
                }

                val extraction = auraResponse.paymentExtraction
                val auraMessage = ChatMessage(
                    sender = "aura",
                    text = auraResponse.replyText,
                    timestamp = System.currentTimeMillis(),
                    detectedEmotion = auraResponse.possibleEmotion,
                    empathyReflection = auraResponse.possibleEmotion?.let { "Reflected mood: $it" },
                    isPaymentVerification = msg.isPaymentVerification,
                    paymentStatus = if (extraction?.utrNumber != null) PaymentStatus.OCR_EXTRACTED.name else PaymentStatus.NONE.name,
                    utrNumber = extraction?.utrNumber,
                    paymentAmount = extraction?.amount,
                    paymentDate = extraction?.date,
                    paymentReceiver = extraction?.receiver,
                    isClientEncrypted = false,
                    messageStatus = MessageStatus.SENT.name
                )
                chatDao.insertMessage(auraMessage)
                Result.success(auraMessage)
            }
            is AiResult.Failure -> {
                val errorMsg = aiResult.error.message
                chatDao.updateMessageStatus(failedMessageId, MessageStatus.FAILED.name, errorMsg, System.currentTimeMillis())
                Result.failure(Exception(errorMsg, aiResult.error.cause))
            }
        }
    }

    suspend fun approveMemoryCandidate(insightId: Long) {
        memoryDao.setApprovalStatus(insightId, approved = true, updatedAt = System.currentTimeMillis())
    }

    suspend fun deleteMemory(insightId: Long) {
        memoryDao.deleteInsight(insightId)
    }

    suspend fun clearHistory() {
        chatDao.deleteAllMessages()
        initializeWithWelcomeIfEmpty()
    }

    suspend fun clearAllMemories() {
        memoryDao.deleteAllInsights()
    }

    suspend fun resetAllLocalData() {
        chatDao.deleteAllMessages()
        memoryDao.deleteAllInsights()
        initializeWithWelcomeIfEmpty()
    }
}
