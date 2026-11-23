package vadiole.brick

import android.app.Application
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import vadiole.brick.session.LockTile
import vadiole.brick.session.SessionEngine
import vadiole.brick.session.SessionNotification
import vadiole.brick.session.SessionService
import vadiole.brick.session.SessionStore
import vadiole.brick.widget.BrickWidget

class BrickApp : Application() {
    override fun onCreate() {
        super.onCreate()
        val store = SessionStore(this)
        engine = SessionEngine(this, store)
        val crash = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { engine.recordCrash() }
            crash?.uncaughtException(thread, error)
        }
        val notifications = getSystemService(NotificationManager::class.java)
        notifications.deleteNotificationChannel(OLD_CHANNEL_ID)
        notifications.createNotificationChannel(
            NotificationChannel(
                SessionNotification.CHANNEL_ID,
                getString(R.string.channel_session),
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = getString(R.string.channel_session_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            },
        )
        engine.recordExits()
        store.addListener {
            engine.markProcess()
            BrickWidget.update(this)
            LockTile.refresh(this)
            if (SessionService.running == null) SessionNotification.postNotice(this)
        }
        engine.checkpoint()
        engine.enforce()
        if (engine.isKeyguardLocked) engine.showLock()
        engine.syncService()
        if (SessionService.running == null && store.read() == null) SessionNotification.postNotice(this)
        BrickWidget.update(this)
        BrickWidget.refreshPreview(this)
    }

    companion object {
        private const val OLD_CHANNEL_ID = "session"

        lateinit var engine: SessionEngine
            private set
    }
}
