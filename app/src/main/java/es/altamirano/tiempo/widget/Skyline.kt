package es.altamirano.tiempo.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import es.altamirano.tiempo.core.Scenery
import es.altamirano.tiempo.core.SkyScene
import kotlin.math.roundToInt

/**
 * El paisaje del sitio al pie del cielo (0.6.0): una ilustración a color, como la del widget del
 * tiempo de muestra de la app de Claude, que toma la luz del cielo que hace (de día, nublado, de
 * noche con las ventanas encendidas). La pintan igual la tarjeta de la app y el fondo del widget.
 *
 * Cada paisaje se dibuja en unidades propias, con el suelo en y = 0 y la altura hacia arriba, en
 * una franja de 400 de ancho; lo que sobra a los lados se rellena con caserío o arbolado.
 */
object Skyline {
    /** Lo que mide de alto cada paisaje, en sus unidades: edificios + aire por encima, y el suelo por debajo. */
    private fun rise(place: Scenery) = when (place) { Scenery.MADRID -> 150f; Scenery.LA_GRANJA -> 128f; Scenery.POSADA -> 84f }
    private fun ground(place: Scenery) = when (place) { Scenery.MADRID -> 12f; Scenery.LA_GRANJA -> 30f; Scenery.POSADA -> 36f }

    /**
     * Pinta el paisaje apoyado en el borde de abajo de un hueco de `w` × `h` píxeles. `skyBottom`,
     * el color de abajo del cielo (RGB): hacia él se va lo lejano.
     */
    fun paint(c: Canvas, w: Float, h: Float, place: Scenery, scene: SkyScene, night: Boolean, skyBottom: Int, soft: Boolean = false, tide: Float? = null) {
        val g = ground(place)
        val s = h / (rise(place) + g)
        c.save()
        c.clipRect(0f, 0f, w, h)
        // Si el hueco es más estrecho que el paisaje, se centra en lo más reconocible.
        val cx = if (w < 400f * s) focus(place) else 200f
        c.translate(w / 2f - cx * s, h - g * s)
        c.scale(s, s)
        val pen = Pen(c, scene, night, skyBottom, cx - w / s / 2f - 4f, cx + w / s / 2f + 4f, g, soft)
        when (place) { Scenery.MADRID -> madrid(pen); Scenery.LA_GRANJA -> laGranja(pen); Scenery.POSADA -> posada(pen, tide) }
        c.restore()
    }

    private fun focus(place: Scenery) = when (place) { Scenery.MADRID -> 126f; Scenery.LA_GRANJA -> 200f; Scenery.POSADA -> 292f }

    /** El fondo entero de un widget: el degradado del cielo y el paisaje con su línea de suelo a `baseline` (0–1 del alto). */
    fun background(wPx: Int, hPx: Int, top: Int, bottom: Int, place: Scenery, scene: SkyScene, night: Boolean, band: Float, baseline: Float = 1f, tide: Float? = null): Bitmap {
        val b = Bitmap.createBitmap(wPx.coerceAtLeast(8), hPx.coerceAtLeast(8), Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val w = b.width.toFloat(); val h = b.height.toFloat()
        c.drawRect(0f, 0f, w, h, Paint().apply { shader = LinearGradient(0f, 0f, 0f, h, 0xFF000000.toInt() or top, 0xFF000000.toInt() or bottom, Shader.TileMode.CLAMP) })
        val y = h * baseline
        c.save(); c.translate(0f, y - h * band); paint(c, w, h * band, place, scene, night, bottom, soft = true, tide = tide); c.restore()
        if (baseline < 1f) {
            // Bajo el paisaje, un suelo en sombra donde van las horas y los días.
            val under = mix(bottom, 0x0A1420, if (night) 0.45f else 0.32f)
            c.drawRect(0f, y - 1f, w, h, Paint().apply { shader = LinearGradient(0f, y, 0f, h, 0xFF000000.toInt() or mix(under, bottom, 0.25f), 0xFF000000.toInt() or under, Shader.TileMode.CLAMP) })
        }
        return b
    }

    internal fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = (((a shr shift) and 0xFF) * (1 - t) + ((b shr shift) and 0xFF) * t).roundToInt().coerceIn(0, 255)
        return (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** El pincel: pinta en unidades del paisaje y da a cada color la luz del momento. */
    private class Pen(val c: Canvas, val scene: SkyScene, val night: Boolean, val sky: Int, val left: Float, val right: Float, val ground: Float, val soft: Boolean) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val dull = scene != SkyScene.CLEAR && scene != SkyScene.CLOUDS

        /** `depth`: 0 delante, 1 al fondo (más bruma). */
        fun tone(rgb: Int, depth: Float = 0f): Int {
            var r = ((rgb shr 16) and 0xFF).toFloat(); var g = ((rgb shr 8) and 0xFF).toFloat(); var b = (rgb and 0xFF).toFloat()
            val lum = 0.3f * r + 0.59f * g + 0.11f * b
            val grey = if (night) 0.35f else if (dull) 0.4f else 0f
            r += (lum - r) * grey; g += (lum - g) * grey; b += (lum - b) * grey
            if (night) { r *= 0.26f; g *= 0.31f; b *= 0.46f }
            else if (dull) { val k = if (scene == SkyScene.STORM) 0.68f else 0.84f; r *= k; g *= k; b *= k }
            // En el widget lleva letra blanca encima: nada muy claro, y todo un poco más lejos (lo justo: Bruno lo pidió poco difuminado).
            if (soft) { val l = 0.3f * r + 0.59f * g + 0.11f * b; if (l > 178f) { val q = 178f / l; r *= q; g *= q; b *= q } }
            val out = (r.roundToInt().coerceIn(0, 255) shl 16) or (g.roundToInt().coerceIn(0, 255) shl 8) or b.roundToInt().coerceIn(0, 255)
            val haze = (if (scene == SkyScene.FOG) 0.5f else if (scene == SkyScene.SNOW || scene == SkyScene.RAIN) 0.26f else 0.1f) + depth * 0.42f + (if (soft) 0.05f else 0f)
            return 0xFF000000.toInt() or mix(out, sky, haze.coerceAtMost(0.9f))
        }

        private fun fill(rgb: Int, depth: Float) { p.shader = null; p.style = Paint.Style.FILL; p.color = tone(rgb, depth) }

        /** Un rectángulo desde el suelo (o desde `y0`) hasta `y1`. */
        fun box(x: Float, w: Float, y1: Float, rgb: Int, depth: Float = 0f, y0: Float = 0f) { fill(rgb, depth); c.drawRect(x, -y1, x + w, -y0, p) }

        /** El mismo, con la cara de la derecha en sombra: da volumen. */
        fun block(x: Float, w: Float, y1: Float, rgb: Int, depth: Float = 0f, y0: Float = 0f) {
            box(x, w, y1, rgb, depth, y0)
            box(x + w * 0.62f, w * 0.38f, y1, mix(rgb, 0x1B2A3A, 0.16f), depth, y0)
        }

        /** Un polígono por puntos (x, altura). */
        fun poly(rgb: Int, depth: Float, vararg xy: Float) {
            fill(rgb, depth)
            val path = Path().apply { moveTo(xy[0], -xy[1]); for (i in 2 until xy.size step 2) lineTo(xy[i], -xy[i + 1]); close() }
            c.drawPath(path, p)
        }

        fun oval(x: Float, y: Float, rx: Float, ry: Float, rgb: Int, depth: Float = 0f) { fill(rgb, depth); c.drawOval(RectF(x - rx, -y - ry, x + rx, -y + ry), p) }

        /** Media elipse sobre `y`: cúpulas y copas. */
        fun dome(x: Float, y: Float, rx: Float, ry: Float, rgb: Int, depth: Float = 0f) { fill(rgb, depth); c.drawArc(RectF(x - rx, -y - ry, x + rx, -y + ry), 180f, 180f, true, p) }

        fun line(x0: Float, y0: Float, x1: Float, y1: Float, width: Float, rgb: Int, depth: Float = 0f) {
            fill(rgb, depth); p.style = Paint.Style.STROKE; p.strokeWidth = width; p.strokeCap = Paint.Cap.ROUND
            c.drawLine(x0, -y0, x1, -y1, p); p.style = Paint.Style.FILL
        }

        /**
         * Ventanas en una rejilla: de día, huecos oscuros; de noche, unas cuantas encendidas (siempre
         * las mismas: salen de la posición).
         */
        fun windows(x: Float, w: Float, y0: Float, y1: Float, cols: Int, rows: Int, rgb: Int = 0x39485A, depth: Float = 0f, lit: Int = 40, tall: Float = 0.55f) {
            val cw = w / cols; val rh = (y1 - y0) / rows
            for (i in 0 until cols) for (j in 0 until rows) {
                val on = night && (((i + 3) * 73856093) xor ((j + 7) * 19349663) xor (x * 31).toInt()).mod(100) < lit
                p.shader = null; p.style = Paint.Style.FILL
                p.color = if (on) (if (soft) 0xB0FFD98A.toInt() else 0xF0FFD98A.toInt()) else (tone(rgb, depth) and 0x00FFFFFF) or (if (night) 0x66000000 else 0x99000000.toInt())
                c.drawRect(x + cw * (i + 0.22f), -(y0 + rh * (j + 0.2f + tall)), x + cw * (i + 0.78f), -(y0 + rh * (j + 0.2f)), p)
            }
        }

        /** Un árbol de copa redonda, de tres manchas. */
        fun tree(x: Float, r: Float, rgb: Int = 0x5E9A57, depth: Float = 0f, y: Float = 0f) {
            box(x - r * 0.1f, r * 0.2f, y + r * 0.9f, 0x6B5038, depth, y)
            oval(x, y + r * 1.35f, r, r * 0.95f, rgb, depth)
            oval(x - r * 0.45f, y + r * 1.15f, r * 0.7f, r * 0.65f, mix(rgb, 0x234A2C, 0.22f), depth)
            oval(x + r * 0.35f, y + r * 1.65f, r * 0.55f, r * 0.5f, mix(rgb, 0xE4F0A0, 0.25f), depth)
        }

        /** El suelo, de lado a lado y hasta abajo. */
        fun floor(rgb: Int, depth: Float = 0f) { fill(rgb, depth); c.drawRect(left, 0f, right, ground + 2f, p) }
    }

    /**
     * Madrid, de izquierda a derecha: Torrespaña, las Cuatro Torres, las torres KIO, el Oso y el
     * Madroño, el palacio de Cibeles, el monumento a Colón, Telefónica, el Edificio España, la
     * Torre de Madrid, la plaza de toros de Las Ventas y el puente de Segovia.
     */
    private fun madrid(k: Pen) {
        // El caserío del fondo, también a los lados cuando el hueco es más ancho que la ciudad.
        var x = k.left - (k.left.mod(9f))
        var i = (x / 9f).roundToInt()
        while (x < k.right) {
            val hgt = 9f + ((i * 37).mod(11))
            k.box(x, 9.4f, hgt, if (i.mod(3) == 0) 0xD9B9A0 else if (i.mod(3) == 1) 0xE8DCC6 else 0xC9A68C, 0.55f)
            if (i.mod(4) == 0) k.poly(0xB5694C, 0.55f, x, hgt, x + 4.7f, hgt + 3f, x + 9.4f, hgt)
            x += 9f; i++
        }
        // Torrespaña («el Pirulí»).
        k.block(40.6f, 2.8f, 64f, 0xDAD5CA)
        k.poly(0xC9C3B6, 0f, 37f, 64f, 36f, 68f, 37.5f, 73f, 46.5f, 73f, 48f, 68f, 47f, 64f)
        k.box(36f, 12f, 69.2f, 0x6E7A86, 0f, 67.4f)
        k.block(41.2f, 1.6f, 86f, 0xDAD5CA, 0f, 73f)
        for (j in 0 until 7) k.box(41.6f, 0.8f, 90.5f + j * 4.5f, if (j % 2 == 0) 0xD6453D else 0xF4F1EA, 0f, 86f + j * 4.5f)
        // Las Cuatro Torres: Espacio, de Cristal, PwC y Cepsa (más Caleido, la quinta, baja y delante).
        k.poly(0x8DB4CF, 0.12f, 62f, 0f, 63.2f, 80f, 66.2f, 130f, 73.8f, 130f, 76.8f, 80f, 78f, 0f)
        k.poly(0x6F9CBD, 0.12f, 71f, 0f, 71f, 130f, 73.8f, 130f, 76.8f, 80f, 78f, 0f)
        k.windows(63.5f, 13f, 6f, 124f, 3, 26, 0x4C6F8C, 0.12f, 30, 0.35f)
        k.poly(0x9CC3DA, 0.12f, 84f, 0f, 84f, 128f, 90.5f, 141f, 97f, 132f, 97f, 0f)
        k.poly(0x79A6C4, 0.12f, 90.5f, 0f, 90.5f, 141f, 97f, 132f, 97f, 0f)
        k.windows(84.5f, 12f, 6f, 124f, 3, 26, 0x4C6F8C, 0.12f, 30, 0.35f)
        k.block(105f, 14f, 131f, 0xB9C4CC, 0.12f)
        k.box(111.4f, 1.2f, 131f, 0x7E8C97, 0.12f)
        k.windows(105.4f, 13.2f, 6f, 127f, 4, 27, 0x5A6B7A, 0.12f, 32, 0.4f)
        k.block(123f, 15f, 134f, 0x7C8B99, 0.12f)
        k.box(125.4f, 10.2f, 116f, 0xA9C7DA, 0.12f, 4f)
        k.box(125.4f, 10.2f, 130.5f, 0xDCEBF4, 0.3f, 119.5f)
        k.windows(125.4f, 10.2f, 6f, 114f, 3, 24, 0x4C6F8C, 0.12f, 34, 0.4f)
        k.block(141f, 9f, 86f, 0x4E5F70, 0.12f)
        k.box(138f, 15f, 20f, 0x66798A, 0.12f)
        k.windows(141.5f, 8f, 22f, 84f, 2, 16, 0x9FB6C6, 0.12f, 36, 0.4f)
        // Las torres KIO, inclinadas la una hacia la otra.
        for ((base, topX) in listOf(152f to 164.5f, 197f to 184.5f)) {
            k.poly(0x4A5663, 0.05f, base, 0f, base + 13f, 0f, topX + 13f, 62f, topX, 62f)
            val lean = (topX - base) / 62f
            for (j in 1 until 6) k.line(base + lean * j * 10.3f, j * 10.3f, base + 13f + lean * j * 10.3f, j * 10.3f, 0.7f, 0xC7D0D8, 0.05f)
            k.line(base + 6.5f, 0f, topX + 6.5f, 62f, 0.9f, 0xC44A3F, 0.05f)
            if (k.night) for (j in 0 until 6) k.box(base + lean * (j * 10.3f + 5f) + 2f + (j % 3) * 3f, 2.2f, j * 10.3f + 6.4f, 0xFFD98A, -0.2f, j * 10.3f + 4.4f)
        }
        // El Oso y el Madroño.
        k.box(213.4f, 2f, 24f, 0x6B5038)
        k.oval(214.6f, 28f, 6.2f, 7.5f, 0x4F8F50)
        k.oval(217f, 32f, 4f, 4.6f, 0x6BAA5F)
        for ((dx, dy) in listOf(-2.5f to 27f, 1.5f to 31f, 3.5f to 25.5f, -0.5f to 34f)) k.oval(214.6f + dx, dy, 0.9f, 0.9f, 0xD3443C)
        k.poly(0x7A5A40, 0f, 206.5f, 0f, 207.5f, 9f, 209f, 15f, 211.5f, 20f, 213.6f, 19f, 212.6f, 10f, 212f, 0f)
        k.oval(211.6f, 20.6f, 2.1f, 1.9f, 0x7A5A40)
        k.box(204f, 16f, 2.6f, 0xCFC8BA)
        // El palacio de Cibeles.
        val stone = 0xEFE7D6
        k.block(224f, 50f, 20f, stone)
        k.windows(225f, 48f, 3f, 18f, 12, 2, 0x5A6470, 0f, 45)
        for (tx in listOf(224f, 266f)) {
            k.block(tx, 8f, 32f, stone)
            k.poly(0xDDD3BE, 0f, tx, 32f, tx + 1.2f, 37f, tx + 2.4f, 32f); k.poly(0xDDD3BE, 0f, tx + 5.6f, 32f, tx + 6.8f, 37f, tx + 8f, 32f)
            k.poly(0x8A95A0, 0f, tx + 2f, 32f, tx + 4f, 41f, tx + 6f, 32f)
            k.windows(tx + 1f, 6f, 21f, 30f, 2, 2, 0x5A6470, 0f, 45)
        }
        k.block(238f, 22f, 28f, stone)
        k.block(243f, 12f, 47f, stone)
        k.windows(244f, 10f, 30f, 44f, 3, 2, 0x5A6470, 0f, 50, 0.7f)
        k.oval(249f, 38f, 2.2f, 2.2f, 0xFAF6EC)
        for (px in listOf(243f, 247.8f, 252.6f)) k.poly(0xDDD3BE, 0f, px, 47f, px + 1.2f, 53f, px + 2.4f, 47f)
        k.poly(0x8A95A0, 0f, 246.4f, 47f, 249f, 60f, 251.6f, 47f)
        k.line(249f, 60f, 249f, 64f, 0.5f, 0x6E7A86)
        // El monumento a Colón.
        k.block(281.6f, 4.8f, 9f, 0xD8D0C0)
        k.block(283.2f, 1.6f, 40f, 0xE2DACB)
        k.box(282.6f, 2.8f, 42f, 0xD8D0C0, 0f, 40f)
        k.oval(284f, 46f, 1.3f, 3.2f, 0x9AA39A); k.oval(284f, 49.6f, 0.9f, 0.9f, 0x9AA39A)
        // Telefónica, en la Gran Vía.
        k.block(291f, 18f, 46f, 0xD9C6A6)
        k.block(294f, 12f, 58f, 0xD9C6A6)
        k.block(297.4f, 5.2f, 68f, 0xE3D2B6)
        k.poly(0xC9B28E, 0f, 297.4f, 68f, 300f, 74f, 302.6f, 68f)
        k.windows(292f, 16f, 4f, 44f, 5, 9, 0x5F5648, 0f, 38)
        k.windows(295f, 10f, 46f, 56f, 3, 3, 0x5F5648, 0f, 38)
        // El Edificio España y la Torre de Madrid.
        k.block(312f, 26f, 40f, 0xC98F6B)
        k.block(316f, 18f, 54f, 0xD39A75)
        k.block(320.5f, 9f, 66f, 0xE9DFCC)
        k.windows(313f, 24f, 4f, 38f, 8, 8, 0xF1E7D4, 0f, 34)
        k.windows(317f, 16f, 41f, 52f, 5, 3, 0xF1E7D4, 0f, 34)
        k.block(341f, 12f, 76f, 0xE6E2DA)
        k.block(344f, 6f, 82f, 0xD4CFC5)
        k.windows(341.8f, 10.4f, 6f, 74f, 3, 17, 0x66727E, 0f, 36, 0.45f)
        // La plaza de toros de Las Ventas.
        k.block(356f, 30f, 19f, 0xC9805A)
        k.box(355f, 32f, 21f, 0xE9DFCC, 0f, 19f)
        k.windows(357f, 28f, 2f, 9f, 9, 1, 0x4E3A30, 0f, 40, 0.85f)
        k.windows(357f, 28f, 10f, 18f, 9, 1, 0x4E3A30, 0f, 40, 0.85f)
        // El puente de Segovia.
        k.box(388f, k.right - 388f, 13f, 0xC4BBAA)
        k.box(387f, k.right - 387f, 14.6f, 0xD8D0C0, 0f, 13f)
        var ax = 391f
        while (ax < k.right) { k.dome(ax + 4f, 0f, 3.6f, 9f, 0x6F6A60); ax += 10.5f }
        // El suelo y el arbolado del pie.
        k.floor(0x5F8F57)
        var tx = k.left - k.left.mod(13f); var n = (tx / 13f).roundToInt()
        while (tx < k.right) { if (n.mod(5) != 3) k.tree(tx + (n * 5).mod(4), 3.4f + (n * 3).mod(3) * 0.7f, if (n.mod(2) == 0) 0x5E9A57 else 0x76AE62); tx += 13f; n++ }
    }

    /**
     * El Palacio Real de La Granja desde los jardines: la fachada con el cuerpo central, la cúpula
     * de la Colegiata con su linterna, las dos torres de chapitel de pizarra, los cipreses detrás
     * y el parterre delante. Con más cielo que edificio.
     */
    private fun laGranja(k: Pen) {
        val stone = 0xE6CFB0; val slate = 0x66727F; val pale = 0xF2E6D2
        // El arbolado de detrás, de lado a lado, y los cipreses.
        var x = k.left - k.left.mod(22f); var n = (x / 22f).roundToInt()
        while (x < k.right) { k.oval(x + 11f, 30f + (n * 7).mod(9), 17f, 22f, if (n.mod(2) == 0) 0x4F8A55 else 0x659C5C, 0.35f); x += 22f; n++ }
        k.oval(151f, 52f, 13f, 40f, 0x2F6A44, 0.1f); k.poly(0x2F6A44, 0.1f, 141f, 70f, 151f, 98f, 161f, 70f)
        k.oval(240f, 50f, 8f, 26f, 0x356F48, 0.15f)
        k.oval(86f, 44f, 7f, 22f, 0x356F48, 0.2f); k.oval(262f, 42f, 7f, 18f, 0x2F6A44, 0.2f)
        // Las torres de los lados, con su chapitel.
        for (tx in listOf(114f, 270f)) {
            k.block(tx, 16f, 52f, stone)
            k.box(tx - 1f, 18f, 53.6f, pale, 0f, 52f)
            k.windows(tx + 2f, 12f, 40f, 50f, 2, 1, 0x4A5562, 0f, 45, 0.8f)
            k.poly(slate, 0f, tx - 1f, 53.6f, tx + 2.5f, 61f, tx + 5.6f, 66f, tx + 7.2f, 84f, tx + 8f, 92f, tx + 8.8f, 84f, tx + 10.4f, 66f, tx + 13.5f, 61f, tx + 17f, 53.6f)
            k.poly(0x55606C, 0f, tx + 8f, 53.6f, tx + 8f, 92f, tx + 8.8f, 84f, tx + 10.4f, 66f, tx + 13.5f, 61f, tx + 17f, 53.6f)
            k.line(tx + 8f, 92f, tx + 8f, 98f, 0.6f, 0x55606C)
            k.oval(tx + 8f, 95f, 0.9f, 0.9f, 0x55606C)
        }
        // La cupulilla de la derecha.
        k.block(292f, 12f, 50f, stone); k.dome(298f, 50f, 7.4f, 9f, slate); k.line(298f, 59f, 298f, 64f, 0.6f, 0x55606C)
        // La cúpula del centro: tambor, casquete, linterna y aguja.
        k.block(184f, 32f, 62f, stone)
        k.windows(186f, 28f, 50f, 60f, 4, 1, 0x4A5562, 0f, 45, 0.8f)
        k.box(182.6f, 34.8f, 63.6f, pale, 0f, 62f)
        k.dome(200f, 63.6f, 17f, 17f, slate)
        k.poly(0x55606C, 0f, 200f, 63.6f, 200f, 80.6f, 207f, 79f, 213f, 73f, 217f, 63.6f)
        k.block(195.6f, 8.8f, 93f, pale, 0f, 79.5f)
        k.windows(196.4f, 7.2f, 81f, 91f, 2, 1, 0x4A5562, 0f, 50, 0.8f)
        k.poly(slate, 0f, 194.6f, 93f, 197.6f, 98f, 199.4f, 108f, 200f, 113f, 200.6f, 108f, 202.4f, 98f, 205.4f, 93f)
        k.line(200f, 113f, 200f, 120f, 0.6f, 0x55606C)
        k.oval(200f, 116f, 1.1f, 1.1f, 0x55606C)
        // El tejado de pizarra y el ático del centro, con sus estatuas.
        k.poly(slate, 0f, 72f, 34f, 79f, 45f, 321f, 45f, 328f, 34f)
        k.poly(0x55606C, 0f, 72f, 34f, 79f, 45f, 321f, 45f, 328f, 34f, 328f, 36.5f, 72f, 36.5f)
        for (cx in listOf(96f, 148f, 252f, 304f)) k.block(cx, 2.4f, 50f, 0xB5694C, 0f, 42f)
        k.block(170f, 60f, 53f, stone, 0f, 34f)
        k.box(168.6f, 62.8f, 54.6f, pale, 0f, 53f)
        k.oval(200f, 44f, 4.6f, 5.4f, pale); k.oval(186f, 44f, 2.6f, 2.6f, pale); k.oval(214f, 44f, 2.6f, 2.6f, pale)
        for (sx in listOf(172f, 181f, 219f, 228f)) { k.oval(sx, 58.6f, 1.1f, 3.4f, pale); k.oval(sx, 62.6f, 0.9f, 0.9f, pale) }
        // La fachada: dos plantas entre pilastras y la balaustrada.
        k.box(70f, 260f, 34f, stone)
        k.box(68.6f, 262.8f, 36f, pale, 0f, 33f)
        k.box(70f, 260f, 18.4f, 0xD6BC9A, 0f, 17.4f)
        for (j in 0..17) k.box(70f + j * 15.06f, 3.2f, 33f, 0xF0E0C8)
        k.windows(73.2f, 256f, 19.5f, 31.5f, 17, 1, 0x4A5562, 0f, 42, 0.78f)
        k.windows(73.2f, 256f, 2.5f, 15.5f, 17, 1, 0x4A5562, 0f, 30, 0.8f)
        for (j in 0..26) k.box(72f + j * 9.8f, 1f, 38.6f, pale, 0f, 36f)
        // El parterre: césped, el paseo de arena y los setos recortados.
        k.floor(0x6FA35A)
        k.poly(0xE2D3B4, 0f, 188f, 0f, 212f, 0f, 236f, -32f, 164f, -32f)
        k.poly(0x86B766, 0f, 96f, -5f, 178f, -5f, 150f, -24f, 40f, -24f)
        k.poly(0x86B766, 0f, 222f, -5f, 304f, -5f, 360f, -24f, 250f, -24f)
        for (hx in listOf(92f, 112f, 132f, 152f, 172f, 228f, 248f, 268f, 288f, 308f)) k.oval(hx, -2.5f, 6.4f, 4.4f, 0x3F7A46)
        for (hx in listOf(60f, 88f, 116f, 144f, 256f, 284f, 312f, 340f)) k.oval(hx, -17f, 8f, 5.4f, 0x4A8A4C)
        // Los árboles grandes de los lados, que enmarcan el palacio.
        k.tree(34f, 34f, 0x5E9A57, 0f, -8f); k.tree(k.left + 4f, 40f, 0x4F8A55, 0f, -10f)
        k.tree(366f, 38f, 0x8DB85A, 0f, -8f); k.tree(k.right - 4f, 44f, 0x6DA552, 0f, -10f)
    }

    /**
     * La playa de Toranda (Niembro), la de Posada, vista desde los prados: el mar hasta el
     * horizonte con sus islotes, la punta de roca y arbolado a la derecha, el cabo al fondo, la
     * media luna de arena y los prados con la casa delante. `tide` (0 bajamar, 1 pleamar) mueve la
     * orilla: en bajamar queda mucha arena; en pleamar el agua llega casi a los prados.
     */
    private fun posada(k: Pen, tide: Float? = null) {
        val wide = k.right - k.left
        // El mar, más claro hacia el horizonte.
        k.box(k.left, wide, 52f, 0x8CC3D6, 0.3f)
        k.box(k.left, wide, 40f, 0x5FA9C4, 0.16f)
        k.box(k.left, wide, 24f, 0x4697B6, 0.06f)
        for ((lx, ly, lw) in listOf(Triple(30f, 44f, 26f), Triple(150f, 34f, 34f), Triple(96f, 16f, 30f), Triple(214f, 46f, 20f), Triple(232f, 20f, 26f)))
            k.line(lx, ly, lx + lw, ly, 0.6f, 0xD4ECF3, 0.1f)
        // El cabo del fondo y los islotes.
        k.poly(0x8E9A86, 0.45f, 318f, 52f, 321f, 63f, 332f, 66f, 356f, 65f, 368f, 61f, 372f, 52f)
        k.poly(0x6F9A64, 0.45f, 321f, 63f, 332f, 66f, 356f, 65f, 368f, 61f, 356f, 62f, 334f, 62f)
        k.poly(0x67655E, 0.2f, 262f, 38f, 266f, 43f, 276f, 44.5f, 286f, 42f, 291f, 38f)
        k.poly(0x67655E, 0.2f, 298f, 38f, 302f, 41f, 308f, 38f)
        k.line(258f, 38f, 294f, 38f, 0.9f, 0xF2F8FA, 0.1f)
        k.poly(0x5A5852, 0.05f, 84f, 20f, 89f, 25.5f, 99f, 26.5f, 106f, 24f, 110f, 20f)
        k.line(80f, 20f, 114f, 20f, 1f, 0xF2F8FA)
        k.poly(0x5A5852, 0.05f, k.left, 17f, 8f, 21f, 14f, 17f)
        // La punta de la derecha: roca abajo, arbolado encima.
        k.poly(0x8A8578, 0f, 258f, 8f, 268f, 15f, 276f, 17f, 284f, 26f, 296f, 31f, 302f, 42f, 316f, 47f, k.right, 60f, k.right, 0f, 262f, 0f)
        k.poly(0x6E6A5F, 0f, 258f, 8f, 268f, 15f, 276f, 17f, 280f, 11f, 292f, 9f, 300f, 0f, 262f, 0f)
        k.poly(0x3E7A48, 0f, 292f, 28f, 302f, 43f, 318f, 50f, 338f, 57f, k.right, 68f, k.right, 22f, 330f, 20f, 308f, 22f)
        var tx = 304f; var n = 0
        while (tx < k.right + 8f) { k.oval(tx, 44f + (tx - 304f) * 0.22f + (n * 5).mod(4), 8f, 7f, if (n % 2 == 0) 0x2F6A44 else 0x4A8A4C); k.oval(tx + 5f, 30f + (n * 7).mod(6), 9f, 7f, if (n % 2 == 0) 0x4A8A4C else 0x3E7A48); tx += 11f; n++ }
        k.line(254f, 7f, 300f, 7f, 0.9f, 0xF2F8FA)
        // La arena, con la orilla mojada y la espuma.
        // La arena llega hasta donde la deja la bajamar; el agua la tapa encima hasta la orilla de ahora.
        val d = (0.5f - (tide ?: 0.5f)) * 14f
        k.poly(0xD9C49A, 0f, 36f, 5f, 90f, 14f, 170f, 17.5f, 250f, 14f, 300f, 6f, k.right, 2f, k.right, -8f, 36f, -8f)
        k.poly(0xEBDDB8, 0f, 60f, 1f, 110f, 4.5f, 180f, 6f, 250f, 4.5f, 300f, 1f, k.right, -1f, k.right, -8f, 60f, -8f)
        k.poly(0xC9B88E, 0f, 36f, 5f, 90f, 14f, 170f, 17.5f, 250f, 14f, 300f, 6f, 300f, 4f + d, 250f, 8f + d, 170f, 9.5f + d, 90f, 7f + d, 36f, 2f + d)
        k.poly(0x4697B6, 0.06f, 30f, 6f, 90f, 15f, 170f, 18.5f, 250f, 15f, 304f, 7f, 304f, minOf(6.5f, 4f + d), 250f, 8f + d + 3f, 170f, 9.5f + d + 3f, 90f, 7f + d + 3f, 30f, 2f + d + 2f)
        val foam = Path().apply { moveTo(32f, -(2f + d + 2f)); cubicTo(110f, -(11f + d + 3f), 220f, -(12f + d + 3f), 304f, -minOf(6.5f, 4f + d)) }
        k.p.shader = null; k.p.style = Paint.Style.STROKE; k.p.strokeWidth = 1.1f; k.p.color = k.tone(0xF6FBFC); k.c.drawPath(foam, k.p); k.p.style = Paint.Style.FILL
        // Los prados: el de la izquierda sube y tapa la orilla.
        k.floor(0x6FB055)
        k.poly(0x6FB055, 0f, k.left, 24f, 14f, 23f, 40f, 15f, 62f, 6f, 84f, 0f, k.left, 0f)
        k.poly(0x82C062, 0f, k.left, 24f, 14f, 23f, 40f, 15f, 30f, 12f, 8f, 17f, k.left, 16f)
        k.oval(22f, 19f, 5f, 3.4f, 0x2F6A44); k.oval(32f, 17.6f, 6f, 3.8f, 0x3E7A48)
        k.poly(0x5C9F4C, 0f, 90f, -3f, 250f, -1f, 270f, -6f, 110f, -9f)
        k.poly(0x82C062, 0f, k.left, -8f, 80f, -6f, 150f, -18f, 60f, -36f, k.left, -30f)
        k.poly(0x82C062, 0f, 200f, -12f, 330f, -14f, k.right, -24f, k.right, -36f, 240f, -36f)
        k.poly(0x8A6A48, 0f, 150f, -10f, 176f, -10f, 180f, -17f, 152f, -17f)
        for (j in 0 until 6) k.line(132f + j * 2.6f, -9f, 130f + j * 2.6f, -16f, 0.8f, 0x3E7A48)
        k.line(70f, -9f, 120f, -15f, 1f, 0x3E7A48); k.line(196f, -8f, 244f, -8.5f, 1f, 0x3E7A48)
        for (j in 0 until 5) k.oval(40f + j * 3.4f, -14f, 1.5f, 1.3f, 0xF4F4EE)
        k.poly(0xE2D3B4, 0f, 258f, -2f, 262f, -2f, 300f, -22f, 330f, -36f, 322f, -36f, 294f, -22f)
        // La casa y sus árboles.
        k.block(282f, 17f, -1f, 0xC9B79A, 0f, -10f)
        k.poly(0xA65E45, 0f, 280.6f, -1f, 284f, 3f, 297f, 3f, 300.4f, -1f)
        k.windows(283f, 15f, -8.6f, -2.4f, 4, 1, 0x4A5562, 0f, 60, 0.75f)
        k.tree(272f, 6.5f, 0x4A8A4C, 0f, -11f); k.tree(310f, 7.5f, 0x3E7A48, 0f, -12f); k.tree(323f, 6f, 0x5E9A57, 0f, -11f); k.tree(336f, 7f, 0x3E7A48, 0f, -10f)
    }
}
