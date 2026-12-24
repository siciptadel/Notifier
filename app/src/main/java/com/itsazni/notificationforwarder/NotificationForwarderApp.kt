package com.itsazni.notificationforwarder

import android.app.Application
import com.itsazni.notificationforwarder.service.ListenerStatus
import com.itsazni.notificationforwarder.worker.WorkerScheduler

class NotificationForwarderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        // Proses baru: pembaca notifikasi belum terhubung sampai onListenerConnected dipanggil sistem.
        ListenerStatus.setConnected(this, false)
        WorkerScheduler.ensurePeriodic(this)
        WorkerScheduler.ensureHeartbeat(this)
    }
}
