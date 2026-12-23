package com.clearsms.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Required manifest receiver for holding Android's Default SMS Role (ROLE_SMS).
 * MMS rich media decoding is outside v1.0 scope; broadcasts are handled safely.
 */
class MmsWapPushReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // Intentionally minimal placeholder to satisfy Android's ROLE_SMS contract.
    }
}
