# Smart Home Dashboard

A native Android dashboard for Android 10+ devices, designed for landscape, hands-free use.

## Features
- Large live clock and date
- Ahmedabad weather via Open-Meteo
- Ahmedabad/Gujarat news headlines via Google News RSS
- Voice input for dashboard commands
- Quick launch for Google Assistant and Spotify
- Keeps the display awake while the dashboard is open

## Build
Open this repository in Android Studio with JDK 17 and Android Gradle Plugin 8.7.3. Sync Gradle, then build the `app` debug variant.

## Notes
The app keeps the screen awake only while it is in the foreground. Android does not permit an ordinary app to continuously listen for a wake word in the background; use the device's built-in Google Assistant hotword support for that. Spotify is launched as an app/deep link; direct playback control requires Spotify's supported SDK/API and user authorization. Weather coordinates are currently configured for Ahmedabad, Gujarat.
