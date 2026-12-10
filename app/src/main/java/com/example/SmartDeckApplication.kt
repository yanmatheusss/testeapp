package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.SmartDeckDatabase
import com.example.data.local.prefs.SettingsDataStore
import com.example.data.remote.server.LanWebServer
import com.example.data.remote.weather.OpenMeteoForecastApi
import com.example.data.remote.weather.OpenMeteoGeocodingApi
import com.example.data.repository.CalendarRepository
import com.example.data.repository.SmartHomeRepository
import com.example.data.repository.WeatherRepository
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext

    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    // Battery-optimized OkHttpClient (no verbose body/header logging overhead)
    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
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

    val database: SmartDeckDatabase = SmartDeckDatabase.getInstance(appContext)
    val settingsDataStore: SettingsDataStore = SettingsDataStore(appContext)

    val weatherRepository: WeatherRepository = WeatherRepository(
        context = appContext,
        cityDao = database.favoriteCityDao(),
        forecastApi = forecastApi,
        geocodingApi = geocodingApi,
        settingsDataStore = settingsDataStore,
        moshi = moshi
    )

    val calendarRepository: CalendarRepository = CalendarRepository(
        context = appContext,
        eventDao = database.calendarEventDao()
    )

    val smartHomeRepository: SmartHomeRepository = SmartHomeRepository(
        okHttpClient = okHttpClient,
        moshi = moshi
    )

    val lanWebServer: LanWebServer = LanWebServer(
        context = appContext,
        settingsDataStore = settingsDataStore,
        weatherRepository = weatherRepository,
        calendarRepository = calendarRepository,
        smartHomeRepository = smartHomeRepository
    )
}

class SmartDeckApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.lanWebServer.start(8765)
        createNotificationChannels()
        installCrashRecoveryHandler()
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
            nm.createNotificationChannel(reminders)
            nm.createNotificationChannel(boot)
        }
    }

    private fun installCrashRecoveryHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        val prefs = getSharedPreferences("smart_deck_recovery", MODE_PRIVATE)
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            val lastCrash = prefs.getLong("last_crash_ms", 0L)
            val now = System.currentTimeMillis()
            if (now - lastCrash > 15_000L) {
                prefs.edit().putLong("last_crash_ms", now).apply()
                val restartIntent = Intent(this, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    putExtra("recovered_from_crash", true)
                }
                runCatching { startActivity(restartIntent) }
            }
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }

    companion object {
        const val CHANNEL_REMINDERS = "smart_deck_reminders"
        const val CHANNEL_BOOT = "smart_deck_boot"
    }
}
