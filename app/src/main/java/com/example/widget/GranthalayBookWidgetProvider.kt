package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Bundle
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.GranthalayPinStore
import com.example.data.GranthalayRepository
import com.example.data.PinnedBookEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

enum class PinWidgetOutcome {
    PIN_REQUEST_SENT,
    LAUNCHER_UNSUPPORTED,
    FAILED
}

data class PinWidgetResult(
    val outcome: PinWidgetOutcome,
    val message: String
)

class GranthalayBookWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                appWidgetIds.forEach { widgetId ->
                    updateSingleWidget(
                        context = context,
                        appWidgetId = widgetId,
                        refreshRemoteMetadata = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                updateSingleWidget(
                    context = context,
                    appWidgetId = appWidgetId,
                    refreshRemoteMetadata = false
                )
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        appWidgetIds.forEach { widgetId ->
            GranthalayPinStore.removeWidgetBinding(context, widgetId)
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        val activeIds = GranthalayPinStore.getActiveWidgetIds(
            context,
            GranthalayBookWidgetProvider::class.java
        )
        GranthalayPinStore.pruneInactiveWidgets(context, activeIds)
    }

    companion object {
        const val ACTION_PIN_WIDGET_CALLBACK = "com.example.action.PIN_WIDGET_CALLBACK"

        fun requestPinBookWidget(
            context: Context,
            entry: PinnedBookEntry
        ): PinWidgetResult {
            val appContext = context.applicationContext
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
                return PinWidgetResult(
                    PinWidgetOutcome.LAUNCHER_UNSUPPORTED,
                    "इस Android संस्करण पर ऐप के अंदर से सीधा विजेट पिन समर्थित नहीं है। कृपया होम स्क्रीन को दबाकर रखें -> Widgets -> \"SANATANAM पुस्तक विजेट\" जोड़ें।"
                )
            }

            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            if (!appWidgetManager.isRequestPinAppWidgetSupported) {
                return PinWidgetResult(
                    PinWidgetOutcome.LAUNCHER_UNSUPPORTED,
                    "आपका लॉन्चर सीधे विजेट पिन का समर्थन नहीं करता। कृपया होम स्क्रीन पर खाली स्थान को देर तक दबाएं -> Widgets चुनें -> \"SANATANAM पुस्तक विजेट\" जोड़कर यह पुस्तक चुनें।"
                )
            }

            GranthalayPinStore.savePendingWidgetPin(appContext, entry)

            val callbackIntent = Intent(appContext, GranthalayPinReceiver::class.java).apply {
                action = ACTION_PIN_WIDGET_CALLBACK
                putExtra(GranthalayPinStore.EXTRA_BOOK_STABLE_ID, entry.stableId)
                putExtra(GranthalayPinStore.EXTRA_BOOK_ID, entry.bookId)
                putExtra(GranthalayPinStore.EXTRA_BOOK_SLUG, entry.slug)
                putExtra(GranthalayPinStore.EXTRA_BOOK_URL, entry.bookUrl)
                putExtra(GranthalayPinStore.EXTRA_BOOK_READ_URL, entry.readUrl)
                putExtra(GranthalayPinStore.EXTRA_BOOK_TITLE, entry.title)
                putExtra(GranthalayPinStore.EXTRA_BOOK_COVER, entry.coverUrl)
                putExtra(GranthalayPinStore.EXTRA_OPEN_DIRECT_READER, entry.openReaderDirectly)
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val successCallback = PendingIntent.getBroadcast(
                appContext,
                (entry.stableId.hashCode() and 0x0FFFFFFF) + 50000,
                callbackIntent,
                flags
            )

            val provider = ComponentName(appContext, GranthalayBookWidgetProvider::class.java)
            val requested = runCatching {
                appWidgetManager.requestPinAppWidget(provider, null, successCallback)
            }.getOrDefault(false)

            return if (requested) {
                PinWidgetResult(
                    PinWidgetOutcome.PIN_REQUEST_SENT,
                    "\"${entry.title}\" का होम स्क्रीन विजेट जोड़ने का अनुरोध भेजा गया है।"
                )
            } else {
                PinWidgetResult(
                    PinWidgetOutcome.FAILED,
                    "विजेट जोड़ने का अनुरोध भेजा नहीं जा सका। आप होम स्क्रीन -> Widgets से भी जोड़ सकते हैं।"
                )
            }
        }

        suspend fun updateWidgetsForBook(context: Context, widgetIds: List<Int>) {
            widgetIds.forEach { id ->
                updateSingleWidget(context, id, refreshRemoteMetadata = false)
            }
        }

        suspend fun updateSingleWidget(
            context: Context,
            appWidgetId: Int,
            refreshRemoteMetadata: Boolean
        ) {
            val appContext = context.applicationContext
            val appWidgetManager = AppWidgetManager.getInstance(appContext)
            var entry = GranthalayPinStore.getWidgetBinding(appContext, appWidgetId)

            val initialEntry = entry
            if (initialEntry != null && refreshRemoteMetadata) {
                runCatching {
                    val repo = GranthalayRepository(appContext)
                    repo.fetchBookDetail(
                        url = initialEntry.bookUrl,
                        fallbackTitle = initialEntry.title,
                        fallbackCover = initialEntry.coverUrl
                    ).onSuccess { latestDetail ->
                        val updatedEntry = GranthalayPinStore.entryFromDetail(
                            latestDetail,
                            openReaderDirectly = initialEntry.openReaderDirectly
                        )
                        val sync = GranthalayPinStore.syncUpdatedBookMetadata(appContext, updatedEntry)
                        entry = updatedEntry
                        if (sync.shortcutNeedsRefresh) {
                            GranthalayShortcutHelper.refreshPinnedShortcutIfExists(appContext, updatedEntry)
                        }
                    }
                }
            }

            val resolvedEntry = entry
            val roundedCoverBitmap: Bitmap? = if (resolvedEntry != null) {
                val raw = GranthalayShortcutHelper.loadBookCoverBitmap(
                    context = appContext,
                    coverUrl = resolvedEntry.coverUrl,
                    maxDimension = 360
                )
                raw?.let {
                    GranthalayShortcutHelper.createRoundedWidgetCoverBitmap(
                        coverBitmap = it,
                        targetWidth = 240,
                        targetHeight = 330,
                        cornerRadiusPx = 18f
                    )
                }
            } else {
                null
            }

            val clickPendingIntent = buildWidgetClickPendingIntent(
                context = appContext,
                appWidgetId = appWidgetId,
                entry = entry
            )

            val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            val remoteViews = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val small = buildLayoutRemoteViews(
                    context = appContext,
                    layoutId = R.layout.widget_granthalay_small,
                    entry = entry,
                    coverBitmap = roundedCoverBitmap,
                    clickPendingIntent = clickPendingIntent
                )
                val medium = buildLayoutRemoteViews(
                    context = appContext,
                    layoutId = R.layout.widget_granthalay_medium,
                    entry = entry,
                    coverBitmap = roundedCoverBitmap,
                    clickPendingIntent = clickPendingIntent
                )
                val large = buildLayoutRemoteViews(
                    context = appContext,
                    layoutId = R.layout.widget_granthalay_large,
                    entry = entry,
                    coverBitmap = roundedCoverBitmap,
                    clickPendingIntent = clickPendingIntent
                )
                RemoteViews(
                    mapOf(
                        SizeF(110f, 110f) to small,
                        SizeF(210f, 110f) to medium,
                        SizeF(210f, 210f) to large
                    )
                )
            } else {
                val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
                val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 110)
                val layoutId = when {
                    minW >= 200 && minH >= 190 -> R.layout.widget_granthalay_large
                    minW >= 190 -> R.layout.widget_granthalay_medium
                    else -> R.layout.widget_granthalay_small
                }
                buildLayoutRemoteViews(
                    context = appContext,
                    layoutId = layoutId,
                    entry = entry,
                    coverBitmap = roundedCoverBitmap,
                    clickPendingIntent = clickPendingIntent
                )
            }

            appWidgetManager.updateAppWidget(appWidgetId, remoteViews)
        }

        private fun buildLayoutRemoteViews(
            context: Context,
            layoutId: Int,
            entry: PinnedBookEntry?,
            coverBitmap: Bitmap?,
            clickPendingIntent: PendingIntent
        ): RemoteViews {
            val rv = RemoteViews(context.packageName, layoutId)
            rv.setOnClickPendingIntent(R.id.widget_root, clickPendingIntent)

            if (entry == null) {
                rv.setTextViewText(R.id.widget_book_title, "टैप कर पुस्तक चुनें")
                rv.setImageViewResource(R.id.widget_cover_image, R.drawable.shri_sanatanam_logo)
                if (layoutId != R.layout.widget_granthalay_small) {
                    rv.setTextViewText(R.id.widget_book_author, "श्री सनातनम् ग्रंथालय")
                    rv.setTextViewText(R.id.widget_action_cta, "📚 पुस्तक चुनें")
                    rv.setViewVisibility(R.id.widget_book_badge, View.GONE)
                }
                return rv
            }

            rv.setTextViewText(R.id.widget_book_title, entry.title)
            if (coverBitmap != null) {
                rv.setImageViewBitmap(R.id.widget_cover_image, coverBitmap)
            } else {
                rv.setImageViewResource(R.id.widget_cover_image, R.drawable.shri_sanatanam_logo)
            }

            if (layoutId != R.layout.widget_granthalay_small) {
                val authorLine = entry.authorName.ifBlank { "श्री सनातनम् ग्रंथालय" }
                rv.setTextViewText(R.id.widget_book_author, authorLine)

                val badgeText = when {
                    entry.isPurchased -> "खरीदी गई"
                    entry.isFree -> "निःशुल्क"
                    entry.priceText.isNotBlank() -> entry.priceText
                    else -> "ग्रंथ"
                }
                rv.setViewVisibility(R.id.widget_book_badge, View.VISIBLE)
                rv.setTextViewText(R.id.widget_book_badge, badgeText)

                val ctaLabel = if (entry.openReaderDirectly && entry.readUrl.isNotBlank()) {
                    "📖 सीधे पढ़ें"
                } else {
                    "📖 ग्रंथ खोलें"
                }
                rv.setTextViewText(R.id.widget_action_cta, ctaLabel)
            }

            return rv
        }

        private fun buildWidgetClickPendingIntent(
            context: Context,
            appWidgetId: Int,
            entry: PinnedBookEntry?
        ): PendingIntent {
            val intent = if (entry != null) {
                GranthalayPinStore.buildLaunchBookIntent(
                    context = context,
                    entry = entry,
                    openReader = entry.openReaderDirectly
                )
            } else {
                Intent(context, GranthalayWidgetConfigActivity::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_CONFIGURE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            return PendingIntent.getActivity(
                context,
                appWidgetId + 10000,
                intent,
                flags
            )
        }
    }
}
