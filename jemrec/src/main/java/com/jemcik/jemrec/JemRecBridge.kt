package com.jemcik.jemrec

import android.app.Application
import android.util.Log
import androidx.work.Configuration
import androidx.work.WorkManager
import com.jemcik.jemrec.recorder.BackgroundKill
import com.jemcik.jemrec.system.WorkAfterUnlock

/**
 * Library entry point allowing the host dialer Application (com.asmodeus.dialer)
 * to initialize JemRec's WorkManager configuration, notification channels,
 * keep-alive heartbeat, and startup health checks without needing JemRecApp
 * as the root Application class.
 */
object JemRecBridge {

    fun workManagerConfiguration(app: Application): Configuration =
        WorkAfterUnlock.configuration(app)

    fun init(app: Application) {
        Thread({
            runCatching { WorkManager.getInstance(app) }
                .onFailure { Log.w("JemRec", "WorkManager init failed", it) }
            runCatching { BackgroundKill.checkOwnRecords(app, "at process start") }
                .onFailure { Log.w("JemRec", "backgroundkill: start check failed", it) }
            runCatching {
                com.jemcik.jemrec.calls.AfterCall.ensureChannels(app)
                com.jemcik.jemrec.calls.RecordPrompt.ensureChannel(app)
            }.onFailure { Log.w("JemRec", "notifications: channels not made at start", it) }
            runCatching { com.jemcik.jemrec.capture.RecorderKeepAlive.renewOldHeartbeat(app) }
                .onFailure { Log.w("JemRec", "keepalive: renew failed", it) }
            runCatching { com.jemcik.jemrec.recordings.ShareCopies.sweep(app) }
                .onFailure { Log.w("JemRec", "shares: sweep failed", it) }
            runCatching { com.jemcik.jemrec.system.BatteryHealth.tellIfRestricted(app) }
                .onFailure { Log.w("JemRec", "battery: check failed", it) }
            runCatching { com.jemcik.jemrec.system.UsbDefault.tellIfAtRisk(app) }
                .onFailure { Log.w("JemRec", "usb default: check failed", it) }
        }, "jemrec-startcheck").start()
    }
}
