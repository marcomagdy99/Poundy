package com.masarifi.app.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class AccountType(val label: String) {
    BANK("Bank Account"),
    CREDIT_CARD("Credit Card"),
    MOBILE_WALLET("Mobile Wallet"),
    PREPAID("Prepaid Card"),
    CASH("Cash"),
    GOLD("Gold"),
    SILVER("Silver"),
    INVESTMENT("Property / Investment"),
    CERTIFICATE("Bank Certificate")
}

enum class TransactionType {
    EXPENSE,
    INCOME,
    TRANSFER,
    ADJUSTMENT
}

enum class TransactionSource {
    MANUAL,
    SMS,
    NOTIFICATION
}

enum class CommitmentKind(val label: String, val isIncoming: Boolean) {
    SUBSCRIPTION("Subscription / Bill", false),
    INSTALLMENT("Installment", false),
    GAM3EYA("Gam3eya", false),
    CREDIT_CARD_BILL("Credit Card Bill", false),
    SALARY("Salary / Income", true),
    BANK_CERTIFICATE("Bank Certificate", true)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class BillingCycle(val label: String) {
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    QUARTERLY("Quarterly"),
    YEARLY("Yearly")
}

enum class WhoAdds(val label: String) {
    ME("Me (manual)"),
    SMS("Bank SMS / notification"),
    AUTO("Auto on due date")
}

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bankKey: String,
    val type: AccountType,
    val balance: Long,
    val creditLimit: Long = 0L,
    val last4: String = "",
    val senderAliases: String = "",
    val colorHex: Long = 0xFF0E7490,
    val createdAt: Long = System.currentTimeMillis(),
    val excludeFromTotal: Boolean = false,
    val lastReportedBalance: Long? = null,
    val lastReportedAt: Long = 0L
) {
    val creditSpent: Long get() = if (type == AccountType.CREDIT_CARD) (creditLimit - balance).coerceAtLeast(0L) else 0L
    val creditAvailable: Long get() = if (type == AccountType.CREDIT_CARD) balance.coerceAtLeast(0L) else balance
}

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val accountId: Long,
    val toAccountId: Long? = null,
    val type: TransactionType,
    val amount: Long,
    val category: String,
    val merchant: String,
    val note: String = "",
    val source: TransactionSource = TransactionSource.MANUAL,
    val rawMessage: String = "",
    val fingerprint: String = "",
    val linkedTransferId: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val photoUri: String = "",
    val tripTag: String = "",
    val reportedBalance: Long? = null
)

@Entity(tableName = "commitments")
data class CommitmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val kind: CommitmentKind,
    val title: String,
    val provider: String = "",
    val amount: Long,
    val dueDay: Int = 1,
    val totalMonths: Int = 0,
    val paidMonths: Int = 0,
    val startDateMillis: Long = System.currentTimeMillis(),
    val gam3eyaTurn: Int = 1,
    val gam3eyaCollected: Boolean = false,
    val interestRate: Double = 0.0,
    val payoutCycleMonths: Int = 1,
    val colorHex: Long = 0xFF0E7490,
    val linkedAccountId: Long? = null,
    val billingCycle: String = "MONTHLY",
    val whoAdds: String = "SMS",
    val remindDaysBefore: Int = 1,
    val currency: String = "EGP",
    val exchangeRate: Double = 1.0,
    val note: String = ""
) {
    val amountInEgp: Long get() = com.masarifi.app.domain.roundToPiasters(amount / 100.0 * exchangeRate.coerceAtLeast(0.0001))
}

@Entity(tableName = "parser_rules")
data class ParserRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bankName: String,
    val senderPatterns: String,
    val debitKeywords: String,
    val creditKeywords: String,
    val ignoreKeywords: String,
    val packageName: String = "",
    val enabled: Boolean = true
)

@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val merchantPattern: String,
    val category: String
)

@Entity(tableName = "ignored_entries")
data class IgnoredEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val value: String,
    val isTextPhrase: Boolean = false
)

@Entity(tableName = "category_budgets")
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val monthlyLimit: Long
)

@Entity(tableName = "debts")
data class DebtEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personName: String,
    val amount: Long,
    val isOwedToMe: Boolean = true,
    val note: String = "",
    val settled: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "ignored_messages")
data class IgnoredMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val source: String = "SMS",
    val sender: String = "",
    val packageName: String = "",
    val rawText: String = "",
    val reason: String = "",
    val status: String = "new", // "new" | "converted" | "dismissed"
    val convertedTransactionId: Long? = null
)
