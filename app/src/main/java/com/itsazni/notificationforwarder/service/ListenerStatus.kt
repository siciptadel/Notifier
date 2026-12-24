package com.itsazni.notificationforwarder.service

import android.content.Context
import androidx.core.app.NotificationManagerCompat

/** Status pembaca notifikasi (terhubung ke sistem atau tidak) untuk dilaporkan lewat heartbeat ke Hub. */
object ListenerStatus {
    private const val PREFS = "listener_status"
    private const val KEY_CONNECTED = "connected"

    fun setConnected(context: Context, connected: Boolean) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_CONNECTED, connected)
            .apply()
    }

    fun isConnected(context: Context): Boolean {
        return context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_CONNECTED, false)
    }

    /** Izin "Akses Notifikasi" masih diberikan untuk aplikasi ini. */
    fun isAccessGranted(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)
    }
}
