package pl.kadrixter.wydatki.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

/*
 * Każda tabela, którą kiedyś będzie trzeba synchronizować z serwerem, ma:
 *  - id: stabilne UUID (tekst), nadawane na telefonie,
 *  - updatedAt: czas ostatniej zmiany (ms),
 *  - deleted: miękkie usunięcie (rekord zostaje, tylko znika z widoków).
 * Kwoty zawsze w groszach (Long), nigdy w Double.
 */

fun newId(): String = UUID.randomUUID().toString()

enum class TxType { EXPENSE, INCOME }

enum class TxSource { WALLET, PEOPAY, MANUAL, IMPORT }

enum class ParseStatus {
    /** Parser rozpoznał i utworzył transakcję. */
    PARSED,
    /** Parser nie zrozumiał: czeka na liście „do sprawdzenia”. */
    UNPARSED,
    /** Użytkownik zatwierdził ręcznie. */
    APPROVED,
    /** Użytkownik odrzucił. */
    REJECTED,
    /** Nie dotyczy pieniędzy (np. powiadomienie reklamowe) albo zapisane tylko w trybie debug. */
    IGNORED,
}

/** Surowe powiadomienie z Portfela / PeoPay. Służy do debugowania i jako źródło dla parserów. */
@Entity(
    tableName = "raw_notifications",
    indices = [Index("postedAt"), Index("parseStatus"), Index(value = ["fingerprint"], unique = true)],
)
data class RawNotificationEntity(
    @PrimaryKey val id: String = newId(),
    val packageName: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val subText: String?,
    /** Wszystkie extras powiadomienia jako JSON (klucz -> tekst). */
    val extrasJson: String,
    val channelId: String?,
    val category: String?,
    val notificationKey: String?,
    val postedAt: Long,
    val receivedAt: Long,
    /** Skrót pakiet+treść+czas co do minuty: to samo powiadomienie wysłane ponownie nie dubluje się. */
    val fingerprint: String,
    val parseStatus: ParseStatus,
    /** true = zapisane w trybie „wszystkie apki” (tylko do podglądu pakietów). */
    val debugOnly: Boolean = false,
    val transactionId: String? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

@Entity(
    tableName = "transactions",
    indices = [Index("occurredAt"), Index("merchantKey"), Index("categoryId"), Index("duplicateOfId")],
)
data class TransactionEntity(
    @PrimaryKey val id: String = newId(),
    val amountMinor: Long,
    val currency: String = "PLN",
    val type: TxType,
    val merchantRaw: String?,
    /** Znormalizowana nazwa sklepu/nadawcy (do reguł kategorii, subskrypcji, deduplikacji). */
    val merchantKey: String?,
    val categoryId: String?,
    val description: String?,
    val occurredAt: Long,
    val source: TxSource,
    val rawNotificationId: String? = null,
    /** Gdy ustawione: ten rekord to duplikat innego i nie wlicza się do sum. */
    val duplicateOfId: String? = null,
    /** Użytkownik powiedział „to nie duplikat”: deduplikacja więcej go nie rusza. */
    val notDuplicate: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

@Entity(tableName = "categories", indices = [Index(value = ["name"])])
data class CategoryEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,
    /** Nazwa ikony Material (np. "ShoppingCart"). */
    val icon: String,
    /** Odcień 0..360; kolor liczony stonowanie w UI. */
    val hue: Int,
    /** Dotyczy wydatków, wpływów czy obu (null). */
    val type: TxType? = null,
    val autoCreated: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

enum class RuleSource { USER, BUILTIN }

/** „Ten sklep = ta kategoria”. Reguły użytkownika mają pierwszeństwo przed wbudowanymi. */
@Entity(tableName = "merchant_rules", indices = [Index(value = ["merchantKey"], unique = true)])
data class MerchantRuleEntity(
    @PrimaryKey val id: String = newId(),
    val merchantKey: String,
    val categoryId: String,
    val source: RuleSource = RuleSource.USER,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

enum class BudgetPeriod { WEEK, MONTH }

@Entity(tableName = "budgets", indices = [Index("categoryId")])
data class BudgetEntity(
    @PrimaryKey val id: String = newId(),
    val categoryId: String,
    val period: BudgetPeriod = BudgetPeriod.MONTH,
    val limitMinor: Long,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

enum class SubscriptionMark { CONFIRMED, NOT_SUBSCRIPTION }

@Entity(tableName = "subscription_marks", indices = [Index(value = ["merchantKey"], unique = true)])
data class SubscriptionMarkEntity(
    @PrimaryKey val id: String = newId(),
    val merchantKey: String,
    val mark: SubscriptionMark,
    val updatedAt: Long = System.currentTimeMillis(),
    val deleted: Boolean = false,
)

/** Co już zostało powiadomione (limit 80% w danym miesiącu, alert dla transakcji itd.), żeby się nie powtarzało. */
@Entity(tableName = "alert_log", indices = [Index(value = ["alertKey"], unique = true)])
data class AlertLogEntity(
    @PrimaryKey val id: String = newId(),
    val alertKey: String,
    val firedAt: Long = System.currentTimeMillis(),
)
