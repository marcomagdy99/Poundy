package com.masarifi.app.data

import android.content.Context
import android.content.Intent
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.formatShortDate

object DataExporter {
    fun shareTextReport(context: Context, title: String, content: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, content)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun buildCsv(transactions: List<TransactionEntity>, accounts: List<AccountEntity>): String {
        val accMap = accounts.associate { it.id to it.name }
        return buildString {
            appendLine("Date,Type,Amount (EGP),Category,Merchant,Account,Source,Note")
            transactions.forEach { t ->
                val acc = accMap[t.accountId] ?: "Account"
                val merchant = t.merchant.replace(",", " ")
                val note = t.note.replace(",", " ")
                appendLine("\"${formatShortDate(t.timestamp)}\",${t.type.name},${t.amount},\"${t.category}\",\"$merchant\",\"$acc\",${t.source.name},\"$note\"")
            }
        }
    }

    fun buildHtmlReport(transactions: List<TransactionEntity>, accounts: List<AccountEntity>): String {
        val totalBal = accounts.sumOf { it.balance }
        val rows = transactions.joinToString("\n") { t ->
            "<tr><td>${formatShortDate(t.timestamp)}</td><td>${t.type.name}</td><td>${formatEgp(t.amount)}</td><td>${t.category}</td><td>${t.merchant}</td></tr>"
        }
        return """
            <!doctype html>
            <html><head><meta charset="utf-8"><title>Poundy Report</title>
            <style>body{font-family:sans-serif;padding:20px}table{border-collapse:collapse;width:100%}th,td{border:1px solid #ddd;padding:8px;text-align:left}th{background:#0E7490;color:#fff}</style>
            </head><body>
            <h2>Poundy Expense Report</h2>
            <p>Total Balance: <b>${formatEgp(totalBal)}</b></p>
            <table><tr><th>Date</th><th>Type</th><th>Amount</th><th>Category</th><th>Merchant</th></tr>$rows</table>
            </body></html>
        """.trimIndent()
    }
}
