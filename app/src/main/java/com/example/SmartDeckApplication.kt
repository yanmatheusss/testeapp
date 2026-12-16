package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.example.data.local.SmartDeckDatabase
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.remote.server.LanWebServer
import com.example.data.remote.server.RemoteHostingManager
import com.example.data.remote.weather.OpenMeteoAirQualityApi
import com.example.data.remote.weather.OpenMeteoForecastApi
import com.example.data.remote.weather.OpenMeteoGeocodingApi
import com.example.data.remote.weather.SatelliteRepository
import com.example.data.remote.weather.WindyPointForecastService
import com.example.data.repository.CalendarRepository
import com.example.data.repository.NewsRepository
import com.example.data.repository.WeatherRepository
import com.example.system.AlertSoundPlayer
import com.example.system.AmbientLightMonitor
import com.example.system.BatteryStatusMonitor
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Battery & radio optimized OkHttpClient with disk HTTP cache, redirects and proper User-Agent
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(Cache(File(appContext.cacheDir, "smart_deck_http_cache"), 32L * 1024L * 1024L))
        .followRedirects(true)
        .followSslRedirects(true)
        .addInterceptor { chain ->
            val req = chain.request()
            val next = if (req.header("User-Agent") == null) {
                req.newBuilder()
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 Chrome/124.0.0.0 SmartDeck/1.5.1"
                    )
                    .build()
            } else {
                req
            }
            chain.proceed(next)
        }
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    private val airQualityApi: OpenMeteoAirQualityApi = Retrofit.Builder()
        .baseUrl("https://air-quality-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoAirQualityApi::class.java)

    val database: SmartDeckDatabase = SmartDeckDatabase.getInstance(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)

    val windyService: WindyPointForecastService = WindyPointForecastService(okHttpClient)
    val satelliteRepository: SatelliteRepository = SatelliteRepository(
        context = appContext,
        okHttpClient = okHttpClient,
        windyService = windyService,
        settingsDataStore = settingsDataStore
    )

    val weatherRepository: WeatherRepository = WeatherRepository(
        context = appContext,
        cityDao = database.favoriteCityDao(),
        forecastApi = forecastApi,
        geocodingApi = geocodingApi,
        windyService = windyService,
        settingsDataStore = settingsDataStore,
        moshi = moshi,
        airQualityApi = airQualityApi
    )

    val calendarRepository: CalendarRepository = CalendarRepository(
        context = appContext,
        eventDao = database.calendarEventDao()
    )

    val newsRepository: NewsRepository = NewsRepository(
        okHttpClient = okHttpClient,
        newsDao = database.newsArticleDao()
    )

    val ambientLightMonitor: AmbientLightMonitor = AmbientLightMonitor(appContext)
    val batteryStatusMonitor: BatteryStatusMonitor = BatteryStatusMonitor(appContext)
    val alertSoundPlayer: AlertSoundPlayer = AlertSoundPlayer(appContext)
    val remoteHostingManager: RemoteHostingManager = RemoteHostingManager(
        context = appContext,
        httpClient = okHttpClient
    )

    val lanWebServer: LanWebServer = LanWebServer(
        context = appContext,
        settingsDataStore = settingsDataStore,
        weatherRepository = weatherRepository,
        calendarRepository = calendarRepository,
        newsRepository = newsRepository,
        remoteHostingManager = remoteHostingManager
    )
}

class SmartDeckApplication : Application(), ImageLoaderFactory {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.lanWebServer.start(8765)
        createNotificationChannels()
        installCrashRecoveryHandler()
    }

    override fun newImageLoader(): ImageLoader {
        return ImageLoader.Builder(this)
            .okHttpClient { container.okHttpClient }
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .respectCacheHeaders(false)
            .build()
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val reminders = NotificationChannel(
                CHANNEL_REMINDERS,
                getString(R.string.notif_channel_reminders_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = getString(R.string.notif_channel_reminders_desc)
            }
            val boot = NotificationChannel(
                CHANNEL_BOOT,
                getString(R.string.notif_channel_boot_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = getString(R.string.notif_channel_boot_desc)
            }
            val keepAlive = NotificationChannel(
                CHANNEL_KEEPALIVE,
                getString(R.string.notif_channel_keepalive_name),
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = getString(R.string.notif_channel_keepalive_desc)
                setShowBadge(false)
            }
            nm.createNotificationChannel(reminders)
            nm.createNotificationChannel(boot)
            nm.createNotificationChannel(keepAlive)
        }
    }

    private fun installCrashRecoveryHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        val prefs = getSharedPreferences("smart_deck_recovery", MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val lastCrash = prefs.getLong("last_crash_ms", 0L)
            val now = System.currentTimeMillis()
            if (now - lastCrash > 8_000L) {
                prefs.edit().putLong("last_crash_ms", now).apply()
                runCatching {
                    val restartIntent = Intent(this, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        putExtra("recovered_from_crash", true)
                    }
                    val pi = PendingIntent.getActivity(
                        this,
                        9091,
                        restartIntent,
                        PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val am = getSystemService(Context.ALARM_SERVICE) as? AlarmManager
                    am?.set(AlarmManager.RTC_WAKEUP, System.currentTimeMillis() + 500L, pi)
                }
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "smart_deck_reminders"
        const val CHANNEL_BOOT = "smart_deck_boot"
        const val CHANNEL_KEEPALIVE = "smart_deck_keepalive"
    }
}
