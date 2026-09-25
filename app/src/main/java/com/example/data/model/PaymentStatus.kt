package com.example.data.model

enum class PaymentStatus {
    NONE,
    UPLOADED,
    OCR_EXTRACTED,
    PENDING_VERIFICATION,
    VERIFIED,
    REJECTED,
    NEEDS_REVIEW
}
