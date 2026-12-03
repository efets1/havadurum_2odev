package com.example.myapplication.api

import com.google.gson.annotations.SerializedName

data class GeocodingResponse(
    val results: List<CityLocation>?
)

data class CityLocation(
    val name: String?,
    val latitude: Double?,
    val longitude: Double?,
    @SerializedName("country_code")
    val countryCode: String?
)

data class WeatherResponse(
    val current: CurrentWeather?,
    val daily: DailyWeather?
)

data class CurrentWeather(
    @SerializedName("temperature_2m")
    val temperature: Double?,
    @SerializedName("relative_humidity_2m")
    val humidity: Int?,
    @SerializedName("wind_speed_10m")
    val windSpeed: Double?,
    val time: String?
)

data class DailyWeather(
    val time: List<String>?,
    @SerializedName("temperature_2m_max")
    val temperatureMax: List<Double>?,
    @SerializedName("temperature_2m_min")
    val temperatureMin: List<Double>?,
    @SerializedName("weather_code")
    val weatherCode: List<Int>?
)

data class DailyForecastItem(
    val date: String,
    val maxTemp: Double,
    val minTemp: Double,
    val weatherCode: Int?
) {
    fun getWeatherDescription(): String {
        return when (weatherCode) {
            0 -> "Açık"
            1, 2, 3 -> "Parçalı Bulutlu"
            45, 48 -> "Sisli"
            51, 53, 55, 56, 57 -> "Çiseleyen Yağmur"
            61, 63, 65, 66, 67 -> "Yağmurlu"
            71, 73, 75, 77 -> "Karlı"
            80, 81, 82 -> "Sağanak Yağışlı"
            85, 86 -> "Kar Sağanağı"
            95, 96, 99 -> "Gök Gürültülü Fırtına"
            else -> "Bilinmiyor"
        }
    }
}
