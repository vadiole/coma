package vadiole.coma.ui.common

import android.app.Activity
import android.os.Build
import android.window.BackEvent
import android.window.OnBackAnimationCallback
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher

class Back(private val activity: Activity, private val nav: Nav, private val enabled: () -> Boolean = { true }) {
    private var callback: Any? = null
    private var registered = false

    fun update() = set(enabled() && nav.canPop())

    fun clear() = set(false)

    private fun set(wanted: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val callback = (callback ?: create().also { callback = it }) as OnBackInvokedCallback
        if (wanted == registered) return
        registered = wanted
        if (wanted) {
            activity.onBackInvokedDispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
        } else {
            activity.onBackInvokedDispatcher.unregisterOnBackInvokedCallback(callback)
        }
    }

    private fun create(): Any = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        object : OnBackAnimationCallback {
            override fun onBackStarted(backEvent: BackEvent) {
                nav.startBack(backEvent.swipeEdge == BackEvent.EDGE_LEFT, backEvent.touchY)
            }

            override fun onBackProgressed(backEvent: BackEvent) = nav.progressBack(backEvent.progress, backEvent.touchY)

            override fun onBackCancelled() = nav.cancelBack()

            override fun onBackInvoked() {
                nav.pop()
            }
        }
    } else {
        OnBackInvokedCallback { nav.pop() }
    }
}
