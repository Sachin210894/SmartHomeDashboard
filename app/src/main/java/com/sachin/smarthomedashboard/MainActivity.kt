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
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.Calendar
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var root: LinearLayout
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var temperatureView: TextView
    private lateinit var conditionView: TextView
    private lateinit var weatherIcon: TextView

    companion object {
        private const val LAT = 23.0225
        private const val LON = 72.5714
        private val WHITE = Color.rgb(250, 250, 248)
        private val MUTED = Color.rgb(207, 220, 231)
        private val GOLD = Color.rgb(255, 205, 130)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        buildDisplay()
        updateClockAndDate()
        refreshWeather()
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                updateClockAndDate()
                window.decorView.postDelayed(this, 1000L)
            }
        }, 1000L)
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                refreshWeather()
                window.decorView.postDelayed(this, 15 * 60 * 1000L)
            }
        }, 15 * 60 * 1000L)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun label(value: String): TextView = TextView(this).apply {
        text = value
        textSize = 11f
        setTextColor(GOLD)
        letterSpacing = 0.22f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        gravity = Gravity.CENTER
        includeFontPadding = false
    }

    private fun largeValue(value: String, size: Float): TextView = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(WHITE)
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        letterSpacing = -0.045f
        gravity = Gravity.CENTER
        includeFontPadding = false
        maxLines = 1
        val screenHeight = resources.configuration.screenHeightDp
        val maxFont = (screenHeight * 0.80f).toInt().coerceAtLeast(size.toInt())
        setAutoSizeTextTypeUniformWithConfiguration(
            34, maxFont, 1, android.util.TypedValue.COMPLEX_UNIT_SP
        )
    }

    private fun buildDisplay() {
        val compact = resources.configuration.screenHeightDp < 390
        root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(if (compact) 14 else 28), dp(12), dp(if (compact) 14 else 28), dp(12))
        }

        val timeGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        timeGroup.addView(label("TIME"))
        clockView = largeValue("--:--", if (compact) 76f else 104f)
        timeGroup.addView(clockView, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(7)
        })
        root.addView(timeGroup, LinearLayout.LayoutParams(0, -1, 1.25f))

        root.addView(separator(compact), LinearLayout.LayoutParams(dp(1), dp(if (compact) 112 else 166)).apply {
            leftMargin = dp(if (compact) 8 else 18)
            rightMargin = dp(if (compact) 8 else 18)
        })

        val dateGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        dateGroup.addView(label("TODAY"))
        dateView = TextView(this).apply {
            text = "Sunday\n6 December"
            textSize = if (compact) 44f else 56f
            setTextColor(WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 2
            setLineSpacing(dp(3).toFloat(), 1f)
            val dateMax = (resources.configuration.screenHeightDp * 0.39f).toInt().coerceAtLeast(42)
            setAutoSizeTextTypeUniformWithConfiguration(
                26, dateMax, 1, android.util.TypedValue.COMPLEX_UNIT_SP
            )
        }
        dateGroup.addView(dateView, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(12)
        })
        root.addView(dateGroup, LinearLayout.LayoutParams(0, -1, 1.12f))

        root.addView(separator(compact), LinearLayout.LayoutParams(dp(1), dp(if (compact) 112 else 166)).apply {
            leftMargin = dp(if (compact) 8 else 18)
            rightMargin = dp(if (compact) 8 else 18)
        })

        val weatherGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        weatherGroup.addView(label("AHMEDABAD"))
        val weatherLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        weatherIcon = TextView(this).apply {
            text = "☀"
            textSize = if (compact) 34f else 46f
            setTextColor(GOLD)
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        weatherLine.addView(weatherIcon)
        temperatureView = largeValue("--°", if (compact) 76f else 104f)
        weatherLine.addView(temperatureView)
        weatherGroup.addView(weatherLine, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(4)
        })
        conditionView = TextView(this).apply {
            text = "CURRENT WEATHER"
            textSize = if (compact) 13f else 16f
            setTextColor(MUTED)
            letterSpacing = 0.12f
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        weatherGroup.addView(conditionView)
        root.addView(weatherGroup, LinearLayout.LayoutParams(0, -1, 1.25f))

        setContentView(root)
        applyAtmosphere(null)
    }

    private fun separator(compact: Boolean): View = View(this).apply {
        background = GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(Color.TRANSPARENT, Color.argb(110, 255, 224, 180), Color.TRANSPARENT)
        )
    }

    private fun updateClockAndDate() {
        val now = Date()
        clockView.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEEE\nd MMMM", Locale.getDefault()).format(now)
    }

    private fun applyAtmosphere(weatherCode: Int?) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val colors = when {
            weatherCode != null && (weatherCode >= 95 || weatherCode in 51..82) ->
                intArrayOf(Color.rgb(39, 54, 76), Color.rgb(18, 31, 51), Color.rgb(8, 18, 34))
            hour in 5..8 -> intArrayOf(Color.rgb(112, 76, 65), Color.rgb(48, 48, 67), Color.rgb(17, 31, 52))
            hour in 9..16 -> intArrayOf(Color.rgb(48, 91, 119), Color.rgb(20, 53, 81), Color.rgb(8, 25, 46))
            hour in 17..19 -> intArrayOf(Color.rgb(112, 67, 61), Color.rgb(48, 43, 65), Color.rgb(12, 25, 46))
            else -> intArrayOf(Color.rgb(19, 35, 61), Color.rgb(7, 17, 34), Color.rgb(3, 9, 20))
        }
        root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, colors)
    }

    private fun refreshWeather() {
        executor.execute {
            val result = runCatching {
                val endpoint = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m,weather_code&timezone=Asia%2FKolkata"
                )
                val connection = endpoint.openConnection() as HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    val current = json.getJSONObject("current")
                    Pair(current.getDouble("temperature_2m").toInt(), current.getInt("weather_code"))
                } finally {
                    connection.disconnect()
                }
            }
            runOnUiThread {
                if (result.isSuccess) {
                    val (temp, code) = result.getOrThrow()
                    temperatureView.text = "$temp°"
                    conditionView.text = weatherDescription(code).uppercase(Locale.getDefault())
                    weatherIcon.text = weatherSymbol(code)
                    applyAtmosphere(code)
                } else {
                    temperatureView.text = "--°"
                    conditionView.text = "WEATHER UNAVAILABLE"
                    applyAtmosphere(null)
                }
            }
        }
    }

    private fun weatherSymbol(code: Int) = when (code) {
        0 -> "☀"
        1, 2 -> "◐"
        3 -> "☁"
        45, 48 -> "≋"
        in 51..67, in 80..82 -> "☂"
        in 71..77 -> "❄"
        in 95..99 -> "ϟ"
        else -> "◌"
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
        else -> "Current weather"
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
