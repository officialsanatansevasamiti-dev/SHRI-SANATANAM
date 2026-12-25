package com.example.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build

/**
 * Centralized bandwidth & data-saver guard so Shri Sanatanam stays crisp and responsive
 * on older 4G / metered / low-bandwidth phones without draining mobile data.
 */
object NetworkBandwidthHelper {

    data class NetworkProfile(
        val isOnline: Boolean,
        val isUnmeteredWifi: Boolean,
        val isDataSaverOn: Boolean,
        val downstreamKbps: Int
    ) {
        val isConstrained: Boolean
            get() = !isOnline || isDataSaverOn || (!isUnmeteredWifi && downstreamKbps in 1..6000)
    }

    fun inspect(context: Context): NetworkProfile {
        val cm = runCatching {
            context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull() ?: return NetworkProfile(
            isOnline = true,
            isUnmeteredWifi = false,
            isDataSaverOn = false,
            downstreamKbps = 0
        )

        val dataSaverOn = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { cm.restrictBackgroundStatus == ConnectivityManager.RESTRICT_BACKGROUND_STATUS_ENABLED }
                .getOrDefault(false)
        } else {
            false
        }

        val network = runCatching { cm.activeNetwork }.getOrNull()
        val caps = network?.let { runCatching { cm.getNetworkCapabilities(it) }.getOrNull() }
        if (caps == null) {
            return NetworkProfile(
                isOnline = false,
                isUnmeteredWifi = false,
                isDataSaverOn = dataSaverOn,
                downstreamKbps = 0
            )
        }

        val online = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        val unmetered = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) ||
            caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val metered = runCatching { cm.isActiveNetworkMetered }.getOrDefault(!unmetered)
        val kbps = runCatching { caps.linkDownstreamBandwidthKbps }.getOrDefault(0)

        return NetworkProfile(
            isOnline = online,
            isUnmeteredWifi = unmetered && !metered,
            isDataSaverOn = dataSaverOn,
            downstreamKbps = kbps
        )
    }

    fun isOnline(context: Context): Boolean = inspect(context).isOnline

    fun isConstrainedNetwork(context: Context): Boolean = inspect(context).isConstrained

    /**
     * Background fullscreen ads (App Open / Interstitial) are only preloaded when online
     * and the user has not enabled Android Data Saver.
     */
    fun shouldPreloadBackgroundAds(context: Context): Boolean {
        val profile = inspect(context)
        return profile.isOnline && !profile.isDataSaverOn
    }

    /**
     * Heavy video native ads and multi-waterfall retries are throttled on metered/slow 4G.
     */
    fun shouldAllowHeavyVideoAds(context: Context): Boolean {
        val profile = inspect(context)
        return profile.isOnline && !profile.isDataSaverOn && profile.isUnmeteredWifi
    }

    /**
     * Strict retry cap so failed ad calls NEVER loop forever and eat mobile data.
     */
    fun maxAdRetryAttempts(context: Context): Int {
        val profile = inspect(context)
        return when {
            !profile.isOnline || profile.isDataSaverOn -> 0
            profile.isUnmeteredWifi -> 2
            else -> 1
        }
    }

    /**
     * Max candidate ad unit waterfall attempts per Native Ad slot.
     */
    fun maxNativeWaterfallAttempts(context: Context): Int {
        val profile = inspect(context)
        return when {
            !profile.isOnline -> 0
            profile.isUnmeteredWifi && !profile.isDataSaverOn -> 2
            else -> 1
        }
    }

    /**
     * Cooldown between automatic Dashboard network syncs (user can still pull/tap refresh anytime).
     */
    fun dashboardRefreshCooldownMs(context: Context): Long {
        val profile = inspect(context)
        return if (profile.isUnmeteredWifi && !profile.isDataSaverOn) 30_000L else 60_000L
    }

    /**
     * Cooldown between automatic app update checks on ON_RESUME.
     */
    const val UPDATE_CHECK_COOLDOWN_MS: Long = 15L * 60_000L
}
