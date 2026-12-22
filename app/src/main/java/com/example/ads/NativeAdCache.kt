package com.example.ads

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.Executors

/**
 * UI-visible state for a cached native ad slot.
 */
sealed interface NativeAdSlotState {
    data object Idle : NativeAdSlotState
    data object Loading : NativeAdSlotState
    data class Loaded(val ad: NativeAd, val loadedAtMillis: Long) : NativeAdSlotState
    data class Failed(val failedAtMillis: Long, val errorCode: Int) : NativeAdSlotState
}

/**
 * Lifecycle-safe, deduplicating, bounded-LRU cache for Google AdMob Native Advanced Ads.
 *
 * Guarantees:
 * - Never triggers duplicate concurrent requests for the same `slotKey` during scrolling.
 * - Uses `applicationContext` exclusively so no destroyed `Activity` reference ever leaks.
 * - Respects failure retry cooldown and AdMob's 1-hour expiration window (55 min buffer).
 * - Evicts and calls `NativeAd.destroy()` on oldest entries when placement cap is exceeded.
 * - Immediately destroys late-arriving ads if their placement was disabled or cleared while loading.
 */
object NativeAdCache {

    private data class CacheEntry(
        val placement: AdPlacement,
        val state: NativeAdSlotState,
        val lastTouchedAtMillis: Long
    )

    private val lock = Any()

    private val entries = LinkedHashMap<String, CacheEntry>(16, 0.75f, true)
    private val _slotStates = MutableStateFlow<Map<String, NativeAdSlotState>>(emptyMap())
    val slotStates: StateFlow<Map<String, NativeAdSlotState>> = _slotStates.asStateFlow()

    @Volatile
    private var generation: Long = 0L

    fun stateFor(slotKey: String): NativeAdSlotState = synchronized(lock) {
        entries[slotKey]?.state ?: NativeAdSlotState.Idle
    }

    /**
     * Requests a native ad for [slotKey] only when needed:
     * - Skips if placement is excluded or ads disabled.
     * - Skips if already loading.
     * - Skips if a fresh (non-expired) NativeAd is already cached.
     * - Skips if a recent failure is still within backoff cooldown.
     */
    fun loadIfNeeded(
        context: Context,
        placement: AdPlacement,
        slotKey: String,
        adUnitId: String,
        nowMillis: Long = SystemClock.elapsedRealtime()
    ) {
        if (!AdController.isPlacementAllowed(placement)) return
        val cfg = AdController.config
        val requestGeneration: Long

        val shouldLoad = synchronized(lock) {
            requestGeneration = generation
            val existing = entries[slotKey]
            when (val st = existing?.state) {
                is NativeAdSlotState.Loading -> false
                is NativeAdSlotState.Loaded -> {
                    val age = nowMillis - st.loadedAtMillis
                    if (age < cfg.adExpirationMillis) {
                        entries[slotKey] = existing.copy(lastTouchedAtMillis = nowMillis)
                        false
                    } else {
                        runCatching { st.ad.destroy() }
                        entries[slotKey] = CacheEntry(placement, NativeAdSlotState.Loading, nowMillis)
                        true
                    }
                }
                is NativeAdSlotState.Failed -> {
                    val elapsed = nowMillis - st.failedAtMillis
                    if (elapsed < cfg.failureRetryCooldownMillis) {
                        false
                    } else {
                        entries[slotKey] = CacheEntry(placement, NativeAdSlotState.Loading, nowMillis)
                        true
                    }
                }
                null, NativeAdSlotState.Idle -> {
                    entries[slotKey] = CacheEntry(placement, NativeAdSlotState.Loading, nowMillis)
                    true
                }
            }
        }

        if (!shouldLoad) return
        publishSnapshot()

        val appContext = context.applicationContext ?: context
        // Wait for core MobileAds initialization callback before scheduling AdLoader
        AdMobManager.runWhenInitialized(appContext) {
            startAdLoader(
                appContext = appContext,
                placement = placement,
                slotKey = slotKey,
                adUnitId = adUnitId,
                requestGeneration = requestGeneration
            )
        }
    }

    private fun startAdLoader(
        appContext: Context,
        placement: AdPlacement,
        slotKey: String,
        adUnitId: String,
        requestGeneration: Long
    ) {
        val stillValid = synchronized(lock) {
            generation == requestGeneration &&
                AdController.isPlacementAllowed(placement) &&
                entries[slotKey]?.state is NativeAdSlotState.Loading
        }
        if (!stillValid) return

        AdMobDiagnostics.logAdRequestStarted(
            format = "NATIVE_ADVANCED",
            placement = "${placement.id}:$slotKey",
            adUnitId = adUnitId,
            networkAvailable = AdMobDiagnostics.isNetworkAvailable(appContext)
        )

        runCatching {
            val adOptions = NativeAdOptions.Builder()
                .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                .setReturnUrlsForImageAssets(false)
                .setRequestMultipleImages(false)
                .build()

            val adLoader = AdLoader.Builder(appContext, adUnitId)
                .forNativeAd { nativeAd ->
                    AdMobDiagnostics.logAdLoadSuccess(
                        format = "NATIVE_ADVANCED",
                        placement = "${placement.id}:$slotKey",
                        adUnitId = adUnitId,
                        responseInfo = nativeAd.responseInfo
                    )
                    handleAdLoaded(
                        placement = placement,
                        slotKey = slotKey,
                        nativeAd = nativeAd,
                        requestGeneration = requestGeneration
                    )
                }
                .withAdListener(object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        AdMobDiagnostics.logAdLoadFailed(
                            format = "NATIVE_ADVANCED",
                            placement = "${placement.id}:$slotKey",
                            adUnitId = adUnitId,
                            loadAdError = adError
                        )
                        handleAdFailed(
                            placement = placement,
                            slotKey = slotKey,
                            errorCode = adError.code,
                            requestGeneration = requestGeneration
                        )
                    }

                    override fun onAdImpression() {
                        AdMobDiagnostics.logAdImpression(
                            format = "NATIVE_ADVANCED",
                            placement = "${placement.id}:$slotKey",
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdClicked() {
                        AdMobDiagnostics.logAdClicked(
                            format = "NATIVE_ADVANCED",
                            placement = "${placement.id}:$slotKey",
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdOpened() {
                        AdMobDiagnostics.logAdOpened(
                            format = "NATIVE_ADVANCED",
                            placement = "${placement.id}:$slotKey",
                            adUnitId = adUnitId
                        )
                    }

                    override fun onAdClosed() {
                        AdMobDiagnostics.logAdClosed(
                            format = "NATIVE_ADVANCED",
                            placement = "${placement.id}:$slotKey",
                            adUnitId = adUnitId
                        )
                    }
                })
                .withNativeAdOptions(adOptions)
                .build()

            adLoader.loadAd(AdRequest.Builder().build())
        }.onFailure { error ->
            AdMobDiagnostics.logAdLoadFailedException(
                format = "NATIVE_ADVANCED",
                placement = "${placement.id}:$slotKey",
                adUnitId = adUnitId,
                throwable = error
            )
            handleAdFailed(
                placement = placement,
                slotKey = slotKey,
                errorCode = -1,
                requestGeneration = requestGeneration
            )
        }
    }

    private fun handleAdLoaded(
        placement: AdPlacement,
        slotKey: String,
        nativeAd: NativeAd,
        requestGeneration: Long
    ) {
        val now = SystemClock.elapsedRealtime()
        var adToDestroy: NativeAd? = null
        val evictedAds = mutableListOf<NativeAd>()

        synchronized(lock) {
            if (generation != requestGeneration || !AdController.isPlacementAllowed(placement)) {
                adToDestroy = nativeAd
            } else {
                val previous = entries[slotKey]?.state
                if (previous is NativeAdSlotState.Loaded && previous.ad !== nativeAd) {
                    evictedAds += previous.ad
                }
                entries[slotKey] = CacheEntry(
                    placement = placement,
                    state = NativeAdSlotState.Loaded(nativeAd, now),
                    lastTouchedAtMillis = now
                )
                evictOverflowLocked(placement, evictedAds)
            }
        }

        adToDestroy?.let { runCatching { it.destroy() } }
        evictedAds.forEach { runCatching { it.destroy() } }
        if (adToDestroy == null) {
            publishSnapshot()
        }
    }

    private fun handleAdFailed(
        placement: AdPlacement,
        slotKey: String,
        errorCode: Int,
        requestGeneration: Long
    ) {
        val now = SystemClock.elapsedRealtime()
        val updated = synchronized(lock) {
            if (generation != requestGeneration) return@synchronized false
            entries[slotKey] = CacheEntry(
                placement = placement,
                state = NativeAdSlotState.Failed(now, errorCode),
                lastTouchedAtMillis = now
            )
            true
        }
        if (updated) {
            publishSnapshot()
        }
    }

    private fun evictOverflowLocked(placement: AdPlacement, evictedAds: MutableList<NativeAd>) {
        val maxLoaded = AdController.config.maxCachedAdsPerPlacement
        val loadedForPlacement = entries.entries
            .filter { it.value.placement == placement && it.value.state is NativeAdSlotState.Loaded }
            .sortedBy { it.value.lastTouchedAtMillis }

        val overflow = loadedForPlacement.size - maxLoaded
        if (overflow > 0) {
            for (i in 0 until overflow) {
                val victim = loadedForPlacement[i]
                val loaded = victim.value.state as? NativeAdSlotState.Loaded
                if (loaded != null) {
                    evictedAds += loaded.ad
                }
                entries.remove(victim.key)
            }
        }
    }

    fun destroySlot(slotKey: String) {
        val toDestroy = synchronized(lock) {
            val removed = entries.remove(slotKey)
            (removed?.state as? NativeAdSlotState.Loaded)?.ad
        }
        toDestroy?.let { runCatching { it.destroy() } }
        publishSnapshot()
    }

    fun destroyPlacement(placement: AdPlacement) {
        val toDestroy = mutableListOf<NativeAd>()
        synchronized(lock) {
            val iterator = entries.entries.iterator()
            while (iterator.hasNext()) {
                val entry = iterator.next()
                if (entry.value.placement == placement) {
                    (entry.value.state as? NativeAdSlotState.Loaded)?.ad?.let { toDestroy += it }
                    iterator.remove()
                }
            }
        }
        toDestroy.forEach { runCatching { it.destroy() } }
        if (toDestroy.isNotEmpty()) {
            publishSnapshot()
        }
    }

    fun destroyAll() {
        val toDestroy = mutableListOf<NativeAd>()
        synchronized(lock) {
            generation++
            entries.values.forEach { entry ->
                (entry.state as? NativeAdSlotState.Loaded)?.ad?.let { toDestroy += it }
            }
            entries.clear()
        }
        toDestroy.forEach { runCatching { it.destroy() } }
        publishSnapshot()
    }

    private fun publishSnapshot() {
        val snapshot = synchronized(lock) {
            entries.mapValues { it.value.state }
        }
        _slotStates.value = snapshot
    }
}
