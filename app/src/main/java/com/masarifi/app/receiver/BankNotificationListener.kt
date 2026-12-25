package com.masarifi.app.receiver

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.masarifi.app.MasarifiApp
import com.masarifi.app.data.model.TransactionSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BankNotificationListener : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName ?: return
        if (pkg == packageName) return

        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (text.isBlank()) return

        val app = applicationContext as? MasarifiApp ?: return
        CoroutineScope(Dispatchers.IO).launch {
            if (!app.prefs.autoCaptureEnabled.first() || !app.prefs.notifTrackingEnabled.first()) return@launch
            val allowed = app.prefs.allowedNotifApps.first()
                .split(",").map { it.trim() }.filter { it.isNotEmpty() }
            if (allowed.isNotEmpty() && pkg !in allowed) return@launch

            val saved = app.repository.ingestIncomingMessage(
                sender = title.ifBlank { pkg.substringAfterLast('.') },
                body = text,
                source = TransactionSource.NOTIFICATION,
                packageName = pkg,
                timestamp = sbn.postTime
            )
            if (saved != null) TransactionNotifier.show(applicationContext, saved)
        }
    }
}
