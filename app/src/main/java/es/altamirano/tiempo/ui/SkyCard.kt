package es.altamirano.tiempo.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import es.altamirano.tiempo.core.DailyDay
import es.altamirano.tiempo.core.HourEntry
import es.altamirano.tiempo.core.SunMoon
import es.altamirano.tiempo.core.freshObsTemp
import es.altamirano.tiempo.core.isNight
import es.altamirano.tiempo.core.joinSummary
import es.altamirano.tiempo.core.latest
import es.altamirano.tiempo.core.latestTemp
import es.altamirano.tiempo.core.nextSunEvent
import es.altamirano.tiempo.core.nightCode
import es.altamirano.tiempo.core.pickPeriod
import es.altamirano.tiempo.core.sceneOf
import es.altamirano.tiempo.core.sceneryOf
import es.altamirano.tiempo.core.skyGradient
import es.altamirano.tiempo.core.skyNow
import es.altamirano.tiempo.core.skySummary
import es.altamirano.tiempo.core.tr
import es.altamirano.tiempo.core.upcomingDays
import es.altamirano.tiempo.data.CityWeather
import es.altamirano.tiempo.data.SavedLocation
import es.altamirano.tiempo.widget.Skyline
import es.altamirano.tiempo.widget.WeatherIcons
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle as DateStyle
import java.util.Locale
import kotlin.math.roundToInt

private val Curve = Color(0xFFF29A2E)
internal val RainBlue = Color(0xFF3A8FD6)
private val HOUR_W = 52.dp
private val SCENERY_H = 126.dp

private fun DrawScope.paintIcon(code: String?, phase: Double, t: Float, onSky: Boolean = false) = drawIntoCanvas { c ->
    c.save(); c.scale(size.width / 100f, size.height / 100f)
    WeatherIcons.paintSky(c.nativeCanvas, code, phase, t, onSky)
    c.restore()
}

/** El icono de un cielo, quieto. `code` con «n» si es de noche; `phase`, la luna de esa noche. */
@Composable
fun SkyIcon(code: String?, size: Dp, phase: Double = 0.5, label: String? = null) {
    val desc = label?.let(::tr)
    Canvas(Modifier.size(size).then(if (desc != null) Modifier.semantics { contentDescription = desc } else Modifier)) { paintIcon(code, phase, -1f) }
}

/** El mismo, en movimiento: gira el sol, caen las gotas, pasa la niebla. Respeta «quitar animaciones» de Android. */
@Composable
private fun LiveSkyIcon(code: String?, size: Dp, phase: Double) {
    val t: State<Float> = rememberInfiniteTransition(label = "cielo").animateFloat(0f, 120f, infiniteRepeatable(tween(120_000, easing = LinearEasing)), label = "t")
    // Se lee al pintar: sólo se repinta el icono, no la tarjeta.
    Canvas(Modifier.size(size)) { paintIcon(code, phase, t.value, onSky = true) }
}

/**
 * La tarjeta del cielo (0.5.0): el tiempo de ahora sobre el color del cielo que hace, el resumen
 * en una frase y las próximas 48 horas en una tira. La temperatura es la de la estación si es de
 * hace 2 h o menos; si no, la de esta hora.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkyCard(loc: SavedLocation, w: CityWeather, hours: List<HourEntry>, now: LocalDateTime) {
    val today = w.daily.upcomingDays(now.toLocalDate()).firstOrNull()
    val fresh = freshObsTemp(w.obs.latestTemp())
    val current = fresh ?: hours.firstOrNull()?.temp ?: w.obs.latestTemp()?.ta
    val sky = w.hourly.skyNow(now.hour) ?: today?.estadoCielo?.let { pickPeriod(it) }
    val night = isNight(now, loc.lat, loc.lon, loc.zone)
    val instant = now.atZone(loc.zone).toInstant()
    val phase = SunMoon.phaseFraction(instant)
    val (top, bottom) = skyGradient(sceneOf(sky?.value), night)
    val shade = TextStyle(shadow = Shadow(Color(0x66000000), Offset(0f, 2f), 6f))
    val soft = Color.White.copy(alpha = 0.94f)
    Column(Modifier.fillMaxWidth().shadow(8.dp, RoundedCornerShape(24.dp), spotColor = Color(0xFF000000 or bottom.toLong()).copy(alpha = 0.35f))
        .clip(RoundedCornerShape(24.dp)).background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(Modifier.fillMaxWidth().background(Brush.linearGradient(listOf(Color(0xFF000000 or top.toLong()), Color(0xFF000000 or bottom.toLong()))))) {
            // El paisaje del sitio, si lo tiene, al pie del cielo y con su luz.
            val place = remember(loc.lat, loc.lon) { sceneryOf(loc.lat, loc.lon) }
            val scene = sceneOf(sky?.value)
            // En la costa, la marea de ahora en el puerto más cercano mueve la orilla.
            val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as? es.altamirano.tiempo.TiempoApp
            val tide by androidx.compose.runtime.produceState<Float?>(null, place, loc.lat, loc.lon) {
                if (place?.coast == true && app != null) value = runCatching {
                    val port = es.altamirano.tiempo.core.portsByDistance(loc.lat, loc.lon).first().first
                    es.altamirano.tiempo.core.tideFraction(app.tides.days(port, java.time.LocalDate.now(app.tides.zone(port)).minusDays(1), 3).flatMap { it.second }, java.time.Instant.now())
                }.getOrNull()
            }
            if (place != null) Canvas(Modifier.matchParentSize()) {
                val band = SCENERY_H.toPx().coerceAtMost(size.height * 0.62f)
                drawIntoCanvas { c -> c.save(); c.translate(0f, size.height - band); Skyline.paint(c.nativeCanvas, size.width, band, place, scene, night, bottom, tide = tide); c.restore() }
            }
            Box(Modifier.align(Alignment.TopEnd).padding(top = 6.dp, end = 10.dp)) { LiveSkyIcon(nightCode(sky?.value, night), 122.dp, phase) }
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = if (place != null) 94.dp else 16.dp)) {
                Text(current?.let { "${it.roundToInt()}°" } ?: today?.temperatura?.maxima?.let { "${it.roundToInt()}°" } ?: "—",
                    fontSize = 68.sp, lineHeight = 72.sp, fontWeight = FontWeight.Light, color = Color.White, style = shade)
                Text(sky?.descripcion?.takeIf { it.isNotBlank() } ?: "—", Modifier.padding(end = 110.dp), fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Color.White, style = shade)
                val range = listOfNotNull(today?.temperatura?.maxima?.let { tr("Máx. ${it.roundToInt()}°") }, today?.temperatura?.minima?.let { tr("mín. ${it.roundToInt()}°") }).joinToString(" · ")
                if (range.isNotEmpty()) Text(range, fontSize = 14.sp, color = soft, style = shade)
                Spacer(Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    w.obs.latest { it.hr }?.let { Stat("drop", "${it.roundToInt()} %", "Humedad") }
                    w.obs.latest { it.vv }?.let { v ->
                        val gust = w.obs.latest { it.vmax }?.let { (it * 3.6).roundToInt() } ?: 0
                        val kmh = (v * 3.6).roundToInt()
                        Stat("wind", "$kmh km/h" + if (gust > kmh) " (${tr("racha $gust")})" else "", "Viento")
                    }
                    w.obs.latest { it.prec }?.takeIf { it > 0 }?.let { Stat("drop", String.format(Locale.getDefault(), "%.1f L/m²", it), "Lluvia 1h") }
                    nextSunEvent(instant, loc.lat, loc.lon, loc.zone)?.let { (rise, at) ->
                        Stat(if (rise) "rise" else "set", at.atZone(loc.zone).format(DateTimeFormatter.ofPattern("H:mm")), if (rise) "Orto" else "Ocaso")
                    }
                }
            }
        }
        val summary = joinSummary(skySummary(hours, today))
        if (summary.isNotEmpty()) Text(summary, Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (hours.size > 2) {
            // La primera columna es «ahora»: que diga lo mismo que la cabecera, no la previsión de la hora.
            val strip = listOf(hours.first().copy(temp = current ?: hours.first().temp, sky = sky?.value ?: hours.first().sky)) + hours.drop(1)
            HourStrip(strip, loc)
        }
    }
}

/** Un dato de la cabecera: icono de una tinta y valor. */
@Composable
private fun Stat(kind: String, value: String, label: String) {
    val desc = "${tr(label)} $value"
    Row(Modifier.semantics(mergeDescendants = true) { contentDescription = desc }, verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(15.dp)) {
            drawIntoCanvas { c -> c.save(); c.scale(size.width / 100f, size.height / 100f); WeatherIcons.paintGlyph(c.nativeCanvas, kind, 0xF2FFFFFF.toInt()); c.restore() }
        }
        Text(" $value", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White, style = TextStyle(shadow = Shadow(Color(0x66000000), Offset(0f, 2f), 6f)))
    }
}

/**
 * Las próximas horas en una tira que se desliza: hora, icono, la curva con su temperatura y la
 * lluvia en barras, todo en la misma columna (antes eran dos tarjetas que repetían las horas).
 */
@Composable
internal fun HourStrip(hours: List<HourEntry>, loc: SavedLocation) {
    val temps = hours.map { it.temp }
    val lo = temps.min(); val span = maxOf(temps.max() - lo, 1.0)
    val rainy = hours.any { (it.prob ?: 0) >= 10 }
    val measurer = rememberTextMeasurer()
    val label = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
    val nights = remember(hours, loc) { hours.map { isNight(it.date.atTime(it.hour, 0), loc.lat, loc.lon, loc.zone) } }
    val locale = es.altamirano.tiempo.core.I18n.locale()
    val line = MaterialTheme.colorScheme.outlineVariant
    Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp).horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
        Row {
            hours.forEachIndexed { i, h ->
                val newDay = i > 0 && h.hour == 0
                Column(Modifier.width(HOUR_W), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (i == 0) "Ahora" else if (newDay) h.date.dayOfWeek.getDisplayName(DateStyle.SHORT, locale).trimEnd('.').replaceFirstChar { it.uppercase() } else "${h.hour} h",
                        fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (newDay) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                    SkyIcon(nightCode(h.sky, nights[i]), 38.dp, if (nights[i]) SunMoon.phaseFraction(h.date.atTime(h.hour, 0).atZone(loc.zone).toInstant()) else 0.5, h.skyText)
                }
            }
        }
        Canvas(Modifier.width(HOUR_W * hours.size).height(74.dp)) {
            val step = HOUR_W.toPx()
            val y0 = 26.dp.toPx(); val y1 = size.height - 16.dp.toPx()
            val pts = hours.indices.map { Offset(step * (it + 0.5f), (y1 - (temps[it] - lo) / span * (y1 - y0)).toFloat()) }
            hours.forEachIndexed { i, h -> if (i > 0 && h.hour == 0) drawLine(line, Offset(step * i, 0f), Offset(step * i, size.height), 1.dp.toPx()) }
            val curve = Path().apply {
                moveTo(pts[0].x, pts[0].y)
                for (i in 1 until pts.size) { val mx = (pts[i - 1].x + pts[i].x) / 2; cubicTo(mx, pts[i - 1].y, mx, pts[i].y, pts[i].x, pts[i].y) }
            }
            val area = Path().apply { addPath(curve); lineTo(pts.last().x, size.height); lineTo(pts.first().x, size.height); close() }
            drawPath(area, Brush.verticalGradient(listOf(Curve.copy(alpha = 0.32f), Curve.copy(alpha = 0f)), startY = y0, endY = size.height))
            drawPath(curve, Curve, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
            pts.forEachIndexed { i, p ->
                drawCircle(Curve, if (i == 0) 4.5.dp.toPx() else 2.5.dp.toPx(), p)
                val lay = measurer.measure("${temps[i].roundToInt()}°", label)
                drawText(lay, topLeft = Offset(p.x - lay.size.width / 2f, p.y - lay.size.height - 5.dp.toPx()))
            }
        }
        if (rainy) Row(Modifier.height(36.dp), verticalAlignment = Alignment.Bottom) {
            hours.forEach { h ->
                val p = h.prob ?: 0
                Column(Modifier.width(HOUR_W), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (p >= 10) {
                        Box(Modifier.size(18.dp, (3 + p * 0.16f).dp).clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)).background(RainBlue.copy(alpha = 0.45f + p * 0.0055f)))
                        Text("$p %", fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.SemiBold, color = RainBlue)
                    }
                }
            }
        }
    }
}

/** El color de una temperatura en las barras de los días: del azul de la helada al rojo del calor. */
internal fun warmth(t: Double): Color = when {
    t <= 0 -> Color(0xFF5AA9E6); t <= 8 -> Color(0xFF6FC3C9); t <= 15 -> Color(0xFF9CCF7A); t <= 22 -> Color(0xFFF3C64B); t <= 29 -> Color(0xFFF29A2E); else -> Color(0xFFE5533D)
}

/** La barra de un día en la escala de la semana, de la mínima a la máxima. */
@Composable
internal fun WeekBar(min: Double, max: Double, weekMin: Double, weekMax: Double, modifier: Modifier) {
    val track = MaterialTheme.colorScheme.surfaceVariant
    Canvas(modifier.height(6.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, cornerRadius = r)
        val span = maxOf(weekMax - weekMin, 1.0)
        val x0 = ((min - weekMin) / span * size.width).toFloat().coerceIn(0f, size.width - size.height)
        val x1 = ((max - weekMin) / span * size.width).toFloat().coerceIn(x0 + size.height, size.width)
        drawRoundRect(Brush.horizontalGradient(listOf(warmth(min), warmth(max)), startX = x0, endX = x1), Offset(x0, 0f), Size(x1 - x0, size.height), r)
    }
}
