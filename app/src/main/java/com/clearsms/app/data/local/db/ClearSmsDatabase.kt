package com.clearsms.app.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.clearsms.app.domain.model.BookingType
import com.clearsms.app.domain.model.DeliveryStatus
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.TransactionType

class ClearSmsConverters {
    @TypeConverter fun fromCategory(v: SmsCategory): String = v.name
    @TypeConverter fun toCategory(v: String): SmsCategory = runCatching { SmsCategory.valueOf(v) }.getOrDefault(SmsCategory.OTHER)

    @TypeConverter fun fromDelivery(v: DeliveryStatus): String = v.name
    @TypeConverter fun toDelivery(v: String): DeliveryStatus = runCatching { DeliveryStatus.valueOf(v) }.getOrDefault(DeliveryStatus.RECEIVED)

    @TypeConverter fun fromReminderStatus(v: ReminderStatus): String = v.name
    @TypeConverter fun toReminderStatus(v: String): ReminderStatus = runCatching { ReminderStatus.valueOf(v) }.getOrDefault(ReminderStatus.SUGGESTED)

    @TypeConverter fun fromRecurrence(v: ReminderRecurrence): String = v.name
    @TypeConverter fun toRecurrence(v: String): ReminderRecurrence = runCatching { ReminderRecurrence.valueOf(v) }.getOrDefault(ReminderRecurrence.NONE)

    @TypeConverter fun fromBookingType(v: BookingType): String = v.name
    @TypeConverter fun toBookingType(v: String): BookingType = runCatching { BookingType.valueOf(v) }.getOrDefault(BookingType.TRAIN)

    @TypeConverter fun fromTransactionType(v: TransactionType): String = v.name
    @TypeConverter fun toTransactionType(v: String): TransactionType = runCatching { TransactionType.valueOf(v) }.getOrDefault(TransactionType.DEBIT)
}

@Database(
    entities = [
        MessageEntity::class,
        ConversationEntity::class,
        ReminderEntity::class,
        TravelBookingEntity::class,
        TransactionRecordEntity::class,
        BlockedSenderEntity::class,
        CategoryOverrideEntity::class,
        SearchHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(ClearSmsConverters::class)
abstract class ClearSmsDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun conversationDao(): ConversationDao
    abstract fun reminderDao(): ReminderDao
    abstract fun travelBookingDao(): TravelBookingDao
    abstract fun transactionRecordDao(): TransactionRecordDao
    abstract fun blockedSenderDao(): BlockedSenderDao
    abstract fun categoryOverrideDao(): CategoryOverrideDao
    abstract fun searchHistoryDao(): SearchHistoryDao
}
