package pl.kadrixter.wydatki.ui

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val PL = Locale.forLanguageTag("pl-PL")

fun formatDateTime(ms: Long): String = SimpleDateFormat("d MMM, HH:mm:ss", PL).format(Date(ms))

fun formatToday(): String = SimpleDateFormat("EEEE, d MMMM", PL).format(Date())
    .replaceFirstChar { it.titlecase(PL) }

/** „przed chwilą”, „5 min temu”, „wczoraj 14:02” itd. */
fun formatAgo(ms: Long, now: Long = System.currentTimeMillis()): String {
    val d = now - ms
    if (d < 60_000) return "przed chwilą"
    if (d < 3_600_000) return "${d / 60_000} min temu"
    val c = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance()
    val time = SimpleDateFormat("HH:mm", PL).format(Date(ms))
    return when {
        c.get(Calendar.YEAR) == today.get(Calendar.YEAR) && c.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "dziś $time"
        d < 2 * 86_400_000 -> "wczoraj $time"
        else -> SimpleDateFormat("d MMM HH:mm", PL).format(Date(ms))
    }
}
