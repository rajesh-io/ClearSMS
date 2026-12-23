package com.clearsms.app.domain.intelligence

import com.clearsms.app.domain.model.ParsedTransaction
import com.clearsms.app.domain.model.TransactionType

/**
 * Local-only SMS transaction parser. Never connects to any banking API or service.
 * Extracted values are always treated as user-editable estimates.
 */
object TransactionParser {

    private val amountRegex = Regex(
        """(?:rs\.?|inr|₹)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )
    private val debitRegex = Regex("""\b(debited|spent|paid|withdrawn|sent|deducted|purchase|upi\s+txn)\b""", RegexOption.IGNORE_CASE)
    private val creditRegex = Regex("""\b(credited|received|deposited|salary|cashback\s+credited)\b""", RegexOption.IGNORE_CASE)
    private val refundRegex = Regex("""\b(refund(?:ed)?|reversed|reversal)\b""", RegexOption.IGNORE_CASE)
    private val billDueRegex = Regex("""\b(bill\s+(?:is\s+)?due|amount\s+due|payment\s+due|minimum\s+due|total\s+due|emi\s+due|due\s+date)\b""", RegexOption.IGNORE_CASE)
    private val accountRegex = Regex("""(?:a/c|acct|account|card|ending)[\s.*xX-]*([0-9]{4})\b""", RegexOption.IGNORE_CASE)
    private val merchantRegex = Regex("""(?:at|to|towards|info:?\s*upi/[\w]+/)\s*([A-Za-z0-9 &._-]{2,28})(?:\s+on|\s+ref|\s+avl|\s+via|[.,]|$)""", RegexOption.IGNORE_CASE)

    fun parse(body: String): ParsedTransaction? {
        if (body.isBlank()) return null

        val amountStr = amountRegex.find(body)?.groupValues?.get(1)?.replace(",", "")
        val amount = amountStr?.toDoubleOrNull()

        val type = when {
            refundRegex.containsMatchIn(body) -> TransactionType.REFUND
            billDueRegex.containsMatchIn(body) -> TransactionType.BILL_DUE
            debitRegex.containsMatchIn(body) -> TransactionType.DEBIT
            creditRegex.containsMatchIn(body) -> TransactionType.CREDIT
            else -> return null
        }

        if (amount == null || amount <= 0.0) return null

        val accountLast4 = accountRegex.find(body)?.groupValues?.get(1)
        val merchant = merchantRegex.find(body)?.groupValues?.get(1)?.trim()
            ?.takeIf { it.length in 2..28 && !it.equals("your", ignoreCase = true) }

        return ParsedTransaction(
            type = type,
            amount = amount,
            currency = "INR",
            merchant = merchant,
            accountLast4 = accountLast4
        )
    }
}
