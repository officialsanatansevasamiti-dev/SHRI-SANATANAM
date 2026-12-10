package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.GranthalayPinStore
import com.example.data.PinnedBookEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class GranthalayPinReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action.orEmpty()
        when (action) {
            GranthalayShortcutHelper.ACTION_PIN_SHORTCUT_CALLBACK -> {
                val stableId = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_STABLE_ID).orEmpty()
                val title = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_TITLE).orEmpty()
                val bookUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_URL).orEmpty()
                if (stableId.isNotBlank() && title.isNotBlank() && bookUrl.isNotBlank()) {
                    val entry = PinnedBookEntry(
                        stableId = stableId,
                        bookId = intent.getIntExtra(GranthalayPinStore.EXTRA_BOOK_ID, 0),
                        slug = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_SLUG).orEmpty(),
                        title = title,
                        coverUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_COVER).orEmpty(),
                        bookUrl = bookUrl,
                        readUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_READ_URL).orEmpty(),
                        openReaderDirectly = intent.getBooleanExtra(
                            GranthalayPinStore.EXTRA_OPEN_DIRECT_READER,
                            false
                        )
                    )
                    GranthalayPinStore.savePinnedShortcutRecord(context, entry)
                }
            }

            GranthalayBookWidgetProvider.ACTION_PIN_WIDGET_CALLBACK -> {
                val appWidgetId = intent.getIntExtra(
                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                    AppWidgetManager.INVALID_APPWIDGET_ID
                )
                if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) return
                val entry = extractEntryFromIntent(intent)
                    ?: GranthalayPinStore.consumePendingWidgetPin(context)
                    ?: return
                GranthalayPinStore.consumePendingWidgetPin(context)
                GranthalayPinStore.bindWidget(context, appWidgetId, entry)

                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        GranthalayBookWidgetProvider.updateSingleWidget(context, appWidgetId, refreshRemoteMetadata = false)
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    private fun extractEntryFromIntent(intent: Intent): PinnedBookEntry? {
        val stableId = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_STABLE_ID).orEmpty()
        val title = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_TITLE).orEmpty()
        val bookUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_URL).orEmpty()
        if (stableId.isBlank() || title.isBlank() || bookUrl.isBlank()) return null
        return PinnedBookEntry(
            stableId = stableId,
            bookId = intent.getIntExtra(GranthalayPinStore.EXTRA_BOOK_ID, 0),
            slug = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_SLUG).orEmpty(),
            title = title,
            coverUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_COVER).orEmpty(),
            bookUrl = bookUrl,
            readUrl = intent.getStringExtra(GranthalayPinStore.EXTRA_BOOK_READ_URL).orEmpty(),
            openReaderDirectly = intent.getBooleanExtra(
                GranthalayPinStore.EXTRA_OPEN_DIRECT_READER,
                false
            )
        )
    }
}
