package pl.kadrixter.wydatki.ui.decor

import androidx.compose.ui.graphics.Path
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.sin

/**
 * Kształty w jednostkach (promień około 1), budowane raz przy pierwszym użyciu.
 * Przeniesione 1:1 z Path2D w planie lekcji.
 */
internal object DecorShapes {

    // Klon: 5 klap z ząbkami, wcięcie na ogonek u dołu.
    val maple: Path by lazy {
        val p = Path()
        val n = 160
        for (i in 0..n) {
            val a = i.toDouble() / n * TAU
            val lobe = abs(cos(a * 2.5)).pow(.55)
            val r = (.42 + .58 * lobe) * (1 + .06 * sin(a * 32))
            val x = (sin(a) * r).toFloat()
            val y = (-cos(a) * r).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        p.close()
        p
    }

    val mapleVeins: Path by lazy {
        val p = Path()
        for (deg in intArrayOf(0, 72, -72, 144, -144)) {
            val a = deg * Math.PI / 180
            p.moveTo(0f, .12f)
            p.lineTo((sin(a) * .82).toFloat(), (-cos(a) * .82).toFloat())
        }
        p.moveTo(0f, .12f)
        p.lineTo(0f, .95f) // ogonek
        p
    }

    // Liść owalny (brzoza/buk): spiczasty czubek, drobne ząbki.
    private fun ovalW(y: Double): Double = .5 * (1 - .32 * max(0.0, -y)) * (1 - .15 * max(0.0, y))

    val oval: Path by lazy {
        val p = Path()
        val n = 120
        for (i in 0..n) {
            val t = i.toDouble() / n * TAU
            val y = -cos(t)
            val serr = 1 + .045 * sin(t * 26)
            val x = sin(t) * ovalW(y) * serr
            if (i == 0) p.moveTo(x.toFloat(), y.toFloat())
            else p.lineTo(x.toFloat(), (y * (1 + .02 * sin(t * 26))).toFloat())
        }
        p.close()
        p
    }

    val ovalVeins: Path by lazy {
        val p = Path()
        p.moveTo(0f, -.92f)
        p.lineTo(0f, 1.25f) // nerw główny i ogonek
        for (yd in doubleArrayOf(-.55, -.25, .05, .35, .62)) {
            val w = (ovalW(yd) * .85).toFloat()
            val y = yd.toFloat()
            p.moveTo(0f, y)
            p.quadraticTo(w * .5f, y - .08f, w, y - .24f)
            p.moveTo(0f, y)
            p.quadraticTo(-w * .5f, y - .08f, -w, y - .24f)
        }
        p
    }

    // Płatek wiśni z wcięciem na czubku.
    val petal: Path by lazy {
        val p = Path()
        p.moveTo(0f, 1f)
        p.cubicTo(-.95f, .55f, -.9f, -.7f, -.28f, -1f)
        p.lineTo(0f, -.74f)
        p.lineTo(.28f, -1f)
        p.cubicTo(.9f, -.7f, .95f, .55f, 0f, 1f)
        p.close()
        p
    }

    // Śnieżynka: 6 ramion z odgałęzieniami i heksagon w środku; 3 warianty.
    private fun flakePath(v: Int): Path {
        val p = Path()
        val br = arrayOf(floatArrayOf(.38f, .3f, .55f), floatArrayOf(.32f, .22f, .7f), floatArrayOf(.45f, .34f, .5f))[v]
        val branches = arrayOf(floatArrayOf(br[0], br[1]), floatArrayOf(br[2], br[1] * .7f))
        for (i in 0 until 6) {
            val a = i * Math.PI / 3
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            p.moveTo(c * .18f, s * .18f)
            p.lineTo(c, s)
            for (b in branches) {
                val d = b[0]
                val len = b[1]
                val bx = c * d
                val by = s * d
                for (k in doubleArrayOf(.6, -.6)) {
                    p.moveTo(bx, by)
                    p.lineTo(bx + (cos(a + k) * len).toFloat(), by + (sin(a + k) * len).toFloat())
                }
            }
        }
        for (i in 0..6) {
            val a = i * Math.PI / 3 + Math.PI / 6
            val x = (cos(a) * .18).toFloat()
            val y = (sin(a) * .18).toFloat()
            if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
        }
        return p
    }

    val flakes: Array<Path> by lazy { Array(3) { flakePath(it) } }

    val heart: Path by lazy {
        val p = Path()
        p.moveTo(0f, .95f)
        p.cubicTo(-1.35f, .05f, -.95f, -1.05f, 0f, -.42f)
        p.cubicTo(.95f, -1.05f, 1.35f, .05f, 0f, .95f)
        p.close()
        p
    }

    // Gwiazdka czteroramienna z wklęsłymi bokami; k = jak mocno wklęsła.
    private fun starPath(k: Float): Path {
        val p = Path()
        p.moveTo(0f, -1f)
        p.quadraticTo(k, -k, 1f, 0f)
        p.quadraticTo(k, k, 0f, 1f)
        p.quadraticTo(-k, k, -1f, 0f)
        p.quadraticTo(-k, -k, 0f, -1f)
        p.close()
        return p
    }

    val spark: Path by lazy { starPath(.14f) }
    val spark2: Path by lazy { starPath(.2f) }
}
