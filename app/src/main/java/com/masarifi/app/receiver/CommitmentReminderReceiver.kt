package com.masarifi.app.receiver

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.masarifi.app.MasarifiApp
import com.masarifi.app.data.model.CommitmentKind
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.formatEgp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

object CommitmentReminderScheduler {
    const val ACTION_CHECK_REMINDERS = "com.masarifi.app.ACTION_CHECK_REMINDERS"
    const val ACTION_NOTE_REMINDER = "com.masarifi.app.ACTION_NOTE_REMINDER"

    fun scheduleDaily(context: Context) {
        val alarm = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, CommitmentReminderReceiver::class.java).apply {
            action = ACTION_CHECK_REMINDERS
        }
        val pending = PendingIntent.getBroadcast(
            context, 7700, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val firstRun = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
        }
        alarm.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            firstRun.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pending
        )
    }
}

class CommitmentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            CommitmentReminderScheduler.scheduleDaily(context)
            val app = context.applicationContext as? MasarifiApp
            if (app != null) {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val json = app.prefs.notesJson.first()
                        val notes = com.masarifi.app.ui.screens.decodeNotesJson(json)
                        val now = System.currentTimeMillis()
                        notes.filter { it.reminderAt > now }.forEach {
                            com.masarifi.app.ui.screens.scheduleNoteReminder(context, it)
                        }
                    } finally {
                        pending.finish()
                    }
                }
            }
            return
        }
        if (intent.action == CommitmentReminderScheduler.ACTION_NOTE_REMINDER) {
            val id = (intent.getLongExtra("note_id", 1L) and 0x7FFF).toInt() + 9500
            val title = intent.getStringExtra("note_title").orEmpty().ifBlank { "Poundy Note" }
            val body = intent.getStringExtra("note_body").orEmpty()
            TransactionNotifier.showAlert(context, id, "\uD83D\uDCDD $title", body)
            return
        }
        val app = context.applicationContext as? MasarifiApp ?: return
        val pending = goAsync()

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val cal = Calendar.getInstance()
                val today = cal.get(Calendar.DAY_OF_MONTH)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val ccReminders = app.prefs.ccDueReminders.first()
                val dailyReminders = app.prefs.dailyReminders.first()
                val pausedSet = app.prefs.pausedCommitments.first()
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
                val monthTag = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.MONTH) + 1}"
                val paidSet = app.prefs.paidCommitments.first()
                    .split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

                val commitments = app.database.commitmentDao().getAll()
                for (c in commitments) {
                    if (c.id.toString() in pausedSet) continue
                    if (c.kind == CommitmentKind.CREDIT_CARD_BILL && !ccReminders) continue

                    val targetDay = c.dueDay.coerceIn(1, maxDay)
                    val isPaid = "${c.id}:$monthTag" in paidSet
                    if (!c.kind.isIncoming && !isPaid && targetDay < today) {
                        TransactionNotifier.showAlert(
                            context,
                            8500 + c.id.toInt(),
                            "Overdue: ${c.title}",
                            "Was due on day $targetDay • ${formatEgp(c.amountInEgp)}"
                        )
                        continue
                    }

                    val daysUntil = if (targetDay >= today) targetDay - today else (maxDay - today) + targetDay

                    val shouldNotify = daysUntil == 0 || daysUntil == c.remindDaysBefore.coerceAtLeast(1)
                    if (!shouldNotify) continue

                    val whenText = if (daysUntil == 0) "today" else "in $daysUntil day(s)"
                    val title = when (c.kind) {
                        CommitmentKind.GAM3EYA -> {
                            val startCal = Calendar.getInstance().apply { timeInMillis = c.startDateMillis }
                            val monthsElapsed = ((cal.get(Calendar.YEAR) - startCal.get(Calendar.YEAR)) * 12) +
                                (cal.get(Calendar.MONTH) - startCal.get(Calendar.MONTH)) + 1
                            if (!c.gam3eyaCollected && monthsElapsed == c.gam3eyaTurn) {
                                "Gam3eya Turn: ${c.title}"
                            } else {
                                "Gam3eya Payment Due $whenText"
                            }
                        }
                        CommitmentKind.SALARY -> "Salary Expected $whenText"
                        CommitmentKind.BANK_CERTIFICATE -> "Certificate Payout $whenText"
                        else -> "${c.title} due $whenText"
                    }
                    val body = "${c.title} • ${formatEgp(c.amountInEgp)}"
                    TransactionNotifier.showAlert(context, 8000 + c.id.toInt(), title, body)
                }

                if (dailyReminders) {
                    val nowMs = System.currentTimeMillis()
                    val allTxs = app.database.transactionDao().getAll()
                        .filter { it.type == TransactionType.EXPENSE }

                    // 1) Daily spending recap (last 24 hours)
                    val last24hSpend = allTxs.filter { it.timestamp >= nowMs - 86_400_000L }.sumOf { it.amount }
                    val recapBody = if (last24hSpend > 0.0) {
                        "Spent ${formatEgp(last24hSpend)} in the last 24h. Don't let cash purchases slip through."
                    } else {
                        "Don't let cash or card purchases slip through the cracks."
                    }
                    TransactionNotifier.showAlert(context, 8999, "\uD83D\uDCB3 Spending recap", recapBody)

                    // 2) Month-over-month spending spike vs the same days last month
                    val thisMonthStart = Calendar.getInstance().apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val prevMonthCal = Calendar.getInstance().apply {
                        add(Calendar.MONTH, -1)
                    }
                    val prevMonthStart = (prevMonthCal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, 1)
                        set(Calendar.HOUR_OF_DAY, 0)
                        set(Calendar.MINUTE, 0)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }.timeInMillis
                    val prevCutoffDay = today.coerceAtMost(prevMonthCal.getActualMaximum(Calendar.DAY_OF_MONTH))
                    val prevMonthCutoff = (prevMonthCal.clone() as Calendar).apply {
                        set(Calendar.DAY_OF_MONTH, prevCutoffDay)
                        set(Calendar.HOUR_OF_DAY, 23)
                        set(Calendar.MINUTE, 59)
                        set(Calendar.SECOND, 59)
                        set(Calendar.MILLISECOND, 999)
                    }.timeInMillis

                    val thisMonthTxs = allTxs.filter { it.timestamp >= thisMonthStart }
                    val thisMonthSpend = thisMonthTxs.sumOf { it.amount }
                    val prevMonthSpend = allTxs
                        .filter { it.timestamp in prevMonthStart..prevMonthCutoff }
                        .sumOf { it.amount }

                    if (prevMonthSpend > 0.0 && thisMonthSpend > prevMonthSpend * 1.2) {
                        val pctMore = (((thisMonthSpend - prevMonthSpend) / prevMonthSpend) * 100.0).toInt()
                        val topCat = thisMonthTxs
                            .groupBy { it.category }
                            .maxByOrNull { (_, list) -> list.sumOf { it.amount } }
                            ?.key ?: "expenses"
                        TransactionNotifier.showAlert(
                            context,
                            8998,
                            "\uD83D\uDCC8 Spending went up",
                            "You're spending about $pctMore% more than last month. Most of it is going to $topCat."
                        )
                    }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
