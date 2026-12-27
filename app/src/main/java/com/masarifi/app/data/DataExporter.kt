package com.masarifi.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionType
import com.masarifi.app.ui.formatEgp
import com.masarifi.app.ui.formatShortDate
import java.io.File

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
                appendLine("\"${formatShortDate(t.timestamp)}\",${t.type.name},${"%.2f".format(java.util.Locale.US, t.amount / 100.0)},\"${t.category}\",\"$merchant\",\"$acc\",${t.source.name},\"$note\"")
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

    /** Generates a clean A4 PDF report using Android's built-in PdfDocument and shares it. */
    fun sharePdfReport(context: Context, transactions: List<TransactionEntity>, accounts: List<AccountEntity>) {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        val titlePaint = Paint().apply { textSize = 18f; isFakeBoldText = true; color = Color.rgb(14, 116, 144) }
        val boldPaint = Paint().apply { textSize = 11f; isFakeBoldText = true; color = Color.BLACK }
        val bodyPaint = Paint().apply { textSize = 10f; color = Color.DKGRAY }

        var y = 48f
        canvas.drawText("Poundy Expense Report", 40f, y, titlePaint)
        y += 22f
        val totalBal = accounts
            .filter { !it.excludeFromTotal && it.type != com.masarifi.app.data.model.AccountType.CREDIT_CARD }
            .sumOf { it.balance }
        val totalOut = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }
        val totalIn = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        canvas.drawText("Balance: ${formatEgp(totalBal)}   |   In: ${formatEgp(totalIn)}   |   Out: ${formatEgp(totalOut)}", 40f, y, boldPaint)
        y += 24f

        canvas.drawText("Date", 40f, y, boldPaint)
        canvas.drawText("Type", 120f, y, boldPaint)
        canvas.drawText("Amount", 195f, y, boldPaint)
        canvas.drawText("Category", 285f, y, boldPaint)
        canvas.drawText("Merchant", 385f, y, boldPaint)
        y += 14f

        transactions.take(40).forEach { t ->
            if (y > 800f) return@forEach
            canvas.drawText(formatShortDate(t.timestamp), 40f, y, bodyPaint)
            canvas.drawText(t.type.name.take(8), 120f, y, bodyPaint)
            canvas.drawText(formatEgp(kotlin.math.abs(t.amount), showDecimals = false), 195f, y, bodyPaint)
            canvas.drawText(t.category.take(14), 285f, y, bodyPaint)
            canvas.drawText(t.merchant.take(22), 385f, y, bodyPaint)
            y += 16f
        }
        doc.finishPage(page)

        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "Poundy_Report.pdf")
        file.outputStream().use { doc.writeTo(it) }
        doc.close()

        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(Intent.createChooser(intent, "Share Poundy PDF Report").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
