package es.altamirano.tiempo.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.compose
import androidx.glance.appwidget.provideContent
import androidx.test.core.app.ApplicationProvider
import es.altamirano.tiempo.core.NetatmoSnapshot
import es.altamirano.tiempo.core.TempScale
import es.altamirano.tiempo.core.Tide
import es.altamirano.tiempo.data.WidgetBackground
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * Pinta los widgets a PNG para verlos sin móvil: Glance → RemoteViews → vista → mapa de bits.
 * Sólo corre si se pide: `./gradlew testDebugUnitTest --tests '*WidgetRender*' -Dwidgets.out=<carpeta>`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class WidgetRender {
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val out = System.getProperty("widgets.out").orEmpty()

    private class Preview(val body: @Composable (Context) -> Unit) : GlanceAppWidget() {
        override val sizeMode = SizeMode.Single
        override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { body(context) }
    }

    private fun render(name: String, w: Int, h: Int, body: @Composable (Context) -> Unit) {
        val rv = runBlocking { Preview(body).compose(ctx, size = DpSize(w.dp, h.dp)) }
        val d = ctx.resources.displayMetrics.density
        val pw = (w * d).toInt(); val ph = (h * d).toInt()
        val parent = FrameLayout(ctx)
        val v = rv.apply(ctx, parent)
        parent.addView(v, FrameLayout.LayoutParams(pw, ph))
        parent.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
        parent.layout(0, 0, pw, ph)
        // Un fondo de escritorio cualquiera, para ver bien las esquinas y la transparencia.
        val b = Bitmap.createBitmap(pw + 48, ph + 48, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.drawColor(0xFF5B6B7A.toInt())
        c.translate(24f, 24f)
        parent.draw(c)
        File(out).mkdirs()
        File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val snap = Snapshot(
        name = "Llanes", temp = 16, max = 17, min = 10, sky = "14", skyText = "Nuboso",
        hourly = listOf(HourPoint(12, 16, "14", 10), HourPoint(13, 17, "43", 40), HourPoint(14, 17, "43", 55), HourPoint(15, 16, "14", 20),
            HourPoint(16, 15, "12", 5), HourPoint(17, 14, "11", 0)),
        alertLevel = 1, alert = "Costeros", at = System.currentTimeMillis(), humidity = 78, windKmh = 14,
        daily = (0..4).map { i -> DayPoint(LocalDate.now().plusDays(i.toLong()).toString(), listOf(10, 9, 8, 11, 12)[i], listOf(17, 15, 14, 18, 19)[i],
            listOf("14", "43", "25", "12", "11")[i], listOf(20, 60, 90, 10, 0)[i]) },
        summary = listOf("Lluvia a las 14:00 (55 %)", "Rachas de 55 km/h"),
    )

    @Test fun weather() {
        assumeTrue(out.isNotEmpty())
        for ((n, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170), Triple("large", 360, 360))) {
            render("tiempo-$n", w, h) { WeatherWidget().Content(it, snap, WidgetBackground.GREEN, TempScale.DEFAULT) }
            render("tiempo-$n-temp", w, h) { WeatherWidget().Content(it, snap, WidgetBackground.TEMP, TempScale.DEFAULT) }
        }
        // El fondo «Cielo», de día y de noche, y con cada tiempo.
        for ((n, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170), Triple("large", 360, 360), Triple("alto", 360, 420)))
            render("cielo-$n", w, h) { WeatherWidget().Content(it, snap, WidgetBackground.SKY, TempScale.DEFAULT) }
        val night = snap.copy(sky = "13n", skyText = "Intervalos nubosos", alert = null, hourly = snap.hourly.map { it.copy(sky = (it.sky ?: "11").removeSuffix("n") + "n") })
        for ((n, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170), Triple("large", 360, 360)))
            render("cielo-$n-noche", w, h) { WeatherWidget().Content(it, night, WidgetBackground.SKY, TempScale.DEFAULT) }
        for ((code, text) in listOf("11" to "Despejado", "15" to "Muy nuboso", "26" to "Cubierto con lluvia", "36" to "Cubierto con nieve", "62" to "Tormenta", "81" to "Niebla"))
            render("cielo-medium-$code", 360, 170) { WeatherWidget().Content(it, snap.copy(sky = code, skyText = text, alert = null), WidgetBackground.SKY, TempScale.DEFAULT) }
        // El paisaje de cada sitio, en el widget ancho (el que usa Bruno) y en los demás tamaños.
        for (place in listOf("MADRID", "LA_GRANJA", "POSADA")) {
            val p = snap.copy(name = mapOf("MADRID" to "Madrid", "LA_GRANJA" to "La Granja", "POSADA" to "Posada de Llanes")[place]!!, scenery = place, alert = null)
            for ((code, text) in listOf("12" to "Poco nuboso", "11n" to "Despejado", "26" to "Cubierto con lluvia", "81" to "Niebla"))
                render("paisaje-$place-medium-$code", 360, 170) { WeatherWidget().Content(it, p.copy(sky = code, skyText = text, hourly = p.hourly.map { h -> h.copy(sky = if (code.endsWith("n")) "11n" else h.sky) }), WidgetBackground.SKY, TempScale.DEFAULT) }
            // La playa con la marea: bajamar, media y pleamar.
            if (place == "POSADA") for ((k, hours) in listOf("baja" to 0L, "media" to 3L, "alta" to 6L)) {
                val t0 = System.currentTimeMillis() / 1000 - hours * 3720
                val tides = (-2..3).map { i -> TidePoint(t0 + i * 22320L, if (i % 2 == 0) 0.9 else 4.1, i % 2 != 0) }
                render("marea-$k", 406, 218) { WeatherWidget().Content(it, p.copy(sky = "11", skyText = "Despejado", summary = listOf("Sin lluvia en las próximas 24 h"), hourly = p.hourly.map { h -> h.copy(prob = 0, sky = "11") }, tides = tides), WidgetBackground.SKY, TempScale.DEFAULT) }
            }
            render("real2-$place", 195, 218) { WeatherWidget().Content(it, p.copy(sky = "12", skyText = "Poco nuboso"), WidgetBackground.SKY, TempScale.DEFAULT) }
            // Al tamaño de verdad del 4×2 en el móvil de Bruno (406 × 218 dp), con y sin lluvia en las horas.
            render("real-$place", 406, 218) { WeatherWidget().Content(it, p.copy(sky = "12", skyText = "Poco nuboso"), WidgetBackground.SKY, TempScale.DEFAULT) }
            render("real-$place-seco", 406, 218) { WeatherWidget().Content(it, p.copy(sky = "11", skyText = "Despejado", summary = listOf("Sin lluvia en las próximas 24 h"), hourly = p.hourly.map { h -> h.copy(prob = 0, sky = "11") }), WidgetBackground.SKY, TempScale.DEFAULT) }
            for ((n, w, h) in listOf(Triple("small", 170, 170), Triple("large", 360, 360), Triple("alto", 360, 420)))
                render("paisaje-$place-$n", w, h) { WeatherWidget().Content(it, p.copy(sky = "12", skyText = "Poco nuboso"), WidgetBackground.SKY, TempScale.DEFAULT) }
        }
        render("tiempo-medium-50", 360, 170) {
            androidx.compose.runtime.CompositionLocalProvider(LocalWidgetOpacity provides 0.5f) { WeatherWidget().Content(it, snap, WidgetBackground.TEMP, TempScale.DEFAULT) }
        }
    }

    @Test fun icons() {
        assumeTrue(out.isNotEmpty())
        val codes = listOf("11", "11n", "12", "12n", "13", "14", "15", "16", "17", "23", "24", "26", "43", "43n", "51", "61", "33", "71", "81", "82")
        val size = 64; val d = ctx.resources.displayMetrics.density; val px = (size * d).toInt()
        val cols = 10; val rows = (codes.size + cols - 1) / cols + 1
        val b = Bitmap.createBitmap(cols * px, rows * px, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); c.drawColor(0xFF2BBE92.toInt())
        codes.forEachIndexed { i, code -> c.drawBitmap(WeatherIcons.sky(ctx, code, size), (i % cols) * px.toFloat(), (i / cols) * px.toFloat(), null) }
        val y = (rows - 1) * px.toFloat()
        (0 until 7).forEach { i -> c.drawBitmap(WeatherIcons.moon(ctx, i / 8.0 + 0.0625, size), i * px.toFloat(), y, null) }
        listOf("drop", "wind", "home").forEachIndexed { i, k -> c.drawBitmap(WeatherIcons.glyph(ctx, k, -1, size / 2), (7 * px + i * px / 2).toFloat(), y, null) }
        listOf("rise", "set").forEachIndexed { i, k -> c.drawBitmap(WeatherIcons.glyph(ctx, k, -1, size / 2), (7 * px + i * px / 2).toFloat(), y + px / 2, null) }
        File(out).mkdirs(); File(out, "iconos.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun others() {
        assumeTrue(out.isNotEmpty())
        val n = NetatmoSnapshot("Casa", temperature = 15.2, humidity = 81.0, pressure = 1016.0, at = System.currentTimeMillis(),
            tempMinOut = 9.8, tempMaxOut = 17.1, rainToday = 2.4, tempIn = 21.4, humidityIn = 55.0, co2 = 820.0, noise = 38.0)
        // El pequeño (2×2) no está medido en el móvil: por la rejilla saldría a unos 195 × 218 dp.
        render("real2-netatmo", 195, 218) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT) }
        // Con el fondo de La Granja, de día y de noche, y los de Sol·Luna con el paisaje de su sitio.
        for ((k, sky) in listOf("dia" to "12", "noche" to "11n", "lluvia" to "26")) {
            render("fondo-netatmo-$k", 406, 218) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT, sky) }
            render("fondo2-netatmo-$k", 195, 218) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT, sky) }
        }
        render("fondo-netatmo-grande", 406, 450) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT, "12") }
        for ((place, name) in listOf(es.altamirano.tiempo.core.Scenery.MADRID to "Madrid", es.altamirano.tiempo.core.Scenery.LA_GRANJA to "La Granja", es.altamirano.tiempo.core.Scenery.POSADA to "Posada de Llanes"))
            for ((k, sky) in listOf("dia" to "12", "noche" to "11n")) for ((sz, w) in listOf("" to 406, "2" to 195))
                render("fondo$sz-sol-$place-$k", w, 218) { SunMoonWidget().Content(it, name, "08:12", "18:02", "14:40", "01:15", 0.22, 0.62, "Creciente iluminante",
                    es.altamirano.tiempo.core.MoonPhase.FIRST_QUARTER, "8 nov · 14:30", "9 h 50 min", place, sky) }
        render("real-netatmo", 406, 218) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT) }
        for ((s, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170), Triple("large", 360, 360)))
            render("netatmo-$s", w, h) { NetatmoWidget().Content(it, n, false, TempScale.DEFAULT) }
        val zone = ZoneId.of("Europe/Madrid")
        val base = LocalDate.now(zone).atStartOfDay(zone).toInstant()
        val tides = (-2..8).map { i -> Tide(base.plusSeconds(i * 22350L + 3 * 3600), if (i % 2 == 0) 4.1 else 0.9, i % 2 == 0) }
        for ((s, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170)))
            render("sol-$s", w, h) { SunMoonWidget().Content(it, "Llanes", "08:12", "18:02", "14:40", "01:15", 0.22, 0.62, "Creciente iluminante",
                es.altamirano.tiempo.core.MoonPhase.FIRST_QUARTER, "8 nov · 14:30", "9 h 50 min") }
        render("real-sol", 406, 218) { SunMoonWidget().Content(it, "Llanes", "08:12", "18:02", "14:40", "01:15", 0.22, 0.62, "Creciente iluminante",
            es.altamirano.tiempo.core.MoonPhase.FIRST_QUARTER, "8 nov · 14:30", "9 h 50 min") }
        render("real2-sol", 195, 218) { SunMoonWidget().Content(it, "Llanes", "08:12", "18:02", "14:40", "01:15", 0.22, 0.62, "Creciente iluminante",
            es.altamirano.tiempo.core.MoonPhase.FIRST_QUARTER, "8 nov · 14:30", "9 h 50 min") }
        render("real2-mareas", 195, 218) { TidesWidget().Content(it, "Llanes", tides, zone, base.plusSeconds(8 * 3600), base.plusSeconds(18 * 3600)) }
        render("real-mareas-alta", 406, 218) { TidesWidget().Content(it, "Llanes", tides, zone, base.plusSeconds(8 * 3600 - 86400 * 2), base.plusSeconds(18 * 3600 + 86400)) }
        render("real-mareas", 406, 218) { TidesWidget().Content(it, "Llanes", tides, zone, base.plusSeconds(8 * 3600), base.plusSeconds(18 * 3600)) }
        // Marea baja de día (arena), alta de día (agua arriba) y de noche.
        render("mareas-alta", 170, 170) { TidesWidget().Content(it, "Llanes", tides, zone, base.plusSeconds(8 * 3600 - 86400 * 2), base.plusSeconds(18 * 3600 + 86400)) }
        for ((s, w, h) in listOf(Triple("small", 170, 170), Triple("medium", 360, 170)))
            render("mareas-$s", w, h) { TidesWidget().Content(it, "Llanes", tides, zone, base.plusSeconds(8 * 3600), base.plusSeconds(18 * 3600)) }
    }
}
