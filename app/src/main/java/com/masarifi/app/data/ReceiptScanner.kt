package com.masarifi.app.data

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.masarifi.app.domain.parseMoneyToPiasters
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

data class ScannedReceipt(
    val amount: Long?,
    val merchant: String,
    val rawText: String
)

object ReceiptScanner {
    private val totalLineRegex = Regex("""(?i)(?:total|grand\s*total|net|amount\s*due|paid|الإجمالي|المجموع|المطلوب)[^\d]{0,12}([\d,]+(?:\.\d{1,2})?)""")
    private val anyAmountRegex = Regex("""([\d,]+\.\d{2})""")

    suspend fun scan(context: Context, imageUri: Uri): Result<ScannedReceipt> = runCatching {
        val image = InputImage.fromFilePath(context, imageUri)
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        val text = suspendCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { cont.resume(it.text) }
                .addOnFailureListener { cont.resume("") }
        }
        parseReceiptText(text)
    }

    fun parseReceiptText(text: String): ScannedReceipt {
        val lines = text.lines().map { it.trim() }.filter { it.isNotEmpty() }
        val merchant = lines.firstOrNull { line ->
            line.length in 3..32 && line.any { it.isLetter() }
        } ?: "Receipt"

        val totalFromKeyword = lines.reversed().firstNotNullOfOrNull { line ->
            totalLineRegex.find(line)?.groupValues?.getOrNull(1)
                ?.let { parseMoneyToPiasters(it) }
        }
        val fallbackMax = anyAmountRegex.findAll(text)
            .mapNotNull { parseMoneyToPiasters(it.groupValues[1]) }
            .maxOrNull()

        return ScannedReceipt(
            amount = totalFromKeyword ?: fallbackMax,
            merchant = merchant.take(28),
            rawText = text.take(400)
        )
    }
}
