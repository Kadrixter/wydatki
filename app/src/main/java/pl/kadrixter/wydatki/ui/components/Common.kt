package pl.kadrixter.wydatki.ui.components

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.flow.map
import pl.kadrixter.wydatki.container
import pl.kadrixter.wydatki.notify.BankListenerService
import pl.kadrixter.wydatki.ui.theme.LocalPalette

/** Ta sama krzywa co --ease w planie lekcji. */
val Ease = CubicBezierEasing(.2f, .8f, .2f, 1f)

/** Wejście jak animacja „rise” z planu lekcji: lekko z dołu i z przezroczystości, raz na pierwsze pokazanie. */
fun Modifier.rise(index: Int = 0): Modifier = composed {
    val p = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        p.animateTo(1f, tween(durationMillis = 500, delayMillis = index * 30, easing = Ease))
    }
    val dy = with(LocalDensity.current) { 10.dp.toPx() }
    graphicsLayer {
        alpha = p.value
        translationY = (1f - p.value) * dy
    }
}

@Composable
fun Card(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val pal = LocalPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(pal.surface)
            .border(1.dp, pal.line, shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content,
    )
}

@Composable
fun Eyebrow(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        modifier,
        color = LocalPalette.current.muted,
        fontSize = 11.sp,
        letterSpacing = 1.2.sp,
        fontWeight = FontWeight.Medium,
    )
}

@Composable
fun Pill(text: String, dot: Color? = null, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val pal = LocalPalette.current
    Row(
        modifier
            .clip(CircleShape)
            .background(pal.surface2)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (dot != null) Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
        Text(text, color = pal.muted, fontSize = 12.sp)
    }
}

enum class ListenerStatus { OK, NO_ACCESS, NOT_CONNECTED }

fun listenerStatus(ctx: Context): ListenerStatus = when {
    !BankListenerService.isEnabled(ctx) -> ListenerStatus.NO_ACCESS
    !ctx.container.prefs.listenerConnected -> ListenerStatus.NOT_CONNECTED
    else -> ListenerStatus.OK
}

/** Stan nasłuchu odświeżany po powrocie do apki i przy zmianie flagi w ustawieniach. */
@Composable
fun rememberListenerStatus(): ListenerStatus {
    val ctx = LocalContext.current
    var tick by remember { mutableStateOf(0) }
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }
    val prefTick by remember { ctx.container.prefs.changes().map { System.nanoTime() } }.collectAsState(0L)
    return remember(tick, prefTick) { listenerStatus(ctx) }
}

/** Mały wskaźnik „nasłuch działa”. */
@Composable
fun ListenerIndicator(onClick: () -> Unit) {
    val pal = LocalPalette.current
    when (rememberListenerStatus()) {
        ListenerStatus.OK -> Pill("Nasłuch działa", pal.income)
        ListenerStatus.NOT_CONNECTED -> Pill("Nasłuch czeka na system", pal.warn, onClick = onClick)
        ListenerStatus.NO_ACCESS -> Pill("Brak dostępu do powiadomień", Color(0xFFE5825F), onClick = onClick)
    }
}
