package com.zeronet.mobile.core

import com.zeronet.mobile.model.ConnectionMode

/**
 * Every way a connect can reach the VPN permission.
 *
 * `VpnService.prepare()` is not a read-only query: it can take over another
 * app's VPN and, from an activity, it starts the consent dialog. Only an
 * explicit tap in the activity may ask; the service verifies permission right
 * before it establishes the interface. Everything else starts the service and
 * leaves the verdict to that check.
 */
enum class VpnPermissionPath {
    /** A person asked to connect or grant permission inside the activity. */
    ActivityRequest,
    /** The service is starting for a system or app-started connect. */
    ServiceStart,
    /** The service is about to build the TUN interface. */
    ServiceEstablish,
    /** Quick-settings tile, home-screen widget, boot receiver and status reads. */
    Tile,
    Widget,
    Boot,
    StatusQuery,
}

/** Whether [path] is allowed to call `VpnService.prepare()`. */
fun mayCallPrepare(path: VpnPermissionPath): Boolean = when (path) {
    VpnPermissionPath.ActivityRequest,
    VpnPermissionPath.ServiceStart,
    VpnPermissionPath.ServiceEstablish,
    -> true
    VpnPermissionPath.Tile,
    VpnPermissionPath.Widget,
    VpnPermissionPath.Boot,
    VpnPermissionPath.StatusQuery,
    -> false
}

/**
 * Whether a connect from [path] must go through the activity's consent flow.
 *
 * Proxy connections never touch VPN permission, and a background path never
 * asks for it: it starts the service, whose check is authoritative.
 */
fun needsVpnConsent(mode: ConnectionMode, path: VpnPermissionPath): Boolean =
    mode == ConnectionMode.Vpn && path == VpnPermissionPath.ActivityRequest
