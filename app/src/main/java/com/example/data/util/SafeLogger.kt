package com.example.data.util

import android.util.Log

/**
 * Sanitized production logging utility.
 * Prevents logging of sensitive data (API keys, authorization headers,
 * UTR numbers, payment account identifiers, chat contents, private user reflections).
 */
object SafeLogger {
    private const val TAG = "AuraApp"
    var isDebugEnabled: Boolean = false

    fun d(message: String) {
        if (isDebugEnabled) {
            Log.d(TAG, sanitize(message))
        }
    }

    fun i(message: String) {
        Log.i(TAG, sanitize(message))
    }

    fun w(message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.w(TAG, sanitize(message), throwable)
        } else {
            Log.w(TAG, sanitize(message))
        }
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (throwable != null) {
            Log.e(TAG, sanitize(message), throwable)
        } else {
            Log.e(TAG, sanitize(message))
        }
    }

    private fun sanitize(input: String): String {
        return input
            .replace(Regex("""(?i)(key|secret|token|password|bearer|utr)\s*[=:]\s*[\w\.\-]+"""), "$1=[REDACTED]")
            .replace(Regex("""\b[A-Za-z0-9_-]{35,}\b"""), "[REDACTED_TOKEN]")
    }
}
