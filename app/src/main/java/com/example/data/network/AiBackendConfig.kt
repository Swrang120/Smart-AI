package com.example.data.network

import com.example.BuildConfig

/**
 * Configuration layer for Aura AI connectivity.
 * Supports:
 * 1) Preferred Production Architecture: Secure HTTPS Proxy Backend (e.g. Supabase Edge Function / Cloud Run).
 *    In this mode, secrets are never shipped in the client app.
 * 2) Development/Testing Direct Gemini Mode: When an explicit key is configured for development.
 *
 * If neither is configured, the app cleanly surfaces a configuration error rather than
 * faking connectivity.
 */
object AiBackendConfig {

    // Configurable backend URL. In production, this points to your secure proxy service:
    // e.g. "https://your-domain.com/api/aura/chat" or a Supabase Edge Function.
    var customBackendUrl: String? = null

    // Default model according to Google AI Studio guidelines (gemini-3.5-flash for basic text & companion tasks)
    const val DEFAULT_MODEL = "gemini-3.5-flash"

    var selectedModel: String = DEFAULT_MODEL

    fun isBackendConfigured(): Boolean {
        if (!customBackendUrl.isNullOrBlank()) return true
        val devKey = getDeveloperApiKey()
        return devKey.isNotBlank() && devKey != "MY_GEMINI_API_KEY"
    }

    fun getDeveloperApiKey(): String {
        return try {
            BuildConfig.GEMINI_API_KEY
        } catch (_: Throwable) {
            ""
        }
    }
}
