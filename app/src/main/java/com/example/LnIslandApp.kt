package com.example

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import com.example.data.IslandEventBus
import com.example.data.SettingsRepository

class LnIslandApp : Application() {

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var eventBus: IslandEventBus
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        eventBus = IslandEventBus(settingsRepository)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                TEST_CHANNEL_ID,
                getString(R.string.test_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = getString(R.string.test_channel_desc)
                enableVibration(true)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val TEST_CHANNEL_ID = "ln_island_test_channel"
    }
}
