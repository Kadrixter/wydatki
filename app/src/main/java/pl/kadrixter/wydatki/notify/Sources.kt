package pl.kadrixter.wydatki.notify

import pl.kadrixter.wydatki.data.db.TxSource

/**
 * Aplikacje, których powiadomienia czytamy. Nazwy pakietów z katalogów Sklepu Play;
 * gdyby na telefonie były inne, pokaże to tryb „nagrywaj wszystkie apki” w ekranie debug.
 */
object Sources {
    const val WALLET = "com.google.android.apps.walletnfcrel"
    const val PEOPAY = "softax.pekao.powerpay"

    val packages: Map<String, TxSource> = mapOf(
        WALLET to TxSource.WALLET,
        PEOPAY to TxSource.PEOPAY,
    )

    fun label(pkg: String): String = when (pkg) {
        WALLET -> "Portfel"
        PEOPAY -> "PeoPay"
        else -> pkg
    }
}
