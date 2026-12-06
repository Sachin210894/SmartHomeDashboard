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
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private lateinit var clockView: TextView
    private lateinit var temperatureView: TextView
    private lateinit var statusView: TextView

    companion object {
        private const val LAT = 23.0225
        private const val LON = 72.5714
        private val WHITE = Color.rgb(245, 249, 255)
        private val CYAN = Color.rgb(125, 220, 241)
        private val MUTED = Color.rgb(133, 158, 185)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        buildMinimalDisplay()
        updateClock()
        refreshTemperature()
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                updateClock()
                window.decorView.postDelayed(this, 1000L)
            }
        }, 1000L)
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                refreshTemperature()
                window.decorView.postDelayed(this, 15 * 60 * 1000L)
            }
        }, 15 * 60 * 1000L)
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun buildMinimalDisplay() {
        val compact = resources.configuration.screenHeightDp < 390
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 25, 46), Color.rgb(3, 9, 20), Color.rgb(10, 29, 49))
            )
        }

        val timeGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        timeGroup.addView(TextView(this).apply {
            text = "TIME"
            textSize = if (compact) 11f else 13f
            setTextColor(CYAN)
            letterSpacing = 0.28f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
        })
        clockView = TextView(this).apply {
            text = "--:--"
            textSize = if (compact) 72f else 104f
            setTextColor(WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = -0.055f
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(
                if (compact) 54 else 72, if (compact) 82 else 112, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP
            )
        }
        timeGroup.addView(clockView)
        root.addView(timeGroup, LinearLayout.LayoutParams(0, -1, 1.25f))

        val divider = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(Color.TRANSPARENT, Color.rgb(67, 111, 145), Color.TRANSPARENT)
            )
        }
        root.addView(divider, LinearLayout.LayoutParams(dp(1), dp(if (compact) 105 else 150)).apply {
            leftMargin = dp(12)
            rightMargin = dp(12)
        })

        val temperatureGroup = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        temperatureGroup.addView(TextView(this).apply {
            text = "AHMEDABAD"
            textSize = if (compact) 11f else 13f
            setTextColor(CYAN)
            letterSpacing = 0.22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            includeFontPadding = false
        })
        temperatureView = TextView(this).apply {
            text = "--°"
            textSize = if (compact) 72f else 104f
            setTextColor(WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = -0.04f
            gravity = Gravity.CENTER
            includeFontPadding = false
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(
                if (compact) 54 else 72, if (compact) 82 else 112, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP
            )
        }
        temperatureGroup.addView(temperatureView)
        statusView = TextView(this).apply {
            text = "CURRENT TEMPERATURE"
            textSize = if (compact) 9f else 10f
            setTextColor(MUTED)
            letterSpacing = 0.13f
            gravity = Gravity.CENTER
            includeFontPadding = false
        }
        temperatureGroup.addView(statusView)
        root.addView(temperatureGroup, LinearLayout.LayoutParams(0, -1, 1f))

        setContentView(root)
    }

    private fun updateClock() {
        clockView.text = SimpleDateFormat("h:mm", Locale.getDefault()).format(Date())
    }

    private fun refreshTemperature() {
        executor.execute {
            val result = runCatching {
                val endpoint = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m&timezone=Asia%2FKolkata"
                )
                val connection = endpoint.openConnection() as HttpURLConnection
                connection.connectTimeout = 10000
                connection.readTimeout = 10000
                try {
                    val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
                    json.getJSONObject("current").getDouble("temperature_2m").toInt().toString() + "°"
                } finally {
                    connection.disconnect()
                }
            }
            runOnUiThread {
                if (result.isSuccess) {
                    temperatureView.text = result.getOrThrow()
                    statusView.text = "CURRENT TEMPERATURE"
                } else {
                    temperatureView.text = "--°"
                    statusView.text = "WEATHER UNAVAILABLE"
                }
            }
        }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
