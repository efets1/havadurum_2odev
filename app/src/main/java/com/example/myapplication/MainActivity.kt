package com.example.myapplication

import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.myapplication.api.CityLocation
import com.example.myapplication.api.DailyForecastItem
import com.example.myapplication.api.DailyWeather
import com.example.myapplication.api.GeocodingApiService
import com.example.myapplication.api.GeocodingResponse
import com.example.myapplication.api.WeatherApiService
import com.example.myapplication.api.WeatherResponse
import com.example.myapplication.databinding.ActivityMainBinding
import okhttp3.OkHttpClient
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.IOException
import java.util.Locale
import java.util.concurrent.TimeUnit

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private val forecastAdapter = ForecastAdapter()

    private var cityCall: Call<GeocodingResponse>? = null
    private var weatherCall: Call<WeatherResponse>? = null

    private lateinit var geocodingService: GeocodingApiService
    private lateinit var weatherService: WeatherApiService

    private var currentCityName: String = "Ankara"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupRecyclerView()
        setupListeners()
        setupServices()

        fetchWeatherData(currentCityName)
    }

    private fun setupRecyclerView() {
        binding.rvForecast.apply {
            layoutManager = LinearLayoutManager(this@MainActivity)
            adapter = forecastAdapter
        }
    }

    private fun setupListeners() {
        binding.btnSearch.setOnClickListener {
            performSearch()
        }

        binding.etSearchCity.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                performSearch()
                true
            } else {
                false
            }
        }

        binding.btnRefresh.setOnClickListener {
            fetchWeatherData(currentCityName)
        }
    }

    private fun performSearch() {
        val query = binding.etSearchCity.text?.toString()?.trim()
        if (query.isNullOrBlank()) {
            Toast.makeText(this, getString(R.string.empty_city_error), Toast.LENGTH_SHORT).show()
            return
        }
        currentCityName = query
        fetchWeatherData(query)
    }

    private fun setupServices() {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .callTimeout(30, TimeUnit.SECONDS)
            .build()

        fun retrofit(baseUrl: String): Retrofit {
            return Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
        }

        geocodingService = retrofit("https://geocoding-api.open-meteo.com/")
            .create(GeocodingApiService::class.java)
        weatherService = retrofit("https://api.open-meteo.com/")
            .create(WeatherApiService::class.java)
    }

    private fun fetchWeatherData(cityName: String) {
        cityCall?.cancel()
        weatherCall?.cancel()

        binding.progressBar.visibility = View.VISIBLE
        binding.btnRefresh.isEnabled = false
        binding.btnSearch.isEnabled = false
        binding.tvStatus.setText(R.string.loading_weather)
        binding.tvTemperature.setText(R.string.no_data)
        binding.tvHumidity.setText(R.string.no_data)
        binding.tvWindSpeed.setText(R.string.no_data)
        forecastAdapter.submitList(emptyList())

        cityCall = geocodingService.searchCity(cityName).also { request ->
            request.enqueue(object : Callback<GeocodingResponse> {
                override fun onResponse(
                    call: Call<GeocodingResponse>,
                    response: Response<GeocodingResponse>
                ) {
                    if (call.isCanceled) return
                    if (!response.isSuccessful) {
                        showError(getString(R.string.city_http_error, response.code()))
                        return
                    }
                    val city = response.body()?.results?.firstOrNull {
                        it.countryCode == "TR" && it.latitude != null && it.longitude != null
                    }
                    if (city == null) {
                        showError(getString(R.string.city_not_found))
                        return
                    }
                    getWeatherDetails(city, cityName)
                }

                override fun onFailure(call: Call<GeocodingResponse>, t: Throwable) {
                    if (!call.isCanceled) showFailure(t)
                }
            })
        }
    }

    private fun getWeatherDetails(city: CityLocation, defaultName: String) {
        val latitude = city.latitude ?: return
        val longitude = city.longitude ?: return

        weatherCall = weatherService.getCurrentWeather(latitude, longitude).also { request ->
            request.enqueue(object : Callback<WeatherResponse> {
                override fun onResponse(
                    call: Call<WeatherResponse>,
                    response: Response<WeatherResponse>
                ) {
                    if (call.isCanceled) return
                    if (!response.isSuccessful) {
                        showError(getString(R.string.weather_http_error, response.code()))
                        return
                    }
                    val body = response.body()
                    val weather = body?.current
                    if (weather == null || weather.temperature == null) {
                        showError(getString(R.string.weather_not_found))
                        return
                    }

                    binding.tvCityName.text = (city.name ?: defaultName)
                        .uppercase(Locale.forLanguageTag("tr-TR"))
                    binding.tvTemperature.text =
                        getString(R.string.temperature_value, weather.temperature)
                    binding.tvHumidity.text = weather.humidity?.let {
                        getString(R.string.humidity_value, it)
                    } ?: getString(R.string.no_data)
                    binding.tvWindSpeed.text = weather.windSpeed?.let {
                        getString(R.string.wind_value, it)
                    } ?: getString(R.string.no_data)

                    binding.tvStatus.text = weather.time?.let {
                        getString(R.string.updated_at, it.replace('T', ' '))
                    } ?: getString(R.string.weather_loaded)

                    // Parse 5-day forecast list safely
                    val forecastList = parseDailyForecast(body.daily)
                    forecastAdapter.submitList(forecastList)

                    finishLoading()
                }

                override fun onFailure(call: Call<WeatherResponse>, t: Throwable) {
                    if (!call.isCanceled) showFailure(t)
                }
            })
        }
    }

    private fun parseDailyForecast(daily: DailyWeather?): List<DailyForecastItem> {
        if (daily == null) return emptyList()

        val dates = daily.time ?: return emptyList()
        val maxTemps = daily.temperatureMax ?: emptyList()
        val minTemps = daily.temperatureMin ?: emptyList()
        val weatherCodes = daily.weatherCode ?: emptyList()

        val count = minOf(dates.size, 5)
        val forecastItems = mutableListOf<DailyForecastItem>()

        for (i in 0 until count) {
            val date = dates.getOrNull(i) ?: continue
            val maxTemp = maxTemps.getOrNull(i) ?: 0.0
            val minTemp = minTemps.getOrNull(i) ?: 0.0
            val code = weatherCodes.getOrNull(i)

            forecastItems.add(
                DailyForecastItem(
                    date = date,
                    maxTemp = maxTemp,
                    minTemp = minTemp,
                    weatherCode = code
                )
            )
        }

        return forecastItems
    }

    private fun finishLoading() {
        binding.progressBar.visibility = View.GONE
        binding.btnRefresh.isEnabled = true
        binding.btnSearch.isEnabled = true
    }

    private fun showFailure(t: Throwable) {
        showError(
            getString(
                if (t is IOException) R.string.network_error else R.string.invalid_response
            )
        )
    }

    private fun showError(message: String) {
        finishLoading()
        binding.tvStatus.text = message
    }

    override fun onDestroy() {
        cityCall?.cancel()
        weatherCall?.cancel()
        super.onDestroy()
    }
}
