package vadiole.brick.session

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import vadiole.brick.BrickApp
import vadiole.brick.R
import vadiole.brick.ui.LockActivity
import vadiole.brick.ui.MainActivity
import vadiole.brick.ui.common.formatAt
import vadiole.brick.ui.common.formatEnd

class LockTile : TileService() {
    private val engine get() = BrickApp.engine

    override fun onTileAdded() {
        engine.store.tileAdded = true
    }

    override fun onTileRemoved() {
        engine.store.tileAdded = false
    }

    override fun onStartListening() {
        engine.store.tileAdded = true
        engine.syncService()
        render()
    }

    override fun onClick() {
        if (engine.state() is LockState.Active) {
            open(Intent(this, LockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
        } else {
            unlockAndRun { open(Intent(this, MainActivity::class.java)) }
        }
    }

    private fun render() {
        val tile = qsTile ?: return
        val state = engine.state() as? LockState.Active
        tile.state = if (state != null) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.label = getString(R.string.app_name)
        tile.subtitle = when (state) {
            null -> null
            is LockState.Paused -> if (state.endsLock) {
                getString(R.string.tile_paused_until, formatEnd(this, state.endAt))
            } else {
                formatAt(this, state.pauseEndAt, R.string.lock_locks_again, R.string.lock_locks_again_tomorrow)
            }
            else -> getString(R.string.tile_until, formatEnd(this, state.endAt))
        }
        tile.updateTile()
    }

    @SuppressLint("StartActivityAndCollapseDeprecated")
    private fun open(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        fun refresh(context: Context) {
            try {
                requestListeningState(context, ComponentName(context, LockTile::class.java))
            } catch (e: RuntimeException) {
                Log.w("LockTile", "tile refresh refused", e)
            }
        }
    }
}
