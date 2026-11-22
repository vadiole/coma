package vadiole.brick.session

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.common.formatDuration
import vadiole.brick.ui.common.formatEnd
import vadiole.brick.ui.common.pauseLine
import vadiole.brick.widget.BrickWidget

class SessionService : Service(), SessionStore.Listener {
    private val engine get() = BrickApp.engine
    private val handler = Handler(Looper.getMainLooper())
    private val alarms by lazy { getSystemService(AlarmManager::class.java) }
    private val tick = Runnable { onTick() }
    private val wake = AlarmManager.OnAlarmListener { onTick() }
    private var lastCheckpoint = 0L
    private var stopped = false

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.d(TAG, "event ${intent.action}")
            when (intent.action) {
                Intent.ACTION_USER_PRESENT -> engine.enforce()
                Intent.ACTION_SCREEN_ON -> {
                    checkpoint()
                    engine.enforce()
                }
                else -> checkpoint()
            }
            update()
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
        }
        registerReceiver(receiver, filter)
        engine.store.addListener(this)
        running = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.i(TAG, if (intent == null) "restarted by the system" else "started")
        stopped = false
        if (!enterForeground()) return START_NOT_STICKY
        checkpoint()
        engine.enforce()
        update()
        return START_STICKY
    }

    override fun onDestroy() {
        running = null
        cancelTimers()
        engine.store.removeListener(this)
        unregisterReceiver(receiver)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSessionChanged() = update()

    fun update() {
        if (stopped) return
        cancelTimers()
        val resolved = engine.resolved()
        BrickWidget.update(this)
        if (resolved == null) {
            Log.i(TAG, "no lock, stopping")
            stopped = true
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(resolved.state))
        val next = resolved.nextChangeMs.coerceAtLeast(MIN_DELAY_MS)
        handler.postDelayed(tick, minOf(next, CHECKPOINT_MS))
        alarms.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + next, TAG, wake, handler)
    }

    private fun onTick() {
        if (SystemClock.elapsedRealtime() - lastCheckpoint >= CHECKPOINT_MS) checkpoint()
        engine.enforce()
        update()
    }

    private fun checkpoint() {
        lastCheckpoint = SystemClock.elapsedRealtime()
        engine.checkpoint()
    }

    private fun cancelTimers() {
        handler.removeCallbacks(tick)
        alarms.cancel(wake)
    }

    private fun enterForeground(): Boolean {
        val state = engine.state() as? LockState.Active ?: LockState.Locked(System.currentTimeMillis(), 0, Pause.NoPauses)
        return try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(NOTIFICATION_ID, notification(state), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(NOTIFICATION_ID, notification(state))
            }
            true
        } catch (e: RuntimeException) {
            Log.e(TAG, "cannot enter foreground, ending the lock", e)
            engine.end(EndReason.Fault)
            stopSelf()
            false
        }
    }

    private fun notification(state: LockState.Active): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val repost = PendingIntent.getBroadcast(
            this,
            0,
            Intent(this, EventReceiver::class.java).setAction(EventReceiver.ACTION_REPOST),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val end = formatEnd(this, state.endAt)
        val title: String
        val text: String
        val until: Long
        when (state) {
            is LockState.Paused -> {
                title = getString(R.string.notification_paused_title, formatEnd(this, state.pauseEndAt))
                text = getString(R.string.notification_paused_text)
                until = state.pauseEndAt
            }
            is LockState.Reserved -> {
                title = getString(R.string.notification_locked_title, end)
                text = getString(R.string.notification_reserved_text, formatDuration(this, state.pauseMs))
                until = state.endAt
            }
            is LockState.Locked -> {
                title = getString(R.string.notification_locked_title, end)
                text = when (val pause = state.pause) {
                    is Pause.Available -> getString(R.string.notification_available_text, formatDuration(this, pause.pauseMs))
                    else -> pauseLine(this, pause)
                }
                until = state.endAt
            }
        }
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_lock_clock)
            .setColor(ACCENT)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setDeleteIntent(repost)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(true)
            .setWhen(until)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val CHANNEL_ID = "session"
        private const val TAG = "SessionService"
        private const val NOTIFICATION_ID = 1
        private const val CHECKPOINT_MS = 60_000L
        private const val MIN_DELAY_MS = 250L
        private const val ACCENT = 0xFF2C7D58.toInt()

        var running: SessionService? = null
            private set
    }
}
