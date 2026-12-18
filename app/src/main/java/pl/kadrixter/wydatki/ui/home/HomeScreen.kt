package pl.kadrixter.wydatki.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.flow.map
import pl.kadrixter.wydatki.container
import pl.kadrixter.wydatki.notify.Sources
import pl.kadrixter.wydatki.ui.components.Card
import pl.kadrixter.wydatki.ui.components.Eyebrow
import pl.kadrixter.wydatki.ui.components.ListenerIndicator
import pl.kadrixter.wydatki.ui.components.rise
import pl.kadrixter.wydatki.ui.formatAgo
import pl.kadrixter.wydatki.ui.formatToday
import pl.kadrixter.wydatki.ui.theme.LocalPalette
import pl.kadrixter.wydatki.ui.theme.MonoStyle

/** Etap 1: ekran główny pokazuje tylko stan zbierania powiadomień. Transakcje dojdą w etapie 2. */
@Composable
fun HomeScreen(openDebug: () -> Unit, openPermissions: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    val repo = ctx.container.notifications
    val stats by remember {
        repo.observeRecent().map { list ->
            val bank = list.filter { !it.debugOnly }
            Triple(
                bank.count { it.packageName == Sources.WALLET },
                bank.count { it.packageName == Sources.PEOPAY },
                bank.maxOfOrNull { it.receivedAt },
            )
        }
    }.collectAsState(Triple(0, 0, null))

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Column(Modifier.rise(0)) {
            Eyebrow(formatToday())
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Wydatki", style = MaterialTheme.typography.headlineLarge, color = pal.text, modifier = Modifier.weight(1f))
                ListenerIndicator(onClick = openPermissions)
            }
        }

        Card(Modifier.rise(1)) {
            Eyebrow("Etap 1: zbieram powiadomienia")
            Spacer(Modifier.height(10.dp))
            Row {
                Counter("Portfel", stats.first, Modifier.weight(1f))
                Counter("PeoPay", stats.second, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stats.third?.let { "Ostatnie: ${formatAgo(it)}" } ?: "Jeszcze nic. Zapłać czymś telefonem albo kartą i zajrzyj tu znowu :]",
                color = pal.muted, fontSize = 13.sp,
            )
        }

        Card(Modifier.rise(2)) {
            Text("Co dalej", style = MaterialTheme.typography.titleMedium, color = pal.text)
            Spacer(Modifier.height(6.dp))
            Text(
                "Zbierz kilka płatności (telefonem, kartą, przelew wychodzący i przychodzący), potem w trybie debug wyślij plik. " +
                    "Na tej podstawie powstaną parsery, a tutaj pojawi się lista transakcji i bilans.",
                color = pal.muted, fontSize = 14.sp,
            )
            Button(onClick = openDebug, modifier = Modifier.padding(top = 12.dp)) { Text("Tryb debug") }
        }
    }
}

@Composable
private fun Counter(label: String, value: Int, modifier: Modifier) {
    val pal = LocalPalette.current
    Column(modifier) {
        Text("$value", style = MonoStyle.copy(fontSize = 28.sp), color = pal.text)
        Text(label, color = pal.muted, fontSize = 12.sp)
    }
}
