package com.clearsms.app.domain.repository

import android.net.Uri
import com.clearsms.app.domain.model.BackupProgress
import com.clearsms.app.domain.model.BlockedSender
import com.clearsms.app.domain.model.Conversation
import com.clearsms.app.domain.model.Reminder
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SearchFilter
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.SmsMessage
import com.clearsms.app.domain.model.TransactionRecord
import com.clearsms.app.domain.model.TravelBooking
import kotlinx.coroutines.flow.Flow

interface SmsRepository {
    fun observeConversations(category: SmsCategory? = null): Flow<List<Conversation>>
    fun observeArchivedConversations(): Flow<List<Conversation>>
    fun observeSpamConversations(): Flow<List<Conversation>>
    fun observeMessages(threadId: Long): Flow<List<SmsMessage>>
    fun observeOtpMessages(): Flow<List<SmsMessage>>
    fun observeStarredMessages(): Flow<List<SmsMessage>>
    fun observeSpamMessages(): Flow<List<SmsMessage>>
    fun observeTotalUnread(): Flow<Int>
    fun observeTotalMessageCount(): Flow<Int>
    fun observeSpamCount(): Flow<Int>
    fun observeOtpCount(): Flow<Int>
    fun searchMessages(filter: SearchFilter): Flow<List<SmsMessage>>
    fun observeRecentSearches(): Flow<List<String>>
    suspend fun recordSearch(query: String)
    suspend fun clearSearchHistory()

    suspend fun syncFromDeviceSms(): Int
    suspend fun ingestIncomingSms(address: String, body: String, timestamp: Long = System.currentTimeMillis()): SmsMessage
    suspend fun sendSms(address: String, body: String, existingThreadId: Long? = null): Result<SmsMessage>
    suspend fun seedSyntheticDemoMessages(): Int

    suspend fun markThreadRead(threadId: Long)
    suspend fun toggleStar(messageId: Long, starred: Boolean)
    suspend fun archiveThread(threadId: Long, archived: Boolean)
    suspend fun deleteThread(threadId: Long)
    suspend fun deleteMessage(messageId: Long, threadId: Long)
    suspend fun moveMessageCategory(messageId: Long, address: String, newCategory: SmsCategory, applyToSender: Boolean)
    suspend fun markMessageAsSpam(messageId: Long, address: String, isSpam: Boolean)
    suspend fun blockSender(address: String, reason: String = "Blocked by user")
    suspend fun unblockSender(address: String)
    fun observeBlockedSenders(): Flow<List<BlockedSender>>

    fun observeReminders(): Flow<List<Reminder>>
    suspend fun saveReminder(title: String, description: String, dueAt: Long, category: String, recurrence: ReminderRecurrence, status: ReminderStatus = ReminderStatus.CONFIRMED): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun updateReminderStatus(id: Long, status: ReminderStatus)
    suspend fun deleteReminder(id: Long)

    fun observeTravelBookings(): Flow<List<TravelBooking>>
    fun observeTransactions(): Flow<List<TransactionRecord>>
    suspend fun updateTransactionEstimate(record: TransactionRecord)

    fun observeBackupProgress(): Flow<BackupProgress>
    suspend fun exportBackup(targetUri: Uri, passphrase: String?): Result<Int>
    suspend fun importBackup(sourceUri: Uri, passphrase: String?): Result<Int>
    suspend fun clearAllLocalData()
}
