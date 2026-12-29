package br.com.escudo.chamadas

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import br.com.escudo.chamadas.data.EscudoPrefs

class EscudoApp : Application() {
    lateinit var prefs: EscudoPrefs
        private set

    override fun onCreate() {
        super.onCreate()
        prefs = EscudoPrefs(this)
        createNotificationChannel()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_BLOCKED_CALLS,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val CHANNEL_BLOCKED_CALLS = "escudo_blocked_calls"
    }
}
