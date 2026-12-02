package com.sachin.smarthomedashboard

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var greetingView: TextView
    private lateinit var weatherTemp: TextView
    private lateinit var weatherSummary: TextView
    private lateinit var weatherDetails: TextView
    private lateinit var newsTicker: TextView
    private lateinit var updateLabel: TextView

    companion object {
        private const val LAT = 23.0225
        private const val LON = 72.5714
        private val BG = Color.rgb(5, 12, 25)
        private val MUTED = Color.rgb(151, 169, 193)
        private val CYAN = Color.rgb(116, 211, 239)
        private val WHITE = Color.rgb(245, 248, 255)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        buildDashboard()
        updateClock()
        refreshDashboard()
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                updateClock()
                window.decorView.postDelayed(this, 1000)
            }
        }, 1000)
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                refreshDashboard()
                window.decorView.postDelayed(this, 15 * 60 * 1000L)
            }
        }, 15 * 60 * 1000L)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(30), dp(22), dp(30), dp(20))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(7, 20, 39), BG, Color.rgb(10, 24, 43))
            )
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = text("NEST  /  HOME", 13f, CYAN, true).apply { letterSpacing = 0.18f }
        header.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        updateLabel = text("●  CONNECTING", 11f, MUTED, true).apply { gravity = Gravity.END }
        header.addView(updateLabel)
        root.addView(header)

        val main = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val timeColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(10), dp(20), dp(10))
        }
        greetingView = text("GOOD DAY", 14f, CYAN, true).apply { letterSpacing = 0.12f }
        timeColumn.addView(greetingView)
        clockView = text("--:--", 76f, WHITE, true).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(3), 0, 0)
        }
        timeColumn.addView(clockView)
        dateView = text("Loading date…", 17f, MUTED, false)
        timeColumn.addView(dateView)
        val location = text("AHMEDABAD, INDIA", 11f, MUTED, true).apply {
            letterSpacing = 0.16f
            setPadding(0, dp(18), 0, 0)
        }
        timeColumn.addView(location)
        main.addView(timeColumn, LinearLayout.LayoutParams(0, -1, 1.35f))

        val weatherCard = card()
        val weatherHeading = text("WEATHER  /  NOW", 12f, CYAN, true).apply { letterSpacing = 0.1f }
        weatherCard.addView(weatherHeading)
        weatherTemp = text("--°", 58f, WHITE, false).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setPadding(0, dp(8), 0, 0)
        }
        weatherCard.addView(weatherTemp)
        weatherSummary = text("Checking conditions", 17f, WHITE, true)
        weatherCard.addView(weatherSummary)
        val separator = View(this).apply { setBackgroundColor(Color.rgb(44, 65, 91)) }
        val sepParams = LinearLayout.LayoutParams(-1, dp(1)).apply {
            topMargin = dp(15); bottomMargin = dp(12)
        }
        weatherCard.addView(separator, sepParams)
        weatherDetails = text("Humidity  —     Wind  —", 13f, MUTED, false)
        weatherCard.addView(weatherDetails)
        val cardParams = LinearLayout.LayoutParams(0, dp(250), 0.9f).apply {
            leftMargin = dp(18)
        }
        main.addView(weatherCard, cardParams)
        root.addView(main, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = card().apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), dp(12))
        }
        val footerHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        footerHeader.addView(text("FROM AROUND YOU", 11f, CYAN, true), LinearLayout.LayoutParams(0, -2, 1f))
        footerHeader.addView(text("GUJARAT  •  HEADLINES", 10f, MUTED, true))
        footer.addView(footerHeader)
        newsTicker = text("Bringing you the latest local headlines…", 15f, WHITE, false).apply {
            isSingleLine = true
            ellipsize = android.text.TextUtils.TruncateAt.MARQUEE
            marqueeRepeatLimit = -1
            isSelected = true
            setPadding(0, dp(8), 0, 0)
        }
        footer.addView(newsTicker)
        val footerParams = LinearLayout.LayoutParams(-1, dp(76)).apply { topMargin = dp(14) }
        root.addView(footer, footerParams)

        val note = text("YOUR HOME AT A GLANCE", 9f, Color.rgb(91, 112, 139), true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.2f
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(note)
        setContentView(root)
    }

    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(20), dp(22), dp(18))
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(22).toFloat()
            setColor(Color.rgb(17, 34, 56))
            setStroke(dp(1), Color.rgb(34, 57, 82))
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = if (bold) Typeface.create("sans-serif-medium", Typeface.NORMAL)
                else Typeface.create("sans-serif", Typeface.NORMAL)
            includeFontPadding = false
        }

    private fun updateClock() {
        val now = Date()
        clockView.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now)
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        greetingView.text = when (hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..20 -> "GOOD EVENING"
            else -> "GOOD NIGHT"
        }
    }

    private fun refreshDashboard() {
        updateLabel.text = "●  UPDATING"
        executor.execute {
            val weather = runCatching { getWeather() }
            val news = runCatching { getNews() }
            runOnUiThread {
                weather.getOrNull()?.let {
                    weatherTemp.text = it.temperature
                    weatherSummary.text = it.summary
                    weatherDetails.text = "Humidity  ${it.humidity}%     Wind  ${it.wind} km/h"
                } ?: run { weatherSummary.text = "Weather temporarily unavailable" }
                news.getOrNull()?.let { newsTicker.text = it }
                updateLabel.text = "●  LIVE  ·  " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            }
        }
    }

    private data class Weather(val temperature: String, val summary: String, val humidity: Int, val wind: Int)

    private fun getWeather(): Weather {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        try {
            val current = JSONObject(connection.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
            return Weather(
                "${current.getDouble("temperature_2m").toInt()}°",
                weatherDescription(current.getInt("weather_code")),
                current.getInt("relative_humidity_2m"),
                current.getDouble("wind_speed_10m").toInt()
            )
        } finally {
            connection.disconnect()
        }
    }

    private fun weatherDescription(code: Int) = when (code) {
        0 -> "Clear sky"
        1 -> "Mostly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        in 51..67 -> "Drizzle or rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Rain showers"
        in 95..99 -> "Thunderstorm"
        else -> "Current conditions"
    }

    private fun getNews(): String {
        val connection = URL("https://news.google.com/rss/search?q=Ahmedabad+OR+Gujarat&hl=en-IN&gl=IN&ceid=IN:en")
            .openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.setRequestProperty("User-Agent", "SmartHomeDashboard/1.0")
        try {
            val parser = XmlPullParserFactory.newInstance().newPullParser()
            parser.setInput(connection.inputStream, "UTF-8")
            val headlines = mutableListOf<String>()
            var inItem = false
            var inTitle = false
            var event = parser.eventType
            while (event != XmlPullParser.END_DOCUMENT && headlines.size < 8) {
                when (event) {
                    XmlPullParser.START_TAG -> when (parser.name) {
                        "item" -> inItem = true
                        "title" -> if (inItem) inTitle = true
                    }
                    XmlPullParser.TEXT -> if (inItem && inTitle && parser.text.isNotBlank()) {
                        headlines.add(parser.text.trim())
                    }
                    XmlPullParser.END_TAG -> when (parser.name) {
                        "title" -> inTitle = false
                        "item" -> inItem = false
                    }
                }
                event = parser.next()
            }
            return if (headlines.isEmpty()) "No local headlines available right now."
                else headlines.joinToString("     •     ")
        } finally {
            connection.disconnect()
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
