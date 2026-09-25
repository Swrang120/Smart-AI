package com.example.data.network

data class AiRequest(
    val prompt: String,
    val recentHistory: List<ConversationTurn>,
    val approvedMemories: List<String>,
    val imageBytes: ByteArray? = null,
    val imageMimeType: String? = null,
    val mediaLink: String? = null,
    val isPaymentDocument: Boolean = false
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as AiRequest
        if (prompt != other.prompt) return false
        if (recentHistory != other.recentHistory) return false
        if (approvedMemories != other.approvedMemories) return false
        if (imageBytes != null) {
            if (other.imageBytes == null) return false
            if (!imageBytes.contentEquals(other.imageBytes)) return false
        } else if (other.imageBytes != null) return false
        if (imageMimeType != other.imageMimeType) return false
        if (mediaLink != other.mediaLink) return false
        if (isPaymentDocument != other.isPaymentDocument) return false
        return true
    }

    override fun hashCode(): Int {
        var result = prompt.hashCode()
        result = 31 * result + recentHistory.hashCode()
        result = 31 * result + approvedMemories.hashCode()
        result = 31 * result + (imageBytes?.contentHashCode() ?: 0)
        result = 31 * result + (imageMimeType?.hashCode() ?: 0)
        result = 31 * result + (mediaLink?.hashCode() ?: 0)
        result = 31 * result + isPaymentDocument.hashCode()
        return result
    }
}

data class ConversationTurn(
    val role: String, // "user" or "model"
    val content: String
)

sealed class AiResult {
    data class Success(val response: AuraAiResponse) : AiResult()
    data class Failure(val error: AiError) : AiResult()
}

data class AuraAiResponse(
    val replyText: String,
    val possibleEmotion: String? = null,
    val memoryCandidate: MemoryCandidate? = null,
    val paymentExtraction: PaymentExtraction? = null,
    val safetyNote: String? = null
)

data class MemoryCandidate(
    val category: String, // "Personal Goal", "Value", "Life Milestone", "Preference", "Reflection"
    val text: String,
    val confidence: Float = 0.85f
)

data class PaymentExtraction(
    val utrNumber: String? = null,
    val amount: String? = null,
    val date: String? = null,
    val receiver: String? = null,
    val visibleStatus: String? = null
)

sealed class AiError(val message: String, val cause: Throwable? = null) {
    class ConfigurationMissing(message: String) : AiError(message)
    class Network(message: String, cause: Throwable? = null) : AiError(message, cause)
    class RateLimit(message: String) : AiError(message)
    class Server(val code: Int, message: String) : AiError("Server error ($code): $message")
    class InvalidResponse(message: String, cause: Throwable? = null) : AiError(message, cause)
    class Unknown(message: String, cause: Throwable? = null) : AiError(message, cause)
}
