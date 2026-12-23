package com.clearsms.app.receiver

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Required service for holding Android's Default SMS Role (RESPOND_VIA_MESSAGE).
 */
class HeadlessSmsSendService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
