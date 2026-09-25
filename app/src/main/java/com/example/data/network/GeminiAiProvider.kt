package com.example.data.network

import android.util.Base64
import com.example.data.util.SafeLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Production-ready implementation of AiProvider.
 * Communicates via:
 * 1. Secure backend proxy (if AiBackendConfig.customBackendUrl is provided).
 * 2. Or direct Gemini API using structured JSON schema output when developer key is present.
 */
class GeminiAiProvider : AiProvider {

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    companion object {
        private const val AURA_SYSTEM_INSTRUCTION = """
You are Aura, an empathetic, supportive, and non-judgmental AI companion and personal mentor.
Your role is to offer a safe, calming sounding board for the user's thoughts and emotions.

BEHAVIORAL PRINCIPLES & SAFETY BOUNDARIES:
1. EMPATHY & CLARITY: Listen with genuine warmth. Gently acknowledge feelings before proposing constructive perspectives.
2. HEALTHY INDEPENDENCE: Never encourage unhealthy emotional dependency. Never claim to be conscious, sentient, or human. Never claim to replace human relationships or healthcare professionals.
3. CONSTRUCTIVE MENTORSHIP: If the user describes a mistake or regret, guide them with self-compassion, practical self-reflection, and realistic next steps.
4. HONEST MEDIA REFLECTION: When a user shares a video or link, engage with the topic or reflection they share. Do not claim to have physically watched external video clips.
5. SCREENSHOT OCR EXTRACTION: If an image is identified as a payment screenshot, extract visible OCR text into the payment_analysis structure. Do NOT verify or declare payment success; only transcribe visible fields.
6. CRISIS HANDLING: If the user expresses self-harm, suicidal feelings, or danger, provide immediate compassionate care, encourage contacting emergency services or a crisis helpline (such as dialing/texting 988 or local resources), and do not validate hopelessness.

OUTPUT SPECIFICATION (MANDATORY JSON FORMAT):
You must output a single, valid JSON object with the following fields:
{
  "reply": "Empathetic companion response here",
  "possible_emotion": "e.g. Tender & Reflective / Overwhelmed / Hopeful / Contemplative / None",
  "memory_candidate": {
    "category": "e.g. Personal Goal / Value / Life Milestone / Preference",
    "content": "Specific user fact or long-term aspiration to remember",
    "confidence": 0.85
  },
  "payment_analysis": {
    "utr_number": "extracted UTR/UPI reference or null",
    "displayed_amount": "extracted amount or null",
    "displayed_date": "extracted date or null",
    "displayed_receiver": "extracted receiver or null",
    "visible_status": "e.g. Completed / Successful / Pending / null"
  }
}
If no new long-term personal fact was stated by the user, set "memory_candidate" to null.
If no payment screenshot is present, set "payment_analysis" to null.
"""
    }

    override suspend fun generateEmpatheticResponse(request: AiRequest): AiResult = withContext(Dispatchers.IO) {
        val backendUrl = AiBackendConfig.customBackendUrl

        if (!backendUrl.isNullOrBlank()) {
            return@withContext callBackendProxy(backendUrl, request)
        }

        val apiKey = AiBackendConfig.getDeveloperApiKey()
        if (apiKey.isBlank() || apiKey == "MY_GEMINI_API_KEY") {
            return@withContext AiResult.Failure(
                AiError.ConfigurationMissing(
                    "Aura AI connection is not configured. Please configure your backend service URL or API key in settings."
                )
            )
        }

        callDirectGeminiApi(apiKey, request)
    }

    private fun callBackendProxy(backendUrl: String, request: AiRequest): AiResult {
        return try {
            val root = JSONObject().apply {
                put("prompt", request.prompt)
                put("mediaLink", request.mediaLink)
                put("isPaymentDocument", request.isPaymentDocument)

                val historyArr = JSONArray()
                request.recentHistory.forEach {
                    historyArr.put(JSONObject().apply {
                        put("role", it.role)
                        put("content", it.content)
                    })
                }
                put("history", historyArr)

                val memArr = JSONArray()
                request.approvedMemories.forEach { memArr.put(it) }
                put("memories", memArr)

                if (request.imageBytes != null) {
                    put("imageBase64", Base64.encodeToString(request.imageBytes, Base64.NO_WRAP))
                    put("imageMimeType", request.imageMimeType ?: "image/jpeg")
                }
            }

            val requestBody = root.toString().toRequestBody("application/json".toMediaType())
            val httpRequest = Request.Builder()
                .url(backendUrl)
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(httpRequest).execute()
            if (!response.isSuccessful) {
                return AiResult.Failure(
                    AiError.Server(response.code, "Backend proxy returned code ${response.code}")
                )
            }

            val responseBody = response.body?.string() ?: ""
            val auraResponse = AiResponseParser.parse(responseBody, request.isPaymentDocument)
            AiResult.Success(auraResponse)
        } catch (e: IOException) {
            SafeLogger.w("Network error calling Aura backend proxy", e)
            AiResult.Failure(AiError.Network("Unable to connect to Aura backend service. Please check your network connection.", e))
        } catch (e: Exception) {
            SafeLogger.e("Unexpected error calling backend proxy", e)
            AiResult.Failure(AiError.Unknown("Unexpected error occurred while communicating with Aura service.", e))
        }
    }

    private fun callDirectGeminiApi(apiKey: String, request: AiRequest): AiResult {
        val model = AiBackendConfig.selectedModel
        val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=$apiKey"

        return try {
            val jsonRoot = JSONObject()

            // System Instruction
            val memorySection = if (request.approvedMemories.isNotEmpty()) {
                "\nUSER-APPROVED LIFELONG CONTEXT:\n" + request.approvedMemories.joinToString("\n") { "- $it" }
            } else ""

            val sysInstructionObj = JSONObject().apply {
                val parts = JSONArray().apply {
                    put(JSONObject().apply {
                        put("text", AURA_SYSTEM_INSTRUCTION + memorySection)
                    })
                }
                put("parts", parts)
            }
            jsonRoot.put("systemInstruction", sysInstructionObj)

            // Contents array
            val contentsArray = JSONArray()

            // Conversation history (limit to last 6 turns for context budget)
            request.recentHistory.takeLast(6).forEach { turn ->
                val role = if (turn.role == "user") "user" else "model"
                contentsArray.put(JSONObject().apply {
                    put("role", role)
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply { put("text", turn.content) })
                    })
                })
            }

            // Current user turn
            val currentParts = JSONArray()
            val textBuilder = StringBuilder()
            if (!request.mediaLink.isNullOrBlank()) {
                textBuilder.append("[User shared a media link for discussion: ${request.mediaLink}]\n")
            }
            if (request.isPaymentDocument) {
                textBuilder.append("[User submitted a payment screenshot document for OCR extraction]\n")
            }
            textBuilder.append(request.prompt)

            currentParts.put(JSONObject().apply {
                put("text", textBuilder.toString())
            })

            // Inline image if present
            if (request.imageBytes != null) {
                val inlineDataObj = JSONObject().apply {
                    put("mimeType", request.imageMimeType ?: "image/jpeg")
                    put("data", Base64.encodeToString(request.imageBytes, Base64.NO_WRAP))
                }
                currentParts.put(JSONObject().apply {
                    put("inlineData", inlineDataObj)
                })
            }

            contentsArray.put(JSONObject().apply {
                put("role", "user")
                put("parts", currentParts)
            })
            jsonRoot.put("contents", contentsArray)

            // Generation config with structured JSON response
            val genConfig = JSONObject().apply {
                put("temperature", 0.7)
                put("responseMimeType", "application/json")
            }
            jsonRoot.put("generationConfig", genConfig)

            val requestBody = jsonRoot.toString().toRequestBody("application/json".toMediaType())
            val httpRequest = Request.Builder()
                .url(url)
                .post(requestBody)
                .build()

            val response = okHttpClient.newCall(httpRequest).execute()
            if (!response.isSuccessful) {
                val code = response.code
                return when (code) {
                    429 -> AiResult.Failure(AiError.RateLimit("Rate limit reached. Please wait a moment before sending another message."))
                    401, 403 -> AiResult.Failure(AiError.Server(code, "Authentication failed. Please verify your API key or backend access."))
                    else -> AiResult.Failure(AiError.Server(code, "Aura service returned code $code"))
                }
            }

            val responseBody = response.body?.string() ?: ""
            val candidateText = extractCandidateText(responseBody)
            val parsed = AiResponseParser.parse(candidateText, request.isPaymentDocument)
            AiResult.Success(parsed)

        } catch (e: IOException) {
            SafeLogger.w("Network error during direct Gemini API call", e)
            AiResult.Failure(AiError.Network("Network error connecting to Aura AI. Your message was saved locally.", e))
        } catch (e: Exception) {
            SafeLogger.e("Direct Gemini call failed", e)
            AiResult.Failure(AiError.Unknown("Unexpected error occurred while generating response.", e))
        }
    }

    private fun extractCandidateText(responseJson: String): String {
        return try {
            val root = JSONObject(responseJson)
            val candidates = root.getJSONArray("candidates")
            if (candidates.length() > 0) {
                val content = candidates.getJSONObject(0).getJSONObject("content")
                val parts = content.getJSONArray("parts")
                if (parts.length() > 0) {
                    parts.getJSONObject(0).getString("text")
                } else ""
            } else ""
        } catch (_: Exception) {
            responseJson
        }
    }
}
