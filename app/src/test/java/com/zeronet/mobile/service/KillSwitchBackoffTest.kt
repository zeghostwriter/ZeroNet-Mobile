package com.zeronet.mobile.service

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KillSwitchBackoffTest {
    @Test fun `the retry schedule is a known doubling with bounded jitter`() {
        assertEquals(
            listOf(5_000L, 11_000L, 19_000L, 30_000L, 27_000L, 30_000L),
            (1..6).map(::killSwitchRetryDelayMs),
        )
    }

    @Test fun `a failed connect retries quickly at first`() {
        val waits = listOf(1, 2, 3, 4).map(::killSwitchRetryDelayMs)
        assertTrue("first retry must not wait half a minute", waits[0] < 10_000L)
        assertTrue(waits[1] > waits[0])
        assertTrue(waits[2] > waits[1])
        assertTrue(waits[3] > waits[2])
    }

    @Test fun `the schedule is fixed and jitter stays within ten percent`() {
        val schedule = (1..12).map(::killSwitchRetryDelayMs)
        assertEquals(schedule, (1..12).map(::killSwitchRetryDelayMs))
        schedule.forEachIndexed { index, wait ->
            val attempt = index + 1
            val exponential = minOf(5_000L shl minOf(attempt - 1, 3), 30_000L)
            assertTrue("attempt $attempt undershoots", wait >= exponential * 90 / 100)
            assertTrue("attempt $attempt overshoots", wait <= minOf(exponential * 110 / 100, 30_000L))
        }
    }

    @Test fun `the wait never grows past the old fixed retry`() {
        (1..500).forEach { attempt ->
            assertTrue("attempt $attempt", killSwitchRetryDelayMs(attempt) <= 30_000L)
            assertTrue("attempt $attempt", killSwitchRetryDelayMs(attempt) >= 4_500L)
        }
    }

    @Test fun `bad attempt numbers cannot overflow the shift`() {
        assertEquals(5_000L, killSwitchRetryDelayMs(0))
        assertEquals(5_000L, killSwitchRetryDelayMs(-20))
        assertTrue(killSwitchRetryDelayMs(Int.MAX_VALUE) <= 30_000L)
    }
}
