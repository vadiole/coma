package vadiole.brick

import android.annotation.SuppressLint
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.SystemClock
import android.util.Log
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import vadiole.brick.catalog.CatalogActivity
import vadiole.brick.ui.common.DurationRoller

object DebugGestures {
    private const val ACTION = "vadiole.brick.debug.GESTURE"
    private const val FRAME_MS = 8L
    private var receiver: BroadcastReceiver? = null

    @SuppressLint("InlinedApi")
    fun attach(activity: Activity, showStep: (String) -> Unit = {}) {
        detach(activity)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                if (intent.hasExtra("catalog")) {
                    activity.startActivity(Intent(activity, CatalogActivity::class.java).putExtra(CatalogActivity.EXTRA_LOCK, intent.getBooleanExtra("lock", false)))
                    return
                }
                intent.getStringExtra("step")?.let {
                    showStep(it)
                    return
                }
                val roller = find(activity.window.decorView) ?: return
                if (intent.hasExtra("set")) roller.setValue(intent.getIntExtra("set", 15), notify = true)
                val spec = intent.getStringExtra("g") ?: return
                play(activity.window.decorView, roller, parse(spec))
            }
        }
        this.receiver = receiver
        activity.registerReceiver(receiver, IntentFilter(ACTION), Context.RECEIVER_EXPORTED)
    }

    fun detach(activity: Activity) {
        receiver?.let { runCatching { activity.unregisterReceiver(it) } }
        receiver = null
    }

    private class Segment(val dx: Float, val ms: Long, val shape: String)

    private fun parse(spec: String): List<Segment> = spec.split(',').map { part ->
        val bits = part.split(':')
        Segment(bits[0].toFloat(), bits[1].toLong(), bits.getOrElse(2) { "ease" })
    }

    private fun find(view: View): DurationRoller? {
        if (view is DurationRoller) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) find(view.getChildAt(i))?.let { return it }
        return null
    }

    private fun play(root: View, roller: DurationRoller, segments: List<Segment>) {
        val density = root.resources.displayMetrics.density
        val location = IntArray(2)
        roller.getLocationInWindow(location)
        val startX = location[0] + roller.width / 2f
        val y = location[1] + roller.height / 2f
        val points = ArrayList<Pair<Long, Float>>()
        var t = 0L
        var x = startX
        points += t to x
        for (segment in segments) {
            val frames = maxOf(1L, segment.ms / FRAME_MS)
            val from = x
            for (f in 1..frames) {
                val p = f / frames.toFloat()
                val shaped = when (segment.shape) {
                    "fling" -> p * p
                    "linear" -> p
                    "rest" -> 0f
                    else -> p * p * (3f - 2f * p)
                }
                val time = t + f * FRAME_MS
                val nx = from + segment.dx * density * shaped
                if (segment.shape != "rest") points += time to nx
                x = nx
            }
            t += frames * FRAME_MS
            if (segment.shape == "rest") points += t to x
        }
        val downTime = SystemClock.uptimeMillis()
        Log.d("DebugGestures", "playing ${segments.size} segments, ${points.size} events")
        points.forEachIndexed { index, (time, px) ->
            root.postDelayed({
                val action = when (index) {
                    0 -> MotionEvent.ACTION_DOWN
                    points.lastIndex -> MotionEvent.ACTION_UP
                    else -> MotionEvent.ACTION_MOVE
                }
                val event = MotionEvent.obtain(downTime, downTime + time, action, px, y, 0)
                root.dispatchTouchEvent(event)
                event.recycle()
            }, time)
        }
    }
}
