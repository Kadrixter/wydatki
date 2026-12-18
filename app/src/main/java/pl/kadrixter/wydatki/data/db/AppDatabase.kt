package pl.kadrixter.wydatki.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter fun txType(v: TxType?): String? = v?.name
    @TypeConverter fun txType(v: String?): TxType? = v?.let { TxType.valueOf(it) }
    @TypeConverter fun txSource(v: TxSource): String = v.name
    @TypeConverter fun txSource(v: String): TxSource = TxSource.valueOf(v)
    @TypeConverter fun parseStatus(v: ParseStatus): String = v.name
    @TypeConverter fun parseStatus(v: String): ParseStatus = ParseStatus.valueOf(v)
    @TypeConverter fun ruleSource(v: RuleSource): String = v.name
    @TypeConverter fun ruleSource(v: String): RuleSource = RuleSource.valueOf(v)
    @TypeConverter fun budgetPeriod(v: BudgetPeriod): String = v.name
    @TypeConverter fun budgetPeriod(v: String): BudgetPeriod = BudgetPeriod.valueOf(v)
    @TypeConverter fun subMark(v: SubscriptionMark): String = v.name
    @TypeConverter fun subMark(v: String): SubscriptionMark = SubscriptionMark.valueOf(v)
}

/*
 * Zmiany schematu: podbić version i dodać AutoMigration albo Migration.
 * Nigdy fallbackToDestructiveMigration: dane użytkownika mają przetrwać każdą aktualizację.
 */
@Database(
    entities = [
        RawNotificationEntity::class, TransactionEntity::class, CategoryEntity::class,
        MerchantRuleEntity::class, BudgetEntity::class, SubscriptionMarkEntity::class, AlertLogEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun rawNotifications(): RawNotificationDao
    abstract fun transactions(): TransactionDao
    abstract fun categories(): CategoryDao
    abstract fun merchantRules(): MerchantRuleDao
    abstract fun budgets(): BudgetDao
    abstract fun subscriptionMarks(): SubscriptionMarkDao
    abstract fun alertLog(): AlertLogDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "wydatki.db").build()
    }
}
