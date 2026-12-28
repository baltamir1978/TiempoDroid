package es.altamirano.tiempo.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import es.altamirano.tiempo.core.Sky
import es.altamirano.tiempo.core.SunMoon
import es.altamirano.tiempo.core.skyOf
import java.time.Instant
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Los iconos del tiempo de la app y de los widgets, dibujados aquí (Glance no pinta vectores con
 * degradado y los emojis salen con el estilo de cada móvil). Desde la 0.5.0, el diseño es el de la
 * tarjeta del tiempo de Home Assistant: nubes redondas, sol con rayos, la luna en su fase, gotas,
 * copos, rayo y niebla, y se pueden animar. Todo en un lienzo de 100 × 100 que se escala; los
 * quietos se guardan la primera vez.
 */
object WeatherIcons {
    private val cache = HashMap<String, Bitmap>()

    /** El icono de un código de cielo de AEMET (los de Open-Meteo y el IPMA ya vienen traducidos a ellos), de noche con la luna de hoy. */
    fun sky(context: Context, code: String?, sizeDp: Int, phase: Double = SunMoon.phaseFraction(Instant.now())): Bitmap {
        val px = (sizeDp * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(8)
        val step = if (code?.endsWith("n") == true) (phase * 60).roundToInt() else 0
        return synchronized(cache) { cache.getOrPut("sky:$code:$px:$step") { draw(px) { c -> paintSky(c, code, phase, onSky = true) } } }
    }

    /** Iconos pequeños de una tinta: gota (humedad), viento, casa, orto y ocaso. */
    fun glyph(context: Context, kind: String, ink: Int, sizeDp: Int): Bitmap {
        val px = (sizeDp * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(8)
        return synchronized(cache) { cache.getOrPut("g:$kind:$ink:$px") { draw(px) { c -> paintGlyph(c, kind, ink) } } }
    }

    /** La luna con su fase de verdad: `phase` 0 nueva, 0,5 llena, 1 nueva otra vez. */
    fun moon(context: Context, phase: Double, sizeDp: Int): Bitmap {
        val px = (sizeDp * context.resources.displayMetrics.density).roundToInt().coerceAtLeast(8)
        val step = (phase.coerceIn(0.0, 1.0) * 60).roundToInt()
        return synchronized(cache) { cache.getOrPut("m:$step:$px") { draw(px) { c -> paintMoonPhase(c, step / 60.0) } } }
    }

    private fun draw(px: Int, body: (Canvas) -> Unit): Bitmap {
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.scale(px / 100f, px / 100f)
        body(c)
        return b
    }

    private fun paint() = Paint(Paint.ANTI_ALIAS_FLAG)

    // --- Piezas (diseño de la tarjeta del tiempo de Home Assistant, lienzo de 64 × 64) --------

    private const val U = 100f / 64f                       // de su lienzo al nuestro
    private const val SUN = 0xFFFFC52E.toInt()
    private val CLOUD: Path by lazy { androidx.core.graphics.PathParser.createPathFromPathData("M18 46a11 11 0 0 1-1-21.9A15 15 0 0 1 46 20.5a12.5 12.5 0 0 1 2 25.5z") }
    private val BOLT: Path by lazy { androidx.core.graphics.PathParser.createPathFromPathData("M33 38l-8 12h6l-3 10 11-14h-6l4-8z") }

    private fun stroke(argb: Int, width: Float) = paint().apply { color = argb; strokeWidth = width; strokeCap = Paint.Cap.ROUND; style = Paint.Style.STROKE }

    private fun sun(c: Canvas, x: Float, y: Float, r: Float, t: Float) {
        val halo = paint().apply { shader = RadialGradient(x, y, r * 2.1f, intArrayOf(0x4DFFD54F, 0x00FFD54F), null, Shader.TileMode.CLAMP) }
        c.drawCircle(x, y, r * 2.1f, halo)
        val p = stroke(SUN, r * 0.2f)
        for (i in 0 until 8) {
            val a = Math.PI / 4 * i + t * 2 * Math.PI / 40       // una vuelta cada 40 s
            c.drawLine(x + (cos(a) * r * 1.35).toFloat(), y + (sin(a) * r * 1.35).toFloat(), x + (cos(a) * r * 1.75).toFloat(), y + (sin(a) * r * 1.75).toFloat(), p)
        }
        c.drawCircle(x, y, r, paint().apply { color = SUN })
    }

    /** La luna en su fase: el disco en sombra, la parte iluminada y unas manchas. `phase`: `SunMoon.phaseFraction`. */
    private fun moonDisc(c: Canvas, x: Float, y: Float, r: Float, phase: Double) {
        c.drawCircle(x, y, r, paint().apply { color = 0xFF56627F.toInt() })
        val k = cos(phase * 2 * Math.PI)                          // 1 nueva, −1 llena
        val lit = Path()
        if (k < -0.99) lit.addCircle(x, y, r, Path.Direction.CW) else if (k < 0.99) {
            // El limbo iluminado (derecha al crecer, en el hemisferio norte) y vuelta por el terminador, media elipse.
            val waxing = phase < 0.5
            val rx = (kotlin.math.abs(k) * r).toFloat()
            lit.arcTo(RectF(x - r, y - r, x + r, y + r), -90f, if (waxing) 180f else -180f, true)
            lit.arcTo(RectF(x - rx, y - r, x + rx, y + r), 90f, if ((k < 0) == waxing) 180f else -180f, false)
            lit.close()
        }
        c.drawPath(lit, paint().apply { color = 0xFFF6E7AE.toInt() })
        val sea = paint().apply { color = 0x2B8B7A45 }
        for ((a, b, q) in listOf(Triple(-.3f, -.35f, .24f), Triple(.28f, -.18f, .17f), Triple(-.12f, .25f, .2f), Triple(.38f, .38f, .12f), Triple(-.52f, .12f, .12f)))
            c.drawCircle(x + a * r, y + b * r, q * r, sea)
    }

    private fun cloud(c: Canvas, argb: Int, dx: Float = 0f, dy: Float = 0f, k: Float = 1f) {
        c.save(); c.translate(dx, dy); c.scale(k, k)
        // Un borde fino azulado: sin él, la nube blanca se pierde en las tarjetas blancas.
        c.save(); c.translate(0f, 1.1f); c.drawPath(CLOUD, paint().apply { color = 0x26324B64 }); c.restore()
        c.drawPath(CLOUD, stroke(0x59324B64, 1.5f))
        c.drawPath(CLOUD, paint().apply { color = argb })
        c.restore()
    }

    /** Cae y se desvanece: (cuánto ha bajado, alfa) de la gota `i` en el segundo `t`; quieta, entera. */
    private fun fall(t: Float, i: Int, period: Float): Pair<Float, Int> {
        if (t < 0) return 0f to 255
        val f = ((t / period + i * 0.37f) % 1f)
        return (-4f + 10f * f) to (255 * (if (f < 0.3f) f / 0.3f else (1 - f) / 0.7f)).roundToInt().coerceIn(0, 255)
    }

    private fun drops(c: Canvas, n: Int, x0: Float, width: Float, t: Float, onSky: Boolean) {
        for (i in 0 until n) {
            val x = x0 + if (n > 1) width * i / (n - 1) else width / 2
            val (dy, a) = fall(t, i, 1.2f)
            c.drawLine(x, 49f + dy, x - 2f, 56f + dy, stroke(if (onSky) 0xFFA5DCFF.toInt() else 0xFF3C9BE6.toInt(), 2.9f).apply { alpha = a })
        }
    }

    private fun flakes(c: Canvas, n: Int, x0: Float, t: Float) {
        for (i in 0 until n) {
            val (dy, a) = fall(t, i, 2.4f)
            val x = x0 + 11f * i; val y = 53f + dy + if (i % 2 == 1) 3f else 0f
            c.drawCircle(x, y, 2.5f, paint().apply { color = 0xFFFFFFFF.toInt(); alpha = a })
            c.drawCircle(x, y, 2.5f, stroke(0xFF8FB0CB.toInt(), .8f).apply { alpha = a })
        }
    }

    private fun bolt(c: Canvas, dx: Float, t: Float) {
        // Dos fogonazos cada 4 s.
        val f = if (t < 0) 0f else (t % 4f) / 4f
        val dim = f in 0.89f..0.92f || f in 0.95f..0.98f
        c.save(); c.translate(dx, 0f)
        c.drawPath(BOLT, paint().apply { color = SUN; alpha = if (dim) 70 else 255 })
        c.restore()
    }

    private fun mist(c: Canvas, y0: Float, t: Float) {
        for (i in 0 until 3) {
            val sway = if (t < 0) 0f else (sin(t * 2 * Math.PI / 10 + i) * 3.5).toFloat()
            c.drawLine(14f + i * 3 + sway, y0 + i * 6, 50f - i * 2 + sway, y0 + i * 6, stroke(if (i % 2 == 0) 0xFFB4C0CA.toInt() else 0xFFC9D2DA.toInt(), 3f))
        }
    }

    // --- Cielos ----------------------------------------------------------------------------

    private const val WHITE = 0xFFF1F5F8.toInt()
    private const val BACK = 0xFFC3CED8.toInt()
    private const val WET = 0xFFCDD7E0.toInt()
    private const val DARK = 0xFFAAB4C2.toInt()

    /**
     * Pinta un cielo en un lienzo de 100 × 100. `phase`: por dónde va la luna (sólo se ve de noche);
     * `t`: los segundos de la animación, o negativo para el icono quieto (listas y widgets).
     * `onSky`: va sobre un cielo de color, no sobre una tarjeta: la lluvia, en claro.
     */
    fun paintSky(canvas: Canvas, code: String?, phase: Double, t: Float = -1f, onSky: Boolean = false) {
        val n = code?.filter { it.isDigit() }?.toIntOrNull() ?: 0
        val night = code?.endsWith("n") == true
        val still = if (t < 0) 0f else t
        val c = canvas
        c.save(); c.scale(U, U)
        fun orb(x: Float, y: Float, r: Float) = if (night) moonDisc(c, x, y, r * 1.25f, phase) else sun(c, x, y, r, still)
        when (skyOf(code)) {
            Sky.CLEAR, Sky.CLEAR_NIGHT -> if (night) moonDisc(c, 32f, 32f, 18f, phase) else sun(c, 32f, 32f, 14f, still)
            Sky.PARTLY, Sky.PARTLY_NIGHT, Sky.HIGH_CLOUDS ->
                if (n == 12) { orb(38f, 25f, 12.5f); cloud(c, WHITE, 1f, 22f, .7f) }          // poco nuboso: manda el sol
                else { orb(43f, 21f, 10f); cloud(c, WHITE, -3f, 9f, .95f) }
            Sky.CLOUDY -> if (n == 14) { orb(47f, 19f, 8f); cloud(c, WHITE, 0f, 6f) }
                else { cloud(c, BACK, 12f, -3f, .8f); cloud(c, WHITE, -3f, 8f, .95f) }
            Sky.RAIN -> {
                if (n == 23) orb(47f, 14f, 8f) else if (n >= 25) cloud(c, DARK, 14f, -7f, .75f)
                cloud(c, if (n >= 25) BACK else WET, 0f, -3f); drops(c, if (n >= 25) 4 else 3, 21f, 24f, t, onSky)
            }
            Sky.SHOWER -> { orb(46f, 16f, 9f); cloud(c, WHITE, -1f, -1f, .97f); drops(c, 2, 26f, 12f, t, onSky) }
            Sky.THUNDER -> { cloud(c, DARK, 12f, -8f, .8f); cloud(c, DARK, 0f, -5f); bolt(c, 0f, t) }
            Sky.THUNDER_RAIN -> { cloud(c, DARK, 12f, -8f, .8f); cloud(c, DARK, 0f, -5f); drops(c, 2, 19f, 5f, t, onSky); bolt(c, 7f, t) }
            Sky.SNOW -> { cloud(c, 0xFFE3EBF2.toInt(), 0f, -4f); flakes(c, 3, 21f, t) }
            Sky.LIGHT_SNOW -> { orb(46f, 15f, 9f); cloud(c, WHITE, -1f, -2f, .97f); flakes(c, 2, 27f, t) }
            Sky.FOG -> { cloud(c, 0xFFDFE5EA.toInt(), 0f, -6f, .95f); mist(c, 46f, t) }
            Sky.MIST -> { orb(32f, 24f, 11f); mist(c, 43f, t) }
            Sky.UNKNOWN -> cloud(c, BACK)
        }
        c.restore()
    }

    fun paintGlyph(c: Canvas, kind: String, ink: Int) {
        val p = paint().apply { color = ink }
        when (kind) {
            "drop" -> c.drawPath(Path().apply {
                moveTo(50f, 10f); cubicTo(50f, 10f, 82f, 46f, 82f, 64f); cubicTo(82f, 82f, 67f, 92f, 50f, 92f)
                cubicTo(33f, 92f, 18f, 82f, 18f, 64f); cubicTo(18f, 46f, 50f, 10f, 50f, 10f); close()
            }, p)
            "wind" -> {
                p.style = Paint.Style.STROKE; p.strokeWidth = 9f; p.strokeCap = Paint.Cap.ROUND
                c.drawPath(Path().apply { moveTo(10f, 38f); lineTo(62f, 38f); cubicTo(80f, 38f, 82f, 14f, 66f, 14f) }, p)
                c.drawPath(Path().apply { moveTo(10f, 62f); lineTo(74f, 62f); cubicTo(94f, 62f, 94f, 88f, 76f, 88f) }, p)
            }
            "home" -> c.drawPath(Path().apply {
                moveTo(50f, 12f); lineTo(90f, 48f); lineTo(78f, 48f); lineTo(78f, 88f); lineTo(58f, 88f); lineTo(58f, 64f)
                lineTo(42f, 64f); lineTo(42f, 88f); lineTo(22f, 88f); lineTo(22f, 48f); lineTo(10f, 48f); close()
            }, p)
            "rise", "set" -> {
                // Medio sol en el horizonte y una flecha hacia arriba o hacia abajo.
                c.drawArc(RectF(26f, 46f, 74f, 94f), 180f, 180f, true, p)
                p.style = Paint.Style.STROKE; p.strokeWidth = 7f; p.strokeCap = Paint.Cap.ROUND
                c.drawLine(10f, 72f, 90f, 72f, p)
                val up = kind == "rise"
                c.drawLine(50f, 8f, 50f, 36f, p)
                if (up) { c.drawLine(50f, 8f, 40f, 18f, p); c.drawLine(50f, 8f, 60f, 18f, p) }
                else { c.drawLine(50f, 36f, 40f, 26f, p); c.drawLine(50f, 36f, 60f, 26f, p) }
            }
        }
    }

    /** La luna iluminada como se ve: el limbo y el terminador, que es media elipse. */
    private fun paintMoonPhase(c: Canvas, phase: Double) {
        val cx = 50f; val cy = 50f; val r = 38f
        val p = paint()
        p.shader = RadialGradient(cx, cy, r * 1.3f, intArrayOf(0x33DDE6FF, 0x00DDE6FF), null, Shader.TileMode.CLAMP)
        c.drawCircle(cx, cy, r * 1.3f, p); p.shader = null
        p.color = 0x553A4A66; c.drawCircle(cx, cy, r, p)          // la parte en sombra
        val lit = Path()
        val waxing = phase < 0.5
        val k = cos(phase * 2 * Math.PI).toFloat()               // 1 nueva, −1 llena
        val oval = RectF(cx - r * kotlin.math.abs(k), cy - r, cx + r * kotlin.math.abs(k), cy + r)
        // Medio disco del lado iluminado (derecha al crecer, en el hemisferio norte)…
        lit.addArc(RectF(cx - r, cy - r, cx + r, cy + r), if (waxing) -90f else 90f, 180f)
        // …y el terminador: la elipse que resta (creciente) o suma (gibosa).
        p.color = 0xFF000000.toInt()
        p.shader = LinearGradient(cx - r, cy - r, cx + r, cy + r, 0xFFFBFCFF.toInt(), 0xFFC4D1EE.toInt(), Shader.TileMode.CLAMP)
        val layer = c.saveLayer(0f, 0f, 100f, 100f, null)
        c.drawPath(lit, p)
        if (k > 0) { p.shader = null; p.xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR); c.drawOval(oval, p); p.xfermode = null }
        else c.drawOval(oval, p)
        c.restoreToCount(layer)
    }
}
