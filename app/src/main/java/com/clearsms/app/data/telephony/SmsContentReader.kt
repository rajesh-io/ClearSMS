package com.clearsms.app.data.telephony

import android.content.Context
import android.provider.Telephony
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

data class PlatformSmsRecord(
    val platformId: Long,
    val threadId: Long,
    val address: String,
    val body: String,
    val timestamp: Long,
    val isIncoming: Boolean,
    val isRead: Boolean
)

/**
 * Incrementally reads SMS from Android's Telephony.Sms ContentProvider.
 * Avoids scanning the entire database on every sync when a cursor timestamp is provided.
 */
@Singleton
class SmsContentReader @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun readSince(sinceTimestamp: Long?, limit: Int = 500): List<PlatformSmsRecord> =
        withContext(Dispatchers.IO) {
            if (!SmsRoleHelper.hasReadSmsPermission(context)) return@withContext emptyList()

            val projection = arrayOf(
                Telephony.Sms._ID,
                Telephony.Sms.THREAD_ID,
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE,
                Telephony.Sms.TYPE,
                Telephony.Sms.READ
            )

            val selection = if (sinceTimestamp != null) "${Telephony.Sms.DATE} > ?" else null
            val selectionArgs = if (sinceTimestamp != null) arrayOf(sinceTimestamp.toString()) else null
            val sortOrder = "${Telephony.Sms.DATE} DESC"

            val results = mutableListOf<PlatformSmsRecord>()
            runCatching {
                context.contentResolver.query(
                    Telephony.Sms.CONTENT_URI,
                    projection,
                    selection,
                    selectionArgs,
                    sortOrder
                )?.use { cursor ->
                    val idIdx = cursor.getColumnIndexOrThrow(Telephony.Sms._ID)
                    val threadIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.THREAD_ID)
                    val addrIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.ADDRESS)
                    val bodyIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.BODY)
                    val dateIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.DATE)
                    val typeIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.TYPE)
                    val readIdx = cursor.getColumnIndexOrThrow(Telephony.Sms.READ)

                    while (cursor.moveToNext() && results.size < limit) {
                        val type = cursor.getInt(typeIdx)
                        val isIncoming = type == Telephony.Sms.MESSAGE_TYPE_INBOX
                        results += PlatformSmsRecord(
                            platformId = cursor.getLong(idIdx),
                            threadId = cursor.getLong(threadIdx),
                            address = cursor.getString(addrIdx)?.ifBlank { "Unknown" } ?: "Unknown",
                            body = cursor.getString(bodyIdx).orEmpty(),
                            timestamp = cursor.getLong(dateIdx),
                            isIncoming = isIncoming,
                            isRead = cursor.getInt(readIdx) == 1
                        )
                    }
                }
            }
            results
        }
}
