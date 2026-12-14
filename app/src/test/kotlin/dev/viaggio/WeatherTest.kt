package dev.viaggio

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class WeatherTest {
    private val paris = Place("Paris, France", "Europe/Paris", 48.85341, 2.3488)
    private val today = LocalDate.of(2026, 12, 31)

    @Test fun encodesTheSearchAsOneParameterAndKeepsTheTripOutOfTheForecast() {
        assertNull(cityUrl("  "))
        assertNull(cityUrl(" X "))
        assertEquals("https://geocoding-api.open-meteo.com/v1/search?name=S%C3%A3o+Paulo%26count%3D1" +
            "&count=5&language=en&format=json", cityUrl(" São Paulo&count=1 "))
        assertEquals("https://api.open-meteo.com/v1/forecast?latitude=48.85341&longitude=2.3488" +
            "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max" +
            "&timezone=Europe%2FParis&forecast_days=16", forecastUrl(paris))
    }

    @Test fun distinguishesCitiesWithTheSameNameAndTimeZone() {
        val places = parseCities("""{"results":[
            {"id":2988507,"name":"Paris","country":"France","admin1":"Île-de-France Region",
             "timezone":"Europe/Paris","latitude":48.85341,"longitude":2.3488},
            {"name":"Paris","country":"United States","admin1":"Texas",
             "timezone":"America/Chicago","latitude":33.66094,"longitude":-95.55551},
            {"name":"Paris","country":"United States","admin1":"Tennessee",
             "timezone":"America/Chicago","latitude":36.302,"longitude":-88.32671}
        ]}""")
        assertEquals(listOf(paris,
            Place("Paris, Texas, United States", "America/Chicago", 33.66094, -95.55551),
            Place("Paris, Tennessee, United States", "America/Chicago", 36.302, -88.32671)), places)
    }

    @Test fun usesMunicipalitiesToDistinguishMatchesInTheSameRegion() {
        val places = parseCities("""{"results":[
            {"name":"São Paulo","country":"Portugal","admin1":"Coimbra District","admin2":"Penela Municipality",
             "timezone":"Europe/Lisbon","latitude":39.955,"longitude":-8.36583},
            {"name":"São Paulo","country":"Portugal","admin1":"Coimbra District","admin2":"Penacova Municipality",
             "timezone":"Europe/Lisbon","latitude":40.309,"longitude":-8.30066}
        ]}""")
        assertEquals(listOf("São Paulo, Penela Municipality, Portugal", "São Paulo, Penacova Municipality, Portugal"),
            places.map { it.name })
    }

    @Test fun rejectsUnusableLocationsAndAcceptsAnEmptySearchResponse() {
        assertTrue(parseCities("""{"generationtime_ms":0.2}""").isEmpty())
        assertTrue(parseCities("""{"results":[
            {"name":"Tokyo","country":"Japan","latitude":35,"longitude":139},
            {"name":"Tokyo","country":"Japan","timezone":"Bad/Zone","latitude":35,"longitude":139},
            {"name":"Tokyo","country":"Japan","timezone":"Asia/Tokyo","latitude":91,"longitude":139},
            {"name":"Tokyo","country":"Japan","timezone":"Asia/Tokyo","latitude":35,"longitude":-181},
            {"name":"Tokyo","timezone":"Asia/Tokyo","latitude":35,"longitude":139}
        ]}""").isEmpty())
    }

    @Test fun limitsCoverageToSixteenDaysIncludingTodayInTheDestination() {
        val last = today.plusDays(15)
        assertEquals(today..last, forecastWindow(today.minusDays(3), last.plusDays(4), today))
        assertEquals(last..last, forecastWindow(last, last, today))
        assertTrue(forecastWindow(last.plusDays(1), last.plusDays(4), today).isEmpty())
        assertTrue(forecastWindow(today.minusDays(5), today.minusDays(1), today).isEmpty())
    }

    @Test fun keepsBothTripEndpointsAndMatchesConditionsByOriginalDateIndex() {
        val payload = """{"timezone":"Europe/Paris","daily":{
            "time":["2026-12-30","2026-12-31","2027-01-01","2027-01-02"],
            "weather_code":[0,80,71,3],"precipitation_probability_max":[0,75,null,10],
            "temperature_2m_min":[4,1.2,-2.8,0],"temperature_2m_max":[6,5.9,0.1,2]
        }}"""
        val tomorrow = today.plusDays(1)
        assertEquals(listOf(ForecastDay(today, 1, 6, "Rain showers · Precip. up to 75%"),
            ForecastDay(tomorrow, -3, 0, "Snow")), parseForecast(payload, today..tomorrow))
        assertTrue(parseForecast(payload, today.plusDays(3)..today.plusDays(6)).isEmpty())
    }

    @Test fun doesNotInventTemperaturesOrClearSkiesForMissingData() {
        val payload = """{"daily":{
            "time":["2026-12-31","2027-01-01","2027-01-02"],
            "weather_code":[0,999],"temperature_2m_min":[null,-1,0],"temperature_2m_max":[3,4]
        }}"""
        assertEquals(listOf(ForecastDay(today.plusDays(1), -1, 4, "Conditions unavailable")),
            parseForecast(payload, today..today.plusDays(2)))
    }
}
