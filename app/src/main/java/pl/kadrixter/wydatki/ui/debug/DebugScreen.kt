package pl.kadrixter.wydatki.ui.debug

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pl.kadrixter.wydatki.container
import pl.kadrixter.wydatki.data.DebugExport
import pl.kadrixter.wydatki.data.db.RawNotificationEntity
import pl.kadrixter.wydatki.notify.Sources
import pl.kadrixter.wydatki.ui.components.Card
import pl.kadrixter.wydatki.ui.components.Eyebrow
import pl.kadrixter.wydatki.ui.formatDateTime
import pl.kadrixter.wydatki.ui.theme.LocalPalette
import pl.kadrixter.wydatki.ui.theme.MonoStyle
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val RECORD_ALL_MS = 10 * 60_000L

private fun exportName() = "powiadomienia-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.ROOT).format(Date()) + ".json"

private suspend fun buildExport(ctx: Context, masked: Boolean): String = withContext(Dispatchers.IO) {
    DebugExport.toJson(ctx.container.notifications.all(), masked)
}

private suspend fun share(ctx: Context, masked: Boolean) {
    val json = buildExport(ctx, masked)
    val file = withContext(Dispatchers.IO) {
        File(ctx.cacheDir, "export").apply { mkdirs() }.resolve(exportName()).apply { writeText(json) }
    }
    val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", file)
    val send = Intent(Intent.ACTION_SEND)
        .setType("application/json")
        .putExtra(Intent.EXTRA_STREAM, uri)
        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    ctx.startActivity(Intent.createChooser(send, "Wyślij powiadomienia"))
}

@Composable
fun DebugScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    val c = ctx.container
    val scope = rememberCoroutineScope()
    val list by remember { c.notifications.observeRecent() }.collectAsState(emptyList())
    var masked by rememberSaveable { mutableStateOf(true) }
    var showOther by rememberSaveable { mutableStateOf(true) }

    // Odliczanie trybu „wszystkie apki”.
    var until by remember { mutableLongStateOf(c.prefs.recordAllUntil) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(until) {
        while (now < until) {
            delay(1000)
            now = System.currentTimeMillis()
        }
    }
    val left = (until - now).coerceAtLeast(0)

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            val json = buildExport(ctx, masked)
            withContext(Dispatchers.IO) {
                ctx.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
            }
            Toast.makeText(ctx, "Zapisane", Toast.LENGTH_SHORT).show()
        }
    }

    val shown = if (showOther) list else list.filter { !it.debugOnly }

    LazyColumn(
        Modifier.fillMaxSize().safeDrawingPadding(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Wstecz", tint = pal.text) }
                Text("Tryb debug", style = MaterialTheme.typography.headlineMedium, color = pal.text)
            }
        }

        item {
            Card {
                Text("Wszystkie apki", style = MaterialTheme.typography.titleMedium, color = pal.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Przez 10 minut zapisuje powiadomienia z każdej apki, żeby sprawdzić, pod jaką nazwą pakietu przychodzą Portfel i PeoPay. " +
                        "Wpisy z innych apek są oznaczone i można je potem usunąć.",
                    color = pal.muted, fontSize = 13.sp,
                )
                Spacer(Modifier.height(10.dp))
                if (left > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Nagrywam: %d:%02d".format(left / 60_000, left / 1000 % 60),
                            style = MonoStyle, color = pal.accent, modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(onClick = {
                            c.prefs.recordAllUntil = 0; until = 0
                        }) { Text("Stop") }
                    }
                } else {
                    Button(onClick = {
                        val u = System.currentTimeMillis() + RECORD_ALL_MS
                        c.prefs.recordAllUntil = u; until = u; now = System.currentTimeMillis()
                    }) { Text("Nagrywaj wszystkie przez 10 min") }
                }
            }
        }

        item {
            Card {
                Text("Wyślij przykłady", style = MaterialTheme.typography.titleMedium, color = pal.text)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Plik JSON ze wszystkimi zapisanymi powiadomieniami. Maskowanie zamienia długie ciągi cyfr (konta, karty, telefony) na gwiazdki, kwot nie rusza.",
                    color = pal.muted, fontSize = 13.sp,
                )
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Maskuj numery", color = pal.text, modifier = Modifier.weight(1f))
                    Switch(checked = masked, onCheckedChange = { masked = it })
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { scope.launch { share(ctx, masked) } }) { Text("Udostępnij") }
                    OutlinedButton(onClick = { save.launch(exportName()) }) { Text("Zapisz plik") }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Eyebrow("Zapisane: ${shown.size}", Modifier.weight(1f))
                FilterChip(selected = showOther, onClick = { showOther = !showOther }, label = { Text("Inne apki") })
                Spacer(Modifier.width(8.dp))
                if (list.any { it.debugOnly }) {
                    OutlinedButton(onClick = { scope.launch { c.notifications.clearDebugOnly() } }) { Text("Usuń inne") }
                }
            }
        }

        if (shown.isEmpty()) {
            item {
                Text(
                    "Pusto. Zapłać telefonem albo kartą, powiadomienie z Portfela lub PeoPay pojawi się tutaj.",
                    color = pal.faint, fontSize = 13.sp, modifier = Modifier.padding(vertical = 20.dp),
                )
            }
        }

        items(shown, key = { it.id }) { n -> RawItem(n) }
    }
}

@Composable
private fun RawItem(n: RawNotificationEntity) {
    val pal = LocalPalette.current
    var open by rememberSaveable(n.id) { mutableStateOf(false) }
    Card(Modifier.animateContentSize(), onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Sources.label(n.packageName),
                color = if (n.debugOnly) pal.faint else pal.accent,
                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
                maxLines = 1,
            )
            Text(formatDateTime(n.postedAt), style = MonoStyle.copy(fontSize = 11.sp), color = pal.faint)
        }
        n.title?.let {
            Spacer(Modifier.height(4.dp))
            Text(it, color = pal.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
        (n.bigText ?: n.text)?.let {
            Spacer(Modifier.height(2.dp))
            Text(it, color = pal.muted, fontSize = 13.sp, maxLines = if (open) Int.MAX_VALUE else 3)
        }
        if (open) {
            Spacer(Modifier.height(8.dp))
            val extras = remember(n.extrasJson) {
                runCatching { (Json.parseToJsonElement(n.extrasJson) as JsonObject).entries.joinToString("\n") { (k, v) ->
                    "$k = " + ((v as? JsonPrimitive)?.content ?: v.toString())
                } }.getOrDefault(n.extrasJson)
            }
            Text(
                buildString {
                    appendLine("pakiet = ${n.packageName}")
                    appendLine("kanał = ${n.channelId}")
                    appendLine("kategoria = ${n.category}")
                    appendLine("status = ${n.parseStatus}")
                    append(extras)
                },
                style = MonoStyle.copy(fontSize = 11.sp), color = pal.faint,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
