package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thread-safe bootstrapper for the Google Mobile Ads SDK.
 */
object SanatanamAdSdk {
    private const val TAG = "SanatanamAdSdk"
    private val initStarted = AtomicBoolean(false)
    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun initializeOnce(context: Context, onReady: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        if (_isInitialized.value) {
            onReady?.invoke()
            return
        }
        if (initStarted.compareAndSet(false, true)) {
            try {
                MobileAds.initialize(appContext) { status ->
                    _isInitialized.value = true
                    Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.keys}")
                    onReady?.invoke()
                }
            } catch (t: Throwable) {
                initStarted.set(false)
                Log.w(TAG, "AdMob initialization deferred: ${t.message}")
            }
        } else {
            onReady?.invoke()
        }
    }

    fun buildAdRequest(): AdRequest = AdRequest.Builder().build()
}

/**
 * Safely unwraps a Compose Context to its host Activity for fullscreen AdMob ads.
 */
fun Context.findHostActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
