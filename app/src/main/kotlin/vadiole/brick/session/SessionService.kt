package vadiole.brick.session

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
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
import android.os.PowerManager
import android.os.SystemClock
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.widget.BrickWidget

class SessionService : Service(), SessionStore.Listener {
    private val engine get() = BrickApp.engine
    private val power by lazy { getSystemService(PowerManager::class.java) }
    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable { onTick() }
    private val poll = object : Runnable {
        override fun run() {
            if (!polling()) return
            if (engine.sinceLockMs > POLL_GRACE_MS && !engine.isDeviceLocked) engine.enforce(present = true)
            handler.postDelayed(this, POLL_MS)
        }
    }
    private var lastCheckpoint = 0L
    private var foreground = false
    private var pollable = false
    private var shown: LockState.Active? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            Log.d(TAG, "event ${intent.action}")
            when (intent.action) {
                Intent.ACTION_USER_PRESENT, Intent.ACTION_USER_UNLOCKED -> engine.enforce(present = true)
                Intent.ACTION_SCREEN_ON -> {
                    checkpoint()
                    engine.enforce()
                }
                else -> checkpoint()
            }
            update(forceWidget = intent.action == Intent.ACTION_SCREEN_ON || intent.action == Intent.ACTION_USER_UNLOCKED)
            if (intent.action == Intent.ACTION_SCREEN_OFF) shown?.let { SessionNotification.markUnseen(context, it) }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_USER_UNLOCKED)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SHUTDOWN)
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
        running = this
        val state = engine.state() as? LockState.Active ?: LockState.Locked(System.currentTimeMillis(), 0, Pause.NoPauses)
        if (!enterForeground(SessionNotification.build(this, state))) return START_NOT_STICKY
        checkpoint()
        engine.enforce()
        update()
        return START_STICKY
    }

    override fun onDestroy() {
        if (running === this) running = null
        handler.removeCallbacks(tick)
        handler.removeCallbacks(poll)
        engine.store.removeListener(this)
        unregisterReceiver(receiver)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onSessionChanged() = update()

    fun update(forceWidget: Boolean = false) {
        if (running !== this) return
        handler.removeCallbacks(tick)
        handler.removeCallbacks(poll)
        val resolved = engine.resolved()
        if (running !== this) return
        BrickWidget.update(this, forceWidget)
        if (resolved == null) {
            Log.i(TAG, "no lock, stopping")
            shown = null
            pollable = false
            running = null
            engine.cancelWake()
            stopForeground(STOP_FOREGROUND_REMOVE)
            SessionNotification.cancel(this)
            SessionNotification.postNotice(this)
            stopSelf()
            return
        }
        if (shown is LockState.Paused && resolved.state is LockState.Locked && engine.isDeviceLocked) engine.showLock()
        shown = resolved.state
        if (!foreground) enterForeground(SessionNotification.build(this, resolved.state))
        SessionNotification.post(this, resolved.state)
        val next = resolved.nextChangeMs.coerceAtLeast(MIN_DELAY_MS)
        handler.postDelayed(tick, minOf(next, if (resolved.state is LockState.Paused) PAUSED_TICK_MS else CHECKPOINT_MS))
        engine.scheduleWake(next)
        pollable = resolved.state !is LockState.Paused
        if (polling()) handler.postDelayed(poll, POLL_MS)
    }

    private fun polling(): Boolean = pollable && running === this && power.isInteractive

    private fun onTick() {
        try {
            if (SystemClock.elapsedRealtime() - lastCheckpoint >= CHECKPOINT_MS) checkpoint()
            engine.enforce()
            update()
        } catch (e: RuntimeException) {
            Log.e(TAG, "tick failed, ending the lock", e)
            engine.end(EndReason.Fault)
        }
    }

    private fun checkpoint() {
        lastCheckpoint = SystemClock.elapsedRealtime()
        engine.checkpoint()
    }

    private fun enterForeground(notification: Notification): Boolean {
        return try {
            if (Build.VERSION.SDK_INT >= 34) {
                startForeground(SessionNotification.ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
            } else {
                startForeground(SessionNotification.ID, notification)
            }
            foreground = true
            SessionNotification.posted(notification)
            true
        } catch (e: ForegroundServiceStartNotAllowedException) {
            Log.w(TAG, "foreground refused here, running in the background until the next allowed wake", e)
            true
        } catch (e: RuntimeException) {
            Log.e(TAG, "cannot enter foreground, ending the lock", e)
            running = null
            engine.end(EndReason.Fault)
            stopSelf()
            false
        }
    }

    companion object {
        private const val TAG = "SessionService"
        private const val CHECKPOINT_MS = 60_000L
        private const val PAUSED_TICK_MS = 5_000L
        private const val MIN_DELAY_MS = 250L
        private const val POLL_MS = 200L
        private const val POLL_GRACE_MS = 1_000L

        var running: SessionService? = null
            private set
    }
}
