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
    version = 5,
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

        fun get(context: Context): MasarifiDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasarifiDatabase::class.java,
                    "masarifi.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
