package com.zeronet.mobile.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IdleNapTest {
    @Test fun `quiet screen-off ticks back off to one minute`() {
        val nap = IdleNap()
        assertEquals(
            listOf(1_000L, 5_000L, 15_000L, 60_000L, 60_000L, 60_000L),
            (1..6).map { nap.nextMs(interactive = false) },
        )
    }

    @Test fun `an interactive tick sleeps a second and restarts the curve`() {
        val nap = IdleNap()
        repeat(3) { nap.nextMs(interactive = false) }
        assertEquals(IdleNap.FAST_MS, nap.nextMs(interactive = true))
        assertEquals(IdleNap.FIRST_QUIET_MS, nap.nextMs(interactive = false))
    }

    @Test fun `a single received byte drops the nap immediately`() {
        val nap = IdleNap()
        repeat(3) { nap.nextMs(interactive = false) }
        assertEquals(IdleNap.FAST_MS, nap.nextMs(interactive = false, bytes = 1))
        assertEquals(IdleNap.FIRST_QUIET_MS, nap.nextMs(interactive = false))
    }

    @Test fun `a zero or negative delta does not count as activity`() {
        val nap = IdleNap()
        assertEquals(IdleNap.FAST_MS, nap.nextMs(interactive = false))
        assertEquals(IdleNap.FIRST_QUIET_MS, nap.nextMs(interactive = false, bytes = 0))
        assertEquals(IdleNap.SECOND_QUIET_MS, nap.nextMs(interactive = false, bytes = -5))
    }

    @Test fun `a forced health check drops the nap like traffic`() {
        val nap = IdleNap()
        repeat(3) { nap.nextMs(interactive = false) }
        // The monitor resets the helper when healthNow wakes it.
        nap.reset()
        assertEquals(IdleNap.FAST_MS, nap.nextMs(interactive = false))
        assertEquals(IdleNap.FIRST_QUIET_MS, nap.nextMs(interactive = false))
    }

    @Test fun `settings reload and network change restart the curve`() {
        val nap = IdleNap()
        repeat(4) { nap.nextMs(interactive = false) }
        nap.reset()
        nap.reset()
        assertEquals(
            listOf(1_000L, 5_000L, 15_000L, 60_000L),
            (1..4).map { nap.nextMs(interactive = false) },
        )
    }

    @Test fun `a long idle stretch never sleeps longer than a minute`() {
        val nap = IdleNap()
        (1..200).forEach { assertTrue(nap.nextMs(interactive = false) <= IdleNap.DEEP_QUIET_MS) }
    }
}
