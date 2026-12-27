package com.masarifi.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.Button
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity as actionStartActivityIntent
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.masarifi.app.MainActivity
import com.masarifi.app.data.AppPrefs
import com.masarifi.app.data.db.MasarifiDatabase
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.domain.calculateSafeToSpend
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.startOfTodayMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Calendar

class MasarifiWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val db = MasarifiDatabase.get(context)
        val prefs = AppPrefs(context)
        val allTxs = db.transactionDao().getAll()
        val allCommitments = db.commitmentDao().getAll()
        val totalBalance = db.accountDao().getAll()
            .filter { !it.excludeFromTotal && it.type != com.masarifi.app.data.model.AccountType.CREDIT_CARD }
            .sumOf { it.balance }
        val todaySpend = allTxs
            .filter { it.timestamp >= startOfTodayMillis() && it.type == TransactionType.EXPENSE }
            .sumOf { it.amount }
        val cal = Calendar.getInstance()
        val paidSet = prefs.paidCommitments.first().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val pausedSet = prefs.pausedCommitments.first().split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        val safeToSpend = calculateSafeToSpend(
            transactions = allTxs,
            commitments = allCommitments,
            year = cal.get(Calendar.YEAR),
            monthZeroBased = cal.get(Calendar.MONTH),
            dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
            maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH),
            paidCommitmentKeys = paidSet,
            pausedCommitmentIds = pausedSet
        )
        val safeLabel = if (safeToSpend.isOversubscribed) {
            "Over by ${formatEgp(safeToSpend.oversubscribedBy, showDecimals = false)}"
        } else {
            "Safe: ${formatEgp(safeToSpend.dailyAmount, showDecimals = false)}/day"
        }
        val quickAddIntent = Intent(context, MainActivity::class.java).apply {
            action = ACTION_QUICK_ADD
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        provideContent {
            WidgetContent(totalBalance, todaySpend, safeLabel, quickAddIntent)
        }
    }

    companion object {
        const val ACTION_QUICK_ADD = "com.masarifi.app.ACTION_QUICK_ADD"
    }
}

@Composable
private fun WidgetContent(totalBalance: Long, todaySpend: Long, safeLabel: String, quickAddIntent: Intent) {
    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(Color(0xFF0E7490))
            .padding(14.dp)
            .clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = GlanceModifier.defaultWeight()) {
            Text(
                text = "POUNDY BALANCE",
                style = TextStyle(color = ColorProvider(Color(0xFFD6F1F8)), fontSize = 10.sp)
            )
            Text(
                text = formatEgp(totalBalance, showDecimals = false),
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(
                text = "$safeLabel • Today: ${formatEgp(todaySpend, showDecimals = false)}",
                style = TextStyle(color = ColorProvider(Color(0xFFE0F2FE)), fontSize = 10.sp)
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Button(
            text = "+ Add",
            onClick = actionStartActivityIntent(quickAddIntent)
        )
    }
}

class MasarifiWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MasarifiWidget()
}

object MasarifiWidgetUpdater {
    fun refresh(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { MasarifiWidget().updateAll(context.applicationContext) }
        }
    }
}
