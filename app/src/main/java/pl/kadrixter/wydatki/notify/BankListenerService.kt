package pl.kadrixter.wydatki.notify

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pl.kadrixter.wydatki.container
import pl.kadrixter.wydatki.data.repo.IncomingNotification

/**
 * Słucha powiadomień systemu. Bierze tylko Portfel i PeoPay; w trybie „wszystkie apki”
 * (ekran debug, 10 minut) zapisuje też inne, żeby było widać prawdziwe nazwy pakietów.
 * System sam utrzymuje tę usługę; nie trzeba usługi pierwszoplanowej.
 */
class BankListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        container.prefs.listenerConnected = true
        container.prefs.listenerConnectedAt = System.currentTimeMillis()
    }

    override fun onListenerDisconnected() {
        container.prefs.listenerConnected = false
        // Poproś system o ponowne podpięcie (np. po aktualizacji apki).
        NotificationListenerService.requestRebind(component(this))
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val c = container
        val known = sbn.packageName in Sources.packages
        val recordAll = System.currentTimeMillis() < c.prefs.recordAllUntil
        if (!known && !recordAll) return
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        // W trybie „wszystkie” pomijamy stałe powiadomienia (muzyka, nawigacja itp.).
        if (!known && (n.flags and Notification.FLAG_ONGOING_EVENT) != 0) return

        val e = n.extras ?: Bundle.EMPTY
        val incoming = IncomingNotification(
            packageName = sbn.packageName,
            title = e.text(Notification.EXTRA_TITLE_BIG) ?: e.text(Notification.EXTRA_TITLE),
            text = e.text(Notification.EXTRA_TEXT),
            bigText = e.text(Notification.EXTRA_BIG_TEXT)
                ?: e.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n"),
            subText = e.text(Notification.EXTRA_SUB_TEXT),
            extrasJson = extrasToJson(e),
            channelId = n.channelId,
            category = n.category,
            key = sbn.key,
            whenMs = n.`when`,
            postedAt = sbn.postTime,
            debugOnly = !known,
        )
        c.appScope.launch { c.notifications.ingest(incoming) }
    }

    private fun Bundle.text(key: String): String? = getCharSequence(key)?.toString()?.takeIf { it.isNotBlank() }

    /** Wszystkie extras jako tekst; obrazki i inne obiekty tylko z nazwą klasy. */
    private fun extrasToJson(b: Bundle): String {
        val map = buildMap {
            for (k in b.keySet()) {
                @Suppress("DEPRECATION")
                val v = b.get(k) ?: continue
                val s = when (v) {
                    is CharSequence -> v.toString()
                    is Array<*> -> v.joinToString(" | ") { it?.toString() ?: "" }
                    is Number, is Boolean -> v.toString()
                    is BooleanArray, is IntArray, is LongArray -> v.toString()
                    else -> "<${v.javaClass.simpleName}>"
                }
                put(k, JsonPrimitive(s))
            }
        }
        return JsonObject(map).toString()
    }

    companion object {
        fun component(ctx: Context) = ComponentName(ctx, BankListenerService::class.java)

        fun isEnabled(ctx: Context): Boolean =
            ctx.packageName in NotificationManagerCompat.getEnabledListenerPackages(ctx)

        /** Wywoływane przy starcie apki: jeśli dostęp jest, a system odpiął usługę, podepnij ją. */
        fun ensureBound(ctx: Context) {
            if (!isEnabled(ctx)) return
            try {
                NotificationListenerService.requestRebind(component(ctx))
            } catch (_: RuntimeException) {
            }
        }
    }
}
