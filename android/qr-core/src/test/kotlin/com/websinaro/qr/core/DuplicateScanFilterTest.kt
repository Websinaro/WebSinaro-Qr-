package com.websinaro.qr.core

import com.websinaro.qr.core.filter.DuplicateScanFilter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DuplicateScanFilterTest {

    @Test
    fun suppressesSameValueWithinTimeoutWindow() {
        var now = 1_000L
        val filter = DuplicateScanFilter(timeoutMs = 1_500L, enabled = true, clock = { now })

        assertTrue(filter.shouldEmit("ABC"))
        now = 1_500L
        assertFalse(filter.shouldEmit("ABC"))
        now = 2_499L
        assertFalse(filter.shouldEmit("ABC"))
        now = 2_500L
        assertTrue(filter.shouldEmit("ABC"))
    }

    @Test
    fun allowsDifferentValueImmediately() {
        val now = 1_000L
        val filter = DuplicateScanFilter(timeoutMs = 2_000L, enabled = true, clock = { now })

        assertTrue(filter.shouldEmit("FIRST"))
        assertTrue(filter.shouldEmit("SECOND"))
    }

    @Test
    fun disabledFilterAlwaysEmits() {
        val now = 1_000L
        val filter = DuplicateScanFilter(timeoutMs = 10_000L, enabled = false, clock = { now })

        assertTrue(filter.shouldEmit("SAME"))
        assertTrue(filter.shouldEmit("SAME"))
    }

    @Test
    fun resetAllowsImmediateReEmit() {
        val now = 1_000L
        val filter = DuplicateScanFilter(timeoutMs = 5_000L, enabled = true, clock = { now })

        assertTrue(filter.shouldEmit("CODE"))
        assertFalse(filter.shouldEmit("CODE"))
        filter.reset()
        assertTrue(filter.shouldEmit("CODE"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeTimeout() {
        DuplicateScanFilter(timeoutMs = -1L)
    }
}
