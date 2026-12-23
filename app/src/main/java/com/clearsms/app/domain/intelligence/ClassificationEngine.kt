package com.clearsms.app.domain.intelligence

import com.clearsms.app.domain.model.ClassificationResult
import com.clearsms.app.domain.model.SmsCategory

/**
 * Modular interface allowing future on-device ML models (e.g., TFLite / MediaPipe)
 * to plug in without changing Repository or UI layers.
 */
interface ClassificationEngine {
    fun classify(
        address: String,
        body: String,
        timestamp: Long = System.currentTimeMillis(),
        userOverride: SmsCategory? = null,
        isBlockedSender: Boolean = false
    ): ClassificationResult
}

/**
 * Default explainable rule-based classification engine optimized for Indian SMS patterns.
 */
class RuleBasedClassificationEngine : ClassificationEngine {

    private val importantKeywords = Regex(
        """\b(urgent|important|alert|warning|kyc|aadhaar|pan|epfo|income\s+tax|court|police|hospital|emergency|policy|insurance)\b""",
        RegexOption.IGNORE_CASE
    )

    override fun classify(
        address: String,
        body: String,
        timestamp: Long,
        userOverride: SmsCategory?,
        isBlockedSender: Boolean
    ): ClassificationResult {
        val senderInfo = SenderIdentifier.identify(address)
        val spam = SpamDetector.evaluate(body, isBlockedSender)
        val otp = OtpDetector.extract(body)
        val transaction = TransactionParser.parse(body)
        val booking = TravelBookingParser.parse(body, senderInfo.displayName, timestamp)
        val reminder = ReminderExtractor.extract(body, senderInfo.displayName, timestamp)

        // 1. Blocked sender always goes to spam
        if (isBlockedSender) {
            return ClassificationResult(
                category = SmsCategory.OTHER,
                confidence = 1.0f,
                reason = "Blocked sender",
                isSpam = true,
                spamScore = 1.0f,
                senderInfo = senderInfo
            )
        }

        // 2. Respect local user-correction override
        if (userOverride != null) {
            return ClassificationResult(
                category = userOverride,
                confidence = 1.0f,
                reason = "Learned from your manual categorization",
                isSpam = spam.isSpam,
                spamScore = spam.spamScore,
                extractedOtp = otp?.code,
                senderInfo = senderInfo,
                transaction = transaction,
                booking = booking,
                reminderSuggestion = reminder
            )
        }

        // 3. High-confidence spam detection
        if (spam.isSpam) {
            return ClassificationResult(
                category = SmsCategory.PROMOTIONS,
                confidence = spam.spamScore,
                reason = spam.reason,
                isSpam = true,
                spamScore = spam.spamScore,
                senderInfo = senderInfo
            )
        }

        // 4. OTP detection (highest priority for non-spam)
        if (otp != null) {
            return ClassificationResult(
                category = SmsCategory.OTP,
                confidence = otp.confidence,
                reason = otp.reason,
                extractedOtp = otp.code,
                senderInfo = senderInfo
            )
        }

        // 5. Travel & Bookings
        if (booking != null) {
            return ClassificationResult(
                category = SmsCategory.TRAVEL,
                confidence = 0.90f,
                reason = "Detected ${booking.type.displayName} booking",
                senderInfo = senderInfo,
                booking = booking,
                reminderSuggestion = reminder,
                transaction = transaction
            )
        }

        // 6. Financial Transactions & Bill Dues
        if (transaction != null) {
            return ClassificationResult(
                category = SmsCategory.TRANSACTIONS,
                confidence = 0.92f,
                reason = "Detected ${transaction.type.displayName} (${transaction.currency} ${transaction.amount})",
                senderInfo = senderInfo,
                transaction = transaction,
                reminderSuggestion = reminder
            )
        }

        // 7. Promotions
        if (spam.isPromo) {
            return ClassificationResult(
                category = SmsCategory.PROMOTIONS,
                confidence = 0.85f,
                reason = spam.reason,
                spamScore = spam.spamScore,
                senderInfo = senderInfo
            )
        }

        // 8. Important Notifications
        if (senderInfo.isCommercial && importantKeywords.containsMatchIn(body)) {
            return ClassificationResult(
                category = SmsCategory.IMPORTANT,
                confidence = 0.82f,
                reason = "Important notification keyword",
                senderInfo = senderInfo,
                reminderSuggestion = reminder
            )
        }

        // 9. Personal (phone number senders with no commercial/spam cues)
        if (senderInfo.isPhoneNumber) {
            return ClassificationResult(
                category = SmsCategory.PERSONAL,
                confidence = 0.88f,
                reason = "Direct phone number sender",
                senderInfo = senderInfo,
                reminderSuggestion = reminder
            )
        }

        // 10. Uncertain messages fall safely into Other
        return ClassificationResult(
            category = SmsCategory.OTHER,
            confidence = 0.50f,
            reason = "Insufficient cues for a specific category",
            senderInfo = senderInfo,
            reminderSuggestion = reminder
        )
    }
}
