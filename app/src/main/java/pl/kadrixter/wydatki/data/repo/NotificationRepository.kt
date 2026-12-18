package pl.kadrixter.wydatki.data.repo

import kotlinx.coroutines.flow.Flow
import pl.kadrixter.wydatki.data.db.AppDatabase
import pl.kadrixter.wydatki.data.db.ParseStatus
import pl.kadrixter.wydatki.data.db.RawNotificationEntity
import pl.kadrixter.wydatki.parsing.NotificationText
import pl.kadrixter.wydatki.parsing.ParseResult
import pl.kadrixter.wydatki.parsing.ParserRegistry
import java.security.MessageDigest

/** Powiadomienie odebrane przez listener, zanim trafi do bazy. */
data class IncomingNotification(
    val packageName: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val subText: String?,
    val extrasJson: String,
    val channelId: String?,
    val category: String?,
    val key: String?,
    /** Pole Notification.when: przy aktualizacji tego samego powiadomienia zwykle się nie zmienia. */
    val whenMs: Long,
    val postedAt: Long,
    val debugOnly: Boolean,
)

/**
 * Dostęp do surowych powiadomień. Interfejs, żeby kiedyś można było dopiąć zdalne źródło (VPS)
 * bez zmian w UI i listenerze.
 */
interface NotificationRepository {
    suspend fun ingest(n: IncomingNotification)
    fun observeRecent(): Flow<List<RawNotificationEntity>>
    fun observeToReviewCount(): Flow<Int>
    fun observeLastReceived(): Flow<Long?>
    suspend fun all(): List<RawNotificationEntity>
    suspend fun clearDebugOnly()
}

class LocalNotificationRepository(
    private val db: AppDatabase,
    private val parsers: ParserRegistry,
) : NotificationRepository {

    override suspend fun ingest(n: IncomingNotification) {
        val fingerprint = sha1(listOf(n.packageName, n.key, n.whenMs, n.title, n.text, n.bigText).joinToString("|"))
        val status = if (n.debugOnly) ParseStatus.IGNORED else when (
            parsers.parse(NotificationText(n.packageName, n.title, n.text, n.bigText, n.subText, n.postedAt))
        ) {
            // Etap 2: tu powstanie transakcja (z deduplikacją). Na razie wszystko czeka w bazie.
            is ParseResult.Transaction -> ParseStatus.UNPARSED
            ParseResult.NotTransaction -> ParseStatus.IGNORED
            ParseResult.Unknown -> ParseStatus.UNPARSED
        }
        db.rawNotifications().insert(
            RawNotificationEntity(
                packageName = n.packageName,
                title = n.title,
                text = n.text,
                bigText = n.bigText,
                subText = n.subText,
                extrasJson = n.extrasJson,
                channelId = n.channelId,
                category = n.category,
                notificationKey = n.key,
                postedAt = n.postedAt,
                receivedAt = System.currentTimeMillis(),
                fingerprint = fingerprint,
                parseStatus = status,
                debugOnly = n.debugOnly,
            )
        )
    }

    override fun observeRecent() = db.rawNotifications().observeRecent()
    override fun observeToReviewCount() = db.rawNotifications().observeToReviewCount()
    override fun observeLastReceived() = db.rawNotifications().observeLastReceived()
    override suspend fun all() = db.rawNotifications().all()
    override suspend fun clearDebugOnly() = db.rawNotifications().clearDebugOnly()

    private fun sha1(s: String): String =
        MessageDigest.getInstance("SHA-1").digest(s.toByteArray()).joinToString("") { "%02x".format(it) }
}
