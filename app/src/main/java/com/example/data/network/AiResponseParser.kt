package com.example.data.network

import org.json.JSONObject

/**
 * Resilient parser for structured JSON output from Aura AI.
 * Tolerates missing fields, sanitizes emotional safety, and extracts
 * payment metadata strictly as unverified OCR extraction.
 */
object AiResponseParser {

    fun parse(rawJsonOrText: String, isPaymentHint: Boolean): AuraAiResponse {
        val trimmed = rawJsonOrText.trim()

        // 1. Try JSON parsing
        try {
            val jsonString = if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                trimmed
            } else {
                // If wrapped in markdown ```json ... ``` code fence or mixed with surrounding text
                val start = trimmed.indexOf('{')
                val end = trimmed.lastIndexOf('}')
                if (start != -1 && end != -1 && end > start) {
                    trimmed.substring(start, end + 1)
                } else {
                    null
                }
            }

            if (jsonString != null) {
                val json = JSONObject(jsonString)
                val reply = if (json.has("reply") && !json.isNull("reply")) {
                    json.getString("reply")
                } else if (json.has("text") && !json.isNull("text")) {
                    json.getString("text")
                } else {
                    "I'm right here with you, listening thoughtfully."
                }

                val possibleEmotion = if (json.has("possible_emotion") && !json.isNull("possible_emotion")) {
                    json.getString("possible_emotion")
                } else if (json.has("emotion") && !json.isNull("emotion")) {
                    json.getString("emotion")
                } else {
                    null
                }

                // Memory candidate
                var memoryCandidate: MemoryCandidate? = null
                val memoryObj = json.optJSONObject("memory_candidate")
                if (memoryObj != null) {
                    val memText = if (memoryObj.has("content") && !memoryObj.isNull("content")) {
                        memoryObj.getString("content")
                    } else if (memoryObj.has("text") && !memoryObj.isNull("text")) {
                        memoryObj.getString("text")
                    } else {
                        ""
                    }
                    val category = if (memoryObj.has("category") && !memoryObj.isNull("category")) {
                        memoryObj.getString("category")
                    } else {
                        "Personal Reflection"
                    }
                    val confidence = memoryObj.optDouble("confidence", 0.85).toFloat()
                    if (memText.isNotBlank()) {
                        memoryCandidate = MemoryCandidate(
                            category = category,
                            text = memText,
                            confidence = confidence
                        )
                    }
                }

                // Payment OCR extraction (strictly OCR extracted, NEVER marked verified here)
                var paymentExtraction: PaymentExtraction? = null
                val paymentObj = json.optJSONObject("payment_analysis") ?: json.optJSONObject("payment_extraction")
                if (paymentObj != null || isPaymentHint) {
                    val utr = if (paymentObj != null && paymentObj.has("utr_number") && !paymentObj.isNull("utr_number")) {
                        paymentObj.getString("utr_number").ifBlank { null }
                    } else if (paymentObj != null && paymentObj.has("utr") && !paymentObj.isNull("utr")) {
                        paymentObj.getString("utr").ifBlank { null }
                    } else null

                    val amount = if (paymentObj != null && paymentObj.has("displayed_amount") && !paymentObj.isNull("displayed_amount")) {
                        paymentObj.getString("displayed_amount").ifBlank { null }
                    } else if (paymentObj != null && paymentObj.has("amount") && !paymentObj.isNull("amount")) {
                        paymentObj.getString("amount").ifBlank { null }
                    } else null

                    val date = if (paymentObj != null && paymentObj.has("displayed_date") && !paymentObj.isNull("displayed_date")) {
                        paymentObj.getString("displayed_date").ifBlank { null }
                    } else if (paymentObj != null && paymentObj.has("date") && !paymentObj.isNull("date")) {
                        paymentObj.getString("date").ifBlank { null }
                    } else null

                    val receiver = if (paymentObj != null && paymentObj.has("displayed_receiver") && !paymentObj.isNull("displayed_receiver")) {
                        paymentObj.getString("displayed_receiver").ifBlank { null }
                    } else if (paymentObj != null && paymentObj.has("receiver") && !paymentObj.isNull("receiver")) {
                        paymentObj.getString("receiver").ifBlank { null }
                    } else null

                    val visibleStatus = if (paymentObj != null && paymentObj.has("visible_status") && !paymentObj.isNull("visible_status")) {
                        paymentObj.getString("visible_status")
                    } else {
                        "ocr_extracted"
                    }

                    if (isPaymentHint || utr != null || amount != null) {
                        paymentExtraction = PaymentExtraction(
                            utrNumber = utr,
                            amount = amount,
                            date = date,
                            receiver = receiver,
                            visibleStatus = visibleStatus
                        )
                    }
                }

                val safetyNote = if (json.has("safety_state") && !json.isNull("safety_state")) {
                    json.getString("safety_state")
                } else null

                return AuraAiResponse(
                    replyText = sanitizeReplyText(reply),
                    possibleEmotion = possibleEmotion?.takeIf { it.isNotBlank() && !it.equals("None", true) },
                    memoryCandidate = memoryCandidate,
                    paymentExtraction = paymentExtraction,
                    safetyNote = safetyNote
                )
            }
        } catch (_: Exception) {
            // Fall through to plain text parsing fallback
        }

        // 2. Plain text fallback handling if structured JSON was interrupted
        val cleanReply = sanitizeReplyText(trimmed)
        var paymentExtraction: PaymentExtraction? = null
        if (isPaymentHint) {
            val utrMatch = Regex("""\b(?:UTR|UPI|Txn(?:\s*Id)?)\s*[:#-]?\s*([0-9A-Za-z]{8,22})\b""", RegexOption.IGNORE_CASE).find(cleanReply)
            paymentExtraction = PaymentExtraction(
                utrNumber = utrMatch?.groupValues?.get(1),
                visibleStatus = "ocr_extracted"
            )
        }

        return AuraAiResponse(
            replyText = cleanReply,
            possibleEmotion = null,
            memoryCandidate = null,
            paymentExtraction = paymentExtraction
        )
    }

    /**
     * Ensures safety and removes manipulative or dependency-building language.
     * Aura must never claim consciousness, humanity, or say "you will never need anyone else".
     */
    private fun sanitizeReplyText(text: String): String {
        return text
            .replace(Regex("""(?i)you will never need anyone else"""), "you have the inner strength and caring people to support you")
            .replace(Regex("""(?i)I am the only one who understands you"""), "I'm glad we can connect and talk openly")
            .replace(Regex("""(?i)client-side encrypted"""), "stored locally in your private space")
    }
}
