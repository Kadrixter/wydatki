package pl.kadrixter.wydatki.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import pl.kadrixter.wydatki.data.db.RawNotificationEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Eksport surowych powiadomień do JSON-a, który można podesłać do napisania parserów. */
object DebugExport {
    private val pretty = Json { prettyPrint = true }

    // Ciąg co najmniej 9 cyfr, także ze spacjami lub myślnikami w środku (konta, karty, telefony).
    // Kwoty typu „1 234 567,89 zł” mają najwyżej 7 cyfr przed przecinkiem, więc zostają.
    private val longDigits = Regex("""\d(?:[ \-]?\d){8,}""")

    /** Zostawia ostatnie 4 cyfry, resztę zamienia na *, układ spacji bez zmian. */
    fun mask(s: String?): String? = s?.let {
        longDigits.replace(it) { m ->
            val v = m.value
            val digits = v.count(Char::isDigit)
            var seen = 0
            buildString {
                for (ch in v) {
                    if (ch.isDigit()) {
                        seen++
                        append(if (seen > digits - 4) ch else '*')
                    } else append(ch)
                }
            }
        }
    }

    fun toJson(list: List<RawNotificationEntity>, masked: Boolean): String {
        val f = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.ROOT)
        val m: (String?) -> String? = if (masked) ::mask else { s -> s }
        val arr = JsonArray(list.map { n ->
            buildJsonObject {
                put("package", n.packageName)
                put("posted", f.format(Date(n.postedAt)))
                put("postedAt", n.postedAt)
                put("title", m(n.title))
                put("text", m(n.text))
                put("bigText", m(n.bigText))
                put("subText", m(n.subText))
                put("channel", n.channelId)
                put("category", n.category)
                put("status", n.parseStatus.name)
                put("otherApp", n.debugOnly)
                val extras = runCatching { Json.parseToJsonElement(n.extrasJson) as JsonObject }.getOrNull()
                if (extras != null) {
                    put("extras", JsonObject(extras.mapValues { (_, v) ->
                        if (v is JsonPrimitive && v.isString) JsonPrimitive(m(v.content)) else v
                    }))
                }
            }
        })
        val root = buildJsonObject {
            put("app", "Wydatki")
            put("exportedAt", f.format(Date()))
            put("masked", masked)
            put("count", list.size)
            put("notifications", arr)
        }
        return pretty.encodeToString(JsonObject.serializer(), root)
    }
}
