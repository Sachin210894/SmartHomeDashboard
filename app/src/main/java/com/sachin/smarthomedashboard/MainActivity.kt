package com.sachin.smarthomedashboard

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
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
    private lateinit var weatherView: TextView
    private lateinit var newsView: TextView
    private lateinit var statusView: TextView

    companion object {
        private const val REQUEST_SPEECH = 401
        private const val REQUEST_AUDIO = 402
        private const val LAT = 23.0225
        private const val LON = 72.5714
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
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

    private fun buildDashboard() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(26, 16, 26, 16)
            setBackgroundColor(Color.rgb(7, 17, 31))
        }
        val header = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        header.addView(label("SMART HOME DASHBOARD", 16f, Color.rgb(125, 211, 252)), LinearLayout.LayoutParams(0, -2, 1f))
        statusView = label("AHMEDABAD • LIVE", 12f, Color.LTGRAY)
        header.addView(statusView)
        root.addView(header)
        clockView = label("--:--", 72f, Color.WHITE).apply { gravity = Gravity.CENTER }
        root.addView(clockView, LinearLayout.LayoutParams(-1, 0, 1.1f))
        dateView = label("", 19f, Color.LTGRAY).apply { gravity = Gravity.CENTER }
        root.addView(dateView)

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val weatherPanel = panel()
        weatherPanel.addView(label("WEATHER", 14f, Color.rgb(125, 211, 252)))
        weatherView = label("Loading weather…", 18f, Color.WHITE)
        weatherPanel.addView(weatherView)
        row.addView(weatherPanel, LinearLayout.LayoutParams(0, -1, 0.9f))
        val newsPanel = panel()
        newsPanel.addView(label("LOCAL NEWS • GUJARAT", 14f, Color.rgb(125, 211, 252)))
        newsView = label("Loading headlines…", 15f, Color.WHITE)
        val scroll = ScrollView(this)
        scroll.addView(newsView)
        newsPanel.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        row.addView(View(this), LinearLayout.LayoutParams(12, 1))
        row.addView(newsPanel, LinearLayout.LayoutParams(0, -1, 1.1f))
        root.addView(row, LinearLayout.LayoutParams(-1, 0, 1f))

        val controls = LinearLayout(this).apply { gravity = Gravity.CENTER }
        controls.addView(action("VOICE COMMAND") { listen() })
        controls.addView(action("GOOGLE ASSISTANT") { openAssistant() })
        controls.addView(action("SPOTIFY") { openSpotify() })
        controls.addView(action("REFRESH") { refreshDashboard() })
        root.addView(controls)
        setContentView(root)
    }

    private fun panel() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(16, 12, 16, 12)
        setBackgroundColor(Color.rgb(16, 32, 51))
    }

    private fun label(value: String, size: Float, color: Int) = TextView(this).apply {
        text = value; textSize = size; setTextColor(color); setPadding(4, 5, 4, 5)
    }

    private fun action(value: String, callback: () -> Unit) = Button(this).apply {
        text = value; textSize = 10f; setOnClickListener { callback() }
    }

    private fun updateClock() {
        val now = Date()
        clockView.text = SimpleDateFormat("hh:mm:ss a", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now)
    }

    private fun refreshDashboard() {
        statusView.text = "UPDATING…"
        executor.execute {
            val weather = runCatching { getWeather() }.getOrElse { "Weather unavailable. Check internet." }
            val news = runCatching { getNews() }.getOrElse { "News unavailable. Check internet." }
            runOnUiThread {
                weatherView.text = weather
                newsView.text = news
                statusView.text = "AHMEDABAD • UPDATED " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date())
            }
        }
    }

    private fun getWeather(): String {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m")
        val c = url.openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000
        val current = JSONObject(c.inputStream.bufferedReader().use { it.readText() }).getJSONObject("current")
        c.disconnect()
        val temp = current.getDouble("temperature_2m").toInt()
        val feels = current.getDouble("apparent_temperature").toInt()
        val humidity = current.getInt("relative_humidity_2m")
        val wind = current.getDouble("wind_speed_10m").toInt()
        return temp.toString() + "°C • Feels like " + feels + "°C\nHumidity " + humidity + "% • Wind " + wind + " km/h\n" + weatherDescription(current.getInt("weather_code"))
    }

    private fun weatherDescription(code: Int) = when (code) {
        0 -> "Clear sky"
        1, 2 -> "Mostly clear / partly cloudy"
        3 -> "Overcast"
        45, 48 -> "Fog"
        in 51..67 -> "Drizzle or rain"
        in 71..77 -> "Snow"
        in 80..82 -> "Rain showers"
        in 95..99 -> "Thunderstorm"
        else -> "Current conditions"
    }

    private fun getNews(): String {
        val c = URL("https://news.google.com/rss/search?q=Ahmedabad+OR+Gujarat&hl=en-IN&gl=IN&ceid=IN:en").openConnection() as HttpURLConnection
        c.connectTimeout = 10000; c.readTimeout = 10000
        c.setRequestProperty("User-Agent", "SmartHomeDashboard/1.0")
        val parser = XmlPullParserFactory.newInstance().newPullParser()
        parser.setInput(c.inputStream, "UTF-8")
        val items = mutableListOf<String>()
        var inItem = false
        var inTitle = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && items.size < 8) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "item" -> inItem = true
                    "title" -> if (inItem) inTitle = true
                }
                XmlPullParser.TEXT -> if (inItem && inTitle && parser.text.isNotBlank()) items.add("• " + parser.text.trim())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "title" -> inTitle = false
                    "item" -> inItem = false
                }
            }
            event = parser.next()
        }
        c.disconnect()
        return if (items.isEmpty()) "No headlines available." else items.joinToString("\n\n")
    }

    private fun listen() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), REQUEST_AUDIO)
            return
        }
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say weather, news, music, or assistant")
        }
        try { startActivityForResult(i, REQUEST_SPEECH) }
        catch (_: ActivityNotFoundException) { statusView.text = "Speech recognition is not available" }
    }

    @Deprecated("Legacy callback retained for Android 10+ compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_SPEECH && resultCode == RESULT_OK) {
            val phrase = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty().lowercase()
            when {
                "weather" in phrase || "news" in phrase -> refreshDashboard()
                "music" in phrase || "spotify" in phrase || "play" in phrase -> openSpotify()
                "assistant" in phrase || "google" in phrase -> openAssistant()
                else -> statusView.text = "Heard: " + phrase
            }
        }
    }

    private fun openAssistant() {
        try { startActivity(Intent(Intent.ACTION_ASSIST)) }
        catch (_: Exception) {
            try { startActivity(Intent(Intent.ACTION_VOICE_COMMAND).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            catch (_: Exception) { statusView.text = "Google Assistant is not available" }
        }
    }

    private fun openSpotify() {
        try {
            val launch = packageManager.getLaunchIntentForPackage("com.spotify.music")
            if (launch != null) startActivity(launch)
            else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/")))
        } catch (_: Exception) { statusView.text = "Spotify could not be opened" }
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }
}
