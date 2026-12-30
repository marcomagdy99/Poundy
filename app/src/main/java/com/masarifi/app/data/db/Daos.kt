package com.masarifi.app.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.masarifi.app.data.model.AccountEntity
import com.masarifi.app.data.model.CategoryBudgetEntity
import com.masarifi.app.data.model.CommitmentEntity
import com.masarifi.app.data.model.DebtEntity
import com.masarifi.app.data.model.IgnoredEntryEntity
import com.masarifi.app.data.model.IgnoredMessageEntity
import com.masarifi.app.data.model.MerchantRuleEntity
import com.masarifi.app.data.model.ParserRuleEntity
import com.masarifi.app.data.model.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    suspend fun getAll(): List<AccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Delete
    suspend fun delete(account: AccountEntity)

    @Query("DELETE FROM accounts")
    suspend fun clearAll()

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :id")
    suspend fun adjustBalance(id: Long, delta: Long)

    @Query("UPDATE accounts SET lastReportedBalance = :reported, lastReportedAt = :at WHERE id = :id AND lastReportedAt <= :at")
    suspend fun updateReportedBalance(id: Long, reported: Long, at: Long)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE timestamp >= :since ORDER BY timestamp DESC")
    suspend fun getSince(since: Long): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Query("SELECT COUNT(*) FROM transactions WHERE fingerprint = :fingerprint AND timestamp >= :since")
    suspend fun countByFingerprintSince(fingerprint: String, since: Long): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Delete
    suspend fun delete(tx: TransactionEntity)

    @Query("DELETE FROM transactions")
    suspend fun clearAll()

    @Query("DELETE FROM transactions WHERE accountId = :accountId OR toAccountId = :accountId")
    suspend fun deleteByAccount(accountId: Long)

    @Query("UPDATE transactions SET accountId = :toAccountId WHERE accountId = :fromAccountId")
    suspend fun reassignAccount(fromAccountId: Long, toAccountId: Long)

    @Query("UPDATE transactions SET toAccountId = :toAccountId WHERE toAccountId = :fromAccountId")
    suspend fun reassignDestination(fromAccountId: Long, toAccountId: Long)

    @Query("UPDATE transactions SET category = :category WHERE id = :id")
    suspend fun updateCategory(id: Long, category: String)

    @Query("UPDATE transactions SET merchant = :merchant WHERE id = :id")
    suspend fun updateMerchant(id: Long, merchant: String)

    @Query("UPDATE transactions SET category = :toCategory WHERE category = :fromCategory")
    suspend fun renameCategory(fromCategory: String, toCategory: String)

    @Query("UPDATE transactions SET category = :category, note = :note, tripTag = :tripTag, photoUri = :photoUri WHERE id = :id")
    suspend fun updateDetails(id: Long, category: String, note: String, tripTag: String, photoUri: String)
}

@Dao
interface CommitmentDao {
    @Query("SELECT * FROM commitments ORDER BY dueDay ASC, id DESC")
    fun observeAll(): Flow<List<CommitmentEntity>>

    @Query("SELECT * FROM commitments")
    suspend fun getAll(): List<CommitmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(commitment: CommitmentEntity): Long

    @Update
    suspend fun update(commitment: CommitmentEntity)

    @Delete
    suspend fun delete(commitment: CommitmentEntity)

    @Query("DELETE FROM commitments")
    suspend fun clearAll()
}

@Dao
interface ParserRuleDao {
    @Query("SELECT * FROM parser_rules ORDER BY bankName ASC")
    fun observeAll(): Flow<List<ParserRuleEntity>>

    @Query("SELECT * FROM parser_rules WHERE enabled = 1")
    suspend fun getEnabled(): List<ParserRuleEntity>

    @Query("SELECT * FROM parser_rules")
    suspend fun getAll(): List<ParserRuleEntity>

    @Query("SELECT COUNT(*) FROM parser_rules")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rules: List<ParserRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: ParserRuleEntity): Long

    @Update
    suspend fun update(rule: ParserRuleEntity)

    @Delete
    suspend fun delete(rule: ParserRuleEntity)

    @Query("DELETE FROM parser_rules")
    suspend fun clearAll()
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules ORDER BY merchantPattern ASC")
    fun observeAll(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules")
    suspend fun getAll(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(rule: MerchantRuleEntity): Long

    @Delete
    suspend fun delete(rule: MerchantRuleEntity)

    @Query("DELETE FROM merchant_rules")
    suspend fun clearAll()
}

@Dao
interface IgnoredEntryDao {
    @Query("SELECT * FROM ignored_entries ORDER BY id DESC")
    fun observeAll(): Flow<List<IgnoredEntryEntity>>

    @Query("SELECT * FROM ignored_entries")
    suspend fun getAll(): List<IgnoredEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: IgnoredEntryEntity): Long

    @Delete
    suspend fun delete(entry: IgnoredEntryEntity)

    @Query("DELETE FROM ignored_entries")
    suspend fun clearAll()
}

@Dao
interface CategoryBudgetDao {
    @Query("SELECT * FROM category_budgets ORDER BY category ASC")
    fun observeAll(): Flow<List<CategoryBudgetEntity>>

    @Query("SELECT * FROM category_budgets")
    suspend fun getAll(): List<CategoryBudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(budget: CategoryBudgetEntity): Long

    @Delete
    suspend fun delete(budget: CategoryBudgetEntity)

    @Query("DELETE FROM category_budgets")
    suspend fun clearAll()
}

@Dao
interface DebtDao {
    @Query("SELECT * FROM debts ORDER BY settled ASC, timestamp DESC")
    fun observeAll(): Flow<List<DebtEntity>>

    @Query("SELECT * FROM debts")
    suspend fun getAll(): List<DebtEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(debt: DebtEntity): Long

    @Update
    suspend fun update(debt: DebtEntity)

    @Delete
    suspend fun delete(debt: DebtEntity)

    @Query("DELETE FROM debts")
    suspend fun clearAll()
}

@Dao
interface IgnoredMessageDao {
    @Query("SELECT * FROM ignored_messages WHERE status = 'new' ORDER BY timestamp DESC")
    fun observeNew(): Flow<List<IgnoredMessageEntity>>

    @Query("SELECT COUNT(*) FROM ignored_messages WHERE status = 'new' AND timestamp >= :since")
    fun observeNewCountSince(since: Long): Flow<Int>

    @Query("SELECT * FROM ignored_messages ORDER BY timestamp DESC")
    suspend fun getAll(): List<IgnoredMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(msg: IgnoredMessageEntity): Long

    @Query("UPDATE ignored_messages SET status = 'converted', convertedTransactionId = :txId WHERE id = :id")
    suspend fun markConverted(id: Long, txId: Long)

    @Query("UPDATE ignored_messages SET status = 'dismissed' WHERE id = :id")
    suspend fun dismiss(id: Long)

    @Query("DELETE FROM ignored_messages WHERE id NOT IN (SELECT id FROM ignored_messages ORDER BY timestamp DESC LIMIT :keep)")
    suspend fun pruneToLast(keep: Int = 500)

    @Query("DELETE FROM ignored_messages")
    suspend fun clearAll()
}
