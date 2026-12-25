package com.masarifi.app.receiver

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.masarifi.app.MainActivity
import com.masarifi.app.MasarifiApp
import com.masarifi.app.R
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.formatEgp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object TransactionNotifier {
    private const val CHANNEL_ID = "tx_confirmations"
    const val ACTION_UNDO = "com.masarifi.app.ACTION_UNDO_TX"
    const val ACTION_MARK_FOOD = "com.masarifi.app.ACTION_CAT_FOOD"
    const val ACTION_MARK_SALARY = "com.masarifi.app.ACTION_CAT_SALARY"
    const val ACTION_SWITCH_ACCOUNT = "com.masarifi.app.ACTION_SWITCH_ACC"
    const val EXTRA_TX_ID = "tx_id"

    fun show(context: Context, tx: TransactionEntity, accountLabel: String? = null) {
        if (!canPost(context)) return
        ensureChannel(context)

        val openPending = PendingIntent.getActivity(
            context, tx.id.toInt(),
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val undoPending = PendingIntent.getBroadcast(
            context, (tx.id * 10 + 1).toInt(),
            Intent(context, TransactionActionReceiver::class.java).apply {
                action = ACTION_UNDO; putExtra(EXTRA_TX_ID, tx.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val switchAccPending = PendingIntent.getBroadcast(
            context, (tx.id * 10 + 4).toInt(),
            Intent(context, TransactionActionReceiver::class.java).apply {
                action = ACTION_SWITCH_ACCOUNT; putExtra(EXTRA_TX_ID, tx.id)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = when (tx.type) {
            TransactionType.EXPENSE -> "\uD83D\uDCB8 Expense • ${formatEgp(tx.amount)}"
            TransactionType.INCOME -> "\uD83D\uDCB0 Income Received • ${formatEgp(tx.amount)}"
            TransactionType.TRANSFER -> "\uD83D\uDD04 Transfer Linked • ${formatEgp(tx.amount)}"
            TransactionType.ADJUSTMENT -> "\u2696\uFE0F Balance Adjusted • ${formatEgp(kotlin.math.abs(tx.amount))}"
        }
        val baseBody = when (tx.type) {
            TransactionType.INCOME -> "Received ${formatEgp(tx.amount)} from ${tx.merchant}"
            TransactionType.EXPENSE -> "${tx.merchant} (${tx.category})"
            TransactionType.TRANSFER -> "${tx.merchant} (excluded from spending)"
            TransactionType.ADJUSTMENT -> tx.note.ifBlank { tx.merchant }
        }
        val body = if (!accountLabel.isNullOrBlank()) "$baseBody • $accountLabel" else baseBody

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_poundy_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openPending)
            .setAutoCancel(true)

        when (tx.type) {
            TransactionType.INCOME -> {
                val salaryPending = PendingIntent.getBroadcast(
                    context, (tx.id * 10 + 3).toInt(),
                    Intent(context, TransactionActionReceiver::class.java).apply {
                        action = ACTION_MARK_SALARY; putExtra(EXTRA_TX_ID, tx.id)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "\uD83D\uDCB3 Switch Acc", switchAccPending)
                builder.addAction(0, "\uD83D\uDCB0 Salary", salaryPending)
                builder.addAction(0, "\uD83D\uDDD1 Not income", undoPending)
            }
            TransactionType.EXPENSE -> {
                val foodPending = PendingIntent.getBroadcast(
                    context, (tx.id * 10 + 2).toInt(),
                    Intent(context, TransactionActionReceiver::class.java).apply {
                        action = ACTION_MARK_FOOD; putExtra(EXTRA_TX_ID, tx.id)
                    },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(0, "\uD83D\uDCB3 Switch Acc", switchAccPending)
                builder.addAction(0, "\uD83C\uDF54 Food", foodPending)
                builder.addAction(0, "\uD83D\uDDD1 Undo", undoPending)
            }
            TransactionType.TRANSFER, TransactionType.ADJUSTMENT -> {
                builder.addAction(0, "\uD83D\uDDD1 Undo", undoPending)
            }
        }

        NotificationManagerCompat.from(context).notify(tx.id.toInt(), builder.build())
    }

    fun showAlert(context: Context, notificationId: Int, title: String, body: String) {
        if (!canPost(context)) return
        ensureChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_poundy_notif)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }

    private fun canPost(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Poundy Alerts", NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }
}

class TransactionActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val txId = intent.getLongExtra(TransactionNotifier.EXTRA_TX_ID, -1L)
        if (txId <= 0L) return
        val app = context.applicationContext as? MasarifiApp ?: return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    TransactionNotifier.ACTION_UNDO -> {
                        app.repository.deleteAndRevertTransaction(txId)
                        NotificationManagerCompat.from(context).cancel(txId.toInt())
                    }
                    TransactionNotifier.ACTION_MARK_FOOD -> {
                        app.repository.updateTransactionCategory(txId, "Food")
                        NotificationManagerCompat.from(context).cancel(txId.toInt())
                    }
                    TransactionNotifier.ACTION_MARK_SALARY -> {
                        app.repository.updateTransactionCategory(txId, "Salary")
                        NotificationManagerCompat.from(context).cancel(txId.toInt())
                    }
                    TransactionNotifier.ACTION_SWITCH_ACCOUNT -> {
                        val updated = app.repository.cycleTransactionAccount(txId)
                        if (updated != null) {
                            val accName = app.repository.allAccounts().firstOrNull { it.id == updated.accountId }?.name ?: "Account"
                            TransactionNotifier.show(context, updated, accountLabel = accName)
                        }
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
