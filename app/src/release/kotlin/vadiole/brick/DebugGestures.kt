package vadiole.brick

import android.app.Activity

object DebugGestures {
    fun attach(activity: Activity, showStep: (String) -> Unit = {}) = Unit

    fun detach(activity: Activity) = Unit
}
