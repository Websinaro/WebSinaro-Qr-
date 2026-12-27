package com.websinaro.qr.core.filter

/**
 * Thread-safe duplicate detection filter using a configurable suppression window.
 *
 * Keeps only the most recent value/timestamp pair in memory (zero scan history retention).
 * Accepts an injectable [clock] function for deterministic unit testing.
 */
class DuplicateScanFilter @JvmOverloads constructor(
    private val timeoutMs: Long,
    private val enabled: Boolean = true,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    init {
        require(timeoutMs >= 0L) {
            "timeoutMs must be >= 0, got $timeoutMs."
        }
    }

    private val lock = Any()
    private var lastValue: String? = null
    private var lastTimestampMs: Long = Long.MIN_VALUE

    /**
     * Returns `true` if [rawValue] should be emitted, or `false` if suppressed as a duplicate.
     */
    fun shouldEmit(rawValue: String): Boolean {
        if (!enabled) return true

        val now = clock()
        synchronized(lock) {
            val isDuplicate = lastValue == rawValue && (now - lastTimestampMs) < timeoutMs
            if (isDuplicate) {
                return false
            }
            lastValue = rawValue
            lastTimestampMs = now
            return true
        }
    }

    /**
     * Clears the last seen value so the next scan is always emitted.
     */
    fun reset() {
        synchronized(lock) {
            lastValue = null
            lastTimestampMs = Long.MIN_VALUE
        }
    }
}
