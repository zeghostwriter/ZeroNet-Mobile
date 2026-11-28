package com.zeronet.mobile.core

import com.zeronet.mobile.model.ConnectionMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VpnPermissionPolicyTest {
    @Test fun `only the activity and the service may call prepare`() {
        val allowed = VpnPermissionPath.entries.filter(::mayCallPrepare)
        assertEquals(
            setOf(
                VpnPermissionPath.ActivityRequest,
                VpnPermissionPath.ServiceStart,
                VpnPermissionPath.ServiceEstablish,
            ),
            allowed.toSet(),
        )
        assertEquals(allowed.size, VpnPermissionPath.entries.size - 4)
    }

    @Test fun `tiles widgets boot and status queries never call prepare`() {
        listOf(
            VpnPermissionPath.Tile,
            VpnPermissionPath.Widget,
            VpnPermissionPath.Boot,
            VpnPermissionPath.StatusQuery,
        ).forEach { assertFalse("$it must not touch prepare", mayCallPrepare(it)) }
    }

    @Test fun `an explicit activity connect asks for consent in VPN mode`() {
        assertTrue(needsVpnConsent(ConnectionMode.Vpn, VpnPermissionPath.ActivityRequest))
        assertFalse(needsVpnConsent(ConnectionMode.Proxy, VpnPermissionPath.ActivityRequest))
    }

    @Test fun `background paths never ask for consent`() {
        VpnPermissionPath.entries.filterNot(::mayCallPrepare).forEach { path ->
            assertFalse("$path asked for consent", needsVpnConsent(ConnectionMode.Vpn, path))
            assertFalse("$path asked for consent", needsVpnConsent(ConnectionMode.Proxy, path))
        }
    }

    @Test fun `the service checks permission without asking the person`() {
        listOf(VpnPermissionPath.ServiceStart, VpnPermissionPath.ServiceEstablish).forEach { path ->
            assertTrue("service must keep its check at $path", mayCallPrepare(path))
            assertFalse("service showed a consent flow at $path", needsVpnConsent(ConnectionMode.Vpn, path))
        }
    }
}
