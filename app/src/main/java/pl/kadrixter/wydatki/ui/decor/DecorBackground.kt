package pl.kadrixter.wydatki.ui.decor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/** Obiekt do odpalenia wybuchu konfetti (np. po dodaniu transakcji); trzymany przez rememberDecorState(). */
@Stable
class DecorState {
    internal val engine = DecorEngine()

    /** Wybuch 70 kawałków konfetti z górnej części ekranu. Działa także przy rodzaju „Brak”. */
    fun confetti() {
        engine.confetti()
    }
}

@Composable
fun rememberDecorState(): DecorState = remember { DecorState() }

/** Pełnoekranowe tło. accent = kolor akcentu (gwiazdki, iskierki). */
@Composable
fun DecorBackground(
    settings: DecorSettings,
    accent: Color,
    modifier: Modifier = Modifier,
    state: DecorState = rememberDecorState()
) {
    val engine = state.engine
    // Licznik klatek czytany wyłącznie w lambdzie rysowania: unieważnia tylko rysunek, bez rekompozycji.
    val frame = remember { mutableLongStateOf(0L) }
    val density = LocalDensity.current.density

    // Zmiana rodzaju/koloru/akcentu = pełny restart, suwaki = dobranie cząstek (jak setup/tune w JS).
    SideEffect {
        if (engine.apply(settings, accent)) frame.longValue++
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(engine, lifecycleOwner) {
        // Jedna lambda na całe życie pętli, żeby nie tworzyć jej co klatkę.
        val onFrame: (Long) -> Unit = { t ->
            engine.step(t)
            frame.longValue++
        }
        // Pętla działa tylko przy RESUMED; po wyjściu z apki jest anulowana.
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            engine.resetClock()
            while (true) {
                if (!engine.hasWork) {
                    // Nic do animowania (rodzaj „Brak”, brak konfetti): czekamy bez klatek.
                    engine.awaitWork()
                    engine.resetClock()
                    continue
                }
                withFrameNanos(onFrame)
            }
        }
    }

    Spacer(
        modifier
            .fillMaxSize()
            .onSizeChanged {
                engine.resize(it.width / density, it.height / density)
                frame.longValue++
            }
            // clipToBounds daje własną warstwę: co klatkę odświeżany jest tylko ten rysunek
            .clipToBounds()
            .drawBehind {
                frame.longValue
                engine.draw(drawContext.canvas, this.density)
            }
    )
}
