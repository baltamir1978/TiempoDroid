package es.altamirano.tiempo.core

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * El cielo que se pinta detrás del tiempo (0.5.0): la app y los widgets comparten colores, noche y
 * resumen con la tarjeta del tiempo del panel de Home Assistant, de donde viene el diseño.
 */
enum class SkyScene { CLEAR, CLOUDS, GREY, RAIN, SNOW, FOG, STORM }

fun sceneOf(code: String?): SkyScene = when (skyOf(code)) {
    Sky.CLEAR, Sky.CLEAR_NIGHT -> SkyScene.CLEAR
    Sky.PARTLY, Sky.PARTLY_NIGHT, Sky.HIGH_CLOUDS, Sky.UNKNOWN -> SkyScene.CLOUDS
    Sky.CLOUDY -> SkyScene.GREY
    Sky.RAIN, Sky.SHOWER -> SkyScene.RAIN
    Sky.SNOW, Sky.LIGHT_SNOW -> SkyScene.SNOW
    Sky.FOG, Sky.MIST -> SkyScene.FOG
    Sky.THUNDER, Sky.THUNDER_RAIN -> SkyScene.STORM
}

/**
 * Los sitios que tienen su paisaje dibujado al pie del cielo (0.6.0; lo pinta `Skyline`). Cada uno
 * vale para lo que cae a `km` de su centro: los barrios de Madrid, Valsaín, Niembro o Llanes.
 */
enum class Scenery(val lat: Double, val lon: Double, val km: Double, val coast: Boolean = false) {
    MADRID(40.4168, -3.7038, 12.0), LA_GRANJA(40.9010, -4.0045, 4.0), POSADA(43.4300, -4.8000, 9.0, coast = true)
}

/**
 * Por dónde va la marea, de 0 (la bajamar más baja de las que hay) a 1 (la pleamar más alta): con
 * ella el paisaje de la costa enseña más arena o más agua. Sin dos mareas que rodeen el momento, nada.
 */
fun tideFraction(tides: List<Tide>, at: Instant): Float? {
    val t = tides.sortedBy { it.at }
    if (t.size < 2 || at.isBefore(t.first().at) || at.isAfter(t.last().at)) return null
    val lo = t.minOf { it.height }; val hi = t.maxOf { it.height }
    return ((TideCurve(t).height(at) - lo) / maxOf(0.01, hi - lo)).toFloat().coerceIn(0f, 1f)
}

fun sceneryOf(lat: Double, lon: Double): Scenery? = Scenery.entries.firstOrNull { Places.distanceKm(lat, lon, it.lat, it.lon) <= it.km }

/** Arriba y abajo del degradado (RGB). La tinta es siempre blanca: los de día no pueden ser muy claros. */
fun skyGradient(scene: SkyScene, night: Boolean): Pair<Int, Int> = if (night) when (scene) {
    SkyScene.CLEAR -> 0x0D1B3D to 0x2C4A80
    SkyScene.CLOUDS -> 0x16233F to 0x3D5276
    SkyScene.GREY -> 0x202A3A to 0x475468
    SkyScene.RAIN -> 0x1A2433 to 0x3C4C5F
    SkyScene.SNOW -> 0x2A3850 to 0x5D7088
    SkyScene.FOG -> 0x2B3440 to 0x5A6570
    SkyScene.STORM -> 0x161A29 to 0x3A3F57
} else when (scene) {
    SkyScene.CLEAR -> 0x1F6FD0 to 0x4F9FE3
    SkyScene.CLOUDS -> 0x3F78B0 to 0x7BA6CB
    SkyScene.GREY -> 0x5A6D7F to 0x8898A6
    SkyScene.RAIN -> 0x3E5468 to 0x6E8597
    SkyScene.SNOW -> 0x62809C to 0x94ABBF
    SkyScene.FOG -> 0x6D7B88 to 0x98A4AD
    SkyScene.STORM -> 0x363F56 to 0x666E84
}

/** ¿Es de noche allí a esa hora? Con el orto y el ocaso del sitio, no con la «n» de AEMET (que no siempre viene). */
fun isNight(at: LocalDateTime, lat: Double, lon: Double, zone: ZoneId): Boolean {
    val s = SunMoon.sun(at.toLocalDate(), lat, lon, zone)
    val t = at.atZone(zone).toInstant()
    if (s.sunrise == null || s.sunset == null) return at.hour < 7 || at.hour >= 21
    return t.isBefore(s.sunrise) || !t.isBefore(s.sunset)
}

/** El código de cielo con su «n» de noche puesta o quitada. */
fun nightCode(code: String?, night: Boolean): String? = code?.removeSuffix("n")?.let { if (night) "${it}n" else it }

/** El próximo orto u ocaso: (es orto, instante). */
fun nextSunEvent(now: Instant, lat: Double, lon: Double, zone: ZoneId): Pair<Boolean, Instant>? {
    val today = now.atZone(zone).toLocalDate()
    return (0L..1L).flatMap { d ->
        val s = SunMoon.sun(today.plusDays(d), lat, lon, zone)
        listOfNotNull(s.sunrise?.let { true to it }, s.sunset?.let { false to it })
    }.filter { it.second.isAfter(now) }.minByOrNull { it.second }
}

private fun wet(h: HourEntry): Boolean = (h.prob ?: 0) >= 40 || (sceneOf(h.sky) in listOf(SkyScene.RAIN, SkyScene.SNOW, SkyScene.STORM) && (h.prob ?: 100) >= 20)
private fun at(hour: Int) = "%d:00".format(hour)

/** La racha más fuerte de lo que queda de hoy, en km/h (AEMET la da por tramos: «12-18»). */
fun gustAhead(today: DailyDay?, hour: Int): Int? = today?.rachaMax?.filter { p ->
    val end = p.periodo?.substringAfter('-', "")?.toIntOrNull() ?: 24
    end > hour
}?.mapNotNull { it.value?.toDoubleOrNull()?.roundToInt() }?.maxOrNull()

/**
 * Las próximas 24 horas en una frase, por trozos: agua o nieve, helada y viento. Cada trozo es una
 * clave de `I18n` (en español); se traducen y se unen al pintar con [joinSummary].
 */
fun skySummary(hours: List<HourEntry>, today: DailyDay? = null): List<String> {
    val hs = hours.take(25)
    if (hs.size < 3) return emptyList()
    val day0 = hs.first().date
    // Las 0:00 de esta noche aún son «hoy»: «hasta mañana a las 0:00» suena raro.
    fun tonight(h: HourEntry) = h.date == day0 || (h.date == day0.plusDays(1) && h.hour == 0)
    val out = mutableListOf<String>()
    val i = hs.indexOfFirst(::wet)
    if (i < 0) out += "Sin lluvia en las próximas 24 h" else {
        val what = if (sceneOf(hs[i].sky) == SkyScene.SNOW) "Nieve" else "Lluvia"
        if (i == 0) {
            val end = hs.firstOrNull { !wet(it) }
            out += when { end == null -> "$what las próximas 24 h"; tonight(end) -> "$what hasta las ${at(end.hour)}"; else -> "$what hasta mañana a las ${at(end.hour)}" }
        } else {
            val h = hs[i]
            val prob = h.prob?.takeIf { it > 0 }
            val base = if (tonight(h)) "$what a las ${at(h.hour)}" else "$what mañana a las ${at(h.hour)}"
            out += if (prob != null) "$base ($prob %)" else base
        }
    }
    val cold = hs.minBy { it.temp }
    if (cold.temp <= 0) out += if (tonight(cold)) "Helada de ${cold.temp.roundToInt()}° a las ${at(cold.hour)}" else "Helada de ${cold.temp.roundToInt()}° mañana a las ${at(cold.hour)}"
    gustAhead(today, hs.first().hour)?.takeIf { it >= 50 }?.let { out += "Rachas de $it km/h" }
    return out
}

/** «a las 1:00» suena mal: en singular en español, gallego y catalán. */
private fun oneOClock(s: String) = s.replace(Regex("\\b(a|hasta|ata|fins a) (las|as|les) 1:00")) { "${it.groupValues[1]} ${if (it.groupValues[2] == "as") "a" else "la"} 1:00" }
    .replace("ás 1:00", "á 1:00")

/** Los trozos traducidos y unidos: «Lluvia a las 17:00 (60 %) · Rachas de 55 km/h». */
fun joinSummary(parts: List<String>): String = parts.joinToString(" · ") { oneOClock(tr(it)) }
