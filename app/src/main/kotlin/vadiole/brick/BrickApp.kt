package vadiole.brick

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import vadiole.brick.session.SessionEngine
import vadiole.brick.session.SessionNotification
import vadiole.brick.session.SessionStore
import vadiole.brick.widget.BrickWidget

class BrickApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val store = SessionStore(this)
        engine = SessionEngine(this, store)
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(
                SessionNotification.CHANNEL_ID,
                getString(R.string.channel_session),
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = getString(R.string.channel_session_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        store.addListener { BrickWidget.update(this) }
        engine.checkpoint()
        engine.syncService()
    }

    companion object {
        lateinit var engine: SessionEngine
            private set
    }
}
