package com.clearsms.app.data.repository

import android.net.Uri
import com.clearsms.app.data.backup.BackupManager
import com.clearsms.app.data.local.db.BlockedSenderDao
import com.clearsms.app.data.local.db.BlockedSenderEntity
import com.clearsms.app.data.local.db.CategoryOverrideDao
import com.clearsms.app.data.local.db.CategoryOverrideEntity
import com.clearsms.app.data.local.db.ClearSmsDatabase
import com.clearsms.app.data.local.db.ConversationDao
import com.clearsms.app.data.local.db.ConversationEntity
import com.clearsms.app.data.local.db.MessageDao
import com.clearsms.app.data.local.db.MessageEntity
import com.clearsms.app.data.local.db.ReminderDao
import com.clearsms.app.data.local.db.ReminderEntity
import com.clearsms.app.data.local.db.SearchHistoryDao
import com.clearsms.app.data.local.db.SearchHistoryEntity
import com.clearsms.app.data.local.db.TransactionRecordDao
import com.clearsms.app.data.local.db.TransactionRecordEntity
import com.clearsms.app.data.local.db.TravelBookingDao
import com.clearsms.app.data.local.db.TravelBookingEntity
import com.clearsms.app.data.local.prefs.UserPreferencesRepository
import com.clearsms.app.data.telephony.ContactNameResolver
import com.clearsms.app.data.telephony.SmsContentReader
import com.clearsms.app.data.telephony.SmsSender
import com.clearsms.app.domain.intelligence.ClassificationEngine
import com.clearsms.app.domain.intelligence.SenderIdentifier
import com.clearsms.app.domain.model.BackupProgress
import com.clearsms.app.domain.model.BlockedSender
import com.clearsms.app.domain.model.Conversation
import com.clearsms.app.domain.model.DeliveryStatus
import com.clearsms.app.domain.model.Reminder
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SearchFilter
import com.clearsms.app.domain.model.SmsCategory
import com.clearsms.app.domain.model.SmsMessage
import com.clearsms.app.domain.model.TransactionRecord
import com.clearsms.app.domain.model.TravelBooking
import com.clearsms.app.domain.repository.SmsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class SmsRepositoryImpl @Inject constructor(
    private val database: ClearSmsDatabase,
    private val messageDao: MessageDao,
    private val conversationDao: ConversationDao,
    private val reminderDao: ReminderDao,
    private val travelBookingDao: TravelBookingDao,
    private val transactionRecordDao: TransactionRecordDao,
    private val blockedSenderDao: BlockedSenderDao,
    private val categoryOverrideDao: CategoryOverrideDao,
    private val searchHistoryDao: SearchHistoryDao,
    private val classificationEngine: ClassificationEngine,
    private val smsContentReader: SmsContentReader,
    private val contactNameResolver: ContactNameResolver,
    private val smsSender: SmsSender,
    private val backupManager: BackupManager,
    private val preferencesRepository: UserPreferencesRepository
) : SmsRepository {

    override fun observeConversations(category: SmsCategory?): Flow<List<Conversation>> {
        val source = if (category == null) {
            conversationDao.observeActiveConversations()
        } else {
            conversationDao.observeConversationsByCategory(category)
        }
        return source.map { list -> list.map { it.toDomain() } }
    }

    override fun observeArchivedConversations(): Flow<List<Conversation>> =
        conversationDao.observeArchivedConversations().map { list -> list.map { it.toDomain() } }

    override fun observeSpamConversations(): Flow<List<Conversation>> =
        conversationDao.observeSpamConversations().map { list -> list.map { it.toDomain() } }

    override fun observeMessages(threadId: Long): Flow<List<SmsMessage>> =
        messageDao.observeMessagesForThread(threadId).map { list -> list.map { it.toDomain() } }

    override fun observeOtpMessages(): Flow<List<SmsMessage>> =
        messageDao.observeOtpMessages().map { list -> list.map { it.toDomain() } }

    override fun observeStarredMessages(): Flow<List<SmsMessage>> =
        messageDao.observeStarredMessages().map { list -> list.map { it.toDomain() } }

    override fun observeSpamMessages(): Flow<List<SmsMessage>> =
        messageDao.observeSpamMessages().map { list -> list.map { it.toDomain() } }

    override fun observeTotalUnread(): Flow<Int> =
        conversationDao.observeTotalUnread().map { it ?: 0 }

    override fun observeTotalMessageCount(): Flow<Int> = messageDao.observeTotalCount()
    override fun observeSpamCount(): Flow<Int> = messageDao.observeSpamCount()
    override fun observeOtpCount(): Flow<Int> = messageDao.observeOtpCount()

    override fun searchMessages(filter: SearchFilter): Flow<List<SmsMessage>> =
        messageDao.searchMessages(
            query = filter.query.trim(),
            category = filter.category,
            otpOnly = filter.otpOnly,
            dateFrom = filter.dateFrom,
            dateTo = filter.dateTo
        ).map { list -> list.map { it.toDomain() } }

    override fun observeRecentSearches(): Flow<List<String>> =
        searchHistoryDao.observeRecent().map { list -> list.map { it.query } }

    override suspend fun recordSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length >= 2) {
            searchHistoryDao.upsert(SearchHistoryEntity(trimmed, System.currentTimeMillis()))
        }
    }

    override suspend fun clearSearchHistory() = searchHistoryDao.clearAll()

    override suspend fun syncFromDeviceSms(): Int = withContext(Dispatchers.IO) {
        val latestTs = messageDao.getLatestPlatformTimestamp()
        val incoming = smsContentReader.readSince(latestTs, limit = 1000)
        if (incoming.isEmpty()) return@withContext 0

        val autoCategorize = preferencesRepository.preferences.first().autoCategorize
        val touchedThreads = mutableSetOf<Long>()
        var insertedCount = 0

        for (record in incoming) {
            val senderInfo = SenderIdentifier.identify(record.address)
            val resolvedName = if (senderInfo.isPhoneNumber) {
                contactNameResolver.resolveDisplayName(record.address) ?: senderInfo.displayName
            } else senderInfo.displayName
            val isBlocked = blockedSenderDao.isBlocked(record.address)
            val override = categoryOverrideDao.getOverride(senderInfo.normalizedKey)
            val result = if (autoCategorize) {
                classificationEngine.classify(record.address, record.body, record.timestamp, override, isBlocked)
            } else {
                classificationEngine.classify(record.address, record.body, record.timestamp, SmsCategory.OTHER, isBlocked)
            }

            val entity = MessageEntity(
                platformId = record.platformId,
                threadId = record.threadId,
                address = record.address,
                senderHeader = resolvedName,
                body = record.body,
                timestamp = record.timestamp,
                isIncoming = record.isIncoming,
                isRead = record.isRead,
                isSpam = result.isSpam,
                category = result.category,
                confidence = result.confidence,
                classificationReason = result.reason,
                extractedOtp = result.extractedOtp,
                deliveryStatus = if (record.isIncoming) DeliveryStatus.RECEIVED else DeliveryStatus.SENT
            )
            val rowId = messageDao.insertMessage(entity)
            if (rowId > 0L) {
                insertedCount++
                touchedThreads += record.threadId
                persistExtractedIntelligence(rowId, entity, result)
            }
        }
        touchedThreads.forEach { rebuildConversation(it) }
        insertedCount
    }

    override suspend fun ingestIncomingSms(
        address: String,
        body: String,
        timestamp: Long
    ): SmsMessage = withContext(Dispatchers.IO) {
        val senderInfo = SenderIdentifier.identify(address)
        val resolvedName = if (senderInfo.isPhoneNumber) {
            contactNameResolver.resolveDisplayName(address) ?: senderInfo.displayName
        } else senderInfo.displayName
        val threadId = computeStableThreadId(senderInfo.normalizedKey)
        val isBlocked = blockedSenderDao.isBlocked(address)
        val override = categoryOverrideDao.getOverride(senderInfo.normalizedKey)
        val autoCategorize = preferencesRepository.preferences.first().autoCategorize

        val result = classificationEngine.classify(
            address = address,
            body = body,
            timestamp = timestamp,
            userOverride = if (autoCategorize) override else SmsCategory.OTHER,
            isBlockedSender = isBlocked
        )

        val entity = MessageEntity(
            threadId = threadId,
            address = address,
            senderHeader = resolvedName,
            body = body,
            timestamp = timestamp,
            isIncoming = true,
            isRead = false,
            isSpam = result.isSpam,
            category = result.category,
            confidence = result.confidence,
            classificationReason = result.reason,
            extractedOtp = result.extractedOtp,
            deliveryStatus = DeliveryStatus.RECEIVED
        )
        val id = messageDao.insertMessage(entity)
        val saved = entity.copy(id = if (id > 0) id else 0)
        if (id > 0) {
            persistExtractedIntelligence(id, saved, result)
        }
        rebuildConversation(threadId)
        saved.toDomain()
    }

    override suspend fun sendSms(
        address: String,
        body: String,
        existingThreadId: Long?
    ): Result<SmsMessage> = withContext(Dispatchers.IO) {
        val trimmedAddress = address.trim()
        val trimmedBody = body.trim()
        if (trimmedAddress.isEmpty() || trimmedBody.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Recipient and message cannot be empty."))
        }
        val senderInfo = SenderIdentifier.identify(trimmedAddress)
        val threadId = existingThreadId ?: computeStableThreadId(senderInfo.normalizedKey)
        val now = System.currentTimeMillis()
        val entity = MessageEntity(
            threadId = threadId,
            address = trimmedAddress,
            senderHeader = senderInfo.displayName,
            body = trimmedBody,
            timestamp = now,
            isIncoming = false,
            isRead = true,
            category = SmsCategory.PERSONAL,
            confidence = 1.0f,
            classificationReason = "Outgoing message",
            deliveryStatus = DeliveryStatus.PENDING
        )
        val localId = messageDao.insertMessage(entity)
        rebuildConversation(threadId)

        val sendResult = smsSender.send(trimmedAddress, trimmedBody, localId)
        if (sendResult.isSuccess) {
            messageDao.updateDeliveryStatus(localId, DeliveryStatus.SENT)
            Result.success(entity.copy(id = localId, deliveryStatus = DeliveryStatus.SENT).toDomain())
        } else {
            messageDao.updateDeliveryStatus(localId, DeliveryStatus.FAILED)
            Result.failure(sendResult.exceptionOrNull() ?: IllegalStateException("Failed to send SMS."))
        }
    }

    override suspend fun seedSyntheticDemoMessages(): Int = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        var added = 0
        for (sample in SyntheticSmsDataset.samples) {
            val ts = now - (sample.minutesAgo * 60_000L)
            if (!messageDao.existsDuplicate(sample.address, ts, sample.body)) {
                ingestIncomingSms(sample.address, sample.body, ts)
                added++
            }
        }
        added
    }

    override suspend fun markThreadRead(threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.markThreadRead(threadId)
        conversationDao.clearUnread(threadId)
    }

    override suspend fun toggleStar(messageId: Long, starred: Boolean) = withContext(Dispatchers.IO) {
        messageDao.setStarred(messageId, starred)
    }

    override suspend fun archiveThread(threadId: Long, archived: Boolean) = withContext(Dispatchers.IO) {
        messageDao.setThreadArchived(threadId, archived)
        conversationDao.setArchived(threadId, archived)
    }

    override suspend fun deleteThread(threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.deleteThreadMessages(threadId)
        conversationDao.deleteConversation(threadId)
    }

    override suspend fun deleteMessage(messageId: Long, threadId: Long) = withContext(Dispatchers.IO) {
        messageDao.deleteMessage(messageId)
        rebuildConversation(threadId)
    }

    override suspend fun moveMessageCategory(
        messageId: Long,
        address: String,
        newCategory: SmsCategory,
        applyToSender: Boolean
    ): Unit = withContext(Dispatchers.IO) {
        val senderInfo = SenderIdentifier.identify(address)
        if (applyToSender) {
            categoryOverrideDao.setOverride(
                CategoryOverrideEntity(senderInfo.normalizedKey, newCategory, System.currentTimeMillis())
            )
            messageDao.updateAddressCategory(address, newCategory)
        } else {
            messageDao.updateMessageCategory(messageId, newCategory)
        }
        messageDao.getMessageById(messageId)?.let { rebuildConversation(it.threadId) }
    }

    override suspend fun markMessageAsSpam(messageId: Long, address: String, isSpam: Boolean): Unit =
        withContext(Dispatchers.IO) {
            messageDao.setMessageSpam(messageId, isSpam)
            if (!isSpam) {
                blockedSenderDao.unblock(address)
                conversationDao.setSpamBlockedForAddress(address, isSpam = false, isBlocked = false)
            }
            messageDao.getMessageById(messageId)?.let { rebuildConversation(it.threadId) }
        }

    override suspend fun blockSender(address: String, reason: String) = withContext(Dispatchers.IO) {
        blockedSenderDao.block(BlockedSenderEntity(address, reason, System.currentTimeMillis()))
        messageDao.setSpamForAddress(address, true)
        conversationDao.setSpamBlockedForAddress(address, isSpam = true, isBlocked = true)
    }

    override suspend fun unblockSender(address: String) = withContext(Dispatchers.IO) {
        blockedSenderDao.unblock(address)
        messageDao.setSpamForAddress(address, false)
        conversationDao.setSpamBlockedForAddress(address, isSpam = false, isBlocked = false)
    }

    override fun observeBlockedSenders(): Flow<List<BlockedSender>> =
        blockedSenderDao.observeAll().map { list ->
            list.map { BlockedSender(it.address, it.reason, it.blockedAt, it.reportCount) }
        }

    override fun observeReminders(): Flow<List<Reminder>> =
        reminderDao.observeAllActiveAndSuggested().map { list -> list.map { it.toDomain() } }

    override suspend fun saveReminder(
        title: String,
        description: String,
        dueAt: Long,
        category: String,
        recurrence: ReminderRecurrence,
        status: ReminderStatus
    ): Long = withContext(Dispatchers.IO) {
        val key = "manual|${title.lowercase()}|${dueAt / 60_000L}"
        reminderDao.insert(
            ReminderEntity(
                title = title.trim(),
                description = description.trim(),
                dueAt = dueAt,
                category = category,
                recurrence = recurrence,
                status = status,
                isAutoDetected = false,
                dedupKey = key
            )
        )
    }

    override suspend fun updateReminder(reminder: Reminder) = withContext(Dispatchers.IO) {
        reminderDao.update(
            ReminderEntity(
                id = reminder.id,
                sourceMessageId = reminder.sourceMessageId,
                title = reminder.title.trim(),
                description = reminder.description.trim(),
                dueAt = reminder.dueAt,
                category = reminder.category,
                recurrence = reminder.recurrence,
                status = reminder.status,
                isAutoDetected = reminder.isAutoDetected,
                dedupKey = reminder.dedupKey.ifBlank { "manual|${reminder.title.lowercase()}|${reminder.id}" }
            )
        )
    }

    override suspend fun updateReminderStatus(id: Long, status: ReminderStatus) =
        withContext(Dispatchers.IO) {
            reminderDao.updateStatus(id, status)
        }

    override suspend fun deleteReminder(id: Long) = withContext(Dispatchers.IO) {
        reminderDao.delete(id)
    }

    override fun observeTravelBookings(): Flow<List<TravelBooking>> =
        travelBookingDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeTransactions(): Flow<List<TransactionRecord>> =
        transactionRecordDao.observeAll().map { list -> list.map { it.toDomain() } }

    override suspend fun updateTransactionEstimate(record: TransactionRecord) =
        withContext(Dispatchers.IO) {
            transactionRecordDao.update(
                TransactionRecordEntity(
                    id = record.id,
                    sourceMessageId = record.sourceMessageId,
                    type = record.type,
                    amount = record.amount,
                    currency = record.currency,
                    merchant = record.merchant,
                    accountLast4 = record.accountLast4,
                    timestamp = record.timestamp,
                    sender = record.sender,
                    isUserCorrected = true
                )
            )
        }

    override fun observeBackupProgress(): Flow<BackupProgress> = backupManager.progress

    override suspend fun exportBackup(targetUri: Uri, passphrase: String?): Result<Int> =
        withContext(Dispatchers.IO) {
            val messages = messageDao.getAllMessages()
            val reminders = reminderDao.getAll()
            backupManager.exportToUri(targetUri, messages, reminders, passphrase)
        }

    override suspend fun importBackup(sourceUri: Uri, passphrase: String?): Result<Int> =
        withContext(Dispatchers.IO) {
            val readResult = backupManager.readFromUri(sourceUri, passphrase)
            if (readResult.isFailure) return@withContext Result.failure(readResult.exceptionOrNull()!!)

            val (messages, reminders) = readResult.getOrThrow()
            var restored = 0
            var skipped = 0
            val touchedThreads = mutableSetOf<Long>()

            for (msg in messages) {
                if (messageDao.existsDuplicate(msg.address, msg.timestamp, msg.body)) {
                    skipped++
                } else {
                    val insertedId = messageDao.insertMessage(msg.copy(id = 0))
                    if (insertedId > 0) {
                        restored++
                        touchedThreads += msg.threadId
                    }
                }
            }
            for (rem in reminders) {
                val id = reminderDao.insert(rem.copy(id = 0))
                if (id > 0) restored++ else skipped++
            }
            touchedThreads.forEach { rebuildConversation(it) }
            backupManager.reportRestoreComplete(restored, skipped)
            Result.success(restored)
        }

    override suspend fun clearAllLocalData() = withContext(Dispatchers.IO) {
        database.clearAllTables()
    }

    private suspend fun persistExtractedIntelligence(
        messageId: Long,
        entity: MessageEntity,
        result: com.clearsms.app.domain.model.ClassificationResult
    ) {
        result.booking?.let { b ->
            if (!travelBookingDao.exists(b.referenceNumber, b.type.name)) {
                travelBookingDao.insert(
                    TravelBookingEntity(
                        sourceMessageId = messageId,
                        type = b.type,
                        referenceNumber = b.referenceNumber,
                        provider = b.provider,
                        title = b.title,
                        origin = b.origin,
                        destination = b.destination,
                        travelDate = b.travelDate,
                        rawSnippet = entity.body.take(160),
                        officialUrl = b.officialUrl
                    )
                )
            }
        }
        result.transaction?.let { t ->
            transactionRecordDao.insert(
                TransactionRecordEntity(
                    sourceMessageId = messageId,
                    type = t.type,
                    amount = t.amount,
                    currency = t.currency,
                    merchant = t.merchant,
                    accountLast4 = t.accountLast4,
                    timestamp = entity.timestamp,
                    sender = entity.senderHeader
                )
            )
        }
        result.reminderSuggestion?.let { r ->
            reminderDao.insert(
                ReminderEntity(
                    sourceMessageId = messageId,
                    title = r.title,
                    description = r.description,
                    dueAt = r.dueAt,
                    category = r.category,
                    recurrence = ReminderRecurrence.NONE,
                    status = ReminderStatus.SUGGESTED,
                    isAutoDetected = true,
                    dedupKey = r.dedupKey
                )
            )
        }
    }

    private suspend fun rebuildConversation(threadId: Long) {
        val latest = messageDao.getLatestMessageForThread(threadId)
        if (latest == null) {
            conversationDao.deleteConversation(threadId)
            return
        }
        val existing = conversationDao.getByThreadId(threadId)
        val count = messageDao.countForThread(threadId)
        val unread = messageDao.unreadCountForThread(threadId)
        val isBlocked = blockedSenderDao.isBlocked(latest.address)
        conversationDao.upsert(
            ConversationEntity(
                threadId = threadId,
                address = latest.address,
                displayName = latest.senderHeader.ifBlank { latest.address },
                lastMessageBody = latest.body,
                lastMessageTimestamp = latest.timestamp,
                lastCategory = latest.category,
                unreadCount = unread,
                isPinned = existing?.isPinned ?: false,
                isArchived = latest.isArchived,
                isSpam = latest.isSpam || isBlocked,
                isBlocked = isBlocked,
                messageCount = count
            )
        )
    }

    private fun computeStableThreadId(normalizedKey: String): Long =
        abs(normalizedKey.hashCode().toLong()) + 1_000_000L

    private fun MessageEntity.toDomain() = SmsMessage(
        id = id, platformId = platformId, threadId = threadId, address = address,
        senderHeader = senderHeader, body = body, timestamp = timestamp,
        isIncoming = isIncoming, isRead = isRead, isStarred = isStarred,
        isArchived = isArchived, isSpam = isSpam, category = category,
        confidence = confidence, classificationReason = classificationReason,
        extractedOtp = extractedOtp, deliveryStatus = deliveryStatus
    )

    private fun ConversationEntity.toDomain() = Conversation(
        threadId = threadId, address = address, displayName = displayName,
        lastMessageBody = lastMessageBody, lastMessageTimestamp = lastMessageTimestamp,
        lastCategory = lastCategory, unreadCount = unreadCount, isPinned = isPinned,
        isArchived = isArchived, isSpam = isSpam, isBlocked = isBlocked, messageCount = messageCount
    )

    private fun ReminderEntity.toDomain() = Reminder(
        id = id, sourceMessageId = sourceMessageId, title = title, description = description,
        dueAt = dueAt, category = category, recurrence = recurrence, status = status,
        isAutoDetected = isAutoDetected, dedupKey = dedupKey
    )

    private fun TravelBookingEntity.toDomain() = TravelBooking(
        id = id, sourceMessageId = sourceMessageId, type = type,
        referenceNumber = referenceNumber, provider = provider, title = title,
        origin = origin, destination = destination, travelDate = travelDate,
        rawSnippet = rawSnippet, officialUrl = officialUrl
    )

    private fun TransactionRecordEntity.toDomain() = TransactionRecord(
        id = id, sourceMessageId = sourceMessageId, type = type, amount = amount,
        currency = currency, merchant = merchant, accountLast4 = accountLast4,
        timestamp = timestamp, sender = sender, isUserCorrected = isUserCorrected
    )
}
