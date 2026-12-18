package pl.kadrixter.wydatki.ui.onboarding

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import pl.kadrixter.wydatki.notify.BankListenerService
import pl.kadrixter.wydatki.ui.components.Card
import pl.kadrixter.wydatki.ui.components.Eyebrow
import pl.kadrixter.wydatki.ui.components.rise
import pl.kadrixter.wydatki.ui.theme.LocalPalette

private fun notificationsAllowed(ctx: Context) =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

private fun batteryUnrestricted(ctx: Context) =
    (ctx.getSystemService(Context.POWER_SERVICE) as PowerManager).isIgnoringBatteryOptimizations(ctx.packageName)

private fun Context.tryStart(vararg intents: Intent) {
    for (i in intents) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); return
        } catch (_: ActivityNotFoundException) {
        } catch (_: SecurityException) {
        }
    }
}

private fun openListenerSettings(ctx: Context) {
    val detail = if (Build.VERSION.SDK_INT >= 30) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, BankListenerService.component(ctx).flattenToString())
    } else null
    ctx.tryStart(*listOfNotNull(detail, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)).toTypedArray())
}

private fun openAppDetails(ctx: Context) =
    ctx.tryStart(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${ctx.packageName}")))

@SuppressLint("BatteryLife")
private fun requestBattery(ctx: Context) = ctx.tryStart(
    Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${ctx.packageName}")),
    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
)

@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val ctx = LocalContext.current
    val pal = LocalPalette.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    // Odczyt stanu przy każdym powrocie z ustawień.
    val listener = remember(tick) { BankListenerService.isEnabled(ctx) }
    val notifs = remember(tick) { notificationsAllowed(ctx) }
    val battery = remember(tick) { batteryUnrestricted(ctx) }

    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.rise(0)) {
            Eyebrow("Na start")
            Spacer(Modifier.height(4.dp))
            Text("Trzy zgody i lecimy", style = MaterialTheme.typography.headlineLarge, color = pal.text)
            Spacer(Modifier.height(6.dp))
            Text(
                "Apka czyta tylko powiadomienia z Portfela i PeoPay. Wszystko zostaje na telefonie, nic nie idzie do sieci.",
                color = pal.muted,
            )
        }

        Step(
            index = 1,
            title = "Dostęp do powiadomień",
            body = "Bez tego apka nie zobaczy płatności. Na liście znajdź „Wydatki” i włącz.",
            done = listener,
            action = "Otwórz ustawienia",
            onAction = { openListenerSettings(ctx) },
        ) {
            if (listener) return@Step
            Spacer(Modifier.height(8.dp))
            Text(
                "Przełącznik jest szary i pisze o ustawieniach z ograniczeniami? Android tak blokuje apki spoza Sklepu Play. " +
                    "Wejdź w Informacje o aplikacji, menu z trzema kropkami w rogu, „Zezwól na ustawienia z ograniczeniami”, i wróć tutaj.",
                color = pal.faint,
                fontSize = 12.sp,
            )
            OutlinedButton(onClick = { openAppDetails(ctx) }, Modifier.padding(top = 6.dp)) {
                Text("Informacje o aplikacji")
            }
        }

        if (Build.VERSION.SDK_INT >= 33) {
            Step(
                index = 2,
                title = "Wysyłanie powiadomień",
                body = "Podsumowania tygodnia, limity i alerty o dziwnych wydatkach.",
                done = notifs,
                action = "Zezwól",
                onAction = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) },
            )
        }

        Step(
            index = 3,
            title = "Bez oszczędzania baterii",
            body = "Żeby system nie ubijał nasłuchu w tle. Apka sama prawie nic nie robi, więc baterii nie zje.",
            done = battery,
            action = "Wyłącz optymalizację",
            onAction = { requestBattery(ctx) },
        )

        Spacer(Modifier.height(4.dp))
        Button(onClick = onDone, enabled = listener, modifier = Modifier.fillMaxWidth().rise(5)) {
            Text(if (listener) "Gotowe" else "Najpierw dostęp do powiadomień")
        }
        if (listener && (!notifs || !battery)) {
            Text(
                "Pozostałe zgody da się dać później, ale lepiej teraz :]",
                color = pal.faint, fontSize = 12.sp, modifier = Modifier.align(Alignment.CenterHorizontally),
            )
        }
    }
}

@Composable
private fun Step(
    index: Int,
    title: String,
    body: String,
    done: Boolean,
    action: String,
    onAction: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    val pal = LocalPalette.current
    Card(Modifier.rise(index)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).clip(CircleShape).background(if (done) pal.accent else pal.surface2),
                contentAlignment = Alignment.Center,
            ) {
                if (done) Icon(Icons.Rounded.Check, null, tint = pal.onAccent, modifier = Modifier.size(16.dp))
                else Text("$index", color = pal.muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.size(12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = pal.text, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(6.dp))
        Text(body, color = pal.muted, fontSize = 14.sp)
        if (!done) {
            Button(onClick = onAction, modifier = Modifier.padding(top = 10.dp)) { Text(action) }
        }
        extra()
    }
}
