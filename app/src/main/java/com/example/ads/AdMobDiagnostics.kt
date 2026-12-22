package com.example.ads

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.ResponseInfo
import com.google.android.gms.ads.initialization.AdapterStatus
import com.google.android.gms.ads.initialization.InitializationStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Structured event types recorded by [AdMobDiagnostics] for Logcat & diagnostic auditing.
 */
enum class AdDiagnosticEventType {
    SDK_INIT_STARTED,
    SDK_INIT_COMPLETE,
    SDK_INIT_FAILED,
    AD_REQUEST_STARTED,
    AD_LOAD_SUCCESS,
    AD_LOAD_FAILED,
    AD_IMPRESSION,
    AD_CLICKED,
    AD_OPENED,
    AD_CLOSED,
    AD_SHOW_SUCCESS,
    AD_SHOW_FAILED,
    AD_DISMISSED
}

/**
 * Single immutable diagnostic log entry (never contains user PII).
 */
data class AdDiagnosticEvent(
    val timestampMillis: Long,
    val type: AdDiagnosticEventType,
    val format: String,
    val placement: String,
    val adUnitId: String = "",
    val mode: String = "",
    val errorCode: Int? = null,
    val errorCodeName: String? = null,
    val isNoFill: Boolean = false,
    val message: String = "",
    val responseInfoSummary: String = ""
)

/**
 * Centralized Google AdMob Diagnostic & Logcat Monitoring System.
 *
 * Logcat filter tag: `SanatanamAdMob`
 *
 * Reports:
 * - SDK Initialization status & adapter readiness
 * - Ad Request started (with environment TEST/PRODUCTION & network check)
 * - Ad Request successful (with responseId & mediation adapter)
 * - Ad Load failed (with official Google Error Code name, NO_FILL classification,
 *   domain, message, ResponseInfo, and probable app-side vs server-side cause)
 * - Ad Impression, Clicked, Opened, Closed, Showed, Show Failed, Dismissed callbacks
 */
object AdMobDiagnostics {

    const val LOG_TAG = "SanatanamAdMob"
    private const val MAX_EVENTS = 100

    private val lock = Any()
    private val ringBuffer = ArrayDeque<AdDiagnosticEvent>(MAX_EVENTS)

    private val _events = MutableStateFlow<List<AdDiagnosticEvent>>(emptyList())
    val events: StateFlow<List<AdDiagnosticEvent>> = _events.asStateFlow()

    fun errorCodeName(code: Int): String = when (code) {
        AdRequest.ERROR_CODE_INTERNAL_ERROR -> "ERROR_CODE_INTERNAL_ERROR"
        AdRequest.ERROR_CODE_INVALID_REQUEST -> "ERROR_CODE_INVALID_REQUEST"
        AdRequest.ERROR_CODE_NETWORK_ERROR -> "ERROR_CODE_NETWORK_ERROR"
        AdRequest.ERROR_CODE_NO_FILL -> "ERROR_CODE_NO_FILL"
        AdRequest.ERROR_CODE_APP_ID_MISSING -> "ERROR_CODE_APP_ID_MISSING"
        AdRequest.ERROR_CODE_REQUEST_ID_MISMATCH -> "ERROR_CODE_REQUEST_ID_MISMATCH"
        AdRequest.ERROR_CODE_INVALID_AD_STRING -> "ERROR_CODE_INVALID_AD_STRING"
        AdRequest.ERROR_CODE_MEDIATION_NO_FILL -> "ERROR_CODE_MEDIATION_NO_FILL"
        else -> "ERROR_CODE_UNKNOWN($code)"
    }

    fun showErrorCodeName(code: Int): String = when (code) {
        0 -> "ERROR_CODE_INTERNAL_ERROR"
        1 -> "ERROR_CODE_AD_REUSED"
        2 -> "ERROR_CODE_NOT_READY"
        3 -> "ERROR_CODE_APP_NOT_FOREGROUND"
        else -> "ERROR_CODE_SHOW_UNKNOWN($code)"
    }

    fun diagnoseErrorCause(code: Int): String = when (code) {
        AdRequest.ERROR_CODE_NO_FILL,
        AdRequest.ERROR_CODE_MEDIATION_NO_FILL ->
            "Google server/inventory side: No ad returned (check AdMob account status, app review, app-ads.txt, or new ad unit warm-up)."
        AdRequest.ERROR_CODE_NETWORK_ERROR ->
            "Network issue: Device offline, DNS blocked, proxy/ad-blocker, or timeout."
        AdRequest.ERROR_CODE_INVALID_REQUEST ->
            "App/AdUnit config issue: Check Ad Unit ID format, ad format match, or request configuration."
        AdRequest.ERROR_CODE_APP_ID_MISSING ->
            "Manifest config issue: Missing com.google.android.gms.ads.APPLICATION_ID meta-data."
        AdRequest.ERROR_CODE_INTERNAL_ERROR ->
            "Google Ads SDK/server internal error or temporary WebView/Play Services issue."
        AdRequest.ERROR_CODE_REQUEST_ID_MISMATCH ->
            "Request mismatch: Ad response ID did not match request ID."
        AdRequest.ERROR_CODE_INVALID_AD_STRING ->
            "Invalid ad string configuration."
        else -> "Check Logcat error domain and ResponseInfo for details."
    }

    fun formatResponseInfo(responseInfo: ResponseInfo?): String {
        if (responseInfo == null) return "responseInfo=null"
        return buildString {
            append("responseId=").append(responseInfo.responseId ?: "none")
            append(", adapter=").append(responseInfo.mediationAdapterClassName ?: "none")
            responseInfo.loadedAdapterResponseInfo?.let { loaded ->
                append(", loadedAdapter=").append(loaded.adapterClassName)
                append(", latencyMs=").append(loaded.latencyMillis)
            }
        }
    }

    fun isNetworkAvailable(context: Context): Boolean {
        return runCatching {
            val cm = context.applicationContext
                .getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return@runCatching true
            val network = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(network) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    private fun currentMode(): String =
        if (AdController.isTestModeEnabled()) "TEST" else "PRODUCTION"

    fun logSdkInitStarted() {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.SDK_INIT_STARTED,
                format = "SDK",
                placement = "global",
                mode = currentMode(),
                message = "MobileAds initialization started (maxRating=${AdMobConfiguration.MAX_AD_CONTENT_RATING})"
            ),
            level = Log.INFO
        )
    }

    fun logSdkInitComplete(status: InitializationStatus) {
        val adapterSummary = runCatching {
            status.adapterStatusMap.entries.joinToString("; ") { (name, st) ->
                val state = if (st.initializationState == AdapterStatus.State.READY) "READY" else "NOT_READY"
                "$name=$state(${st.latency}ms${if (st.description.isNotBlank()) ", ${st.description}" else ""})"
            }
        }.getOrDefault("unavailable")

        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.SDK_INIT_COMPLETE,
                format = "SDK",
                placement = "global",
                mode = currentMode(),
                message = "MobileAds initialized | adapters=[$adapterSummary]"
            ),
            level = Log.INFO
        )
    }

    fun logSdkInitFailed(throwable: Throwable) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.SDK_INIT_FAILED,
                format = "SDK",
                placement = "global",
                mode = currentMode(),
                message = "MobileAds initialization failed: ${throwable.javaClass.simpleName}: ${throwable.message}"
            ),
            level = Log.ERROR
        )
    }

    fun logAdRequestStarted(
        format: String,
        placement: String,
        adUnitId: String,
        networkAvailable: Boolean
    ) {
        val netText = if (networkAvailable) "online" else "OFFLINE"
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_REQUEST_STARTED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Request started ($netText)"
            ),
            level = if (networkAvailable) Log.INFO else Log.WARN
        )
    }

    fun logAdLoadSuccess(
        format: String,
        placement: String,
        adUnitId: String,
        responseInfo: ResponseInfo?
    ) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_LOAD_SUCCESS,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Ad loaded successfully",
                responseInfoSummary = formatResponseInfo(responseInfo)
            ),
            level = Log.INFO
        )
    }

    fun logAdLoadFailed(
        format: String,
        placement: String,
        adUnitId: String,
        loadAdError: LoadAdError
    ) {
        val code = loadAdError.code
        val codeName = errorCodeName(code)
        val noFill = code == AdRequest.ERROR_CODE_NO_FILL ||
            code == AdRequest.ERROR_CODE_MEDIATION_NO_FILL
        val cause = diagnoseErrorCause(code)
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_LOAD_FAILED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                errorCode = code,
                errorCodeName = codeName,
                isNoFill = noFill,
                message = "Load failed: $codeName (code=$code, domain=${loadAdError.domain}, msg=${loadAdError.message}) | $cause",
                responseInfoSummary = formatResponseInfo(loadAdError.responseInfo)
            ),
            level = if (noFill) Log.WARN else Log.ERROR
        )
    }

    fun logAdLoadFailedException(
        format: String,
        placement: String,
        adUnitId: String,
        throwable: Throwable
    ) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_LOAD_FAILED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                errorCode = -1,
                errorCodeName = "EXCEPTION",
                message = "Load exception: ${throwable.javaClass.simpleName}: ${throwable.message}"
            ),
            level = Log.ERROR
        )
    }

    fun logAdImpression(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_IMPRESSION,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Impression recorded"
            ),
            level = Log.INFO
        )
    }

    fun logAdClicked(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_CLICKED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Ad clicked"
            ),
            level = Log.INFO
        )
    }

    fun logAdOpened(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_OPENED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Ad overlay opened"
            ),
            level = Log.INFO
        )
    }

    fun logAdClosed(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_CLOSED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Ad overlay closed"
            ),
            level = Log.INFO
        )
    }

    fun logAdShowSuccess(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_SHOW_SUCCESS,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Full-screen ad displayed"
            ),
            level = Log.INFO
        )
    }

    fun logAdShowFailed(format: String, placement: String, adUnitId: String, adError: AdError) {
        val codeName = showErrorCodeName(adError.code)
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_SHOW_FAILED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                errorCode = adError.code,
                errorCodeName = codeName,
                message = "Display failed: $codeName (code=${adError.code}, domain=${adError.domain}, msg=${adError.message})"
            ),
            level = Log.ERROR
        )
    }

    fun logAdDismissed(format: String, placement: String, adUnitId: String) {
        record(
            AdDiagnosticEvent(
                timestampMillis = System.currentTimeMillis(),
                type = AdDiagnosticEventType.AD_DISMISSED,
                format = format,
                placement = placement,
                adUnitId = adUnitId,
                mode = currentMode(),
                message = "Full-screen ad dismissed"
            ),
            level = Log.INFO
        )
    }

    private fun record(event: AdDiagnosticEvent, level: Int) {
        synchronized(lock) {
            if (ringBuffer.size >= MAX_EVENTS) {
                ringBuffer.removeFirst()
            }
            ringBuffer.addLast(event)
            _events.value = ringBuffer.toList()
        }

        val line = buildString {
            append('[').append(event.type.name).append("] ")
            append("format=").append(event.format)
            append(" placement=").append(event.placement)
            if (event.mode.isNotEmpty()) append(" mode=").append(event.mode)
            if (event.adUnitId.isNotEmpty()) append(" unit=").append(event.adUnitId)
            if (event.isNoFill) append(" NO_FILL=true")
            if (event.message.isNotEmpty()) append(" | ").append(event.message)
            if (event.responseInfoSummary.isNotEmpty()) append(" | ").append(event.responseInfoSummary)
        }

        runCatching {
            when (level) {
                Log.ERROR -> Log.e(LOG_TAG, line)
                Log.WARN -> Log.w(LOG_TAG, line)
                else -> Log.i(LOG_TAG, line)
            }
        }
    }

    fun resetForTest() {
        synchronized(lock) {
            ringBuffer.clear()
            _events.value = emptyList()
        }
    }
}
