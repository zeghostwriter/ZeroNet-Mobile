package com.zeronet.mobile.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.zeronet.mobile.R
import com.zeronet.mobile.model.ConnState
import com.zeronet.mobile.model.ConnectTarget
import com.zeronet.mobile.model.FailReason
import com.zeronet.mobile.ui.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/** Quick-settings toggle. Lives in :vpn so it talks to the engine directly. */
class QuickTileService : TileService() {
    private var scope: CoroutineScope? = null
    private var watcher: Job? = null

    override fun onStartListening() {
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        scope = s
        watcher = s.launch { Engine.state.collect { render(it) } }
    }

    override fun onStopListening() {
        watcher?.cancel()
        scope?.cancel()
        scope = null
    }

    // The deprecated Intent overload is only called below API 34, where the
    // PendingIntent one does not exist.
    @android.annotation.SuppressLint("StartActivityAndCollapseDeprecated")
    override fun onClick() {
        val state = Engine.state.value
        if (state.isActive) {
            Engine.disconnect()
            return
        }
        if (state is ConnState.Failed && state.reason == FailReason.VpnPermission) {
            // The service already told us consent is missing. The next tap is
            // a real user action, so let the activity ask for it.
            openApp()
            return
        }
        // prepare() can start the consent dialog or replace another VPN, so a
        // tile must never use it as a status query. Start the service and let
        // its own check decide; a missing permission shows up as a failed
        // connection with a prompt to allow VPN in the app.
        val settings = Engine.snapshotSettings()
        Engine.prepare(ConnectTarget.decode(settings.lastTarget), settings)
        ZeroVpnService.connect(this)
    }

    private fun openApp() {
        val intent = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            // The PendingIntent overload only exists from API 34, handled above.
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun render(state: ConnState) {
        val tile = qsTile ?: return
        tile.state = when {
            state is ConnState.Connected -> Tile.STATE_ACTIVE
            state.isActive -> Tile.STATE_ACTIVE
            else -> Tile.STATE_INACTIVE
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(
                when {
                    state is ConnState.Connected -> R.string.tile_connected
                    state.isActive -> R.string.tile_searching
                    state is ConnState.Failed && state.reason == FailReason.VpnPermission -> R.string.action_grant_permission
                    else -> R.string.tile_disconnected
                },
            )
        }
        tile.updateTile()
    }
}
