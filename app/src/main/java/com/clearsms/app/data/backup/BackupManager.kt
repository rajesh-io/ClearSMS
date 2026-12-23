package com.clearsms.app.data.backup

import android.content.Context
import android.net.Uri
import com.clearsms.app.data.crypto.BackupCryptoManager
import com.clearsms.app.data.local.db.MessageEntity
import com.clearsms.app.data.local.db.ReminderEntity
import com.clearsms.app.domain.model.BackupProgress
import com.clearsms.app.domain.model.DeliveryStatus
import com.clearsms.app.domain.model.ReminderRecurrence
import com.clearsms.app.domain.model.ReminderStatus
import com.clearsms.app.domain.model.SmsCategory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable
data class BackupEnvelope(
    val formatVersion: Int = 1,
    val app: String = "ClearSMS",
    val createdAt: Long = System.currentTimeMillis(),
    val encrypted: Boolean = false,
    val checksum: String = "",
    val salt: String? = null,
    val iv: String? = null,
    val payload: String
)

@Serializable
data class BackupPayloadData(
    val messages: List<BackupMessageDto> = emptyList(),
    val reminders: List<BackupReminderDto> = emptyList()
)

@Serializable
data class BackupMessageDto(
    val threadId: Long,
    val address: String,
    val senderHeader: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean,
    val isStarred: Boolean,
    val isArchived: Boolean,
    val isSpam: Boolean,
    val category: String,
    val deliveryStatus: String
)

@Serializable
data class BackupReminderDto(
    val title: String,
    val description: String,
    val dueAt: Long,
    val category: String,
    val recurrence: String,
    val status: String,
    val dedupKey: String
)

@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private val _progress = MutableStateFlow(BackupProgress())
    val progress: StateFlow<BackupProgress> = _progress.asStateFlow()

    suspend fun exportToUri(
        targetUri: Uri,
        messages: List<MessageEntity>,
        reminders: List<ReminderEntity>,
        passphrase: String?
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            _progress.value = BackupProgress(isRunning = true, percent = 15, message = "Preparing messages…")

            val payloadData = BackupPayloadData(
                messages = messages.map {
                    BackupMessageDto(
                        threadId = it.threadId,
                        address = it.address,
                        senderHeader = it.senderHeader,
                        body = it.body,
                        timestamp = it.timestamp,
                        isIncoming = it.isIncoming,
                        isRead = it.isRead,
                        isStarred = it.isStarred,
                        isArchived = it.isArchived,
                        isSpam = it.isSpam,
                        category = it.category.name,
                        deliveryStatus = it.deliveryStatus.name
                    )
                },
                reminders = reminders.map {
                    BackupReminderDto(
                        title = it.title,
                        description = it.description,
                        dueAt = it.dueAt,
                        category = it.category,
                        recurrence = it.recurrence.name,
                        status = it.status.name,
                        dedupKey = it.dedupKey
                    )
                }
            )

            val rawJson = json.encodeToString(payloadData).toByteArray(Charsets.UTF_8)
            _progress.value = BackupProgress(isRunning = true, percent = 55, message = "Securing backup…")

            val envelope = if (!passphrase.isNullOrBlank()) {
                val enc = BackupCryptoManager.encrypt(rawJson, passphrase)
                BackupEnvelope(
                    encrypted = true,
                    checksum = enc.sha256Checksum,
                    salt = enc.saltBase64,
                    iv = enc.ivBase64,
                    payload = enc.ciphertextBase64
                )
            } else {
                BackupEnvelope(
                    encrypted = false,
                    checksum = BackupCryptoManager.sha256Hex(rawJson),
                    payload = rawJson.toString(Charsets.UTF_8)
                )
            }

            _progress.value = BackupProgress(isRunning = true, percent = 80, message = "Writing file…")
            val outputText = json.encodeToString(envelope)
            context.contentResolver.openOutputStream(targetUri)?.use { stream ->
                stream.write(outputText.toByteArray(Charsets.UTF_8))
                stream.flush()
            } ?: throw IllegalStateException("Unable to open destination file for writing.")

            val totalCount = messages.size + reminders.size
            _progress.value = BackupProgress(
                isRunning = false,
                percent = 100,
                message = "Backup complete ($totalCount items exported).",
                completedCount = totalCount
            )
            totalCount
        }.onFailure { err ->
            _progress.value = BackupProgress(
                isRunning = false,
                percent = 0,
                isError = true,
                message = err.message ?: "Backup failed."
            )
        }
    }

    suspend fun readFromUri(
        sourceUri: Uri,
        passphrase: String?
    ): Result<Pair<List<MessageEntity>, List<ReminderEntity>>> = withContext(Dispatchers.IO) {
        runCatching {
            _progress.value = BackupProgress(isRunning = true, percent = 20, message = "Reading backup file…")
            val rawFile = context.contentResolver.openInputStream(sourceUri)?.bufferedReader()?.use { it.readText() }
                ?: throw IllegalStateException("Unable to read selected backup file.")

            val envelope = json.decodeFromString<BackupEnvelope>(rawFile)
            if (envelope.app != "ClearSMS") {
                throw IllegalArgumentException("Unrecognized backup file format.")
            }

            _progress.value = BackupProgress(isRunning = true, percent = 55, message = "Validating backup…")
            val plainBytes = if (envelope.encrypted) {
                if (passphrase.isNullOrBlank()) {
                    throw IllegalArgumentException("This backup is encrypted. Enter your passphrase.")
                }
                val enc = BackupCryptoManager.EncryptedPayload(
                    saltBase64 = envelope.salt ?: error("Missing encryption salt."),
                    ivBase64 = envelope.iv ?: error("Missing encryption IV."),
                    ciphertextBase64 = envelope.payload,
                    sha256Checksum = envelope.checksum
                )
                BackupCryptoManager.decrypt(enc, passphrase)
            } else {
                val bytes = envelope.payload.toByteArray(Charsets.UTF_8)
                val actual = BackupCryptoManager.sha256Hex(bytes)
                if (envelope.checksum.isNotBlank() && actual != envelope.checksum) {
                    throw SecurityException("Backup file checksum mismatch. File may be corrupted.")
                }
                bytes
            }

            val data = json.decodeFromString<BackupPayloadData>(plainBytes.toString(Charsets.UTF_8))
            val messages = data.messages.map {
                MessageEntity(
                    threadId = it.threadId,
                    address = it.address,
                    senderHeader = it.senderHeader,
                    body = it.body,
                    timestamp = it.timestamp,
                    isIncoming = it.isIncoming,
                    isRead = it.isRead,
                    isStarred = it.isStarred,
                    isArchived = it.isArchived,
                    isSpam = it.isSpam,
                    category = runCatching { SmsCategory.valueOf(it.category) }.getOrDefault(SmsCategory.OTHER),
                    deliveryStatus = runCatching { DeliveryStatus.valueOf(it.deliveryStatus) }.getOrDefault(DeliveryStatus.RECEIVED)
                )
            }
            val reminders = data.reminders.map {
                ReminderEntity(
                    title = it.title,
                    description = it.description,
                    dueAt = it.dueAt,
                    category = it.category,
                    recurrence = runCatching { ReminderRecurrence.valueOf(it.recurrence) }.getOrDefault(ReminderRecurrence.NONE),
                    status = runCatching { ReminderStatus.valueOf(it.status) }.getOrDefault(ReminderStatus.CONFIRMED),
                    dedupKey = it.dedupKey
                )
            }
            messages to reminders
        }.onFailure { err ->
            _progress.value = BackupProgress(
                isRunning = false,
                percent = 0,
                isError = true,
                message = err.message ?: "Restore failed."
            )
        }
    }

    fun reportRestoreComplete(restoredCount: Int, skippedDuplicates: Int) {
        _progress.value = BackupProgress(
            isRunning = false,
            percent = 100,
            message = "Restored $restoredCount items ($skippedDuplicates duplicates skipped).",
            completedCount = restoredCount
        )
    }
}
