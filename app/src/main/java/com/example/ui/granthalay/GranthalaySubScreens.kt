package com.example.ui.granthalay

import com.example.data.*
import com.example.widget.GranthalayShortcutHelper
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.layout.fillMaxSize
import kotlinx.coroutines.launch

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdPlacement
import com.example.ads.InterstitialTransitionSource
import com.example.ads.SanatanamBannerAd
import com.example.ads.SanatanamInterstitialManager
import com.example.ads.findHostActivity
import com.example.data.GranthalayCollectionKind
import com.example.data.PortalUrls
import com.example.ui.components.SanatanamComingSoonDialog
import com.example.ui.theme.PoppinsFontFamily
import com.example.ui.theme.TiroDevanagariFontFamily

@Composable
fun GranthalayPortalScreen(
    onOpenSanatanamPortal: () -> Unit,
    onOpenInrWallet: () -> Unit = onOpenSanatanamPortal,
    onRequireLogin: () -> Unit = {},
    walletReturnRefreshTick: Int = 0,
    initialOpenUrl: String? = null,
    onInitialUrlConsumed: () -> Unit = {},
    onWalletUpdated: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: GranthalayViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val hostActivity = remember(context) { context.findHostActivity() }
    val scope = rememberCoroutineScope()
    var comingSoonFeature by remember { mutableStateOf<String?>(null) }
    var showFirstTimeGranthalayPrompt by remember {
        mutableStateOf(
            !GranthalayPinStore.hasRespondedToGranthalayPrompt(context) &&
                !GranthalayPinStore.isGranthalayAppShortcutPinned(context)
        )
    }

    LaunchedEffect(walletReturnRefreshTick) {
        if (walletReturnRefreshTick > 0) {
            viewModel.refreshCurrent()
        }
    }

    if (showFirstTimeGranthalayPrompt) {
        GranthalayFirstTimeShortcutPromptDialog(
            onDismiss = {
                GranthalayPinStore.markGranthalayPromptResponded(context, false)
                showFirstTimeGranthalayPrompt = false
            },
            onAcceptAddShortcut = {
                GranthalayPinStore.markGranthalayPromptResponded(context, true)
                showFirstTimeGranthalayPrompt = false
                scope.launch {
                    val res = GranthalayShortcutHelper.pinOrUpdateGranthalayAppShortcut(context)
                    Toast.makeText(context, res.message, Toast.LENGTH_LONG).show()
                }
            }
        )
    }

    if (comingSoonFeature != null) {
        SanatanamComingSoonDialog(
            featureTitle = comingSoonFeature.orEmpty(),
            isHindi = true,
            onDismiss = { comingSoonFeature = null }
        )
    }

    BackHandler {
        if (uiState.currentDestination is GranthalayDestination.Reader) {
            // Strictly NO interstitial on back-button presses or when exiting book reading
            if (uiState.backStack.size > 1) {
                viewModel.navigateBack()
            } else {
                onOpenSanatanamPortal()
            }
        } else {
            val popped = viewModel.navigateBack()
            if (!popped) {
                onOpenSanatanamPortal()
            }
        }
    }

    val showNonSangamComingSoon: (String) -> Unit = { url ->
        val lower = url.lowercase()
        comingSoonFeature = when {
            lower.contains("abooks") || lower.contains("shruti") -> "ऑडियो बुक्स (Audio Books)"
            lower.contains("vbooks") || lower.contains("drishyam") -> "वीडियो बुक्स (Video Books)"
            lower.contains(".pdf") -> "PDF डाउनलोड सुविधा"
            else -> "यह सुविधा"
        }
    }

    val handleExternalOrSangamUrl: (String) -> Unit = { url ->
        val lower = url.lowercase()
        if (lower.contains("sangam")) {
            viewModel.handleGranthalayLink(
                url = url,
                onExternalPortalUrl = showNonSangamComingSoon
            )
        } else {
            showNonSangamComingSoon(url)
        }
    }

    LaunchedEffect(initialOpenUrl) {
        val url = initialOpenUrl?.trim().orEmpty()
        if (url.isNotBlank()) {
            viewModel.handleGranthalayLink(
                url = url,
                onExternalPortalUrl = showNonSangamComingSoon
            )
            onInitialUrlConsumed()
        }
    }

    val currentDest = uiState.currentDestination
    // Full-screen immersive flows matching scan-search.php and read.php (without outer bottom nav)
    when (currentDest) {
        is GranthalayDestination.QrScanner -> {
            GranthalayQrScannerScreen(
                onBackClick = {
                    if (!viewModel.navigateBack()) onOpenSanatanamPortal()
                },
                onGranthalayUrlDetected = { url ->
                    viewModel.handleGranthalayLink(
                        url = url,
                        onExternalPortalUrl = handleExternalOrSangamUrl
                    )
                },
                onExternalUrlDetected = handleExternalOrSangamUrl,
                onBookCodeDetected = { code ->
                    viewModel.openSearch(code)
                }
            )
            return
        }

        is GranthalayDestination.Reader -> {
            val recommendedForReader = remember(
                uiState.readerData,
                uiState.bookDetail,
                uiState.homeData,
                uiState.searchPageData
            ) {
                viewModel.getReaderRecommendations()
            }
            GranthalayReaderScreen(
                reader = uiState.readerData,
                fallbackTitle = currentDest.fallbackTitle,
                isLoading = uiState.isReaderLoading,
                errorMessage = uiState.readerError,
                recommendedBooks = recommendedForReader,
                onBackClick = {
                    // Strictly NO interstitial on back-button presses or when exiting book reading
                    if (uiState.backStack.size > 1) {
                        viewModel.navigateBack()
                    } else {
                        onOpenSanatanamPortal()
                    }
                },
                onOpenDetailClick = { detailUrl, title, cover ->
                    viewModel.openBookDetail(detailUrl, title, cover)
                },
                onOpenRecommendedBook = { book ->
                    viewModel.openBookDetail(
                        url = book.detailUrl.ifBlank { book.bookUrl },
                        fallbackTitle = book.title,
                        fallbackCover = book.coverUrl
                    )
                },
                onRefresh = { viewModel.refreshCurrent() },
                onProgressChanged = { blockIndex, totalBlocks ->
                    viewModel.reportReadingProgress(blockIndex, totalBlocks)
                }
            )
            return
        }

        else -> Unit
    }

    GranthalayShell(
        activeTab = uiState.activeNavTab,
        searchQuery = uiState.searchQuery,
        canNavigateBackInsideGranthalay = uiState.backStack.size > 1,
        previewTarget = uiState.previewTarget,
        onSearchQueryChange = { query ->
            viewModel.updateSearchQuery(query)
            if (uiState.currentDestination !is GranthalayDestination.Search) {
                viewModel.openSearch(query)
            }
        },
        onSearchSubmit = { query -> viewModel.executeSearch(query) },
        onSearchBarClick = {
            if (uiState.currentDestination !is GranthalayDestination.Search) {
                viewModel.openSearch(uiState.searchQuery)
            }
        },
        onTabSelected = { tab ->
            if (tab != uiState.activeNavTab &&
                tab != GranthalayNavTab.SEARCH &&
                tab != GranthalayNavTab.SANATANAM
            ) {
                SanatanamInterstitialManager.showOnNaturalTransition(
                    activity = hostActivity,
                    source = InterstitialTransitionSource.NAV_GRANTHALAY
                ) {
                    viewModel.switchFooterTab(tab)
                }
            } else {
                viewModel.switchFooterTab(tab)
            }
        },
        onBackInsideGranthalay = {
            if (!viewModel.navigateBack()) onOpenSanatanamPortal()
        },
        onOpenSanatanamPortal = onOpenSanatanamPortal,
        onOpenCollection = { kind, title, url ->
            viewModel.openCollection(kind, title, url)
        },
        onOpenAbout = { viewModel.navigateTo(GranthalayDestination.About) },
        onOpenDeities = { viewModel.openDeitiesFromMenu() },
        onOpenQrScanner = { viewModel.openQrScanner() },
        onOpenHomePinManager = { viewModel.navigateTo(GranthalayDestination.HomePinManager) },
        onOpenExternalPortal = handleExternalOrSangamUrl,
        onDismissPreview = { viewModel.dismissProfilePreview() },
        modifier = modifier
    ) {
        AnimatedContent(
            targetState = uiState.currentDestination,
            transitionSpec = {
                fadeIn(animationSpec = tween(160)) togetherWith fadeOut(animationSpec = tween(120))
            },
            label = "granthalay_sub_screen",
            modifier = Modifier.fillMaxSize()
        ) { destination ->
            when (destination) {
                is GranthalayDestination.Home -> {
                    GranthalayHomeScreen(
                        homeData = uiState.homeData,
                        isLoading = uiState.isHomeLoading,
                        errorMessage = uiState.homeError,
                        scrollToDeitiesTick = uiState.scrollToDeitiesTick,
                        onRefresh = { viewModel.loadHome(forceRefresh = true) },
                        onOpenEBooks = {
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.EBOOKS,
                                title = GranthalayCollectionKind.EBOOKS.titleHi,
                                url = PortalUrls.GRANTHALAY_EBOOKS
                            )
                        },
                        onOpenAudioBooks = { showNonSangamComingSoon(PortalUrls.SHRUTI_ABOOKS) },
                        onOpenVideoBooks = { showNonSangamComingSoon(PortalUrls.DRISHYAM_VBOOKS) },
                        onOpenAllBooks = { seeAllUrl ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.ALL_BOOKS,
                                title = GranthalayCollectionKind.ALL_BOOKS.titleHi,
                                url = seeAllUrl.ifBlank { PortalUrls.GRANTHALAY_BOOKS }
                            )
                        },
                        onOpenMyBooks = { myBooksUrl ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.MY_BOOKS,
                                title = GranthalayCollectionKind.MY_BOOKS.titleHi,
                                url = myBooksUrl.ifBlank { PortalUrls.GRANTHALAY_MY_BOOKS }
                            )
                        },
                        onOpenCategory = { cat ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.CATEGORY,
                                title = cat.title,
                                url = cat.categoryUrl.ifBlank { PortalUrls.GRANTHALAY_BOOKS }
                            )
                        },
                        onOpenBook = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        },
                        onOpenLink = { url, title, cover ->
                            viewModel.handleGranthalayLink(
                                url = url,
                                fallbackTitle = title,
                                fallbackCover = cover,
                                onExternalPortalUrl = handleExternalOrSangamUrl
                            )
                        },
                        onOpenProfilePreview = { target ->
                            viewModel.showProfilePreview(target)
                        }
                    )
                }

                is GranthalayDestination.Search -> {
                    val fallbackBooks = remember(uiState.homeData, uiState.collectionResult) {
                        viewModel.getHomeCatalogFallbackBooks()
                    }
                    GranthalaySearchScreen(
                        query = uiState.searchQuery,
                        pageData = uiState.searchPageData,
                        fallbackBooks = fallbackBooks,
                        isLoading = uiState.isSearchLoading,
                        errorMessage = uiState.searchError,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onSubmitSearch = { viewModel.executeSearch(it) },
                        onOpenQrScanner = { viewModel.openQrScanner() },
                        onCategoryClick = { cat ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.CATEGORY,
                                title = cat.nameHi,
                                url = cat.url.ifBlank { "${PortalUrls.GRANTHALAY_INDEX}?cat=${cat.code}" }
                            )
                        },
                        onBookClick = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        },
                        onProfileClick = { target ->
                            viewModel.showProfilePreview(target)
                        }
                    )
                }

                is GranthalayDestination.Collection -> {
                    GranthalayCollectionScreen(
                        kind = destination.kind,
                        fallbackTitle = destination.title,
                        result = uiState.collectionResult,
                        isLoading = uiState.isCollectionLoading,
                        isLoadingMore = uiState.isLoadingMoreCollection,
                        errorMessage = uiState.collectionError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onLoadMore = { viewModel.loadMoreCollection() },
                        onOpenHistory = { viewModel.navigateTo(GranthalayDestination.History) },
                        onSwitchCategory = { url ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.CATEGORY,
                                title = "श्रेणी पुस्तकें",
                                url = url
                            )
                        },
                        onApplyCategoryFilter = { catCode, query, format, sort ->
                            viewModel.applyCategoryFilters(catCode, query, format, sort)
                        },
                        onBookDetailClick = { book ->
                            viewModel.openBookDetail(book.detailUrl.ifBlank { book.bookUrl }, book.title, book.coverUrl)
                        },
                        onBookReadClick = { book ->
                            viewModel.openReader(
                                readUrl = book.readUrl.ifBlank { book.targetUrl },
                                detailUrl = book.detailUrl.ifBlank { book.bookUrl },
                                fallbackTitle = book.title,
                                fallbackCover = book.coverUrl
                            )
                        }
                    )
                }

                is GranthalayDestination.History -> {
                    GranthalayHistoryScreen(
                        entries = uiState.historyEntries,
                        isLoading = uiState.isHistoryLoading,
                        errorMessage = uiState.historyError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onEntryClick = { entry ->
                            if (entry.bookUrl.contains("/read", ignoreCase = true)) {
                                viewModel.openReader(
                                    readUrl = entry.bookUrl,
                                    detailUrl = entry.bookUrl.substringBeforeLast("/read"),
                                    fallbackTitle = entry.title,
                                    fallbackCover = entry.coverUrl
                                )
                            } else {
                                viewModel.openBookDetail(entry.bookUrl, entry.title, entry.coverUrl)
                            }
                        },
                        onRemoveEntry = { entry -> viewModel.removeHistoryEntry(entry) },
                        onClearAll = { viewModel.clearAllHistory() }
                    )
                }

                is GranthalayDestination.BookDetail -> {
                    val extraEndlessRows = remember(uiState.bookDetail, uiState.homeData, uiState.searchPageData) {
                        viewModel.getDetailExtraEndlessRows()
                    }
                    val extraRecommendedBooks = remember(uiState.bookDetail, uiState.homeData, uiState.searchPageData) {
                        viewModel.getDetailContinuousBooks()
                    }
                    GranthalayBookDetailScreen(
                        detail = uiState.bookDetail,
                        fallbackTitle = destination.fallbackTitle,
                        isLoading = uiState.isBookDetailLoading,
                        errorMessage = uiState.bookDetailError,
                        purchaseStep = uiState.purchaseModalStep,
                        purchaseResult = uiState.purchaseResult,
                        extraEndlessRows = extraEndlessRows,
                        extraRecommendedBooks = extraRecommendedBooks,
                        onRefresh = { viewModel.refreshCurrent() },
                        onOpenReader = { readUrl, detailUrl, title, cover ->
                            viewModel.openReader(readUrl, detailUrl, title, cover)
                        },
                        onOpenCategory = { cat ->
                            viewModel.openCollection(
                                kind = GranthalayCollectionKind.CATEGORY,
                                title = cat.nameHi,
                                url = cat.url.ifBlank { "${PortalUrls.GRANTHALAY_INDEX}?cat=${cat.code}" }
                            )
                        },
                        onProfilePreview = { target ->
                            viewModel.showProfilePreview(target)
                        },
                        onOpenRelatedBook = { book ->
                            viewModel.openBookDetail(book.bookUrl, book.title, book.coverUrl)
                        },
                        onOpenPdfOrExternal = handleExternalOrSangamUrl,
                        onOpenBuyModal = { viewModel.openBuyConfirmModal() },
                        onDismissBuyModal = { viewModel.dismissBuyModal() },
                        onConfirmBuyBook = { viewModel.confirmBuyBook(onWalletUpdated = onWalletUpdated) },
                        onOpenInrWallet = onOpenInrWallet,
                        onRequireLogin = onRequireLogin,
                        onOpenHomePinsManager = { viewModel.navigateTo(GranthalayDestination.HomePinManager) }
                    )
                }

                is GranthalayDestination.SangamProfile -> {
                    GranthalaySangamProfileScreen(
                        profile = uiState.sangamProfile,
                        fallbackUrl = destination.profileUrl,
                        fallbackName = destination.fallbackName,
                        fallbackRole = destination.fallbackRole,
                        fallbackPhoto = destination.fallbackPhoto,
                        isLoading = uiState.isSangamProfileLoading,
                        errorMessage = uiState.sangamProfileError,
                        onRefresh = { viewModel.refreshCurrent() },
                        onBackClick = {
                            if (!viewModel.navigateBack()) onOpenSanatanamPortal()
                        },
                        onOpenBook = { book ->
                            viewModel.openBookDetail(
                                url = book.detailUrl.ifBlank { book.bookUrl },
                                fallbackTitle = book.title,
                                fallbackCover = book.coverUrl
                            )
                        },
                        onOpenUrlInGranthalay = { url ->
                            viewModel.handleGranthalayLink(
                                url = url,
                                onExternalPortalUrl = handleExternalOrSangamUrl
                            )
                        }
                    )
                }

                is GranthalayDestination.About -> {
                    GranthalayAboutScreen(
                        aboutText = uiState.aboutText,
                        isLoading = uiState.isAboutLoading
                    )
                }

                is GranthalayDestination.HomePinManager -> {
                    val allBooks = remember(
                        uiState.searchPageData,
                        uiState.homeData,
                        uiState.collectionResult
                    ) {
                        viewModel.getAllPinCatalogBooks()
                    }
                    GranthalayHomePinManagerScreen(
                        books = allBooks,
                        isLoadingCatalog = uiState.isPinCatalogLoading,
                        isWidgetPickerMode = false,
                        onRefreshCatalog = { viewModel.ensurePinCatalogLoaded(forceRefresh = true) },
                        onOpenBookDetail = { book ->
                            viewModel.openBookDetail(
                                url = book.detailUrl.ifBlank { book.bookUrl },
                                fallbackTitle = book.title,
                                fallbackCover = book.coverUrl
                            )
                        }
                    )
                }

                else -> Unit
            }
        }
    }
}

@Composable
private fun GranthalayFirstTimeShortcutPromptDialog(
    onDismiss: () -> Unit,
    onAcceptAddShortcut: () -> Unit
) {
    android.app.AlertDialog.Builder(LocalContext.current)
        .setTitle("📚 SANATANAM Granthalay")
        .setMessage("क्या आप ग्रंथालय को अपने मोबाइल की Home Screen पर अलग ऐप की तरह जोड़ना चाहते हैं?")
        .setPositiveButton("हाँ, ग्रंथालय जोड़ें") { _, _ -> onAcceptAddShortcut() }
        .setNegativeButton("अभी नहीं") { _, _ -> onDismiss() }
        .setOnCancelListener { onDismiss() }
        .show()
}

@Composable
private fun GranthalayAboutScreen(
    aboutText: String,
    isLoading: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(GlCreamBg)
            .testTag("granthalay_about_screen")
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "📖 श्री सनातनम् ग्रंथालय के बारे में",
                style = TextStyle(
                    fontFamily = TiroDevanagariFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = GlMaroonDeep
                )
            )
            if (isLoading) {
                CircularProgressIndicator(color = GlMaroonDeep)
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GlCardWhite,
                    border = BorderStroke(1.dp, GlGold.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = aboutText,
                        style = TextStyle(
                            fontFamily = PoppinsFontFamily,
                            fontSize = 14.sp,
                            lineHeight = 22.sp,
                            color = GlInkDark
                        ),
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        }
        if (!isLoading) {
            SanatanamBannerAd(
                placement = AdPlacement.GRANTHALAY_HOME,
                backgroundColor = GlCreamBg,
                dividerColor = GlGold.copy(alpha = 0.35f),
                testTag = "granthalay_about_ad_banner"
            )
        }
    }
}
