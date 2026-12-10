package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.example.data.GranthalayBook
import com.example.data.GranthalayPinStore
import com.example.data.GranthalayRepository
import com.example.data.PinnedBookEntry
import com.example.data.PortalUrls
import com.example.ui.granthalay.GranthalayHomePinManagerScreen
import com.example.ui.theme.ShriSanatanamTheme
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

class GranthalayWidgetConfigActivity : ComponentActivity() {
    private var appWidgetId: Int = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val existingBinding = GranthalayPinStore.getWidgetBinding(this, appWidgetId)

        setContent {
            ShriSanatanamTheme {
                val scope = rememberCoroutineScope()
                var catalogBooks by remember { mutableStateOf<List<GranthalayBook>>(emptyList()) }
                var isLoading by remember { mutableStateOf(true) }
                var refreshTick by remember { mutableStateOf(0) }

                LaunchedEffect(refreshTick) {
                    isLoading = true
                    val repo = GranthalayRepository(applicationContext)
                    val loaded = loadAllCatalogBooks(repo)
                    catalogBooks = loaded
                    isLoading = false
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    GranthalayHomePinManagerScreen(
                        books = catalogBooks,
                        isLoadingCatalog = isLoading,
                        isWidgetPickerMode = true,
                        preselectedStableId = existingBinding?.stableId.orEmpty(),
                        onRefreshCatalog = { refreshTick++ },
                        onBookSelectedForWidget = { selectedEntry: PinnedBookEntry ->
                            GranthalayPinStore.bindWidget(applicationContext, appWidgetId, selectedEntry)
                            scope.launch {
                                GranthalayBookWidgetProvider.updateSingleWidget(
                                    context = applicationContext,
                                    appWidgetId = appWidgetId,
                                    refreshRemoteMetadata = false
                                )
                                val resultValue = Intent().putExtra(
                                    AppWidgetManager.EXTRA_APPWIDGET_ID,
                                    appWidgetId
                                )
                                setResult(RESULT_OK, resultValue)
                                finish()
                            }
                        }
                    )
                }
            }
        }
    }

    private suspend fun loadAllCatalogBooks(repo: GranthalayRepository): List<GranthalayBook> = coroutineScope {
        val searchDeferred = async { repo.fetchSearchPage("", forceRefresh = false).getOrNull() }
        val homeDeferred = async { repo.fetchHome(forceRefresh = false).getOrNull() }
        val allDeferred = async { repo.fetchBookCollection(PortalUrls.GRANTHALAY_BOOKS, "सभी पुस्तकें").getOrNull() }

        val search = searchDeferred.await()
        val home = homeDeferred.await()
        val allBooks = allDeferred.await()

        val combined = buildList {
            search?.allBooksCatalog?.let { addAll(it) }
            allBooks?.books?.let { addAll(it) }
            home?.let { h ->
                addAll(h.featuredBooks)
                addAll(h.yourBooks)
                addAll(h.followingBooks)
                h.categoryBlocks.forEach { addAll(it.books) }
                h.authorBlocks.forEach { addAll(it.books) }
            }
        }
        combined
            .filter { it.title.isNotBlank() && it.bookUrl.isNotBlank() }
            .distinctBy { GranthalayPinStore.entryFromBook(it).stableId }
    }
}
