package com.masarifi.app.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.AccountType
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.CommitmentKind
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.IgnoredMessageEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import com.masarifi.app.data.model.TransactionSource
import com.masarifi.app.data.model.TransactionType

class Converters {
    @TypeConverter fun fromAccountType(v: AccountType): String = v.name
    @TypeConverter fun toAccountType(v: String): AccountType = AccountType.valueOf(v)
    @TypeConverter fun fromTxType(v: TransactionType): String = v.name
    @TypeConverter fun toTxType(v: String): TransactionType = TransactionType.valueOf(v)
    @TypeConverter fun fromTxSource(v: TransactionSource): String = v.name
    @TypeConverter fun toTxSource(v: String): TransactionSource = TransactionSource.valueOf(v)
    @TypeConverter fun fromCommitmentKind(v: CommitmentKind): String = v.name
    @TypeConverter fun toCommitmentKind(v: String): CommitmentKind = CommitmentKind.valueOf(v)
}

@Database(
    entities = [
        AccountEntity::class,
        TransactionEntity::class,
        CommitmentEntity::class,
        ParserRuleEntity::class,
        MerchantRuleEntity::class,
        IgnoredEntryEntity::class,
        CategoryBudgetEntity::class,
        DebtEntity::class,
        IgnoredMessageEntity::class
    ],
    version = 6,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MasarifiDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun commitmentDao(): CommitmentDao
    abstract fun parserRuleDao(): ParserRuleDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun ignoredEntryDao(): IgnoredEntryDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun debtDao(): DebtDao
    abstract fun ignoredMessageDao(): IgnoredMessageDao

    companion object {
        @Volatile private var instance: MasarifiDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE commitments ADD COLUMN billingCycle TEXT NOT NULL DEFAULT 'MONTHLY'")
                db.execSQL("ALTER TABLE commitments ADD COLUMN whoAdds TEXT NOT NULL DEFAULT 'SMS'")
                db.execSQL("ALTER TABLE commitments ADD COLUMN remindDaysBefore INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE commitments ADD COLUMN currency TEXT NOT NULL DEFAULT 'EGP'")
                db.execSQL("ALTER TABLE commitments ADD COLUMN exchangeRate REAL NOT NULL DEFAULT 1.0")
                db.execSQL("ALTER TABLE commitments ADD COLUMN note TEXT NOT NULL DEFAULT ''")
                db.execSQL("CREATE TABLE IF NOT EXISTS merchant_rules (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, merchantPattern TEXT NOT NULL, category TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS ignored_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, value TEXT NOT NULL, isTextPhrase INTEGER NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS category_budgets (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, category TEXT NOT NULL, monthlyLimit REAL NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS debts (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personName TEXT NOT NULL, amount REAL NOT NULL, isOwedToMe INTEGER NOT NULL, note TEXT NOT NULL, settled INTEGER NOT NULL, timestamp INTEGER NOT NULL)")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN excludeFromTotal INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN photoUri TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE transactions ADD COLUMN tripTag TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE accounts ADD COLUMN lastReportedBalance REAL")
                db.execSQL("ALTER TABLE accounts ADD COLUMN lastReportedAt INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN reportedBalance REAL")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS ignored_messages (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "timestamp INTEGER NOT NULL, " +
                        "source TEXT NOT NULL, " +
                        "sender TEXT NOT NULL, " +
                        "packageName TEXT NOT NULL, " +
                        "rawText TEXT NOT NULL, " +
                        "reason TEXT NOT NULL, " +
                        "status TEXT NOT NULL, " +
                        "convertedTransactionId INTEGER)"
                )
            }
        }

        // Money columns move from REAL pounds to INTEGER piasters. SQLite
        // ROUND is half away from zero, matching Money.toPiasters. Tables are
        // rebuilt because the declared column type changes; ids are copied
        // explicitly so references and sqlite_sequence survive.
        internal val MIGRATION_5_6_SQL = listOf(
            "CREATE TABLE accounts_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, bankKey TEXT NOT NULL, type TEXT NOT NULL, balance INTEGER NOT NULL, creditLimit INTEGER NOT NULL, last4 TEXT NOT NULL, senderAliases TEXT NOT NULL, colorHex INTEGER NOT NULL, createdAt INTEGER NOT NULL, excludeFromTotal INTEGER NOT NULL DEFAULT 0, lastReportedBalance INTEGER, lastReportedAt INTEGER NOT NULL DEFAULT 0)",
            "INSERT INTO accounts_new (id, name, bankKey, type, balance, creditLimit, last4, senderAliases, colorHex, createdAt, excludeFromTotal, lastReportedBalance, lastReportedAt) SELECT id, name, bankKey, type, CAST(ROUND(balance * 100) AS INTEGER), CAST(ROUND(creditLimit * 100) AS INTEGER), last4, senderAliases, colorHex, createdAt, excludeFromTotal, CASE WHEN lastReportedBalance IS NULL THEN NULL ELSE CAST(ROUND(lastReportedBalance * 100) AS INTEGER) END, lastReportedAt FROM accounts",
            "DROP TABLE accounts",
            "ALTER TABLE accounts_new RENAME TO accounts",
            "CREATE TABLE transactions_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, accountId INTEGER NOT NULL, toAccountId INTEGER, type TEXT NOT NULL, amount INTEGER NOT NULL, category TEXT NOT NULL, merchant TEXT NOT NULL, note TEXT NOT NULL, source TEXT NOT NULL, rawMessage TEXT NOT NULL, fingerprint TEXT NOT NULL, linkedTransferId INTEGER, timestamp INTEGER NOT NULL, photoUri TEXT NOT NULL DEFAULT '', tripTag TEXT NOT NULL DEFAULT '', reportedBalance INTEGER)",
            "INSERT INTO transactions_new (id, accountId, toAccountId, type, amount, category, merchant, note, source, rawMessage, fingerprint, linkedTransferId, timestamp, photoUri, tripTag, reportedBalance) SELECT id, accountId, toAccountId, type, CAST(ROUND(amount * 100) AS INTEGER), category, merchant, note, source, rawMessage, fingerprint, linkedTransferId, timestamp, photoUri, tripTag, CASE WHEN reportedBalance IS NULL THEN NULL ELSE CAST(ROUND(reportedBalance * 100) AS INTEGER) END FROM transactions",
            "DROP TABLE transactions",
            "ALTER TABLE transactions_new RENAME TO transactions",
            "CREATE TABLE commitments_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, kind TEXT NOT NULL, title TEXT NOT NULL, provider TEXT NOT NULL, amount INTEGER NOT NULL, dueDay INTEGER NOT NULL, totalMonths INTEGER NOT NULL, paidMonths INTEGER NOT NULL, startDateMillis INTEGER NOT NULL, gam3eyaTurn INTEGER NOT NULL, gam3eyaCollected INTEGER NOT NULL, interestRate REAL NOT NULL, payoutCycleMonths INTEGER NOT NULL, colorHex INTEGER NOT NULL, linkedAccountId INTEGER, billingCycle TEXT NOT NULL DEFAULT 'MONTHLY', whoAdds TEXT NOT NULL DEFAULT 'SMS', remindDaysBefore INTEGER NOT NULL DEFAULT 1, currency TEXT NOT NULL DEFAULT 'EGP', exchangeRate REAL NOT NULL DEFAULT 1.0, note TEXT NOT NULL DEFAULT '')",
            "INSERT INTO commitments_new (id, kind, title, provider, amount, dueDay, totalMonths, paidMonths, startDateMillis, gam3eyaTurn, gam3eyaCollected, interestRate, payoutCycleMonths, colorHex, linkedAccountId, billingCycle, whoAdds, remindDaysBefore, currency, exchangeRate, note) SELECT id, kind, title, provider, CAST(ROUND(amount * 100) AS INTEGER), dueDay, totalMonths, paidMonths, startDateMillis, gam3eyaTurn, gam3eyaCollected, interestRate, payoutCycleMonths, colorHex, linkedAccountId, billingCycle, whoAdds, remindDaysBefore, currency, exchangeRate, note FROM commitments",
            "DROP TABLE commitments",
            "ALTER TABLE commitments_new RENAME TO commitments",
            "CREATE TABLE category_budgets_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, category TEXT NOT NULL, monthlyLimit INTEGER NOT NULL)",
            "INSERT INTO category_budgets_new (id, category, monthlyLimit) SELECT id, category, CAST(ROUND(monthlyLimit * 100) AS INTEGER) FROM category_budgets",
            "DROP TABLE category_budgets",
            "ALTER TABLE category_budgets_new RENAME TO category_budgets",
            "CREATE TABLE debts_new (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, personName TEXT NOT NULL, amount INTEGER NOT NULL, isOwedToMe INTEGER NOT NULL, note TEXT NOT NULL, settled INTEGER NOT NULL, timestamp INTEGER NOT NULL)",
            "INSERT INTO debts_new (id, personName, amount, isOwedToMe, note, settled, timestamp) SELECT id, personName, CAST(ROUND(amount * 100) AS INTEGER), isOwedToMe, note, settled, timestamp FROM debts",
            "DROP TABLE debts",
            "ALTER TABLE debts_new RENAME TO debts"
        )

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                MIGRATION_5_6_SQL.forEach { db.execSQL(it) }
            }
        }

        fun get(context: Context): MasarifiDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasarifiDatabase::class.java,
                    "masarifi.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6)
                    .build()
                    .also { instance = it }
            }
    }
}
