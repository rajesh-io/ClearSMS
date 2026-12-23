package com.clearsms.app.domain.intelligence

/**
 * Rule-based local spam & promotional detector.
 * Scores suspicious links, urgency scams, loan/casino spam, and marketing cues.
 * Never auto-deletes messages.
 */
object SpamDetector {

    private val highRiskPatterns = listOf(
        Regex("""\b(won\s+(?:rs|inr|₹|\$|lottery|prize|jackpot)|lucky\s+draw|claim\s+your\s+prize)\b""", RegexOption.IGNORE_CASE) to 0.65f,
        Regex("""\b(kyc\s+(?:suspended|blocked|expired)|account\s+will\s+be\s+blocked|update\s+pan\s+immediately)\b""", RegexOption.IGNORE_CASE) to 0.60f,
        Regex("""\b(rummy|teen\s*patti|casino|betting|bonus\s+cash|play\s+and\s+win)\b""", RegexOption.IGNORE_CASE) to 0.55f,
        Regex("""\b(instant\s+personal\s+loan|pre-?approved\s+loan|zero\s+paperwork\s+loan|loan\s+upto)\b""", RegexOption.IGNORE_CASE) to 0.40f,
        Regex("""\b(click\s+here\s+immediately|urgent\s+verification|http://\S+|bit\.ly/\S+|tinyurl\.com/\S+)\b""", RegexOption.IGNORE_CASE) to 0.30f,
        Regex("""\b(work\s+from\s+home.*earn|daily\s+income|part[\s-]time\s+job.*whatsapp)\b""", RegexOption.IGNORE_CASE) to 0.60f
    )

    private val promoPatterns = Regex(
        """\b(flat\s+\d+%\s+off|up\s+to\s+\d+%\s+off|mega\s+sale|exclusive\s+offer|use\s+code|coupon|limited\s+period\s+offer|shop\s+now|cashback\s+offer|discount|t&c\s+apply|unsubscribe)\b""",
        RegexOption.IGNORE_CASE
    )

    data class SpamResult(val spamScore: Float, val isSpam: Boolean, val isPromo: Boolean, val reason: String)

    fun evaluate(body: String, isBlockedSender: Boolean): SpamResult {
        if (isBlockedSender) {
            return SpamResult(1.0f, isSpam = true, isPromo = false, reason = "Sender is blocked")
        }
        var score = 0f
        val reasons = mutableListOf<String>()
        for ((regex, weight) in highRiskPatterns) {
            if (regex.containsMatchIn(body)) {
                score += weight
                reasons += regex.pattern.take(28)
            }
        }
        val clamped = score.coerceAtMost(1.0f)
        val isPromo = promoPatterns.containsMatchIn(body)
        val isSpam = clamped >= 0.60f
        val reason = when {
            isSpam -> "Suspicious spam indicators detected (${(clamped * 100).toInt()}%)"
            isPromo -> "Promotional keywords detected"
            else -> ""
        }
        return SpamResult(clamped, isSpam, isPromo, reason)
    }
}
