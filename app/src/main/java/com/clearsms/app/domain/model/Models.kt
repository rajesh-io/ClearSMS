package com.clearsms.app.domain.model

enum class SmsCategory(val displayName: String) {
    PERSONAL("Personal"),
    TRANSACTIONS("Transactions"),
    PROMOTIONS("Promotions"),
    OTP("OTP & Auth"),
    IMPORTANT("Important"),
    TRAVEL("Travel & Bookings"),
    OTHER("Other")
}

enum class DeliveryStatus {
    RECEIVED,
    PENDING,
    SENT,
    DELIVERED,
    FAILED
}

enum class ReminderStatus {
    SUGGESTED,
    CONFIRMED,
    COMPLETED,
    DISMISSED
}

enum class ReminderRecurrence(val label: String) {
    NONE("Once"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

enum class BookingType(val displayName: String) {
    TRAIN("Train"),
    FLIGHT("Flight"),
    BUS("Bus"),
    HOTEL("Hotel"),
    MOVIE("Movie"),
    DELIVERY("Delivery")
}

enum class TransactionType(val displayName: String) {
    DEBIT("Debit"),
    CREDIT("Credit"),
    BILL_DUE("Bill Due"),
    REFUND("Refund")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark")
}

data class SmsMessage(
    val id: Long = 0,
    val platformId: Long? = null,
    val threadId: Long,
    val address: String,
    val senderHeader: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean,
    val isStarred: Boolean = false,
    val isArchived: Boolean = false,
    val isSpam: Boolean = false,
    val category: SmsCategory = SmsCategory.OTHER,
    val confidence: Float = 0f,
    val classificationReason: String = "",
    val extractedOtp: String? = null,
    val deliveryStatus: DeliveryStatus = DeliveryStatus.RECEIVED
)

data class Conversation(
    val threadId: Long,
    val address: String,
    val displayName: String,
    val lastMessageBody: String,
    val lastMessageTimestamp: Long,
    val lastCategory: SmsCategory,
    val unreadCount: Int,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isSpam: Boolean = false,
    val isBlocked: Boolean = false,
    val messageCount: Int = 0
)

data class Reminder(
    val id: Long = 0,
    val sourceMessageId: Long? = null,
    val title: String,
    val description: String,
    val dueAt: Long,
    val category: String,
    val recurrence: ReminderRecurrence = ReminderRecurrence.NONE,
    val status: ReminderStatus = ReminderStatus.SUGGESTED,
    val isAutoDetected: Boolean = false,
    val dedupKey: String = ""
)

data class TravelBooking(
    val id: Long = 0,
    val sourceMessageId: Long? = null,
    val type: BookingType,
    val referenceNumber: String,
    val provider: String,
    val title: String,
    val origin: String? = null,
    val destination: String? = null,
    val travelDate: Long? = null,
    val rawSnippet: String,
    val officialUrl: String? = null
)

data class TransactionRecord(
    val id: Long = 0,
    val sourceMessageId: Long? = null,
    val type: TransactionType,
    val amount: Double,
    val currency: String = "INR",
    val merchant: String? = null,
    val accountLast4: String? = null,
    val timestamp: Long,
    val sender: String,
    val isUserCorrected: Boolean = false
)

data class BlockedSender(
    val address: String,
    val reason: String,
    val blockedAt: Long,
    val reportCount: Int = 1
)

data class ClassificationResult(
    val category: SmsCategory,
    val confidence: Float,
    val reason: String,
    val isSpam: Boolean = false,
    val spamScore: Float = 0f,
    val extractedOtp: String? = null,
    val senderInfo: SenderInfo? = null,
    val transaction: ParsedTransaction? = null,
    val booking: ParsedBooking? = null,
    val reminderSuggestion: ParsedReminder? = null
)

data class SenderInfo(
    val rawAddress: String,
    val normalizedKey: String,
    val shortCode: String,
    val displayName: String,
    val isCommercial: Boolean,
    val isPhoneNumber: Boolean
)

data class ParsedTransaction(
    val type: TransactionType,
    val amount: Double,
    val currency: String = "INR",
    val merchant: String? = null,
    val accountLast4: String? = null
)

data class ParsedBooking(
    val type: BookingType,
    val referenceNumber: String,
    val provider: String,
    val title: String,
    val origin: String? = null,
    val destination: String? = null,
    val travelDate: Long? = null,
    val officialUrl: String? = null
)

data class ParsedReminder(
    val title: String,
    val description: String,
    val dueAt: Long,
    val category: String,
    val dedupKey: String
)

data class SearchFilter(
    val query: String = "",
    val category: SmsCategory? = null,
    val otpOnly: Boolean = false,
    val dateFrom: Long? = null,
    val dateTo: Long? = null
)

data class BackupProgress(
    val isRunning: Boolean = false,
    val percent: Int = 0,
    val message: String = "",
    val isError: Boolean = false,
    val completedCount: Int? = null
)

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val autoCategorize: Boolean = true,
    val otpExpiryMinutes: Int = 15,
    val biometricLockEnabled: Boolean = false,
    val offlinePassbookEnabled: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val appLanguage: String = "en"
)

data class PassbookSummary(
    val totalDebited: Double = 0.0,
    val totalCredited: Double = 0.0,
    val transactionCount: Int = 0,
    val billDueCount: Int = 0
)
