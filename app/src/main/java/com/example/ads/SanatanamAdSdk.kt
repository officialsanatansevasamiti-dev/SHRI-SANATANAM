package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Thread-safe bootstrapper for the Google Mobile Ads SDK.
 * Queues concurrent onReady callbacks until MobileAds.initialize actually completes.
 */
object SanatanamAdSdk {
    private const val TAG = "SanatanamAdSdk"
    private val mainHandler = Handler(Looper.getMainLooper())
    private val initStarted = AtomicBoolean(false)
    private val pendingLock = Any()
    private val pendingCallbacks = mutableListOf<() -> Unit>()

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun initializeOnce(context: Context, onReady: (() -> Unit)? = null) {
        val appContext = context.applicationContext
        if (_isInitialized.value) {
            if (onReady != null) {
                runOnMain(onReady)
            }
            return
        }

        if (onReady != null) {
            synchronized(pendingLock) {
                if (_isInitialized.value) {
                    runOnMain(onReady)
                    return
                }
                pendingCallbacks.add(onReady)
            }
        }

        if (initStarted.compareAndSet(false, true)) {
            try {
                MobileAds.initialize(appContext) { status ->
                    _isInitialized.value = true
                    Log.d(TAG, "AdMob initialized (${SanatanamAdConfig.ADMOB_APP_ID}): ${status.adapterStatusMap.keys}")
                    val callbacksToRun = synchronized(pendingLock) {
                        val copy = pendingCallbacks.toList()
                        pendingCallbacks.clear()
                        copy
                    }
                    runOnMain {
                        callbacksToRun.forEach { cb ->
                            try {
                                cb()
                            } catch (t: Throwable) {
                                Log.w(TAG, "AdMob ready callback error: ${t.message}")
                            }
                        }
                    }
                }
            } catch (t: Throwable) {
                initStarted.set(false)
                Log.e(TAG, "AdMob initialization error: ${t.message}", t)
                synchronized(pendingLock) {
                    pendingCallbacks.clear()
                }
            }
        }
    }

    fun buildAdRequest(): AdRequest = AdRequest.Builder().build()

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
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
