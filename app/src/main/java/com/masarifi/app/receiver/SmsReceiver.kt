package com.masarifi.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import com.masarifi.app.MasarifiApp
import com.masarifi.app.data.model.TransactionSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent) ?: return
        if (messages.isEmpty()) return

        val sender = messages.first().displayOriginatingAddress.orEmpty()
        val body = messages.joinToString(separator = "") { it.displayMessageBody.orEmpty() }
        val app = context.applicationContext as? MasarifiApp ?: return
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (app.prefs.autoCaptureEnabled.first() && app.prefs.smsTrackingEnabled.first()) {
                    val saved = app.repository.ingestIncomingMessage(sender, body, TransactionSource.SMS)
                    if (saved != null) TransactionNotifier.show(context, saved)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
