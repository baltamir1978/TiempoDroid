package es.altamirano.tiempo.ui

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.dp
import es.altamirano.tiempo.core.DailyDay
import es.altamirano.tiempo.core.DailyPred
import es.altamirano.tiempo.core.DailyRoot
import es.altamirano.tiempo.core.HourEntry
import es.altamirano.tiempo.core.HourlyDay
import es.altamirano.tiempo.core.HourlyPred
import es.altamirano.tiempo.core.HourlyRoot
import es.altamirano.tiempo.core.MinMax
import es.altamirano.tiempo.core.ObsRecord
import es.altamirano.tiempo.core.PeriodValue
import es.altamirano.tiempo.core.nextHours
import es.altamirano.tiempo.data.CityWeather
import es.altamirano.tiempo.data.SavedLocation
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.sin

/** Pinta la tarjeta del cielo y la página entera a PNG, como `WidgetRender` con los widgets. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ScreenRender {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()
    protected val out = System.getProperty("widgets.out").orEmpty()
    protected val loc = SavedLocation(code = "40194", name = "Segovia", lat = 40.95, lon = -4.12)

    /** Un tiempo inventado: el cielo `code` ahora, y agua (o lo que toque) dentro de unas horas. */
    protected fun weather(code: String, text: String, later: String, base: Double, now: LocalDateTime): CityWeather {
        val days = (0..6).map { now.toLocalDate().plusDays(it.toLong()) }
        val hourly = days.take(3).mapIndexed { di, d ->
            val hs = 0..23
            HourlyDay("${d}T00:00:00", hs.map { h -> PeriodValue("%02d".format(h), (base + 5 * sin((h - 9) / 24.0 * 2 * Math.PI)).toInt().toString()) },
                hs.map { h -> val far = di * 24 + h - now.hour; PeriodValue("%02d".format(h), if (far in 5..14) later else code, text) },
                listOf("0208", "0814", "1420", "2002").mapIndexed { i, p -> PeriodValue(p, listOf(0, 10, 45, 80)[(i + di) % 4].toString()) })
        }
        val daily = days.mapIndexed { i, d ->
            DailyDay(d.toString(), MinMax(base + 6 - i % 4, base - 5 + i % 3), estadoCielo = listOf(PeriodValue("00-24", listOf("12", "14", later, "11", "24", "43", "15")[i], "")),
                probPrecipitacion = listOf(PeriodValue("00-24", listOf("5", "20", "90", "0", "70", "40", "15")[i])), rachaMax = listOf(PeriodValue("00-24", "55")), uvMax = 1 + i % 3)
        }
        return CityWeather(daily = DailyRoot(prediccion = DailyPred(daily)), hourly = HourlyRoot(prediccion = HourlyPred(hourly)),
            obs = listOf(ObsRecord(fint = java.time.LocalDateTime.now(java.time.ZoneOffset.UTC).toString().take(19), ta = base, hr = 72.0, vv = 3.2, vmax = 7.4)), source = "Open-Meteo")
    }

    protected fun shoot(name: String, body: @androidx.compose.runtime.Composable () -> Unit) {
        rule.setContent { TiempoTheme { androidx.compose.material3.Surface { body() } } }
        rule.waitForIdle()
        // captureToImage se cuelga en Robolectric: se pinta la vista a mano.
        val v = rule.activity.window.decorView.findViewById<android.view.ViewGroup>(android.R.id.content).getChildAt(0)
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(android.graphics.Canvas(b))
        File(out).mkdirs(); File(out, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

}

@Config(sdk = [34], application = android.app.Application::class, qualifiers = "w411dp-h891dp-xxhdpi")
class ChartRender : ScreenRender() {
    private fun card(name: String, code: String, text: String, later: String, base: Double, hour: Int, at: SavedLocation = loc) {
        assumeTrue(out.isNotEmpty())
        val now = LocalDate.now().atTime(hour, 10)
        val w = weather(code, text, later, base, now)
        shoot(name) { Column(Modifier.width(411.dp).padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { SkyCard(at, w, w.hourly.nextHours(now), now) } }
    }

    private val madrid = SavedLocation("28079", "Madrid", "Madrid", 40.4168, -3.7038)
    private val granja = SavedLocation("40181", "La Granja", "Segovia", 40.9000, -4.0167)
    private val posada = SavedLocation("33036", "Posada de Llanes", "Asturias", 43.4214, -4.7546)
    @Test fun madridDay() = card("paisaje-app-madrid", "12", "Poco nuboso", "24", 14.0, 12, madrid)
    @Test fun madridNight() = card("paisaje-app-madrid-noche", "11n", "Despejado", "12", 6.0, 23, madrid)
    @Test fun granjaDay() = card("paisaje-app-granja", "11", "Despejado", "24", 9.0, 12, granja)
    @Test fun granjaSnow() = card("paisaje-app-granja-nieve", "35", "Muy nuboso con nieve", "34", 0.0, 11, granja)
    @Test fun posadaDay() = card("paisaje-app-posada", "13", "Intervalos nubosos", "24", 15.0, 13, posada)
    @Test fun posadaRain() = card("paisaje-app-posada-lluvia", "25", "Muy nuboso con lluvia", "44", 12.0, 16, posada)

    @Test fun clearDay() = card("app-despejado", "11", "Despejado", "24", 14.0, 12)
    @Test fun clearNight() = card("app-noche", "11n", "Despejado", "81", 3.0, 22)
    @Test fun rain() = card("app-lluvia", "25", "Muy nuboso con lluvia", "44", 9.0, 16)
    @Test fun snow() = card("app-nieve", "35", "Muy nuboso con nieve", "34", 0.0, 11)
    @Test fun storm() = card("app-tormenta", "63", "Muy nuboso con tormenta", "24", 22.0, 17)
    @Test fun fog() = card("app-niebla", "81", "Niebla", "12", 6.0, 10)
    @Test fun cloudy() = card("app-nubes", "13", "Intervalos nubosos", "36", 11.0, 13)
}

@Config(sdk = [34], application = es.altamirano.tiempo.RenderApp::class, qualifiers = "w411dp-h1750dp-xhdpi")
class PageRender : ScreenRender() {
    @Test fun page() {
        assumeTrue(out.isNotEmpty())
        val w = weather("13", "Intervalos nubosos", "24", 11.0, LocalDateTime.now(loc.zone))
        shoot("app-pagina") { CityPage(loc, w) }
    }
}

@Config(sdk = [34], application = es.altamirano.tiempo.RenderApp::class, qualifiers = "w411dp-h1750dp-night-xhdpi")
class PageNightRender : ScreenRender() {
    @Test fun page() {
        assumeTrue(out.isNotEmpty())
        val w = weather("13", "Intervalos nubosos", "24", 11.0, LocalDateTime.now(loc.zone))
        shoot("app-pagina-oscura") { CityPage(loc, w) }
    }
}
