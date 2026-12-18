package pl.kadrixter.wydatki.parsing

import pl.kadrixter.wydatki.data.db.TxType

/** Treść powiadomienia potrzebna parserom (bez zależności od Androida, żeby dało się testować na JVM). */
data class NotificationText(
    val packageName: String,
    val title: String?,
    val text: String?,
    val bigText: String?,
    val subText: String?,
    val postedAt: Long,
) {
    /** Cała treść w jednym ciągu: tytuł, potem najdłuższy z tekstów. */
    val body: String
        get() = listOfNotNull(title, bigText?.takeIf { it.isNotBlank() } ?: text, subText)
            .filter { it.isNotBlank() }
            .joinToString("\n")
}

data class ParsedTransaction(
    val amountMinor: Long,
    val currency: String,
    val type: TxType,
    val merchant: String?,
    val occurredAt: Long,
)

sealed interface ParseResult {
    data class Transaction(val tx: ParsedTransaction) : ParseResult
    /** Powiadomienie rozpoznane, ale nie dotyczy pieniędzy (np. reklama, logowanie). */
    data object NotTransaction : ParseResult
    /** Nie wiadomo, co to: trafia na listę „do sprawdzenia”. */
    data object Unknown : ParseResult
}

/** Jeden parser na jedno źródło. Format banku się zmieni -> poprawia się tylko tę klasę i jej testy. */
interface NotificationParser {
    val packageName: String
    fun parse(n: NotificationText): ParseResult
}

class ParserRegistry(private val parsers: List<NotificationParser>) {
    fun parse(n: NotificationText): ParseResult =
        parsers.firstOrNull { it.packageName == n.packageName }?.parse(n) ?: ParseResult.Unknown

    companion object {
        /** Etap 1: brak parserów, wszystko czeka na prawdziwe przykłady. */
        fun default() = ParserRegistry(emptyList())
    }
}
