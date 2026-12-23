package com.clearsms.app.data.telephony

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Lightweight, cached local contact name lookup using ContactsContract.PhoneLookup.
 * Only executes when READ_CONTACTS permission is granted. Never leaves the device.
 */
@Singleton
class ContactNameResolver @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val cache = ConcurrentHashMap<String, String>()

    fun resolveDisplayName(phoneNumber: String): String? {
        if (phoneNumber.isBlank() || !SmsRoleHelper.hasContactsPermission(context)) return null
        val key = phoneNumber.trim()
        cache[key]?.let { return it.ifEmpty { null } }

        val resolved = runCatching {
            val lookupUri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                Uri.encode(key)
            )
            context.contentResolver.query(
                lookupUri,
                arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                null,
                null,
                null
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        }.getOrNull()

        cache[key] = resolved.orEmpty()
        return resolved?.takeIf { it.isNotBlank() }
    }

    fun clearCache() {
        cache.clear()
    }
}
