package es.altamirano.tiempo.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** El cielo, la luna y el resumen de la 0.5.0. */
class SkyLookTest {
    private val madrid = ZoneId.of("Europe/Madrid")
    private val day = LocalDate.of(2026, 12, 28)
    private fun hours(from: Int, n: Int = 25, f: (Int) -> HourEntry) = (0 until n).map { i -> val h = from + i; f(i).copy(date = day.plusDays((h / 24).toLong()), hour = h % 24) }
    private fun h(temp: Double, sky: String, prob: Int?) = HourEntry(day, 0, temp, sky, null, prob)

    /** Contra eclipses (nueva y llena exactas) y cuartos de los almanaques: a menos de un grado. */
    @Test fun moonFollowsTheRealSky() {
        for ((at, want) in listOf("2024-04-08T18:21:00Z" to 0.0, "2026-08-12T17:37:00Z" to 0.0, "2025-01-06T23:56:00Z" to 0.25, "2025-03-14T06:55:00Z" to 0.5, "2025-09-07T18:09:00Z" to 0.5, "2025-01-21T20:31:00Z" to 0.75)) {
            val f = SunMoon.phaseFraction(Instant.parse(at))
            val off = Math.abs(f - want).let { minOf(it, 1 - it) }
            assertTrue("$at: $f", off < 1 / 360.0)
        }
    }

    @Test fun nightGoesByTheSunNotByTheClock() {
        assertFalse(isNight(LocalDateTime.of(2026, 6, 21, 21, 30), 40.4, -3.7, madrid))
        assertTrue(isNight(LocalDateTime.of(2026, 12, 21, 18, 30), 40.4, -3.7, madrid))
        assertTrue(isNight(LocalDateTime.of(2026, 12, 21, 8, 0), 40.4, -3.7, madrid))
        assertEquals("13n", nightCode("13", true)); assertEquals("13", nightCode("13n", false)); assertEquals(null, nightCode(null, true))
    }

    @Test fun nextSunEventCrossesMidnight() {
        val (rise, at) = nextSunEvent(LocalDateTime.of(2026, 12, 28, 23, 0).atZone(madrid).toInstant(), 40.4, -3.7, madrid)!!
        assertTrue(rise); assertEquals(day.plusDays(1), at.atZone(madrid).toLocalDate())
        assertFalse(nextSunEvent(LocalDateTime.of(2026, 12, 28, 12, 0).atZone(madrid).toInstant(), 40.4, -3.7, madrid)!!.first)
    }

    @Test fun summaryTellsWhenItRainsSnowsOrFreezes() {
        assertEquals(listOf("Sin lluvia en las próximas 24 h"), skySummary(hours(12) { h(10.0, "12", 5) }))
        assertEquals(listOf("Lluvia a las 17:00 (60 %)"), skySummary(hours(12) { h(10.0, if (it >= 5) "24" else "14", if (it >= 5) 60 else 10) }))
        assertEquals(listOf("Lluvia hasta las 15:00"), skySummary(hours(12) { h(10.0, if (it < 3) "24" else "14", if (it < 3) 80 else 10) }))
        assertEquals(listOf("Lluvia hasta las 0:00"), skySummary(hours(12) { h(10.0, if (it < 12) "24" else "14", if (it < 12) 80 else 10) }))
        assertEquals(listOf("Lluvia las próximas 24 h"), skySummary(hours(12) { h(10.0, "26", 100) }))
        assertEquals(listOf("Nieve mañana a las 3:00 (90 %)", "Helada de -2° mañana a las 3:00"), skySummary(hours(20) { h(if (it == 7) -2.0 else 3.0, if (it >= 7) "36" else "15", if (it >= 7) 90 else 5) }))
        // Sin probabilidad (el IPMA no la da), manda el cielo.
        assertEquals(listOf("Lluvia a las 14:00"), skySummary(hours(12) { h(10.0, if (it >= 2) "44" else "13", null) }))
        assertEquals(emptyList<String>(), skySummary(emptyList()))
    }

    @Test fun gustsOnlyFromWhatIsLeftOfTheDay() {
        val d = DailyDay(rachaMax = listOf(PeriodValue("00-06", "80"), PeriodValue("06-12", ""), PeriodValue("12-18", "55"), PeriodValue("18-24", "40")))
        assertEquals(80, gustAhead(d, 3)); assertEquals(55, gustAhead(d, 13)); assertEquals(40, gustAhead(d, 19)); assertEquals(null, gustAhead(null, 3))
        assertTrue("Rachas de 55 km/h" in skySummary(hours(13) { h(9.0, "12", 0) }, d))
    }

    /** En español, sea cual sea el idioma de la máquina (la de GitHub está en inglés). */
    @Test fun oneOClockIsSingular() {
        val before = java.util.Locale.getDefault()
        java.util.Locale.setDefault(java.util.Locale.forLanguageTag("es-ES"))
        try { checkOneOClock() } finally { java.util.Locale.setDefault(before) }
    }

    private fun checkOneOClock() {
        assertEquals("Lluvia mañana a la 1:00 (50 %) · Rachas de 60 km/h", joinSummary(listOf("Lluvia mañana a las 1:00 (50 %)", "Rachas de 60 km/h")))
        assertEquals("Lluvia hasta la 1:00", joinSummary(listOf("Lluvia hasta las 1:00")))
        assertEquals("Lluvia a las 11:00", joinSummary(listOf("Lluvia a las 11:00")))
    }

    /** La tinta de la tarjeta es blanca: ni el cielo más claro puede comérsela. */
    @Test fun everySkyLetsWhiteTextRead() {
        fun lum(c: Int): Double = listOf(16 to .2126, 8 to .7152, 0 to .0722).sumOf { (s, k) -> val v = ((c shr s) and 255) / 255.0; k * if (v <= .03928) v / 12.92 else Math.pow((v + .055) / 1.055, 2.4) }
        for (scene in SkyScene.entries) for (night in listOf(true, false)) {
            val (top, bottom) = skyGradient(scene, night)
            assertTrue("$scene $night arriba", 1.05 / (lum(top) + .05) >= 4.0)
            assertTrue("$scene $night abajo", 1.05 / (lum(bottom) + .05) >= 2.3)
        }
    }

    /** La marea va de 0 en la bajamar a 1 en la pleamar, y fuera de las mareas que hay no se sabe. */
    @Test fun tideGoesFromLowToHigh() {
        val t0 = java.time.Instant.parse("2026-12-29T06:00:00Z")
        val tides = listOf(Tide(t0, 0.8, false), Tide(t0.plusSeconds(22320), 4.0, true), Tide(t0.plusSeconds(44640), 1.0, false))
        assertEquals(0f, tideFraction(tides, t0)!!, 0.001f)
        assertEquals(1f, tideFraction(tides, t0.plusSeconds(22320))!!, 0.001f)
        assertEquals(0.5f, tideFraction(tides, t0.plusSeconds(11160))!!, 0.01f)
        assertEquals(null, tideFraction(tides, t0.minusSeconds(60)))
        assertEquals(null, tideFraction(tides.take(1), t0))
    }

    /** El paisaje es el del sitio y el de lo que le cae cerca; lo demás no tiene. */
    @Test fun sceneryIsForThePlaceAndItsSurroundings() {
        assertEquals(Scenery.MADRID, sceneryOf(40.4168, -3.7038))
        assertEquals(Scenery.MADRID, sceneryOf(40.4722, -3.6827)) // Chamartín
        assertEquals(Scenery.LA_GRANJA, sceneryOf(40.9000, -4.0167))
        assertEquals(Scenery.POSADA, sceneryOf(43.4214, -4.7546)) // la que Bruno tiene guardada
        assertEquals(Scenery.POSADA, sceneryOf(43.4406, -4.8339)) // Niembro, la playa de Toranda
        assertEquals(null, sceneryOf(40.9429, -4.1088)) // Segovia
        assertEquals(null, sceneryOf(43.3614, -5.8494)) // Oviedo
    }
}
