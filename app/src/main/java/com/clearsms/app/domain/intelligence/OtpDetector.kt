package com.clearsms.app.domain.intelligence

/**
 * High-precision, explainable OTP detector designed to avoid false positives
 * on transaction amounts, PNR numbers, account digits, or years.
 */
object OtpDetector {

    private val otpKeywords = Regex(
        """\b(otp|one[\s-]?time\s+password|verification\s+code|security\s+code|auth(?:entication)?\s+code|passcode|login\s+code|2fa|cvv\s+otp|mpin\s+otp|ओटीपी)\b""",
        RegexOption.IGNORE_CASE
    )

    private val doNotShareHint = Regex(
        """\b(do\s+not\s+share|never\s+share|valid\s+for\s+\d+\s*(?:min|sec|minute|second)|confidential|expires\s+in)\b""",
        RegexOption.IGNORE_CASE
    )

    private val codeNearKeyword = Regex(
        """(?:otp|code|passcode|password|pin|ओटीपी)[\s:is\-]*(?:for\s+\w+\s+is\s*)?([0-9]{4,8})\b""",
        RegexOption.IGNORE_CASE
    )

    private val codeBeforeKeyword = Regex(
        """\b([0-9]{4,8})\s+(?:is\s+your|is\s+the)\s+(?:otp|one[\s-]?time|verification|security|login|auth)""",
        RegexOption.IGNORE_CASE
    )

    private val falsePositiveContext = Regex(
        """\b(pnr|order\s*(?:id|no)|ref(?:erence)?\s*(?:no|id)|txn\s*(?:id|no)|rs\.?|inr|₹|credited|debited\s+by\s+rs)\b""",
        RegexOption.IGNORE_CASE
    )

    data class OtpResult(val code: String, val confidence: Float, val reason: String)

    fun extract(body: String): OtpResult? {
        if (body.isBlank()) return null

        val hasOtpKeyword = otpKeywords.containsMatchIn(body)
        val hasDoNotShare = doNotShareHint.containsMatchIn(body)

        // Strict guard: never trigger OTP on pure transaction/PNR messages without explicit OTP wording
        if (!hasOtpKeyword) return null

        val matchedCode = codeBeforeKeyword.find(body)?.groupValues?.get(1)
            ?: codeNearKeyword.find(body)?.groupValues?.get(1)
            ?: run {
                // Fallback: look for a standalone 4-8 digit number not preceded by currency or PNR
                val candidates = Regex("""(?<!\d)([0-9]{4,8})(?!\d)""").findAll(body).map { match ->
                    val prefix = body.substring((match.range.first - 14).coerceAtLeast(0), match.range.first)
                    match.groupValues[1] to prefix
                }.filter { (code, prefix) ->
                    val isLikelyYear = code.length == 4 && code.toIntOrNull() in 2020..2035 &&
                        (prefix.contains("-") || prefix.contains("/"))
                    val isMoneyOrRef = falsePositiveContext.containsMatchIn(prefix)
                    !isLikelyYear && !isMoneyOrRef
                }.toList()
                candidates.firstOrNull()?.first
            }

        if (matchedCode == null) return null

        val confidence = when {
            hasOtpKeyword && hasDoNotShare -> 0.98f
            hasOtpKeyword -> 0.90f
            else -> 0.70f
        }
        val reason = if (hasDoNotShare) {
            "Matched OTP keyword + security notice"
        } else {
            "Matched OTP keyword"
        }
        return OtpResult(code = matchedCode, confidence = confidence, reason = reason)
    }
}
