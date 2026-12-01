package vadiole.coma.catalog

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Parcelable
import android.util.SparseArray
import android.widget.FrameLayout
import vadiole.coma.ui.common.Back
import vadiole.coma.ui.common.Colors
import vadiole.coma.ui.common.Nav
import vadiole.coma.ui.common.Route
import vadiole.coma.ui.common.edgeToEdge

enum class CatalogRoute : Route { Catalog, Setup, Settings, Pause, Guide }

class CatalogActivity : Activity() {
    lateinit var colors: Colors
        private set
    lateinit var nav: Nav
        private set
    private lateinit var back: Back

    val lock: Boolean get() = intent.getBooleanExtra(EXTRA_LOCK, false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        colors = if (lock) Colors.lock(this) else Colors.of(this)
        edgeToEdge(colors)
        val container = object : FrameLayout(this) {
            override fun dispatchSaveInstanceState(container: SparseArray<Parcelable>) = Unit

            override fun dispatchRestoreInstanceState(container: SparseArray<Parcelable>) = Unit
        }
        setContentView(container)
        nav = Nav(container, CatalogRoute.entries) { route ->
            when (route) {
                CatalogRoute.Setup -> SetupSample(this)
                CatalogRoute.Settings -> SettingsSample(this)
                CatalogRoute.Pause -> PauseSheet(this)
                CatalogRoute.Guide -> GuideSheet(this)
                else -> CatalogScreen(this)
            }
        }
        back = Back(this, nav)
        nav.onChange = { back.update() }
        val restored = savedInstanceState?.getBundle(KEY_NAV)?.let(nav::restore) ?: false
        if (!restored) nav.setRoot(CatalogRoute.Catalog)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBundle(KEY_NAV, nav.save())
    }

    fun switchScheme() {
        startActivity(Intent(this, CatalogActivity::class.java).putExtra(EXTRA_LOCK, !lock))
        finish()
    }

    @SuppressLint("GestureBackNavigation")
    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        @Suppress("DEPRECATION")
        if (!nav.pop()) super.onBackPressed()
    }

    companion object {
        const val EXTRA_LOCK = "lock"
        private const val KEY_NAV = "nav"
    }
}
