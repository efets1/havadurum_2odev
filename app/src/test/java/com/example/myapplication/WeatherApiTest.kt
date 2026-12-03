package com.example.myapplication

import com.example.myapplication.api.WeatherApiService
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class WeatherApiTest {

    @Test
    fun testWeatherApiUrlParameters() {
        val service = Retrofit.Builder()
            .baseUrl("https://api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(WeatherApiService::class.java)

        val url = service.getCurrentWeather(39.9199, 32.8543).request().url

        assertEquals("/v1/forecast", url.encodedPath)
        assertEquals("39.9199", url.queryParameter("latitude"))
        assertEquals("32.8543", url.queryParameter("longitude"))
        assertEquals("temperature_2m_max,temperature_2m_min,weather_code", url.queryParameter("daily"))
        assertEquals("5", url.queryParameter("forecast_days"))
        assertEquals("kmh", url.queryParameter("wind_speed_unit"))
        assertEquals("celsius", url.queryParameter("temperature_unit"))
        assertEquals("Europe/Istanbul", url.queryParameter("timezone"))
    }
}
