package com.itsazni.notificationforwarder.service

import android.app.Notification
import android.content.Context
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView

/**
 * Mengambil judul/teks notifikasi selengkap mungkin.
 * Sebagian aplikasi (mis. Merchant BCA) tidak mengisi EXTRA_TITLE/EXTRA_TEXT standar,
 * sehingga isinya harus dicari di kolom lain atau di tampilan kustom (RemoteViews).
 */
object NotificationText {
    data class Result(val title: String, val text: String, val bigText: String)

    @Suppress("DEPRECATION")
    fun extract(context: Context, notification: Notification): Result {
        val ex: Bundle? = notification.extras

        var title = cs(ex, Notification.EXTRA_TITLE)
        if (title.isBlank()) title = cs(ex, Notification.EXTRA_TITLE_BIG)
        if (title.isBlank()) title = cs(ex, Notification.EXTRA_CONVERSATION_TITLE)

        val bigText = cs(ex, Notification.EXTRA_BIG_TEXT)
        var text = cs(ex, Notification.EXTRA_TEXT)
        if (text.isBlank()) text = cs(ex, Notification.EXTRA_SUB_TEXT)
        if (text.isBlank()) text = cs(ex, Notification.EXTRA_SUMMARY_TEXT)
        if (text.isBlank()) text = cs(ex, Notification.EXTRA_INFO_TEXT)

        if (text.isBlank() && bigText.isBlank()) {
            val lines = runCatching { ex?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES) }.getOrNull()
            if (lines != null) {
                text = lines.joinToString(" ") { it?.toString().orEmpty() }.trim()
            }
        }
        if (text.isBlank() && bigText.isBlank()) {
            val msgs = runCatching { ex?.getParcelableArray(Notification.EXTRA_MESSAGES) }.getOrNull()
            if (msgs != null) {
                text = msgs.mapNotNull { (it as? Bundle)?.getCharSequence("text")?.toString() }
                    .joinToString(" ").trim()
            }
        }
        if (text.isBlank() && bigText.isBlank()) {
            text = notification.tickerText?.toString().orEmpty()
        }

        // Tampilan kustom: baca semua TextView di dalamnya.
        if (title.isBlank() || (text.isBlank() && bigText.isBlank())) {
            val views = mutableListOf<String>()
            collectViews(context, notification.bigContentView, views)
            if (views.isEmpty()) collectViews(context, notification.contentView, views)
            if (views.isNotEmpty()) {
                if (title.isBlank()) {
                    title = views.first()
                    views.removeAt(0)
                }
                if (text.isBlank() && bigText.isBlank()) {
                    text = views.joinToString(" ").trim()
                }
            }
        }

        // Masih kosong: tampilkan daftar kunci supaya penyebabnya terlihat di panel Hub.
        if (title.isBlank() && text.isBlank() && bigText.isBlank()) {
            val keys = ex?.keySet()?.joinToString(",").orEmpty()
            text = "[diagnostik: tanpa teks] extras=$keys"
        }
        return Result(title.trim(), text.trim(), bigText.trim())
    }

    private fun cs(b: Bundle?, key: String): String =
        runCatching { b?.getCharSequence(key)?.toString().orEmpty() }.getOrDefault("")

    private fun collectViews(context: Context, rv: RemoteViews?, out: MutableList<String>) {
        if (rv == null) return
        runCatching {
            val root = rv.apply(context, FrameLayout(context))
            walk(root, out)
        }
    }

    private fun walk(v: View?, out: MutableList<String>) {
        if (v == null) return
        if (v is TextView) {
            val s = v.text?.toString()?.trim().orEmpty()
            if (s.isNotEmpty()) out.add(s)
        }
        if (v is ViewGroup) {
            for (i in 0 until v.childCount) walk(v.getChildAt(i), out)
        }
    }
}
