package com.example.ads

import android.os.SystemClock

/**
 * Classifies every transition site attempting to query the time-based Interstitial Manager.
 * Only natural forward navigation transitions are permitted to display an eligible interstitial.
 */
enum class InterstitialTransitionSource(val isAllowed: Boolean) {
    NAV_HOME(isAllowed = true),
    NAV_DASHBOARD(isAllowed = true),
    NAV_GRANTHALAY(isAllowed = true),
    NAV_SANGAM(isAllowed = true),
    NAV_ASTROLOGY(isAllowed = true),

    // Strictly blocked transition types — never display an interstitial
    APP_LAUNCH(isAllowed = false),
    BACK_PRESS(isAllowed = false),
    APP_EXIT(isAllowed = false),
    READING_OR_PLAYBACK(isAllowed = false),
    LOGIN_OR_REGISTRATION(isAllowed = false),
    PAYMENT_OR_WALLET(isAllowed = false),
    FORM_SUBMISSION(isAllowed = false)
}

/**
 * Pure, thread-safe, time-based engagement & cooldown controller for Interstitial Ads.
 *
 * Design guarantees:
 * - Never displays immediately after app launch.
 * - Requires at least [initialEngagementMillis] (default **5 minutes**) of cumulative
 *   *foreground* app engagement before the first eligible interstitial.
 * - Pauses engagement timer when app moves to background and resumes cleanly on foreground;
 *   never resets when the user navigates between screens.
 * - Enforces a minimum [cooldownMillis] (default **5 minutes**) after each ad is dismissed.
 * - Never fires automatically on timer expiry — both time eligibility AND a natural forward
 *   [InterstitialTransitionSource] must be satisfied simultaneously.
 * - Blocks back-button presses, app exit, launch, reading, video/audio playback, login,
 *   registration, payment/wallet, form submission, and rapid repeated button taps.
 */
class InterstitialFrequencyController(
    val initialEngagementMillis: Long = DEFAULT_INITIAL_ENGAGEMENT_MILLIS,
    val cooldownMillis: Long = DEFAULT_COOLDOWN_MILLIS,
    val rapidTapGuardMillis: Long = DEFAULT_RAPID_TAP_GUARD_MILLIS,
    private val clockMillis: () -> Long = { SystemClock.elapsedRealtime() },
    private val wallClockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()

    private var isInForeground: Boolean = false
    private var foregroundSegmentStartedAtMillis: Long = Long.MIN_VALUE
    private var accumulatedForegroundMillis: Long = 0L

    private var lastDismissedAtMillis: Long = Long.MIN_VALUE
    private var lastDismissedWallClockMillis: Long = 0L
    private var lastFailureBackoffUntilMillis: Long = Long.MIN_VALUE
    private var lastTransitionAttemptAtMillis: Long = Long.MIN_VALUE
    private var isCurrentlyShowing: Boolean = false

    fun onAppForegrounded() = synchronized(lock) {
        if (!isInForeground) {
            isInForeground = true
            foregroundSegmentStartedAtMillis = clockMillis()
        }
    }

    fun onAppBackgrounded() = synchronized(lock) {
        if (isInForeground) {
            val now = clockMillis()
            if (foregroundSegmentStartedAtMillis != Long.MIN_VALUE) {
                accumulatedForegroundMillis += (now - foregroundSegmentStartedAtMillis).coerceAtLeast(0L)
            }
            foregroundSegmentStartedAtMillis = Long.MIN_VALUE
            isInForeground = false
        }
    }

    fun seedLastDismissedWallClock(wallMillis: Long) = synchronized(lock) {
        if (wallMillis > 0L) {
            lastDismissedWallClockMillis = wallMillis
        }
    }

    fun getAccumulatedForegroundMillis(): Long = synchronized(lock) {
        totalForegroundLocked(clockMillis())
    }

    fun getRemainingInitialEngagementMillis(): Long = synchronized(lock) {
        (initialEngagementMillis - totalForegroundLocked(clockMillis())).coerceAtLeast(0L)
    }

    fun getRemainingCooldownMillis(): Long = synchronized(lock) {
        val now = clockMillis()
        val nowWall = wallClockMillis()
        val monotonicRemaining = if (lastDismissedAtMillis != Long.MIN_VALUE) {
            (cooldownMillis - (now - lastDismissedAtMillis).coerceAtLeast(0L)).coerceAtLeast(0L)
        } else {
            0L
        }
        val persistedRemaining = if (lastDismissedWallClockMillis > 0L) {
            val elapsedWall = nowWall - lastDismissedWallClockMillis
            if (elapsedWall in 0L until cooldownMillis) {
                cooldownMillis - elapsedWall
            } else {
                0L
            }
        } else {
            0L
        }
        maxOf(monotonicRemaining, persistedRemaining)
    }

    /**
     * Checks whether BOTH time eligibility AND transition eligibility are satisfied right now.
     */
    fun onEligibleTransitionAndCheckAllowed(
        source: InterstitialTransitionSource = InterstitialTransitionSource.NAV_HOME
    ): Boolean = synchronized(lock) {
        val now = clockMillis()
        val nowWall = wallClockMillis()

        // Anti-burst rapid tap protection: update timestamp even on blocked/repeated taps
        val isRapidRepeat = lastTransitionAttemptAtMillis != Long.MIN_VALUE &&
            (now - lastTransitionAttemptAtMillis) < rapidTapGuardMillis
        lastTransitionAttemptAtMillis = now

        if (!source.isAllowed) return false
        if (isRapidRepeat) return false
        if (isCurrentlyShowing) return false

        // 1) Initial 5-minute foreground app engagement requirement
        if (totalForegroundLocked(now) < initialEngagementMillis) return false

        // 2) Short backoff after a failed show attempt (prevents tight-loop retries)
        if (lastFailureBackoffUntilMillis != Long.MIN_VALUE && now < lastFailureBackoffUntilMillis) {
            return false
        }

        // 3) Minimum 5-minute cooldown after previous dismissed interstitial
        if (lastDismissedAtMillis != Long.MIN_VALUE && (now - lastDismissedAtMillis) < cooldownMillis) {
            return false
        }
        if (lastDismissedWallClockMillis > 0L) {
            val elapsedWall = nowWall - lastDismissedWallClockMillis
            if (elapsedWall in 0L until cooldownMillis) {
                return false
            }
        }

        true
    }

    /**
     * Atomically reserves the right to present an already-loaded interstitial ad.
     * Should be paired with [recordDismissed] or [recordShowFailed].
     */
    fun tryAcquireShowSlot(): Boolean = synchronized(lock) {
        val now = clockMillis()
        val nowWall = wallClockMillis()
        if (isCurrentlyShowing) return false
        if (totalForegroundLocked(now) < initialEngagementMillis) return false
        if (lastFailureBackoffUntilMillis != Long.MIN_VALUE && now < lastFailureBackoffUntilMillis) return false
        if (lastDismissedAtMillis != Long.MIN_VALUE && (now - lastDismissedAtMillis) < cooldownMillis) return false
        if (lastDismissedWallClockMillis > 0L) {
            val elapsedWall = nowWall - lastDismissedWallClockMillis
            if (elapsedWall in 0L until cooldownMillis) return false
        }
        isCurrentlyShowing = true
        true
    }

    fun recordDismissed(): Long = synchronized(lock) {
        isCurrentlyShowing = false
        val now = clockMillis()
        val nowWall = wallClockMillis()
        lastDismissedAtMillis = now
        lastDismissedWallClockMillis = nowWall
        lastFailureBackoffUntilMillis = Long.MIN_VALUE
        nowWall
    }

    fun recordShowFailed() = synchronized(lock) {
        isCurrentlyShowing = false
        lastFailureBackoffUntilMillis = clockMillis() + FAILURE_BACKOFF_MILLIS
    }

    private fun totalForegroundLocked(now: Long): Long {
        return if (isInForeground && foregroundSegmentStartedAtMillis != Long.MIN_VALUE) {
            accumulatedForegroundMillis + (now - foregroundSegmentStartedAtMillis).coerceAtLeast(0L)
        } else {
            accumulatedForegroundMillis
        }
    }

    fun resetForTest() = synchronized(lock) {
        isInForeground = false
        foregroundSegmentStartedAtMillis = Long.MIN_VALUE
        accumulatedForegroundMillis = 0L
        lastDismissedAtMillis = Long.MIN_VALUE
        lastDismissedWallClockMillis = 0L
        lastFailureBackoffUntilMillis = Long.MIN_VALUE
        lastTransitionAttemptAtMillis = Long.MIN_VALUE
        isCurrentlyShowing = false
    }

    companion object {
        /** 5 minutes minimum cumulative foreground engagement before first interstitial. */
        const val DEFAULT_INITIAL_ENGAGEMENT_MILLIS = 5L * 60_000L

        /** 5 minutes minimum cooldown after an interstitial ad is dismissed. */
        const val DEFAULT_COOLDOWN_MILLIS = 5L * 60_000L

        /** Blocks ads triggered immediately after repeated rapid button taps. */
        const val DEFAULT_RAPID_TAP_GUARD_MILLIS = 1_500L

        /** Brief retry backoff after a show failure so navigation stays smooth. */
        const val FAILURE_BACKOFF_MILLIS = 30_000L
    }
}
