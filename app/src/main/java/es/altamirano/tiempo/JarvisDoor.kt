package es.altamirano.tiempo

import es.altamirano.common.jarvis.JarvisLink
import es.altamirano.tiempo.core.Embalses
import es.altamirano.tiempo.core.IHM_STATIONS
import es.altamirano.tiempo.core.PeriodValue
import es.altamirano.tiempo.core.SunMoon
import es.altamirano.tiempo.core.latest
import es.altamirano.tiempo.core.latestTemp
import es.altamirano.tiempo.core.maxOfDay
import es.altamirano.tiempo.core.nextHours
import es.altamirano.tiempo.core.pickPeriod
import es.altamirano.tiempo.core.skySummary
import es.altamirano.tiempo.core.portsByDistance
import es.altamirano.tiempo.core.upcomingDays
import es.altamirano.tiempo.core.windDirection
import es.altamirano.tiempo.data.SavedLocation
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Lo que Jarvis (el asistente) puede preguntarle a la app: el tiempo de las ubicaciones guardadas o de
 * cualquier pueblo, avisos, aire, sol y luna, mareas, embalses y la estación Netatmo. Son los mismos
 * datos que enseña la app (misma caché y mismas fuentes), así que lo que diga Jarvis coincide con lo
 * que ve Bruno. Ver `JarvisLink` en droid-common: sólo contesta a la app de Jarvis, comprobando su firma.
 */
class JarvisDoor : JarvisLink() {
    override val app = "Tiempo"
    override val about = "El tiempo de Bruno (AEMET, IPMA, Open-Meteo): previsión y observación de sus sitios o de cualquier pueblo de España, avisos, aire y polen, sol y luna, mareas, embalses y su estación Netatmo."

    override val orders = listOf(
        Order("ubicaciones", "Los sitios que Bruno tiene guardados en la app (y dónde está ahora, si la app lo sabe)."),
        Order(
            "tiempo", "El tiempo de un sitio: lo que marca ahora la estación más cercana, las próximas horas, los próximos días, los avisos en vigor y el aire (calidad, UV, polen).",
            mapOf("lugar" to "uno de los guardados o cualquier pueblo o barrio de España; sin él, la ubicación actual o el primero guardado", "horas" to "cuántas horas siguientes (por defecto 12, máx. 48)", "dias" to "cuántos días (por defecto 4, máx. 7)"),
        ),
        Order("sol_luna", "Salida y puesta del sol y de la luna, fase y próximas fases.", mapOf("lugar" to "como en «tiempo» (opcional)", "fecha" to "AAAA-MM-DD (por defecto hoy)")),
        Order("mareas", "Pleamares y bajamares de un puerto.", mapOf("puerto" to "nombre del puerto o de un sitio de costa; sin él, el que Bruno tiene elegido", "dias" to "por defecto 2, máx. 7")),
        Order(
            "embalses", "El agua embalsada (MITECO): sin parámetros, el total de España y los favoritos de Bruno; con «nombre» o «cuenca», los que casen.",
            mapOf("nombre" to "nombre o parte del embalse (opcional)", "cuenca" to "nombre o parte de la cuenca (opcional)"),
        ),
        Order("netatmo", "Lo que marca ahora la estación Netatmo de Bruno: temperatura y humedad fuera y dentro, presión, lluvia, CO₂ y ruido."),
    )

    override fun run(order: String, args: JSONObject): JSONObject = runBlocking {
        val app = context!!.app
        when (order) {
            "ubicaciones" -> JSONObject().put("ubicaciones", JSONArray(app.locations.all().map {
                JSONObject().put("nombre", it.name).put("provincia", it.province ?: JSONObject.NULL).put("actual", it.isCurrent)
                    .put("estacion", it.stationName ?: JSONObject.NULL)
            }))
            "tiempo" -> weather(app, args)
            "sol_luna" -> {
                val loc = place(app, args.optString("lugar")) ?: return@runBlocking unknown(args.optString("lugar"))
                val day = args.optString("fecha").takeIf { it.isNotBlank() }?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: LocalDate.now(loc.zone)
                val sun = SunMoon.sun(day, loc.lat, loc.lon, loc.zone)
                val moon = SunMoon.moon(day, loc.lat, loc.lon, loc.zone)
                JSONObject().put("lugar", loc.name).put("fecha", day.toString())
                    .put("sol", JSONObject().put("sale", hour(sun.sunrise, loc.zone)).put("mediodia", hour(sun.noon, loc.zone)).put("se_pone", hour(sun.sunset, loc.zone)))
                    .put("luna", JSONObject().put("sale", hour(moon.rise, loc.zone)).put("se_pone", hour(moon.set, loc.zone))
                        .put("fase", moon.phase.label).put("iluminada_pct", (moon.illumination * 100).roundToInt()).put("edad_dias", (moon.ageDays * 10).roundToInt() / 10.0))
                    .put("proximas_fases", JSONArray(SunMoon.nextPhases(day.atStartOfDay(loc.zone).toInstant()).map { (phase, at) ->
                        JSONObject().put("fase", phase.label).put("cuando", at.atZone(loc.zone).format(DAY_HOUR))
                    }))
            }
            "mareas" -> {
                val wanted = args.optString("puerto")
                val port = when {
                    wanted.isBlank() -> IHM_STATIONS.firstOrNull { it.id == app.settings.tidePort.value }
                    else -> IHM_STATIONS.firstOrNull { plain(it.name).contains(plain(wanted)) }
                        // Un sitio de costa que no es puerto del IHM: el puerto más cercano.
                        ?: place(app, wanted)?.let { portsByDistance(it.lat, it.lon).firstOrNull()?.first }
                } ?: return@runBlocking JSONObject().put("error", "no sé de qué puerto me hablas")
                val zone = app.tides.zone(port)
                val days = app.tides.days(port, LocalDate.now(zone), args.optInt("dias", 2).coerceIn(1, 7))
                JSONObject().put("puerto", port.name).put("dias", JSONArray(days.map { (day, tides) ->
                    JSONObject().put("fecha", day.toString()).put("mareas", JSONArray(tides.map {
                        JSONObject().put("hora", hour(it.at, zone)).put("tipo", if (it.high) "pleamar" else "bajamar").put("altura_m", (it.height * 100).roundToInt() / 100.0)
                    }))
                }))
            }
            "embalses" -> {
                app.embalses.load()
                val state = app.embalses.state.value
                if (state.list.isEmpty()) return@runBlocking JSONObject().put("error", state.error ?: "no hay datos de embalses")
                val name = plain(args.optString("nombre"))
                val basin = plain(args.optString("cuenca"))
                val favorites = app.embalses.favorites.value
                val picked = when {
                    name.isNotEmpty() || basin.isNotEmpty() -> state.list.filter {
                        (name.isEmpty() || plain(it.name).contains(name)) && (basin.isEmpty() || plain(it.basin).contains(basin))
                    }
                    else -> state.list.filter { it.id in favorites }
                }.sortedByDescending { it.capacity }
                val total = Embalses.total(if (basin.isNotEmpty() && name.isEmpty()) picked else state.list)
                JSONObject().put("fecha", state.list.maxOf { it.date }.toString())
                    .put(if (basin.isNotEmpty() && name.isEmpty()) "total_cuenca" else "total_espana", JSONObject().put("hm3", total.current.roundToInt())
                        .put("capacidad_hm3", total.capacity.roundToInt()).put("pct", pct(100 * total.current / total.capacity)).put("cambio_semana_hm3", total.weekChange.roundToInt()))
                    .put("embalses", JSONArray(picked.take(40).map {
                        JSONObject().put("nombre", it.name).put("cuenca", it.basin).put("hm3", it.current.roundToInt()).put("capacidad_hm3", it.capacity.roundToInt())
                            .put("pct", pct(it.percent)).put("cambio_semana_hm3", (it.weekChange * 10).roundToInt() / 10.0).put("favorito", it.id in favorites)
                    }))
                    .apply { if (picked.size > 40) put("aviso", "hay ${picked.size - 40} más: afina el nombre o la cuenca") }
            }
            "netatmo" -> {
                val now = app.netatmo.load() ?: app.netatmo.snapshot()
                    ?: return@runBlocking JSONObject().put("error", app.netatmo.state.value.error ?: "Netatmo no está configurado en la app")
                JSONObject().put("estacion", now.stationName).put("medido", Instant.ofEpochMilli(now.measuredAt ?: now.at).atZone(ZoneId.systemDefault()).format(DAY_HOUR))
                    .put("fuera", JSONObject().put("temperatura", now.temperature ?: JSONObject.NULL).put("humedad", now.humidity ?: JSONObject.NULL)
                        .put("minima_hoy", now.tempMinOut ?: JSONObject.NULL).put("maxima_hoy", now.tempMaxOut ?: JSONObject.NULL))
                    .put("dentro", JSONObject().put("temperatura", now.tempIn ?: JSONObject.NULL).put("humedad", now.humidityIn ?: JSONObject.NULL)
                        .put("co2_ppm", now.co2 ?: JSONObject.NULL).put("ruido_db", now.noise ?: JSONObject.NULL))
                    .put("presion_hpa", now.pressure ?: JSONObject.NULL)
                    .put("lluvia", JSONObject().put("ultima_hora_mm", now.rain ?: JSONObject.NULL).put("hoy_mm", now.rainToday ?: JSONObject.NULL))
            }
            else -> JSONObject().put("error", "no sé qué es «$order»")
        }
    }

    private suspend fun weather(app: TiempoApp, args: JSONObject): JSONObject {
        val loc = place(app, args.optString("lugar")) ?: return unknown(args.optString("lugar"))
        val w = app.weather.load(loc)
        if (!w.hasData) return JSONObject().put("error", w.error ?: "no hay datos de ${loc.name}")
        val out = JSONObject().put("lugar", loc.name).put("provincia", loc.province ?: JSONObject.NULL).put("fuente", w.source ?: JSONObject.NULL)
        w.obs.latestTemp()?.let { o ->
            out.put("ahora", JSONObject().put("estacion", o.ubi ?: loc.stationName ?: JSONObject.NULL).put("hora_utc", o.fint ?: JSONObject.NULL)
                .put("temperatura", o.ta ?: JSONObject.NULL).put("humedad", w.obs.latest { it.hr } ?: JSONObject.NULL)
                .put("viento_kmh", w.obs.latest { it.vv }?.let { (it * 3.6).roundToInt() } ?: JSONObject.NULL)
                .put("racha_kmh", w.obs.latest { it.vmax }?.let { (it * 3.6).roundToInt() } ?: JSONObject.NULL)
                .put("viento_de", w.obs.latest { it.dv }?.let(::windDirection) ?: JSONObject.NULL)
                .put("lluvia_mm", w.obs.latest { it.prec } ?: JSONObject.NULL).put("presion_hpa", w.obs.latest { it.pres } ?: JSONObject.NULL))
        }
        out.put("resumen_24h", skySummary(w.hourly.nextHours(LocalDateTime.now(loc.zone)), w.daily.upcomingDays(LocalDate.now(loc.zone)).firstOrNull()).joinToString(" · "))
        out.put("horas", JSONArray(w.hourly.nextHours(hours = args.optInt("horas", 12).coerceIn(1, 48).toLong()).map {
            JSONObject().put("dia", it.date.toString()).put("hora", it.hour).put("temperatura", it.temp)
                .put("cielo", it.skyText ?: JSONObject.NULL).put("prob_lluvia", it.prob ?: JSONObject.NULL)
        }))
        out.put("dias", JSONArray(w.daily.upcomingDays().take(args.optInt("dias", 4).coerceIn(1, 7)).map { d ->
            JSONObject().put("fecha", d.fecha?.take(10) ?: JSONObject.NULL)
                .put("minima", d.temperatura?.minima ?: JSONObject.NULL).put("maxima", d.temperatura?.maxima ?: JSONObject.NULL)
                .put("cielo", pickPeriod(d.estadoCielo)?.descripcion ?: JSONObject.NULL)
                .put("prob_lluvia", maxOfDay(d.probPrecipitacion)?.value?.toIntOrNull() ?: JSONObject.NULL)
                .put("por_tramos", tramos(d.estadoCielo, d.probPrecipitacion))
                .put("racha_kmh", maxOfDay(d.rachaMax)?.value?.toIntOrNull() ?: JSONObject.NULL)
                .put("viento", d.viento?.filter { !it.velocidad.isNullOrBlank() && it.velocidad != "0" }?.maxByOrNull { it.velocidad?.toIntOrNull() ?: 0 }
                    ?.let { "${it.direccion.orEmpty()} ${it.velocidad} km/h".trim() } ?: JSONObject.NULL)
                .put("cota_nieve_m", d.cotaNieveProv?.mapNotNull { it.value?.toIntOrNull() }?.minOrNull() ?: JSONObject.NULL)
                .put("uv_max", d.uvMax ?: JSONObject.NULL)
        }))
        out.put("avisos", JSONArray(w.alerts.map {
            JSONObject().put("nivel", it.level.name.lowercase()).put("fenomeno", it.event.ifBlank { it.phenomenon }).put("zona", it.area)
                .put("desde", it.onset?.atZone(loc.zone)?.format(DAY_HOUR) ?: JSONObject.NULL).put("hasta", it.expires?.atZone(loc.zone)?.format(DAY_HOUR) ?: JSONObject.NULL)
        }))
        w.air?.takeIf { it.hasContent }?.let { a ->
            out.put("aire", JSONObject().put("indice_europeo", a.aqi ?: JSONObject.NULL).put("pm25", a.pm25 ?: JSONObject.NULL).put("pm10", a.pm10 ?: JSONObject.NULL)
                .put("uv_ahora", a.uvNow ?: JSONObject.NULL).put("uv_max", a.uvMax ?: JSONObject.NULL)
                .put("polen", JSONArray(a.pollen.map { p -> JSONObject().put("tipo", p.name).put("granos_m3", p.value) })))
        }
        return out
    }

    /** Cielo y lluvia por tramos del día (madrugada, mañana, tarde, noche), si AEMET los da. */
    private fun tramos(sky: List<PeriodValue>?, rain: List<PeriodValue>?): JSONObject {
        val out = JSONObject()
        for ((period, name) in listOf("00-06" to "madrugada", "06-12" to "mañana", "12-18" to "tarde", "18-24" to "noche")) {
            val s = sky?.firstOrNull { it.periodo == period }?.descripcion?.takeIf { it.isNotBlank() }
            val r = rain?.firstOrNull { it.periodo == period }?.value?.toIntOrNull()
            if (s != null || r != null) out.put(name, JSONObject().put("cielo", s ?: JSONObject.NULL).put("prob_lluvia", r ?: JSONObject.NULL))
        }
        return out
    }

    /** Un sitio por su nombre: de los guardados o, si no, del nomenclátor (cualquier pueblo o barrio). Sin nombre, donde está o el primero. */
    private fun place(app: TiempoApp, name: String): SavedLocation? {
        val all = app.locations.all()
        if (name.isBlank()) return all.firstOrNull()
        val wanted = plain(name)
        all.firstOrNull { plain(it.name) == wanted }?.let { return it }
        all.firstOrNull { plain(it.name).contains(wanted) || wanted.contains(plain(it.name)) }?.let { return it }
        val found = app.places.search(name, 1).firstOrNull() ?: return null
        return SavedLocation(found.code, found.name, found.municipality, found.lat, found.lon)
    }

    private fun unknown(name: String) = JSONObject().put("error", if (name.isBlank()) "no hay ninguna ubicación guardada" else "no encuentro ningún sitio llamado «$name»")

    private fun plain(s: String) = Normalizer.normalize(s.lowercase().trim(), Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "")
    private fun hour(at: Instant?, zone: ZoneId): Any = at?.atZone(zone)?.format(HOUR) ?: JSONObject.NULL
    private fun pct(v: Double) = (v * 10).roundToInt() / 10.0

    private companion object {
        val HOUR: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        val DAY_HOUR: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
    }
}
