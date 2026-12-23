package com.clearsms.app.domain.intelligence

import com.clearsms.app.domain.model.ParsedReminder

/**
 * Extracts actionable reminder suggestions (bills, renewals, appointments, travel, deliveries).
 * Suggestions are always created with SUGGESTED status so the user can confirm, edit, or dismiss.
 */
object ReminderExtractor {

    private val billDueRegex = Regex(
        """\b(electricity\s+bill|power\s+bill|credit\s+card\s+bill|bill\s+(?:is\s+)?due|payment\s+due|emi\s+due|due\s+(?:on|by|date)|last\s+date)\b""",
        RegexOption.IGNORE_CASE
    )
    private val appointmentRegex = Regex(
        """\b(appointment|check-?up|meeting|interview|scheduled\s+(?:for|on))\b""",
        RegexOption.IGNORE_CASE
    )
    private val renewalRegex = Regex(
        """\b(renew(?:al)?|subscription|plan\s+expires|recharge\s+due|expiring\s+on)\b""",
        RegexOption.IGNORE_CASE
    )
    private val travelRegex = Regex(
        """\b(pnr|flight|train|boarding|check-?in|bus\s+ticket)\b""",
        RegexOption.IGNORE_CASE
    )

    fun extract(
        body: String,
        senderDisplayName: String,
        messageTimestamp: Long
    ): ParsedReminder? {
        if (body.isBlank()) return null

        val category = when {
            billDueRegex.containsMatchIn(body) -> "Bill Payment"
            appointmentRegex.containsMatchIn(body) -> "Appointment"
            renewalRegex.containsMatchIn(body) -> "Renewal"
            travelRegex.containsMatchIn(body) -> "Travel"
            else -> return null
        }

        val dueAt = DateTimeParser.extractTimestamp(body, messageTimestamp) ?: return null
        val title = when (category) {
            "Bill Payment" -> "$senderDisplayName bill due"
            "Appointment" -> "Appointment — $senderDisplayName"
            "Renewal" -> "Renewal — $senderDisplayName"
            "Travel" -> "Travel — $senderDisplayName"
            else -> "Reminder — $senderDisplayName"
        }

        val snippet = body.trim().replace("\n", " ").take(140)
        val dayBucket = dueAt / (24L * 60L * 60L * 1000L)
        val dedupKey = "${senderDisplayName.lowercase()}|$category|$dayBucket"

        return ParsedReminder(
            title = title,
            description = snippet,
            dueAt = dueAt,
            category = category,
            dedupKey = dedupKey
        )
    }
}
