package com.clearsms.app.ui.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object FormattingUtils {
    private val shortTime = SimpleDateFormat("h:mm a", Locale.getDefault())
    private val shortDate = SimpleDateFormat("d MMM", Locale.getDefault())
    private val fullDateTime = SimpleDateFormat("d MMM yyyy, h:mm a", Locale.getDefault())
    private val dayOnly = SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault())

    fun formatRelative(timestamp: Long, now: Long = System.currentTimeMillis()): String {
        val diff = now - timestamp
        return when {
            diff < 60_000L -> "Just now"
            diff < 3_600_000L -> "${diff / 60_000L}m ago"
            diff < 86_400_000L -> shortTime.format(Date(timestamp))
            else -> shortDate.format(Date(timestamp))
        }
    }

    fun formatDateTime(timestamp: Long): String = fullDateTime.format(Date(timestamp))

    fun formatDate(timestamp: Long): String = dayOnly.format(Date(timestamp))

    fun formatCurrency(amount: Double, currency: String = "INR"): String {
        val locale = if (currency == "INR") Locale("en", "IN") else Locale.getDefault()
        return NumberFormat.getCurrencyInstance(locale).format(amount)
    }

    fun otpRemainingSeconds(timestamp: Long, expiryMinutes: Int, now: Long = System.currentTimeMillis()): Long {
        val expiresAt = timestamp + expiryMinutes * 60_000L
        return ((expiresAt - now) / 1000L).coerceAtLeast(0L)
    }
}
