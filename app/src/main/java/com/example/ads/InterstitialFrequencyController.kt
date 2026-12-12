package com.example.ads

import android.os.SystemClock

/**
 * Pure, thread-safe frequency limiter for Interstitial Ads to prevent ad fatigue
 * and comply with AdMob policy:
 * - Skips initial app warmup transitions (`minWarmupTransitions`)
 * - Enforces a cooldown window between shown ads (`cooldownMillis`, default 120s)
 * - Caps total interstitials shown per cold app session (`maxAdsPerSession`)
 * - Prevents overlapping concurrent interstitial presentations (`isCurrentlyShowing`)
 */
class InterstitialFrequencyController(
    val minWarmupTransitions: Int = DEFAULT_MIN_WARMUP_TRANSITIONS,
    val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
    val maxAdsPerSession: Int = DEFAULT_MAX_ADS_PER_SESSION,
    private val clockMillis: () -> Long = { SystemClock.elapsedRealtime() }
) {
    private val lock = Any()
    private var eligibleTransitionsObserved: Int = 0
    private var shownCountThisSession: Int = 0
    private var lastAdEndedAtMillis: Long = Long.MIN_VALUE
    private var isCurrentlyShowing: Boolean = false

    /**
     * Evaluates whether a natural navigation transition is eligible to show an interstitial right now,
     * updating transition telemetry. Returns `true` only when:
     * 1) No interstitial is currently showing,
     * 2) Warmup transitions have already completed,
     * 3) Session cap has not been reached,
     * 4) Cooldown window since last dismissed/failed ad has elapsed.
     */
    fun onEligibleTransitionAndCheckAllowed(): Boolean = synchronized(lock) {
        eligibleTransitionsObserved++
        if (isCurrentlyShowing) return false
        if (eligibleTransitionsObserved <= minWarmupTransitions) return false
        if (shownCountThisSession >= maxAdsPerSession) return false
        if (lastAdEndedAtMillis != Long.MIN_VALUE) {
            val elapsed = clockMillis() - lastAdEndedAtMillis
            if (elapsed < cooldownMillis) return false
        }
        true
    }

    /**
     * Atomically reserves the right to present an already-loaded interstitial ad.
     * Should be paired with [recordDismissed] or [recordShowFailed].
     */
    fun tryAcquireShowSlot(): Boolean = synchronized(lock) {
        if (isCurrentlyShowing) return false
        if (shownCountThisSession >= maxAdsPerSession) return false
        if (lastAdEndedAtMillis != Long.MIN_VALUE) {
            val elapsed = clockMillis() - lastAdEndedAtMillis
            if (elapsed < cooldownMillis) return false
        }
        isCurrentlyShowing = true
        true
    }

    fun recordDismissed() = synchronized(lock) {
        isCurrentlyShowing = false
        shownCountThisSession++
        lastAdEndedAtMillis = clockMillis()
    }

    fun recordShowFailed() = synchronized(lock) {
        isCurrentlyShowing = false
        // Brief cooldown not charged as a full impression, but prevents tight-loop failures
        if (lastAdEndedAtMillis == Long.MIN_VALUE) {
            lastAdEndedAtMillis = clockMillis() - cooldownMillis + FAILURE_BACKOFF_MILLIS
        }
    }

    fun resetForTest() = synchronized(lock) {
        eligibleTransitionsObserved = 0
        shownCountThisSession = 0
        lastAdEndedAtMillis = Long.MIN_VALUE
        isCurrentlyShowing = false
    }

    companion object {
        const val DEFAULT_MIN_WARMUP_TRANSITIONS = 2
        const val DEFAULT_COOLDOWN_MILLIS = 120_000L
        const val DEFAULT_MAX_ADS_PER_SESSION = 5
        private const val FAILURE_BACKOFF_MILLIS = 15_000L
    }
}
