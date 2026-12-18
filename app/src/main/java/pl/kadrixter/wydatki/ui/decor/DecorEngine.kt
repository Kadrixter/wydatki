package pl.kadrixter.wydatki.ui.decor

import android.os.Build
import android.util.SparseArray
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.toArgb
import kotlinx.coroutines.channels.Channel
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random
import android.graphics.Color as AColor
import android.graphics.LinearGradient as ALinearGradient
import android.graphics.RadialGradient as ARadialGradient
import android.graphics.Shader as AShader

/**
 * Silnik tła: ta sama fizyka i rysowanie co IIFE Decor w planie lekcji.
 * Wszystkie współrzędne są w jednostkach CSS (1 px CSS = 1 dp); przy rysowaniu
 * płótno jest skalowane przez density. Działa wyłącznie na wątku głównym.
 */
internal class DecorEngine {

    private val rnd = Random(System.nanoTime())
    private fun r(): Float = rnd.nextFloat()

    private var w = 0f
    private var h = 0f
    private val parts = ArrayList<Particle>()
    private val burst = ArrayList<Particle>()
    private val pool = ArrayList<Particle>()

    /** Rodzaj po rozwiązaniu AUTO (nigdy AUTO). */
    private var kind = DecorKind.OFF
    /** Kolor wymuszony przez użytkownika; Unspecified = domyślne kolory rodzaju. */
    private var col = Color.Unspecified
    private var accent = Color.White
    private var settings: DecorSettings? = null
    private var pendingSetup = false

    private var time = 0.0
    private var lastNanos = -1L

    private val wake = Channel<Unit>(Channel.CONFLATED)

    val hasWork: Boolean get() = parts.isNotEmpty() || burst.isNotEmpty()

    /** Wstrzymuje pętlę klatek, dopóki nie ma nic do animowania. */
    suspend fun awaitWork() {
        wake.receive()
    }

    fun resetClock() {
        lastNanos = -1L
    }

    private fun signal() {
        if (hasWork) wake.trySend(Unit)
    }

    /* ---------- ustawienia ---------- */

    /** Zwraca true, jeśli coś się zmieniło (trzeba odświeżyć rysunek). */
    fun apply(s: DecorSettings, accent: Color): Boolean {
        val prev = settings
        if (prev == s && accent == this.accent) return false
        settings = s
        val restart = prev == null || prev.kind != s.kind || prev.color != s.color || accent != this.accent
        this.accent = accent
        if (restart) setup() else tune()
        return true
    }

    fun resize(nw: Float, nh: Float) {
        w = nw
        h = nh
        if (pendingSetup) setup()
    }

    private fun season(): DecorKind {
        val m = Calendar.getInstance().get(Calendar.MONTH)
        return when {
            m in 8..10 -> DecorKind.LEAVES
            m == 11 || m <= 1 -> DecorKind.FLAKES
            m in 2..4 -> DecorKind.PETALS
            else -> DecorKind.FIREFLIES
        }
    }

    private fun count(): Int {
        val base = baseCount(kind)
        if (base == 0) return 0
        val k = nz(settings?.count ?: 1f)
        return max(1, (base * k).roundToInt())
    }

    /** Pełny restart (zmiana rodzaju, koloru, akcentu). */
    private fun setup() {
        val s = settings ?: return
        col = s.color ?: Color.Unspecified
        kind = if (s.kind == DecorKind.AUTO) season() else s.kind
        if (w <= 0f || h <= 0f) {
            // rozmiar jeszcze nieznany: setup po pierwszym onSizeChanged
            pendingSetup = true
            parts.clear()
            return
        }
        pendingSetup = false
        if (kind == DecorKind.OFF) {
            parts.clear()
        } else {
            val n = count()
            while (parts.size > n) parts.removeAt(parts.size - 1)
            while (parts.size < n) parts.add(Particle())
            for (i in parts.indices) make(parts[i], true)
        }
        signal()
    }

    /** Suwaki na żywo: dobiera albo odejmuje cząstki, wielkość i szybkość działają od razu. */
    private fun tune() {
        if (kind == DecorKind.OFF || pendingSetup) return
        val n = count()
        while (parts.size < n) parts.add(Particle().also { make(it, true) })
        while (parts.size > n) parts.removeAt(parts.size - 1)
        signal()
    }

    /** Wybuch konfetti (np. po dodaniu transakcji). */
    fun confetti() {
        for (i in 0 until 70) {
            val b = if (pool.isEmpty()) Particle() else pool.removeAt(pool.size - 1)
            initBurst(b, rnd, w, h)
            burst.add(b)
        }
        signal()
    }

    /** Odpowiednik `Number(x) || 1` z JS: zero zamienia na 1. */
    private fun nz(v: Float): Float = if (v == 0f || v.isNaN()) 1f else v

    /* ---------- wiatr ---------- */

    // Kilka nałożonych fal: spokojne chwile i mocniejsze podmuchy; wieje w prawo.
    private fun wind(): Float {
        val st = settings ?: return 0f
        val k = st.wind
        if (k == 0f) return 0f
        val t = time
        val g = .5 + .5 * (sin(t * .11) * .55 + sin(t * .29 + 1.3) * .3 + sin(t * .83 + 2.1) * .15)
        return (k * 32 * (.25 + 1.5 * g * g)).toFloat()
    }

    /* ---------- cząstki ---------- */

    private fun make(p: Particle, init: Boolean) {
        initParticle(kind, p, rnd, accent)
        p.rot = r() * TAU
        p.ph = r() * TAU
        p.fl = r() * TAU
        p.vx = wind() * p.drag
        if (col != Color.Unspecified) p.c = col
        p.x = r() * (w + 80f) - 40f
        p.y = if (init || p.wander) r() * h
        else if (p.vy > 0f) -20f - r() * 30f
        else h + 20f + r() * 30f
    }

    /** Krok fizyki (frame() z JS bez rysowania). */
    fun step(nanos: Long) {
        val dt = if (lastNanos < 0L) 0f else min(.05f, (nanos - lastNanos) / 1e9f)
        lastNanos = nanos
        val st = settings
        val sp = if (st == null) 1f else nz(st.speed)
        val d = dt * sp
        time += d
        val wv = wind()

        for (i in parts.indices) {
            val p = parts[i]
            if (p.wander) {
                p.vy += (r() - .5f) * 40f * d
                p.vy = p.vy.coerceIn(-14f, 14f)
            }
            p.vx += (wv * p.drag - p.vx) * min(1f, d * 1.5f)
            p.ph += d * p.freq
            p.x += p.vx * d
            p.y += p.vy * d
            p.rot += (p.vr + p.vx * .006f * p.drag) * d
            if (p.x < -60f) p.x += w + 120f
            else if (p.x > w + 60f) p.x -= w + 120f
            if (p.flip && kind != DecorKind.RAIN) p.fl += d * 2.2f

            val off = if (p.wander) (p.y < -30f || p.y > h + 30f)
            else if (p.vy > 0f) p.y > h + 30f
            else p.y < -30f
            if (off) {
                if (p.wander) p.y = if (p.y < 0f) h + 20f else -20f
                else make(p, false)
            }
        }

        var i = burst.size - 1
        while (i >= 0) {
            val b = burst[i]
            b.life -= dt
            if (b.life <= 0f) {
                burst.removeAt(i)
                pool.add(b)
                i--
                continue
            }
            b.vy += 560f * dt
            b.vx += (wv - b.vx) * dt * .5f
            b.x += b.vx * dt
            b.y += b.vy * dt
            b.rot += b.vr * dt
            b.ph += dt
            i--
        }
    }

    /* ---------- rysowanie ---------- */

    private lateinit var cv: Canvas

    private val fill = Paint().apply { isAntiAlias = true; style = PaintingStyle.Fill }
    private val stroke = Paint().apply { isAntiAlias = true; style = PaintingStyle.Stroke }
    private val shaderFill = Paint().apply { isAntiAlias = true; style = PaintingStyle.Fill }
    private val rainPaint = Paint().apply {
        isAntiAlias = true; style = PaintingStyle.Stroke; strokeCap = StrokeCap.Round
    }
    private val ribbon = Path()

    // Gradienty w układzie lokalnym (jednostki), budowane raz na kolor.
    private val rainShaders = SparseArray<Shader>()
    private val bubbleShaders = SparseArray<Shader>()
    private val glowShaders = SparseArray<Shader>()

    private fun f(c: Color, a: Float): Paint {
        fill.color = c
        fill.alpha = (c.alpha * a).coerceIn(0f, 1f)
        return fill
    }

    private fun s(
        c: Color, a: Float, width: Float,
        cap: StrokeCap = StrokeCap.Butt, join: StrokeJoin = StrokeJoin.Miter
    ): Paint {
        stroke.color = c
        stroke.alpha = (c.alpha * a).coerceIn(0f, 1f)
        stroke.strokeWidth = width
        stroke.strokeCap = cap
        stroke.strokeJoin = join
        return stroke
    }

    /** Elipsa jak ctx.ellipse(x, y, rx, ry, obrót). */
    private fun ellipse(x: Float, y: Float, rx: Float, ry: Float, rotRad: Float, paint: Paint) {
        if (rotRad == 0f) {
            cv.drawOval(x - rx, y - ry, x + rx, y + ry, paint)
        } else {
            cv.save()
            cv.translate(x, y)
            cv.rotate(rotRad * RAD2DEG)
            cv.drawOval(-rx, -ry, rx, ry, paint)
            cv.restore()
        }
    }

    fun draw(canvas: Canvas, density: Float) {
        if (parts.isEmpty() && burst.isEmpty()) return
        cv = canvas
        val st = settings
        val sz = if (st == null) 1f else nz(st.size)
        canvas.save()
        canvas.scale(density, density)

        for (i in parts.indices) {
            val p = parts[i]
            val x = p.x + sin(p.ph) * p.amp
            val tw = if (p.tw != 0f) .4f + .6f * abs(sin(p.ph * p.tw * 1.7f)) else 1f
            val ga = p.a * tw

            if (kind == DecorKind.RAIN) {
                rain(p, x, ga, sz)
            } else {
                canvas.save()
                canvas.translate(x, p.y)
                if (p.vr != 0f) canvas.rotate(p.rot * RAD2DEG)
                if (p.flip) canvas.scale(sz, sz * (.3f + .7f * abs(cos(p.fl))))
                else canvas.scale(sz, sz)
                when (kind) {
                    DecorKind.LEAVES -> leaf(p, ga)
                    DecorKind.PETALS -> petal(p, ga)
                    DecorKind.SNOW -> snow(p, ga)
                    DecorKind.FLAKES -> flake(p, ga)
                    DecorKind.STARS -> star(p, ga, tw)
                    DecorKind.SPARKLES -> sparkle(p, ga)
                    DecorKind.BUBBLES -> bubble(p, ga)
                    DecorKind.HEARTS -> heart(p, ga)
                    DecorKind.FIREFLIES -> firefly(p, tw)
                    DecorKind.CONFETTI -> confettiPiece(p, ga)
                    else -> Unit
                }
                canvas.restore()
            }
        }

        for (i in burst.indices) {
            val b = burst[i]
            canvas.save()
            canvas.translate(b.x, b.y)
            canvas.rotate(b.rot * RAD2DEG)
            canvas.scale(1f, cos(b.rot * 1.7f))
            confettiPiece(b, min(1f, b.life * 1.5f))
            canvas.restore()
        }

        canvas.restore()
    }

    // Deszcz: kreska od głowy (pełny kolor) do ogona (przezroczysty), w kierunku ruchu.
    // Gradient jest w jednostce (0,0)-(1,0); kreska dostaje obrót i jednorodną skalę,
    // dzięki czemu jeden shader na kolor wystarcza dla wszystkich kropli.
    private fun rain(p: Particle, x: Float, ga: Float, sz: Float) {
        val len = p.s * sz / max(1f, hypot(p.vx, p.vy))
        val dx = -p.vx * len
        val dy = -p.vy * len
        val l = hypot(dx, dy)
        if (l < .01f) return
        cv.save()
        cv.translate(x, p.y)
        cv.rotate(atan2(dy, dx) * RAD2DEG)
        cv.scale(l, l)
        rainPaint.shader = rainShader(p.c)
        rainPaint.alpha = ga.coerceIn(0f, 1f)
        rainPaint.strokeWidth = max(.8f, 1.1f * sz) / l
        cv.drawLine(Offset.Zero, UNIT_X, rainPaint)
        cv.restore()
    }

    private fun rainShader(c: Color): Shader {
        val key = c.toArgb()
        rainShaders.get(key)?.let { return it }
        val sh = ALinearGradient(
            0f, 0f, 1f, 0f,
            c.copy(alpha = 1f).toArgb(), c.copy(alpha = 0f).toArgb(), AShader.TileMode.CLAMP
        )
        rainShaders.put(key, sh)
        return sh
    }

    private fun leaf(p: Particle, ga: Float) {
        val body = if (p.v != 0) DecorShapes.oval else DecorShapes.maple
        cv.scale(p.s, p.s)
        cv.drawPath(body, f(p.c, ga))
        // cień na połowie liścia: wygląda jak lekko złożony
        cv.save()
        cv.clipPath(body)
        cv.drawRect(0f, -1.5f, 1.5f, 1.5f, f(SHADE_16, ga))
        cv.drawRect(-1.5f, -1.5f, 0f, 1.5f, f(LIGHT_07, ga))
        cv.restore()
        cv.drawPath(
            if (p.v != 0) DecorShapes.ovalVeins else DecorShapes.mapleVeins,
            s(VEIN, ga, .05f, StrokeCap.Round)
        )
    }

    private fun petal(p: Particle, ga: Float) {
        val path = DecorShapes.petal
        cv.scale(p.s, p.s)
        cv.drawPath(path, f(p.c, ga))
        cv.save()
        cv.clipPath(path)
        ellipse(0f, .85f, .45f, .35f, 0f, f(PETAL_BASE, ga))
        ellipse(-.3f, -.2f, .25f, .5f, -.3f, f(LIGHT_18, ga))
        cv.restore()
        cv.drawLine(Offset(0f, .9f), Offset(0f, -.55f), s(LIGHT_25, ga, .05f))
    }

    private fun snow(p: Particle, ga: Float) {
        if (p.s > 1.4f) cv.drawCircle(Offset.Zero, p.s * 1.9f, f(p.c, ga * .25f))
        cv.drawCircle(Offset.Zero, p.s, f(p.c, ga))
    }

    private fun flake(p: Particle, ga: Float) {
        cv.scale(p.s, p.s)
        cv.drawPath(
            DecorShapes.flakes[p.v],
            s(p.c, ga, max(.09f, .9f / p.s), StrokeCap.Round, StrokeJoin.Round)
        )
    }

    private fun star(p: Particle, ga: Float, a: Float) {
        cv.drawCircle(Offset.Zero, p.s, f(p.c, ga))
        if (a > .55f) { // błysk: cienki krzyżyk przy jasnej fazie
            val g = (a - .55f) / .45f
            val paint = s(p.c, ga * g * .8f, .6f)
            val r = p.s * 4f
            cv.drawLine(Offset(-r, 0f), Offset(r, 0f), paint)
            cv.drawLine(Offset(0f, -r), Offset(0f, r), paint)
        }
    }

    private fun sparkle(p: Particle, ga: Float) {
        cv.scale(p.s, p.s)
        cv.save()
        cv.rotate(45f)
        cv.scale(.55f, .55f)
        cv.drawPath(DecorShapes.spark2, f(p.c, ga * .5f))
        cv.restore()
        cv.drawPath(DecorShapes.spark, f(p.c, ga))
        cv.drawCircle(Offset.Zero, .12f, f(Color.White, ga))
    }

    private fun bubble(p: Particle, ga: Float) {
        val sz = p.s
        // wypełnienie gradientem w jednostkach (promień 1), potem skala do s
        cv.save()
        cv.scale(sz, sz)
        shaderFill.shader = bubbleShader(p.c)
        shaderFill.alpha = ga.coerceIn(0f, 1f)
        cv.drawCircle(Offset.Zero, 1f, shaderFill)
        cv.restore()
        cv.drawCircle(Offset.Zero, sz, s(p.c, ga * .55f, .8f))
        val hr = sz * .68f
        cv.drawArc(
            -hr, -hr, hr, hr, 3.5f * RAD2DEG, .9f * RAD2DEG, false,
            s(WHITE_70, ga, max(.8f, sz * .12f), StrokeCap.Round)
        )
        cv.drawCircle(Offset(sz * .38f, sz * .4f), max(.6f, sz * .08f), f(WHITE_75, ga))
    }

    // createRadialGradient(-.35, -.35, .05, 0, 0, 1): gradient dwupunktowy.
    // Android ma go od API 31; na starszych zostaje gradient z jednym środkiem.
    private fun bubbleShader(c: Color): Shader {
        val key = c.toArgb()
        bubbleShaders.get(key)?.let { return it }
        val c0 = Color.White.copy(alpha = .22f).toArgb()
        val c1 = c.copy(alpha = .04f).toArgb()
        val c2 = c.copy(alpha = .22f).toArgb()
        val stops = floatArrayOf(0f, .7f, 1f)
        val sh: Shader = if (Build.VERSION.SDK_INT >= 31) {
            ARadialGradient(
                -.35f, -.35f, .05f, 0f, 0f, 1f,
                longArrayOf(AColor.pack(c0), AColor.pack(c1), AColor.pack(c2)),
                stops, AShader.TileMode.CLAMP
            )
        } else {
            ARadialGradient(0f, 0f, 1f, intArrayOf(c0, c1, c2), stops, AShader.TileMode.CLAMP)
        }
        bubbleShaders.put(key, sh)
        return sh
    }

    private fun heart(p: Particle, ga: Float) {
        val path = DecorShapes.heart
        cv.scale(p.s, p.s)
        cv.drawPath(path, f(p.c, ga))
        cv.save()
        cv.clipPath(path)
        ellipse(.35f, .45f, .9f, .7f, 0f, f(SHADE_14, ga))
        cv.restore()
        ellipse(-.45f, -.35f, .18f, .1f, -.7f, f(WHITE_45, ga))
    }

    // a = faza migotania; globalAlpha w JS jest tu nadpisywane (1, potem a * 1.4).
    private fun firefly(p: Particle, a: Float) {
        val sz = p.s
        cv.save()
        cv.scale(sz, sz)
        shaderFill.shader = glowShader(p.c)
        shaderFill.alpha = a.coerceIn(0f, 1f) // gradient ma .55 -> 0, razy a jak w JS
        cv.drawCircle(Offset.Zero, 5f, shaderFill)
        cv.restore()
        cv.drawCircle(Offset.Zero, sz * .7f, f(FIREFLY_CORE, min(1f, a * 1.4f)))
    }

    private fun glowShader(c: Color): Shader {
        val key = c.toArgb()
        glowShaders.get(key)?.let { return it }
        val sh = ARadialGradient(
            0f, 0f, 5f,
            c.copy(alpha = .55f).toArgb(), c.copy(alpha = 0f).toArgb(), AShader.TileMode.CLAMP
        )
        glowShaders.put(key, sh)
        return sh
    }

    private fun confettiPiece(p: Particle, ga: Float) {
        val sz = p.s
        when (p.v) {
            0 -> cv.drawRect(-sz, -sz * .55f, sz, sz * .55f, f(p.c, ga))
            1 -> cv.drawCircle(Offset.Zero, sz * .75f, f(p.c, ga))
            else -> { // skręcona wstążka
                ribbon.reset()
                for (i in 0..12) {
                    val x = (i / 12f - .5f) * sz * 3f
                    val y = sin(i / 12f * TAU * 1.2f + p.ph * 3f) * sz * .5f
                    if (i == 0) ribbon.moveTo(x, y) else ribbon.lineTo(x, y)
                }
                cv.drawPath(ribbon, s(p.c, ga, sz * .45f, StrokeCap.Round))
            }
        }
    }

    private companion object {
        val UNIT_X = Offset(1f, 0f)
        val SHADE_16 = Color.Black.copy(alpha = .16f)
        val SHADE_14 = Color.Black.copy(alpha = .14f)
        val LIGHT_07 = Color.White.copy(alpha = .07f)
        val LIGHT_18 = Color.White.copy(alpha = .18f)
        val LIGHT_25 = Color.White.copy(alpha = .25f)
        val WHITE_45 = Color.White.copy(alpha = .45f)
        val WHITE_70 = Color.White.copy(alpha = .7f)
        val WHITE_75 = Color.White.copy(alpha = .75f)
        val VEIN = Color(40, 20, 5).copy(alpha = .35f)
        val PETAL_BASE = Color(200, 70, 110).copy(alpha = .35f)
        val FIREFLY_CORE = Color(0xFFFFF6C8)
    }
}
