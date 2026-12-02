package com.sachin.smarthomedashboard

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ComponentName
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.media.session.MediaSessionManager
import android.provider.Settings
import android.widget.ImageView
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
    private lateinit var weatherIcon: TextView
    private lateinit var forecastStrip: LinearLayout
    private lateinit var sunriseSunset: TextView
    private lateinit var newsTicker: TextView
    private lateinit var updateLabel: TextView
    private lateinit var newsMeta: TextView
    private lateinit var spotifyTrack: TextView
    private lateinit var spotifyArtist: TextView
    private lateinit var spotifyStatus: TextView
    private lateinit var spotifyTitle: TextView
    private lateinit var spotifyArtist: TextView
    private lateinit var spotifyStatus: TextView
    private lateinit var spotifyPlay: TextView
    private lateinit var spotifyArt: ImageView
    private var spotifyController: MediaController? = null
    private var newsHeadlines: List<String> = emptyList()
    private var newsIndex = 0

    private val spotifyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val title = intent?.getStringExtra("title").orEmpty()
            val artist = intent?.getStringExtra("artist").orEmpty()
            val active = intent?.getBooleanExtra("active", false) ?: false
            if (active && title.isNotBlank()) {
                spotifyTrack.text = title
                spotifyArtist.text = artist.ifBlank { "Spotify" }
                spotifyStatus.text = "●  PLAYING ON THIS DEVICE"
                spotifyStatus.setTextColor(CYAN)
            } else {
                spotifyTrack.text = "Nothing playing"
                spotifyArtist.text = "Start music in Spotify"
                spotifyStatus.text = "SPOTIFY IS NOT PLAYING"
                spotifyStatus.setTextColor(MUTED)
            }
        }
    }

    companion object {
        private const val LAT = 23.0225
        private const val LON = 72.5714
        private val BG = Color.rgb(4, 10, 22)
        private val MUTED = Color.rgb(145, 164, 190)
        private val CYAN = Color.rgb(112, 218, 239)
        private val WHITE = Color.rgb(244, 248, 255)
        private val LINE = Color.rgb(39, 60, 86)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        buildDashboard()
        val mediaFilter = IntentFilter(SpotifyMediaListener.ACTION_UPDATE)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(spotifyReceiver, mediaFilter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(spotifyReceiver, mediaFilter)
        }
        updateClock()
        refreshDashboard()
        refreshSpotify()
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                if (newsHeadlines.isNotEmpty()) showCurrentHeadline()
                window.decorView.postDelayed(this, 12_000L)
            }
        }, 12_000L)
        window.decorView.postDelayed(object : Runnable {
            override fun run() {
                refreshSpotify()
                window.decorView.postDelayed(this, 2_000L)
            }
        }, 2_000L)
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
        val h = resources.configuration.screenHeightDp
        val compact = h < 390
        val ultraCompact = h < 330
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(if (compact) 18 else 30), dp(if (compact) 8 else 14),
                dp(if (compact) 18 else 30), dp(if (compact) 6 else 10))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(8, 25, 47), Color.rgb(4, 10, 22), Color.rgb(9, 24, 43)))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(text("N E S T", 15f, WHITE, true).apply { letterSpacing = 0.18f },
            LinearLayout.LayoutParams(0, dp(25), 1f))
        header.addView(text("SMART HOME   /   AHMEDABAD", 9f, MUTED, true).apply {
            gravity = Gravity.END
            letterSpacing = 0.12f
        })
        root.addView(header, LinearLayout.LayoutParams(-1, dp(25)))
        val accent = View(this).apply {
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(CYAN, Color.TRANSPARENT))
        }
        root.addView(accent, LinearLayout.LayoutParams(dp(86), dp(2)).apply {
            topMargin = dp(if (compact) 3 else 7)
            bottomMargin = dp(if (compact) 5 else 9)
        })

        // Weighted hero keeps every section inside the available landscape height.
        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val timeColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), 0, dp(12), 0)
        }
        greetingView = text("GOOD AFTERNOON", 12f, CYAN, true).apply { letterSpacing = 0.16f }
        timeColumn.addView(greetingView)
        clockView = text("--:--", if (compact) 54f else 76f, WHITE, false).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = -0.045f
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(38, if (compact) 58 else 82, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        timeColumn.addView(clockView)
        dateView = text("Loading date…", if (compact) 13f else 17f, WHITE, true).apply {
            letterSpacing = 0.015f
        }
        timeColumn.addView(dateView)
        timeColumn.addView(text("✦   AHMEDABAD, INDIA", 10f, CYAN, true).apply {
            letterSpacing = 0.07f
            setPadding(0, dp(if (compact) 7 else 13), 0, 0)
        })
        hero.addView(timeColumn, LinearLayout.LayoutParams(0, -1, 1.12f))

        val weatherCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(if (compact) 13 else 20), dp(if (compact) 9 else 15),
                dp(if (compact) 13 else 20), dp(if (compact) 9 else 15))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(27, 61, 91), Color.rgb(13, 30, 53))).apply {
                cornerRadius = dp(24).toFloat()
                setStroke(dp(1), Color.rgb(56, 91, 122))
            }
        }
        val weatherTop = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        weatherTop.addView(text("WEATHER", 10f, CYAN, true), LinearLayout.LayoutParams(0, -2, 1f))
        weatherTop.addView(text("LIVE CONDITIONS", 8f, MUTED, true))
        weatherCard.addView(weatherTop)
        val weatherMain = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        weatherIcon = text("☀", if (compact) 27f else 37f, CYAN, false)
        weatherMain.addView(weatherIcon, LinearLayout.LayoutParams(dp(if (compact) 38 else 50), -2))
        weatherTemp = text("--°", if (compact) 42f else 56f, WHITE, false).apply {
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            maxLines = 1
            setAutoSizeTextTypeUniformWithConfiguration(30, if (compact) 46 else 60, 1,
                android.util.TypedValue.COMPLEX_UNIT_SP)
        }
        weatherMain.addView(weatherTemp)
        weatherCard.addView(weatherMain)
        weatherSummary = text("Connecting to local weather…", if (compact) 11f else 14f, WHITE, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        weatherCard.addView(weatherSummary)
        weatherCard.addView(View(this).apply { setBackgroundColor(LINE) },
            LinearLayout.LayoutParams(-1, dp(1)).apply {
                topMargin = dp(if (compact) 6 else 10)
                bottomMargin = dp(if (compact) 5 else 8)
            })
        weatherDetails = text("HUMIDITY  —    WIND  —", if (compact) 8f else 10f, MUTED, true).apply {
            maxLines = 1
        }
        weatherCard.addView(weatherDetails)
        sunriseSunset = text("SUNRISE  —    SUNSET  —", if (compact) 8f else 9f, MUTED, true).apply {
            maxLines = 1
            setPadding(0, dp(4), 0, 0)
        }
        weatherCard.addView(sunriseSunset)
        hero.addView(weatherCard, LinearLayout.LayoutParams(0, -1, 1f).apply {
            leftMargin = dp(if (compact) 9 else 15)
        })
        root.addView(hero, LinearLayout.LayoutParams(-1, 0, 1f))

        val forecastPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(15), dp(if (compact) 7 else 10), dp(15), dp(if (compact) 5 else 8))
            background = GradientDrawable().apply {
                cornerRadius = dp(17).toFloat()
                setColor(Color.rgb(10, 23, 40))
                setStroke(dp(1), Color.rgb(35, 56, 81))
            }
        }
        forecastPanel.addView(text("5-DAY OUTLOOK", 9f, CYAN, true).apply { letterSpacing = 0.12f })
        forecastStrip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        forecastPanel.addView(forecastStrip, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(forecastPanel, LinearLayout.LayoutParams(-1,
            dp(if (ultraCompact) 52 else if (compact) 60 else 70)).apply {
            topMargin = dp(if (compact) 5 else 8)
        })

        // Compact Now Playing strip: Spotify artwork, metadata and media transport.
        val musicPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(7), dp(14), dp(7))
            background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(Color.rgb(24, 43, 62), Color.rgb(12, 27, 45))).apply {
                cornerRadius = dp(16).toFloat()
                setStroke(dp(1), Color.rgb(48, 76, 96))
            }
        }
        spotifyArt = ImageView(this).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setImageResource(android.R.drawable.ic_media_play)
            background = GradientDrawable().apply {
                cornerRadius = dp(8).toFloat()
                setColor(Color.rgb(37, 63, 79))
            }
            clipToOutline = true
        }
        musicPanel.addView(spotifyArt, LinearLayout.LayoutParams(dp(if (compact) 38 else 46), dp(if (compact) 38 else 46)))
        val musicInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, dp(5), 0)
        }
        musicInfo.addView(text("NOW PLAYING  •  SPOTIFY", 8f, CYAN, true))
        spotifyTitle = text("Connect your listening", if (compact) 11f else 13f, WHITE, true).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        musicInfo.addView(spotifyTitle)
        spotifyArtist = text("Open Spotify to start music", 9f, MUTED, false).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        musicInfo.addView(spotifyArtist)
        musicPanel.addView(musicInfo, LinearLayout.LayoutParams(0, -1, 1f))
        spotifyStatus = text("NOT CONNECTED", 7f, MUTED, true).apply { gravity = Gravity.END }
        musicPanel.addView(spotifyStatus)
        val musicControls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8), 0, 0, 0)
        }
        val previous = text("|◀", 14f, WHITE, true).apply {
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setOnClickListener { spotifyController?.transportControls?.skipToPrevious() }
        }
        spotifyPlay = text("▶", 17f, CYAN, true).apply {
            setPadding(dp(7), dp(8), dp(7), dp(8))
            setOnClickListener {
                spotifyController?.let { controller ->
                    if (controller.playbackState?.state == PlaybackState.STATE_PLAYING)
                        controller.transportControls.pause()
                    else controller.transportControls.play()
                }
            }
        }
        val next = text("▶|", 14f, WHITE, true).apply {
            setPadding(dp(5), dp(8), dp(5), dp(8))
            setOnClickListener { spotifyController?.transportControls?.skipToNext() }
        }
        musicControls.addView(previous)
        musicControls.addView(spotifyPlay)
        musicControls.addView(next)
        musicPanel.addView(musicControls)
        musicPanel.setOnClickListener {
            if (!isNotificationAccessEnabled()) {
                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            } else if (spotifyController == null) {
                packageManager.getLaunchIntentForPackage("com.spotify.music")?.let { startActivity(it) }
            }
        }
        root.addView(musicPanel, LinearLayout.LayoutParams(-1, dp(if (ultraCompact) 54 else if (compact) 58 else 66)).apply {
            topMargin = dp(if (compact) 5 else 8)
        })

        val newsPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(17), dp(if (compact) 8 else 12), dp(17), dp(if (compact) 8 else 12))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(16, 34, 56), Color.rgb(10, 23, 40))).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(43, 67, 94))
            }
        }
        val newsHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        newsHeader.addView(text("THE DAILY BRIEF", 10f, CYAN, true),
            LinearLayout.LayoutParams(0, -2, 1f))
        updateLabel = text("●  CONNECTING", 8f, MUTED, true).apply { gravity = Gravity.END }
        newsHeader.addView(updateLabel)
        newsPanel.addView(newsHeader)
        newsTicker = text("Bringing you the latest local headlines…", if (compact) 12f else 15f, WHITE, true).apply {
            maxLines = 2
            minLines = 2
            isSingleLine = false
            ellipsize = android.text.TextUtils.TruncateAt.END
            setLineSpacing(dp(2).toFloat(), 1f)
            setPadding(0, dp(5), 0, 0)
        }
        newsPanel.addView(newsTicker, LinearLayout.LayoutParams(-1, 0, 1f))
        newsMeta = text("AHMEDABAD  •  GUJARAT  •  LOCAL NEWS", 7f, MUTED, true).apply {
            letterSpacing = 0.08f
        }
        newsPanel.addView(newsMeta)
        val mediaPanel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(12), dp(if (compact) 7 else 10), dp(12), dp(if (compact) 7 else 10))
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(Color.rgb(24, 43, 64), Color.rgb(13, 27, 45))).apply {
                cornerRadius = dp(18).toFloat()
                setStroke(dp(1), Color.rgb(49, 75, 102))
            }
        }
        mediaPanel.addView(text("♫  SPOTIFY  /  NOW PLAYING", 8f, CYAN, true))
        spotifyTrack = text("Waiting for Spotify", if (compact) 11f else 13f, WHITE, true).apply {
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(5), 0, dp(2))
        }
        mediaPanel.addView(spotifyTrack)
        spotifyArtist = text("Open Spotify to show your music", if (compact) 8f else 9f, MUTED, false).apply {
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
        }
        mediaPanel.addView(spotifyArtist)
        spotifyStatus = text("MEDIA ACCESS NOT CONNECTED", 7f, MUTED, true).apply {
            setPadding(0, dp(5), 0, 0)
        }
        mediaPanel.addView(spotifyStatus)

        val bottomRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val panelHeight = dp(if (ultraCompact) 76 else if (compact) 86 else 102)
        bottomRow.addView(newsPanel, LinearLayout.LayoutParams(0, panelHeight, 1.9f))
        bottomRow.addView(mediaPanel, LinearLayout.LayoutParams(0, panelHeight, 1f).apply {
            leftMargin = dp(if (compact) 6 else 9)
        })
        root.addView(bottomRow, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(if (compact) 5 else 8)
        })

        val footer = text("A CALMER WAY TO STAY CONNECTED", 8f, Color.rgb(91, 116, 145), true).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.16f
        }
        root.addView(footer, LinearLayout.LayoutParams(-1, dp(if (compact) 15 else 19)))
        setContentView(root)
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
        dateView.text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale.getDefault()).format(now).uppercase(Locale.getDefault())
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        greetingView.text = when (hour) {
            in 5..11 -> "GOOD MORNING"
            in 12..16 -> "GOOD AFTERNOON"
            in 17..20 -> "GOOD EVENING"
            else -> "GOOD NIGHT"
        }
    }

    private fun isNotificationAccessEnabled(): Boolean {
        val enabled = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.contains(packageName)
    }

    private fun refreshSpotify() {
        try {
            if (!isNotificationAccessEnabled()) {
                spotifyController = null
                spotifyTitle.text = "Allow media access to connect"
                spotifyArtist.text = "Tap this panel to enable Android access"
                spotifyStatus.text = "SETUP REQUIRED"
                spotifyPlay.text = "▶"
                return
            }
            val manager = getSystemService(MEDIA_SESSION_SERVICE) as MediaSessionManager
            val controller = manager.getActiveSessions(ComponentName(this, SpotifyNotificationListener::class.java))
                .firstOrNull { it.packageName == "com.spotify.music" }
            spotifyController = controller
            if (controller == null) {
                spotifyTitle.text = "Ready for your music"
                spotifyArtist.text = "Open Spotify and start playing"
                spotifyStatus.text = "WAITING"
                spotifyPlay.text = "▶"
                spotifyArt.setImageResource(android.R.drawable.ic_media_play)
                return
            }
            val metadata = controller.metadata
            spotifyTitle.text = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Spotify"
            val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: " "
            val album = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
            spotifyArtist.text = listOf(artist, album).filter { it.isNotBlank() }.joinToString("  •  ")
            val playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING
            spotifyStatus.text = if (playing) "PLAYING" else "PAUSED"
            spotifyPlay.text = if (playing) "Ⅱ" else "▶"
            val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            if (art != null) spotifyArt.setImageBitmap(art)
            else spotifyArt.setImageResource(android.R.drawable.ic_media_play)
        } catch (_: SecurityException) {
            spotifyStatus.text = "ALLOW ACCESS"
        } catch (_: Exception) {
            spotifyStatus.text = "UNAVAILABLE"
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
                    weatherDetails.text = "HUMIDITY  ${it.humidity}%     WIND  ${it.wind} KM/H"
                    weatherIcon.text = weatherSymbol(it.code)
                    sunriseSunset.text = "SUNRISE  ${it.sunrise}     SUNSET  ${it.sunset}"
                    renderForecast(it.forecast)
                } ?: run {
                    weatherTemp.text = "--°"
                    weatherSummary.text = "Weather unavailable • check internet"
                    weatherDetails.text = "LIVE WEATHER DATA NOT RECEIVED"
                    sunriseSunset.text = "RETRYING IN 15 MIN"
                    forecastStrip.removeAllViews()
                }
                news.getOrNull()?.let { headlines ->
                    newsHeadlines = headlines
                    newsIndex = 0
                    showCurrentHeadline()
                }
                updateLabel.text = "●  UPDATED  " +
                    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
            }
        }
    }

    private data class ForecastDay(val day: String, val symbol: String, val high: Int, val low: Int)

    private data class Weather(
        val temperature: String,
        val summary: String,
        val humidity: Int,
        val wind: Int,
        val code: Int,
        val sunrise: String,
        val sunset: String,
        val forecast: List<ForecastDay>
    )

    private fun renderForecast(days: List<ForecastDay>) {
        forecastStrip.removeAllViews()
        days.forEach { day ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            item.addView(text(day.day, 10f, MUTED, true))
            item.addView(text(day.symbol, 17f, CYAN, false))
            item.addView(text("${day.high}° / ${day.low}°", 10f, WHITE, true))
            forecastStrip.addView(item, LinearLayout.LayoutParams(0, -1, 1f))
        }
    }

    private fun getWeather(): Weather {
        val url = URL("https://api.open-meteo.com/v1/forecast?latitude=$LAT&longitude=$LON&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset&forecast_days=5&timezone=auto")
        val connection = url.openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        try {
            val response = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val current = response.getJSONObject("current")
            val daily = response.getJSONObject("daily")
            val dates = daily.getJSONArray("time")
            val codes = daily.getJSONArray("weather_code")
            val highs = daily.getJSONArray("temperature_2m_max")
            val lows = daily.getJSONArray("temperature_2m_min")
            val forecast = (0 until dates.length()).map { index ->
                val date = java.time.LocalDate.parse(dates.getString(index))
                ForecastDay(
                    date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()).uppercase(Locale.getDefault()),
                    weatherSymbol(codes.getInt(index)),
                    highs.getDouble(index).toInt(),
                    lows.getDouble(index).toInt()
                )
            }
            val sunrise = daily.getJSONArray("sunrise").getString(0).substringAfter("T")
            val sunset = daily.getJSONArray("sunset").getString(0).substringAfter("T")
            val code = current.getInt("weather_code")
            return Weather(
                "${current.getDouble("temperature_2m").toInt()}°",
                weatherDescription(code),
                current.getInt("relative_humidity_2m"),
                current.getDouble("wind_speed_10m").toInt(),
                code,
                sunrise,
                sunset,
                forecast
            )
        } finally {
            connection.disconnect()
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
        else -> "Current conditions"
    }

    private fun showCurrentHeadline() {
        if (newsHeadlines.isEmpty()) return
        newsTicker.text = newsHeadlines[newsIndex]
        newsMeta.text = "LOCAL HEADLINE  •  ${newsIndex + 1} OF ${newsHeadlines.size}"
        newsIndex = (newsIndex + 1) % newsHeadlines.size
    }

    private fun getNews(): List<String> {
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
            return headlines.distinct().take(8).ifEmpty {
                listOf("No local headlines available right now.")
            }
        } finally {
            connection.disconnect()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(spotifyReceiver) }
        executor.shutdownNow()
        super.onDestroy()
    }
}
