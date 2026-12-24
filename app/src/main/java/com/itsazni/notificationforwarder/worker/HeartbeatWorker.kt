package com.itsazni.notificationforwarder.worker

import android.content.ComponentName
import android.content.Context
import android.os.BatteryManager
import android.service.notification.NotificationListenerService
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.itsazni.notificationforwarder.network.WebhookClient
import com.itsazni.notificationforwarder.service.AppNotificationListenerService
import com.itsazni.notificationforwarder.service.ListenerStatus
import com.itsazni.notificationforwarder.settings.AuthMode
import com.itsazni.notificationforwarder.settings.SettingsStore
import kotlinx.coroutines.delay

/**
 * Mengirim detak ke Hub (POST .../api/v1/device/heartbeat) berisi status baterai dan apakah pembaca notifikasi aktif.
 * URL diturunkan otomatis dari URL webhook yang berakhiran "/notify". Tanpa itu, tidak ada detak yang dikirim.
 */
class HeartbeatWorker(
    appContext: Context,
    workerParameters: WorkerParameters
) : CoroutineWorker(appContext, workerParameters) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext)
        val config = settings.readAll()
        if (!config.forwardingEnabled) {
            return Result.success()
        }
        val url = settings.heartbeatUrl() ?: return Result.success()

        val granted = ListenerStatus.isAccessGranted(applicationContext)
        var listenerOk = granted && ListenerStatus.isConnected(applicationContext)
        if (granted && !listenerOk) {
            // Minta sistem menyambungkan ulang pembaca notifikasi, beri waktu singkat, lalu cek lagi.
            runCatching {
                NotificationListenerService.requestRebind(
                    ComponentName(applicationContext, AppNotificationListenerService::class.java)
                )
            }
            delay(5_000)
            listenerOk = ListenerStatus.isConnected(applicationContext)
        }

        val battery = runCatching {
            val bm = applicationContext.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        }.getOrDefault(-1)

        val body = buildString {
            append("{\"app\":\"notifier\",\"listener\":")
            append(if (listenerOk) "true" else "false")
            if (battery in 0..100) {
                append(",\"battery\":")
                append(battery)
            }
            append("}")
        }

        val headers = linkedMapOf("Content-Type" to "application/json")
        if (config.authMode == AuthMode.BEARER && config.bearerToken.isNotBlank()) {
            headers["Authorization"] = "Bearer ${config.bearerToken}"
        }
        headers.putAll(settings.parseHeaders())

        WebhookClient().postHeartbeat(url, headers, settings.parseQueryParams(), body)
        // Detak berkala: gagal sekali tidak perlu diulang, siklus berikutnya mengirim lagi.
        return Result.success()
    }
}
