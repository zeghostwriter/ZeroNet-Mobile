package com.zeronet.mobile.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.zeronet.mobile.model.AutoConnect
import com.zeronet.mobile.model.ConnectTarget

/**
 * Auto-connect after boot when the user chose it and is on a network they do
 * not trust. The service checks VPN permission when it starts; a receiver has
 * no Activity to show a consent dialog, so it must not probe `prepare()`.
 * Android's own always-on VPN is the stronger option and is offered in
 * Settings; this covers users who prefer not to lock down.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val settings = Engine.snapshotSettings()
        if (settings.autoConnect != AutoConnect.OnBoot) return
        // Trusted network (home Wi-Fi…): stay off. Right after boot the
        // network may not be up yet; then this is null and we connect.
        if (settings.trusts(com.zeronet.mobile.data.NetworkIdentity.current(context))) return
        Engine.prepare(ConnectTarget.decode(settings.lastTarget), settings)
        runCatching { ZeroVpnService.connect(context) }
    }
}
