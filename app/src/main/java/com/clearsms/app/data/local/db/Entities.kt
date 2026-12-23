package com.clearsms.app.data.local.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.clearsms.app.domain.model.BookingType
import com.clearsms.app.domain.model.DeliveryStatus
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.TransactionType

@Entity(
    tableName = "messages",
    indices = [
        Index(value = ["platformId"], unique = true),
        Index(value = ["threadId", "timestamp"]),
        Index(value = ["category"]),
        Index(value = ["address"]),
        Index(value = ["isSpam"]),
        Index(value = ["isStarred"]),
        Index(value = ["isArchived"])
    ]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "conversations",
    indices = [
        Index(value = ["lastMessageTimestamp"]),
        Index(value = ["lastCategory"]),
        Index(value = ["isSpam"]),
        Index(value = ["isArchived"])
    ]
)
data class ConversationEntity(
    @PrimaryKey val threadId: Long,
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

@Entity(
    tableName = "reminders",
    indices = [
        Index(value = ["dedupKey"], unique = true),
        Index(value = ["status", "dueAt"])
    ]
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sourceMessageId: Long? = null,
    val title: String,
    val description: String,
    val dueAt: Long,
    val category: String,
    val recurrence: ReminderRecurrence = ReminderRecurrence.NONE,
    val status: ReminderStatus = ReminderStatus.SUGGESTED,
    val isAutoDetected: Boolean = false,
    val dedupKey: String
)

@Entity(
    tableName = "travel_bookings",
    indices = [
        Index(value = ["referenceNumber"]),
        Index(value = ["travelDate"])
    ]
)
data class TravelBookingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(
    tableName = "transaction_records",
    indices = [
        Index(value = ["timestamp"]),
        Index(value = ["type"])
    ]
)
data class TransactionRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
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

@Entity(tableName = "blocked_senders")
data class BlockedSenderEntity(
    @PrimaryKey val address: String,
    val reason: String,
    val blockedAt: Long,
    val reportCount: Int = 1
)

@Entity(tableName = "category_overrides")
data class CategoryOverrideEntity(
    @PrimaryKey val normalizedSenderKey: String,
    val category: SmsCategory,
    val updatedAt: Long
)

@Entity(tableName = "search_history")
data class SearchHistoryEntity(
    @PrimaryKey val query: String,
    val searchedAt: Long
)
