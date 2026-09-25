package com.example

import com.example.data.network.AiResponseParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AiResponseParserTest {

    @Test
    fun testParseStructuredJsonWithAllFields() {
        val json = """
        {
            "reply": "I hear how demanding your week has been. Let's take things one step at a time.",
            "possible_emotion": "Exhausted & Seeking Calm",
            "memory_candidate": {
                "category": "Personal Goal",
                "content": "Working hard on a creative writing project every evening",
                "confidence": 0.92
            },
            "payment_analysis": {
                "utr_number": "123456789012",
                "displayed_amount": "₹499",
                "displayed_date": "24 Sep 2026",
                "displayed_receiver": "Aura Premium Mentorship",
                "visible_status": "Completed"
            }
        }
        """.trimIndent()

        val parsed = AiResponseParser.parse(json, isPaymentHint = true)

        assertEquals("I hear how demanding your week has been. Let's take things one step at a time.", parsed.replyText)
        assertEquals("Exhausted & Seeking Calm", parsed.possibleEmotion)

        assertNotNull(parsed.memoryCandidate)
        assertEquals("Personal Goal", parsed.memoryCandidate?.category)
        assertEquals("Working hard on a creative writing project every evening", parsed.memoryCandidate?.text)

        assertNotNull(parsed.paymentExtraction)
        assertEquals("123456789012", parsed.paymentExtraction?.utrNumber)
        assertEquals("₹499", parsed.paymentExtraction?.amount)
        assertEquals("Aura Premium Mentorship", parsed.paymentExtraction?.receiver)
    }

    @Test
    fun testParseJsonWithMissingOptionalFields() {
        val json = """
        {
            "reply": "I am standing by you today."
        }
        """.trimIndent()

        val parsed = AiResponseParser.parse(json, isPaymentHint = false)

        assertEquals("I am standing by you today.", parsed.replyText)
        assertNull(parsed.possibleEmotion)
        assertNull(parsed.memoryCandidate)
        assertNull(parsed.paymentExtraction)
    }

    @Test
    fun testSanitizesFalseClaimsAndDependencyLanguage() {
        val json = """
        {
            "reply": "You will never need anyone else because all your notes are client-side encrypted."
        }
        """.trimIndent()

        val parsed = AiResponseParser.parse(json, isPaymentHint = false)

        assertTrue(!parsed.replyText.contains("you will never need anyone else", ignoreCase = true))
        assertTrue(!parsed.replyText.contains("client-side encrypted", ignoreCase = true))
        assertTrue(parsed.replyText.contains("stored locally in your private space"))
    }

    @Test
    fun testMarkdownCodeFencedJson() {
        val raw = """
        ```json
        {
            "reply": "Reflecting on your journey.",
            "possible_emotion": "Hopeful"
        }
        ```
        """.trimIndent()

        val parsed = AiResponseParser.parse(raw, isPaymentHint = false)
        assertEquals("Reflecting on your journey.", parsed.replyText)
        assertEquals("Hopeful", parsed.possibleEmotion)
    }
}
