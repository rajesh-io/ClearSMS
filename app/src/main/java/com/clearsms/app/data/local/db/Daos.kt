package com.clearsms.app.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.clearsms.app.domain.model.DeliveryStatus
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SmsCategory
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY timestamp ASC")
    fun observeMessagesForThread(threadId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isSpam = 0 AND isArchived = 0 AND category = :category ORDER BY timestamp DESC")
    fun observeMessagesByCategory(category: SmsCategory): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE category = 'OTP' AND extractedOtp IS NOT NULL AND isSpam = 0 ORDER BY timestamp DESC")
    fun observeOtpMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isStarred = 1 ORDER BY timestamp DESC")
    fun observeStarredMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isSpam = 1 ORDER BY timestamp DESC")
    fun observeSpamMessages(): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE isArchived = 1 ORDER BY timestamp DESC")
    fun observeArchivedMessages(): Flow<List<MessageEntity>>

    @Query("""
        SELECT * FROM messages
        WHERE (:query = '' OR body LIKE '%' || :query || '%' OR address LIKE '%' || :query || '%' OR senderHeader LIKE '%' || :query || '%' OR COALESCE(extractedOtp, '') LIKE '%' || :query || '%')
        AND (:category IS NULL OR category = :category)
        AND (:otpOnly = 0 OR (category = 'OTP' AND extractedOtp IS NOT NULL))
        AND (:dateFrom IS NULL OR timestamp >= :dateFrom)
        AND (:dateTo IS NULL OR timestamp <= :dateTo)
        ORDER BY timestamp DESC
        LIMIT 200
    """)
    fun searchMessages(
        query: String,
        category: SmsCategory?,
        otpOnly: Boolean,
        dateFrom: Long?,
        dateTo: Long?
    ): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages ORDER BY timestamp DESC")
    suspend fun getAllMessages(): List<MessageEntity>

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    suspend fun getMessageById(id: Long): MessageEntity?

    @Query("SELECT MAX(timestamp) FROM messages WHERE platformId IS NOT NULL")
    suspend fun getLatestPlatformTimestamp(): Long?

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId")
    suspend fun countForThread(threadId: Long): Int

    @Query("SELECT COUNT(*) FROM messages WHERE threadId = :threadId AND isRead = 0 AND isSpam = 0")
    suspend fun unreadCountForThread(threadId: Long): Int

    @Query("SELECT * FROM messages WHERE threadId = :threadId ORDER BY timestamp DESC LIMIT 1")
    suspend fun getLatestMessageForThread(threadId: Long): MessageEntity?

    @Query("SELECT COUNT(*) FROM messages")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE isSpam = 1")
    fun observeSpamCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM messages WHERE category = 'OTP' AND extractedOtp IS NOT NULL")
    fun observeOtpCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<MessageEntity>): List<Long>

    @Query("UPDATE messages SET isRead = 1 WHERE threadId = :threadId AND isRead = 0")
    suspend fun markThreadRead(threadId: Long)

    @Query("UPDATE messages SET isRead = :isRead WHERE id = :messageId")
    suspend fun setReadStatus(messageId: Long, isRead: Boolean)

    @Query("UPDATE messages SET isStarred = :starred WHERE id = :messageId")
    suspend fun setStarred(messageId: Long, starred: Boolean)

    @Query("UPDATE messages SET isArchived = :archived WHERE threadId = :threadId")
    suspend fun setThreadArchived(threadId: Long, archived: Boolean)

    @Query("UPDATE messages SET isSpam = :isSpam WHERE id = :messageId")
    suspend fun setMessageSpam(messageId: Long, isSpam: Boolean)

    @Query("UPDATE messages SET isSpam = :isSpam WHERE address = :address")
    suspend fun setSpamForAddress(address: String, isSpam: Boolean)

    @Query("UPDATE messages SET category = :category, confidence = 1.0, classificationReason = 'Manually categorized' WHERE id = :messageId")
    suspend fun updateMessageCategory(messageId: Long, category: SmsCategory)

    @Query("UPDATE messages SET category = :category, confidence = 1.0, classificationReason = 'Learned from manual choice' WHERE address = :address")
    suspend fun updateAddressCategory(address: String, category: SmsCategory)

    @Query("UPDATE messages SET deliveryStatus = :status WHERE id = :messageId")
    suspend fun updateDeliveryStatus(messageId: Long, status: DeliveryStatus)

    @Query("DELETE FROM messages WHERE id = :messageId")
    suspend fun deleteMessage(messageId: Long)

    @Query("DELETE FROM messages WHERE threadId = :threadId")
    suspend fun deleteThreadMessages(threadId: Long)

    @Query("DELETE FROM messages")
    suspend fun deleteAllMessages()

    @Query("SELECT EXISTS(SELECT 1 FROM messages WHERE address = :address AND timestamp = :timestamp AND body = :body)")
    suspend fun existsDuplicate(address: String, timestamp: Long, body: String): Boolean
}

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversations WHERE isSpam = 0 AND isArchived = 0 ORDER BY isPinned DESC, lastMessageTimestamp DESC")
    fun observeActiveConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isSpam = 0 AND isArchived = 0 AND lastCategory = :category ORDER BY isPinned DESC, lastMessageTimestamp DESC")
    fun observeConversationsByCategory(category: SmsCategory): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isArchived = 1 AND isSpam = 0 ORDER BY lastMessageTimestamp DESC")
    fun observeArchivedConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE isSpam = 1 ORDER BY lastMessageTimestamp DESC")
    fun observeSpamConversations(): Flow<List<ConversationEntity>>

    @Query("SELECT * FROM conversations WHERE threadId = :threadId LIMIT 1")
    suspend fun getByThreadId(threadId: Long): ConversationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(conversation: ConversationEntity)

    @Query("UPDATE conversations SET unreadCount = 0 WHERE threadId = :threadId")
    suspend fun clearUnread(threadId: Long)

    @Query("UPDATE conversations SET isPinned = :pinned WHERE threadId = :threadId")
    suspend fun setPinned(threadId: Long, pinned: Boolean)

    @Query("UPDATE conversations SET isArchived = :archived WHERE threadId = :threadId")
    suspend fun setArchived(threadId: Long, archived: Boolean)

    @Query("UPDATE conversations SET isSpam = :isSpam, isBlocked = :isBlocked WHERE address = :address")
    suspend fun setSpamBlockedForAddress(address: String, isSpam: Boolean, isBlocked: Boolean)

    @Query("DELETE FROM conversations WHERE threadId = :threadId")
    suspend fun deleteConversation(threadId: Long)

    @Query("DELETE FROM conversations")
    suspend fun deleteAll()

    @Query("SELECT SUM(unreadCount) FROM conversations WHERE isSpam = 0 AND isArchived = 0")
    fun observeTotalUnread(): Flow<Int?>
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE status != 'DISMISSED' ORDER BY CASE status WHEN 'SUGGESTED' THEN 0 WHEN 'CONFIRMED' THEN 1 ELSE 2 END, dueAt ASC")
    fun observeAllActiveAndSuggested(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status = :status ORDER BY dueAt ASC")
    fun observeByStatus(status: ReminderStatus): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Query("UPDATE reminders SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: Long, status: ReminderStatus)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReminderEntity?

    @Query("SELECT * FROM reminders")
    suspend fun getAll(): List<ReminderEntity>
}

@Dao
interface TravelBookingDao {
    @Query("SELECT * FROM travel_bookings ORDER BY COALESCE(travelDate, 0) DESC, id DESC")
    fun observeAll(): Flow<List<TravelBookingEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM travel_bookings WHERE referenceNumber = :ref AND type = :type)")
    suspend fun exists(ref: String, type: String): Boolean

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(booking: TravelBookingEntity): Long

    @Query("DELETE FROM travel_bookings WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface TransactionRecordDao {
    @Query("SELECT * FROM transaction_records ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionRecordEntity>>

    @Query("SELECT * FROM transaction_records WHERE sourceMessageId = :messageId LIMIT 1")
    suspend fun getBySourceMessageId(messageId: Long): TransactionRecordEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(record: TransactionRecordEntity): Long

    @Update
    suspend fun update(record: TransactionRecordEntity)

    @Query("DELETE FROM transaction_records")
    suspend fun deleteAll()
}

@Dao
interface BlockedSenderDao {
    @Query("SELECT * FROM blocked_senders ORDER BY blockedAt DESC")
    fun observeAll(): Flow<List<BlockedSenderEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM blocked_senders WHERE address = :address)")
    suspend fun isBlocked(address: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun block(sender: BlockedSenderEntity)

    @Query("DELETE FROM blocked_senders WHERE address = :address")
    suspend fun unblock(address: String)
}

@Dao
interface CategoryOverrideDao {
    @Query("SELECT category FROM category_overrides WHERE normalizedSenderKey = :key LIMIT 1")
    suspend fun getOverride(key: String): SmsCategory?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setOverride(override: CategoryOverrideEntity)

    @Query("DELETE FROM category_overrides")
    suspend fun clearAll()
}

@Dao
interface SearchHistoryDao {
    @Query("SELECT * FROM search_history ORDER BY searchedAt DESC LIMIT 12")
    fun observeRecent(): Flow<List<SearchHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: SearchHistoryEntity)

    @Query("DELETE FROM search_history")
    suspend fun clearAll()
}
