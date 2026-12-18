package pl.kadrixter.wydatki.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface RawNotificationDao {
    /** Zwraca -1, gdy takie samo powiadomienie (ten sam fingerprint) już jest. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(n: RawNotificationEntity): Long

    @Upsert
    suspend fun upsert(n: RawNotificationEntity)

    @Query("SELECT * FROM raw_notifications WHERE deleted = 0 ORDER BY postedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 500): Flow<List<RawNotificationEntity>>

    @Query("SELECT * FROM raw_notifications WHERE deleted = 0 AND parseStatus = 'UNPARSED' AND debugOnly = 0 ORDER BY postedAt DESC")
    fun observeToReview(): Flow<List<RawNotificationEntity>>

    @Query("SELECT COUNT(*) FROM raw_notifications WHERE deleted = 0 AND parseStatus = 'UNPARSED' AND debugOnly = 0")
    fun observeToReviewCount(): Flow<Int>

    @Query("SELECT * FROM raw_notifications WHERE deleted = 0 ORDER BY postedAt ASC")
    suspend fun all(): List<RawNotificationEntity>

    @Query("SELECT * FROM raw_notifications WHERE id = :id")
    suspend fun byId(id: String): RawNotificationEntity?

    @Query("SELECT MAX(receivedAt) FROM raw_notifications WHERE debugOnly = 0")
    fun observeLastReceived(): Flow<Long?>

    @Query("DELETE FROM raw_notifications WHERE debugOnly = 1")
    suspend fun clearDebugOnly()

    @Query("UPDATE raw_notifications SET parseStatus = :status, transactionId = :txId, updatedAt = :now WHERE id = :id")
    suspend fun setStatus(id: String, status: ParseStatus, txId: String?, now: Long = System.currentTimeMillis())
}

@Dao
interface TransactionDao {
    @Upsert
    suspend fun upsert(t: TransactionEntity)

    @Upsert
    suspend fun upsertAll(t: List<TransactionEntity>)

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun byId(id: String): TransactionEntity?

    @Query("SELECT * FROM transactions WHERE id = :id")
    fun observe(id: String): Flow<TransactionEntity?>

    /** Wszystkie (z duplikatami, bez usuniętych) w przedziale [from, to). */
    @Query("SELECT * FROM transactions WHERE deleted = 0 AND occurredAt >= :from AND occurredAt < :to ORDER BY occurredAt DESC")
    fun observeRange(from: Long, to: Long): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE deleted = 0 AND duplicateOfId IS NULL AND occurredAt >= :from AND occurredAt < :to ORDER BY occurredAt DESC")
    suspend fun countedInRange(from: Long, to: Long): List<TransactionEntity>

    /** Kandydaci do deduplikacji: ta sama kwota i typ w oknie czasowym. */
    @Query("""SELECT * FROM transactions WHERE deleted = 0 AND amountMinor = :amount AND type = :type
              AND occurredAt BETWEEN :from AND :to AND id != :exceptId""")
    suspend fun sameAmountAround(amount: Long, type: TxType, from: Long, to: Long, exceptId: String): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deleted = 0 ORDER BY occurredAt ASC")
    suspend fun all(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE deleted = 0 AND merchantKey = :key")
    suspend fun byMerchantKey(key: String): List<TransactionEntity>
}

@Dao
interface CategoryDao {
    @Upsert
    suspend fun upsert(c: CategoryEntity)

    @Upsert
    suspend fun upsertAll(c: List<CategoryEntity>)

    @Query("SELECT * FROM categories WHERE deleted = 0 ORDER BY name COLLATE LOCALIZED")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories WHERE deleted = 0")
    suspend fun all(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE deleted = 0 AND name = :name COLLATE NOCASE LIMIT 1")
    suspend fun byName(name: String): CategoryEntity?

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface MerchantRuleDao {
    @Upsert
    suspend fun upsert(r: MerchantRuleEntity)

    @Query("SELECT * FROM merchant_rules WHERE deleted = 0 AND merchantKey = :key LIMIT 1")
    suspend fun byKey(key: String): MerchantRuleEntity?

    @Query("SELECT * FROM merchant_rules WHERE deleted = 0")
    fun observeAll(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules")
    suspend fun all(): List<MerchantRuleEntity>
}

@Dao
interface BudgetDao {
    @Upsert
    suspend fun upsert(b: BudgetEntity)

    @Query("SELECT * FROM budgets WHERE deleted = 0")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun all(): List<BudgetEntity>
}

@Dao
interface SubscriptionMarkDao {
    @Upsert
    suspend fun upsert(m: SubscriptionMarkEntity)

    @Query("SELECT * FROM subscription_marks WHERE deleted = 0")
    fun observeAll(): Flow<List<SubscriptionMarkEntity>>

    @Query("SELECT * FROM subscription_marks")
    suspend fun all(): List<SubscriptionMarkEntity>
}

@Dao
interface AlertLogDao {
    /** -1 = już było. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(a: AlertLogEntity): Long
}
