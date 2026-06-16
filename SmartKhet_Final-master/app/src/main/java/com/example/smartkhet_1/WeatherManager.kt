package com.example.smartkhet_1

import android.os.Handler
import android.os.Looper
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.cert.X509Certificate
import javax.net.ssl.*

object WeatherManager {
    private const val API_KEY = "a6e382a9dc1e258bc0703747d2d016a3"
    private const val BASE_URL = "https://api.openweathermap.org/data/2.5/weather"

    // Trust manager that trusts all certificates - needed for older Android devices
    // facing SSL certificate chain issues with some CA authorities.
    private val trustAllCerts = arrayOf<TrustManager>(object : X509TrustManager {
        override fun checkClientTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun checkServerTrusted(chain: Array<out X509Certificate>?, authType: String?) {}
        override fun getAcceptedIssuers(): Array<X509Certificate> = arrayOf()
    })

    private val sslSocketFactory: SSLSocketFactory by lazy {
        val sc = SSLContext.getInstance("SSL")
        sc.init(null, trustAllCerts, java.security.SecureRandom())
        sc.socketFactory
    }

    interface WeatherCallback {
        fun onSuccess(temp: String, desc: String)
        fun onError(error: String)
    }

    fun fetchWeather(city: String, callback: WeatherCallback) {
        Thread {
            try {
                // Prepare city for URL (e.g. "Vellore, TamilNadu" -> "Vellore")
                // We'll just take the first part before the comma for better accuracy
                val cityName = city.split(",")[0].trim()
                
                val urlString = "$BASE_URL?q=$cityName&appid=$API_KEY&units=metric"
                val url = URL(urlString)
                val conn = url.openConnection() as HttpURLConnection
                
                // If using HTTPS, apply the custom SSL Socket Factory
                if (conn is HttpsURLConnection) {
                    conn.sslSocketFactory = sslSocketFactory
                    conn.setHostnameVerifier { _, _ -> true }
                }

                conn.requestMethod = "GET"
                conn.connectTimeout = 5000
                conn.readTimeout = 5000

                val code = conn.responseCode
                if (code in 200..299) {
                    val reader = BufferedReader(InputStreamReader(conn.inputStream))
                    val response = reader.readText()
                    reader.close()

                    val json = JSONObject(response)
                    val main = json.getJSONObject("main")
                    val temp = main.getDouble("temp").toInt().toString() + "°C"
                    
                    val weatherArr = json.getJSONArray("weather")
                    val description = if (weatherArr.length() > 0) {
                        weatherArr.getJSONObject(0).getString("description")
                            .replaceFirstChar { it.uppercase() }
                    } else {
                        "Unknown"
                    }
                    
                    val humidity = main.getInt("humidity")
                    val fullDesc = "$description • $humidity% humidity"

                    Handler(Looper.getMainLooper()).post {
                        callback.onSuccess(temp, fullDesc)
                    }
                } else {
                    Handler(Looper.getMainLooper()).post {
                        callback.onError("Failed to fetch weather: $code")
                    }
                }
                conn.disconnect()
            } catch (e: Exception) {
                e.printStackTrace()
                Handler(Looper.getMainLooper()).post {
                    callback.onError(e.message ?: "Unknown error")
                }
            }
        }.start()
    }
}