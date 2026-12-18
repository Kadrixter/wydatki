package pl.kadrixter.wydatki.ui.decor

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import kotlin.random.Random

/** Rodzaje ozdób tła (jak DECOR_KINDS w planie lekcji). */
enum class DecorKind(val label: String) {
    AUTO("Auto"), LEAVES("Liście"), PETALS("Płatki"), SNOW("Śnieg"), FLAKES("Śnieżynki"),
    RAIN("Deszcz"), STARS("Gwiazdki"), SPARKLES("Iskierki"), BUBBLES("Bąbelki"),
    HEARTS("Serduszka"), FIREFLIES("Świetliki"), CONFETTI("Konfetti"), OFF("Brak")
}

@Immutable
data class DecorSettings(
    val kind: DecorKind = DecorKind.AUTO,
    val count: Float = 1f,   // mnożnik liczby cząstek (suwak 0.3..2)
    val size: Float = 1f,    // mnożnik wielkości (0.5..2)
    val speed: Float = 1f,   // mnożnik szybkości (0.3..2)
    val wind: Float = 1f,    // siła wiatru (0..3), 0 = brak
    val color: Color? = null // null = kolory domyślne rodzaju (jak decorColor 'auto')
)

/** Palety kolorów (PAL z JS). Apka jest tylko ciemna, więc cold() to zawsze biały. */
internal object DecorPalette {
    val leaves = arrayOf(
        Color(0xFFC8743E), Color(0xFFB5523B), Color(0xFFD4A24C), Color(0xFF9C6B3A),
        Color(0xFFC98F4A), Color(0xFFA84A2E), Color(0xFFD9B04F), Color(0xFF8E7A3A)
    )
    val petals = arrayOf(Color(0xFFF2C1CE), Color(0xFFEDB2C4), Color(0xFFF5D3DC), Color(0xFFE9A3B8))
    val hearts = arrayOf(Color(0xFFE07A8F), Color(0xFFD9738F), Color(0xFFEE9AAE), Color(0xFFC9627A))
    val confetti = arrayOf(
        Color(0xFF8F87F1), Color(0xFF6AA9D8), Color(0xFF4FB3A9), Color(0xFFE3A94F),
        Color(0xFFE5825F), Color(0xFFDE7C9B), Color(0xFFBACB5E)
    )
    val fireflies = arrayOf(Color(0xFFE8D67A), Color(0xFFD9E07C), Color(0xFFF0C96B))

    /** cold() w trybie ciemnym. */
    val cold = Color.White
    /** Bąbelki w trybie ciemnym. */
    val bubble = Color(0xFFBFD4F2)
}

/**
 * Jedna cząstka; obiekty są używane ponownie (zero alokacji na klatkę).
 * vy > 0 spada, vy < 0 leci w górę; drag = jak mocno łapie wiatr; v = wariant kształtu.
 */
internal class Particle {
    var s = 0f
    var v = 0
    var vy = 0f
    var vx = 0f
    var drag = 0f
    var amp = 0f
    var freq = 0f
    var vr = 0f
    var flip = false
    var wander = false
    var tw = 0f
    var a = 0f
    var c: Color = Color.White
    var x = 0f
    var y = 0f
    var rot = 0f
    var ph = 0f
    var fl = 0f
    var life = 0f // tylko wybuch konfetti

    /** Zeruje pola opcjonalne (w JS brak pola = 0 / undefined). */
    fun clear() {
        v = 0; vr = 0f; flip = false; wander = false; tw = 0f; amp = 0f; freq = 0f; life = 0f
    }
}

/** Bazowa liczba cząstek rodzaju (KINDS[kind].n). */
internal fun baseCount(kind: DecorKind): Int = when (kind) {
    DecorKind.LEAVES -> 10
    DecorKind.PETALS -> 14
    DecorKind.SNOW -> 36
    DecorKind.FLAKES -> 16
    DecorKind.RAIN -> 60
    DecorKind.STARS -> 28
    DecorKind.SPARKLES -> 14
    DecorKind.BUBBLES -> 14
    DecorKind.HEARTS -> 12
    DecorKind.FIREFLIES -> 16
    DecorKind.CONFETTI -> 22
    DecorKind.AUTO, DecorKind.OFF -> 0
}

private fun Random.r(): Float = nextFloat()
private fun Random.pick(a: Array<Color>): Color = a[nextInt(a.size)]

/** Parametry nowej cząstki (KINDS[kind].make() z JS). accent = THEME.accent. */
internal fun initParticle(kind: DecorKind, p: Particle, rnd: Random, accent: Color) {
    p.clear()
    with(rnd) {
        when (kind) {
            DecorKind.LEAVES -> {
                p.s = 6f + r() * 6f; p.v = if (r() < .55f) 0 else 1; p.vy = 14f + r() * 16f; p.drag = 1f
                p.amp = 14f + r() * 22f; p.freq = 1.1f; p.vr = (r() - .5f) * 1.4f; p.flip = true
                p.a = .35f + r() * .25f; p.c = pick(DecorPalette.leaves)
            }
            DecorKind.PETALS -> {
                p.s = 4f + r() * 3f; p.vy = 12f + r() * 14f; p.drag = 1.1f; p.amp = 16f + r() * 20f
                p.freq = 1.3f; p.vr = (r() - .5f) * 2f; p.flip = true; p.a = .4f + r() * .3f
                p.c = pick(DecorPalette.petals)
            }
            DecorKind.SNOW -> {
                p.s = .7f + r() * 1.7f; p.vy = 10f + r() * 20f; p.drag = .8f; p.amp = 5f + r() * 10f
                p.freq = .8f; p.a = .25f + r() * .35f; p.c = DecorPalette.cold
            }
            DecorKind.FLAKES -> {
                p.s = 4f + r() * 5f; p.v = nextInt(3); p.vy = 12f + r() * 16f; p.drag = .7f
                p.amp = 8f + r() * 12f; p.freq = .7f; p.vr = (r() - .5f) * .8f; p.a = .3f + r() * .3f
                p.c = DecorPalette.cold
            }
            DecorKind.RAIN -> {
                p.s = 10f + r() * 12f; p.vy = 420f + r() * 260f; p.drag = 1.2f; p.amp = 0f; p.freq = 0f
                p.a = .15f + r() * .2f; p.c = DecorPalette.cold
            }
            DecorKind.STARS -> {
                p.s = .6f + r() * 1.1f; p.vy = -(2f + r() * 5f); p.drag = .15f; p.amp = 4f + r() * 6f
                p.freq = .8f; p.tw = .6f + r() * 1.2f; p.a = .45f + r() * .4f; p.c = accent
            }
            DecorKind.SPARKLES -> {
                p.s = 3f + r() * 4f; p.vy = -(3f + r() * 6f); p.drag = .2f; p.amp = 6f + r() * 8f
                p.freq = .6f; p.vr = (r() - .5f) * .6f; p.tw = .8f + r() * 1.4f; p.a = .4f + r() * .35f
                p.c = accent
            }
            DecorKind.BUBBLES -> {
                p.s = 4f + r() * 8f; p.vy = -(14f + r() * 20f); p.drag = .5f; p.amp = 6f + r() * 10f
                p.freq = 1.4f; p.a = .7f + r() * .3f; p.c = DecorPalette.bubble
            }
            DecorKind.HEARTS -> {
                p.s = 5f + r() * 4f; p.vy = -(10f + r() * 14f); p.drag = .6f; p.amp = 10f + r() * 14f
                p.freq = 1f; p.vr = (r() - .5f) * .5f; p.a = .35f + r() * .25f; p.c = pick(DecorPalette.hearts)
            }
            DecorKind.FIREFLIES -> {
                p.s = 1.2f + r() * 1.2f; p.vy = 0f; p.drag = .3f; p.amp = 10f + r() * 16f
                p.freq = .5f + r() * .5f; p.wander = true; p.tw = .5f + r(); p.a = .5f + r() * .4f
                p.c = pick(DecorPalette.fireflies)
            }
            DecorKind.CONFETTI -> {
                p.s = 3f + r() * 2.5f; p.v = nextInt(3); p.vy = 20f + r() * 22f; p.drag = 1.1f
                p.amp = 10f + r() * 14f; p.freq = 1.2f; p.vr = (r() - .5f) * 5f; p.flip = true
                p.a = .5f + r() * .3f; p.c = pick(DecorPalette.confetti)
            }
            DecorKind.AUTO, DecorKind.OFF -> Unit
        }
    }
}

/** Cząstka wybuchu konfetti (confetti() w JS). w, h w jednostkach CSS (dp). */
internal fun initBurst(b: Particle, rnd: Random, w: Float, h: Float) {
    b.clear()
    with(rnd) {
        b.x = w * (.3f + r() * .4f)
        b.y = h * .28f
        b.vx = (r() - .5f) * 380f
        b.vy = -200f - r() * 260f
        b.s = 2.5f + r() * 2f
        b.v = nextInt(3)
        b.ph = r() * TAU
        b.rot = r() * 6f
        b.vr = (r() - .5f) * 10f
        b.c = pick(DecorPalette.confetti)
        b.life = 1.8f + r() * 1.2f
    }
}

internal const val TAU = (Math.PI * 2).toFloat()
internal const val RAD2DEG = (180.0 / Math.PI).toFloat()
