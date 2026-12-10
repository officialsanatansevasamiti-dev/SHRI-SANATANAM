package com.example.ui.granthalay

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GranthalayBook
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayBookGridResult
import com.example.data.GranthalayCategoryBlock
import com.example.data.GranthalayCollectionKind
import com.example.data.GranthalayHistoryEntry
import com.example.data.GranthalayHomeData
import com.example.data.GranthalayNavTab
import com.example.data.GranthalayParsers
import com.example.data.GranthalayPinStore
import com.example.data.GranthalayPreviewTarget
import com.example.data.GranthalayPurchaseResult
import com.example.data.GranthalayReaderData
import com.example.data.GranthalayRepository
import com.example.data.GranthalaySearchPageData
import com.example.data.PortalUrls
import com.example.data.SangamProfileData
import com.example.widget.GranthalayBookWidgetProvider
import com.example.widget.GranthalayShortcutHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class GranthalayDestination {
    data object Home : GranthalayDestination()
    data class Search(val initialQuery: String = "") : GranthalayDestination()
    data object QrScanner : GranthalayDestination()
    data class Collection(
        val kind: GranthalayCollectionKind,
        val title: String,
        val url: String
    ) : GranthalayDestination()

    data object History : GranthalayDestination()
    data class BookDetail(
        val bookUrl: String,
        val fallbackTitle: String = "",
        val fallbackCover: String = ""
    ) : GranthalayDestination()

    data class Reader(
        val readUrl: String,
        val detailUrl: String = "",
        val fallbackTitle: String = "",
        val fallbackCover: String = ""
    ) : GranthalayDestination()

    data class SangamProfile(
        val profileUrl: String,
        val fallbackName: String = "",
        val fallbackRole: String = "",
        val fallbackPhoto: String = ""
    ) : GranthalayDestination()

    data object About : GranthalayDestination()
    data object HomePinManager : GranthalayDestination()
}

enum class PurchaseModalStep {
    NONE,
    CONFIRM,
    LOADING,
    SUCCESS,
    FAILED
}

data class GranthalayUiState(
    val backStack: List<GranthalayDestination> = listOf(GranthalayDestination.Home),
    val homeData: GranthalayHomeData = GranthalayHomeData(),
    val isHomeLoading: Boolean = true,
    val homeError: String? = null,
    val searchQuery: String = "",
    val searchPageData: GranthalaySearchPageData? = null,
    val searchResult: GranthalayBookGridResult? = null,
    val isSearchLoading: Boolean = false,
    val searchError: String? = null,
    val collectionResult: GranthalayBookGridResult? = null,
    val isCollectionLoading: Boolean = false,
    val isLoadingMoreCollection: Boolean = false,
    val collectionError: String? = null,
    val historyEntries: List<GranthalayHistoryEntry> = emptyList(),
    val isHistoryLoading: Boolean = false,
    val historyError: String? = null,
    val bookDetail: GranthalayBookDetail? = null,
    val isBookDetailLoading: Boolean = false,
    val bookDetailError: String? = null,
    val purchaseModalStep: PurchaseModalStep = PurchaseModalStep.NONE,
    val purchaseResult: GranthalayPurchaseResult? = null,
    val readerData: GranthalayReaderData? = null,
    val isReaderLoading: Boolean = false,
    val readerError: String? = null,
    val aboutText: String = GranthalayRepository.DEFAULT_GRANTHALAY_ABOUT,
    val isAboutLoading: Boolean = false,
    val sangamProfile: SangamProfileData? = null,
    val isSangamProfileLoading: Boolean = false,
    val sangamProfileError: String? = null,
    val previewTarget: GranthalayPreviewTarget? = null,
    val scrollToDeitiesTick: Int = 0,
    val isPinCatalogLoading: Boolean = false
) {
    val currentDestination: GranthalayDestination
        get() = backStack.lastOrNull() ?: GranthalayDestination.Home

    val activeNavTab: GranthalayNavTab
        get() = when (val dest = currentDestination) {
            is GranthalayDestination.Home -> GranthalayNavTab.HOME
            is GranthalayDestination.Search,
            is GranthalayDestination.QrScanner -> GranthalayNavTab.SEARCH
            is GranthalayDestination.History -> GranthalayNavTab.HISTORY
            is GranthalayDestination.Collection -> {
                if (dest.kind == GranthalayCollectionKind.ALL_BOOKS) GranthalayNavTab.ALL_BOOKS
                else GranthalayNavTab.HOME
            }
            else -> GranthalayNavTab.HOME
        }
}

class GranthalayViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GranthalayRepository(application.applicationContext)

    private val _uiState = MutableStateFlow(
        GranthalayUiState(
            homeData = repository.getCachedHome() ?: GranthalayHomeData(),
            isHomeLoading = repository.getCachedHome() == null
        )
    )
    val uiState: StateFlow<GranthalayUiState> = _uiState.asStateFlow()

    private var lastReportedProgressPercent = -1

    init {
        loadHome(forceRefresh = false)
        viewModelScope.launch {
            preloadSearchCatalogIfNeeded()
        }
    }

    private suspend fun preloadSearchCatalogIfNeeded() {
        if (_uiState.value.searchPageData != null) return
        repository.fetchSearchPage("", forceRefresh = false).onSuccess { pageData ->
            _uiState.update { state ->
                if (state.searchPageData == null) state.copy(searchPageData = pageData) else state
            }
        }
    }

    fun loadHome(forceRefresh: Boolean = true) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isHomeLoading = forceRefresh || !it.homeData.hasAnyContent(),
                    homeError = null
                )
            }
            val result = repository.fetchHome(forceRefresh = forceRefresh)
            result.onSuccess { data ->
                _uiState.update {
                    it.copy(
                        homeData = data,
                        isHomeLoading = false,
                        homeError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isHomeLoading = false,
                        homeError = if (!it.homeData.hasAnyContent()) {
                            err.message ?: "ग्रंथालय डेटा लोड नहीं हो सका।"
                        } else {
                            null
                        }
                    )
                }
            }
        }
    }

    fun navigateTo(destination: GranthalayDestination, replaceTop: Boolean = false) {
        _uiState.update { state ->
            val current = state.currentDestination
            if (current == destination) return@update state
            val nextStack = when {
                destination is GranthalayDestination.Home -> listOf(GranthalayDestination.Home)
                replaceTop && state.backStack.size > 1 -> state.backStack.dropLast(1) + destination
                else -> (state.backStack + destination).takeLast(14)
            }
            state.copy(backStack = nextStack)
        }
        triggerLoadForDestination(destination)
    }

    fun switchFooterTab(tab: GranthalayNavTab) {
        when (tab) {
            GranthalayNavTab.HOME -> navigateTo(GranthalayDestination.Home)
            GranthalayNavTab.SEARCH -> openSearch(_uiState.value.searchQuery)
            GranthalayNavTab.HISTORY -> navigateTo(GranthalayDestination.History)
            GranthalayNavTab.ALL_BOOKS -> openCollection(
                kind = GranthalayCollectionKind.ALL_BOOKS,
                title = GranthalayCollectionKind.ALL_BOOKS.titleHi,
                url = PortalUrls.GRANTHALAY_BOOKS
            )
            GranthalayNavTab.SANATANAM -> Unit
        }
    }

    fun navigateBack(): Boolean {
        val currentStack = _uiState.value.backStack
        if (currentStack.size <= 1) return false
        val newStack = currentStack.dropLast(1)
        _uiState.update { it.copy(backStack = newStack, purchaseModalStep = PurchaseModalStep.NONE) }
        val top = newStack.lastOrNull()
        when (top) {
            is GranthalayDestination.BookDetail -> {
                loadBookDetail(top.bookUrl, top.fallbackTitle, top.fallbackCover)
            }
            is GranthalayDestination.Collection -> {
                loadCollection(top.url, top.title)
            }
            is GranthalayDestination.History -> {
                loadHistory()
            }
            is GranthalayDestination.SangamProfile -> {
                loadSangamProfile(
                    profileUrl = top.profileUrl,
                    fallbackName = top.fallbackName,
                    fallbackRole = top.fallbackRole,
                    fallbackPhoto = top.fallbackPhoto
                )
            }
            else -> Unit
        }
        return true
    }

    fun openSearch(query: String = "") {
        val trimmed = query.trim()
        _uiState.update { it.copy(searchQuery = trimmed) }
        navigateTo(GranthalayDestination.Search(trimmed))
    }

    fun openQrScanner() {
        navigateTo(GranthalayDestination.QrScanner)
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        val trimmed = query.trim()
        if (_uiState.value.searchPageData == null && trimmed.isNotEmpty()) {
            executeSearch(trimmed)
        }
    }

    fun executeSearch(query: String = _uiState.value.searchQuery) {
        val clean = query.trim()
        _uiState.update {
            it.copy(
                searchQuery = clean,
                isSearchLoading = it.searchPageData == null || clean.isNotEmpty(),
                searchError = null
            )
        }
        if (_uiState.value.currentDestination !is GranthalayDestination.Search) {
            navigateTo(GranthalayDestination.Search(clean))
            return
        }
        viewModelScope.launch {
            repository.fetchSearchPage(clean, forceRefresh = clean.isNotEmpty()).onSuccess { pageData ->
                _uiState.update {
                    it.copy(
                        searchPageData = pageData,
                        isSearchLoading = false,
                        searchError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearchLoading = false,
                        searchError = if (it.searchPageData == null) (err.message ?: "खोज में त्रुटि आई।") else null
                    )
                }
            }
        }
    }

    fun openCollection(
        kind: GranthalayCollectionKind,
        title: String,
        url: String
    ) {
        val targetUrl = url.ifBlank { kind.defaultUrl }
        val cleanTitle = title.ifBlank { kind.titleHi }
        navigateTo(
            GranthalayDestination.Collection(
                kind = kind,
                title = cleanTitle,
                url = targetUrl
            )
        )
    }

    fun applyCategoryFilters(
        categoryCode: String,
        query: String,
        format: String,
        sort: String
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isCollectionLoading = true, collectionError = null) }
            repository.fetchCategoryView(categoryCode, query, format, sort).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        collectionResult = result,
                        isCollectionLoading = false,
                        collectionError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCollectionLoading = false,
                        collectionError = err.message ?: "श्रेणी पुस्तकें लोड नहीं हो सकीं।"
                    )
                }
            }
        }
    }

    fun loadMoreCollection() {
        val current = _uiState.value.collectionResult ?: return
        val nextUrl = current.nextPageUrl
        if (nextUrl.isBlank() || _uiState.value.isLoadingMoreCollection) return

        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingMoreCollection = true) }
            repository.fetchBookCollection(nextUrl, current.title).onSuccess { nextPage ->
                _uiState.update { state ->
                    val mergedBooks = (current.books + nextPage.books).distinctBy { it.bookUrl }
                    state.copy(
                        collectionResult = current.copy(
                            books = mergedBooks,
                            nextPageUrl = nextPage.nextPageUrl
                        ),
                        isLoadingMoreCollection = false
                    )
                }
            }.onFailure {
                _uiState.update { it.copy(isLoadingMoreCollection = false) }
            }
        }
    }

    fun openBookDetail(url: String, fallbackTitle: String = "", fallbackCover: String = "") {
        navigateTo(
            GranthalayDestination.BookDetail(
                bookUrl = url,
                fallbackTitle = fallbackTitle,
                fallbackCover = fallbackCover
            )
        )
    }

    fun openReader(
        readUrl: String,
        detailUrl: String = "",
        fallbackTitle: String = "",
        fallbackCover: String = ""
    ) {
        val targetRead = if (readUrl.isNotBlank()) readUrl
        else if (detailUrl.isNotBlank()) {
            detailUrl.trimEnd('/') + "/read/"
        } else ""
        if (targetRead.isBlank()) return
        lastReportedProgressPercent = -1
        navigateTo(
            GranthalayDestination.Reader(
                readUrl = targetRead,
                detailUrl = detailUrl,
                fallbackTitle = fallbackTitle,
                fallbackCover = fallbackCover
            )
        )
    }

    fun openBuyConfirmModal() {
        _uiState.update {
            it.copy(purchaseModalStep = PurchaseModalStep.CONFIRM, purchaseResult = null)
        }
        viewModelScope.launch {
            repository.refreshLiveWalletBalance().onSuccess { wallet ->
                _uiState.update { state ->
                    val cur = state.bookDetail ?: return@update state
                    state.copy(
                        bookDetail = cur.copy(
                            viewerWalletBalance = wallet.balanceAmount,
                            viewerWalletFormatted = wallet.balanceFormatted
                        )
                    )
                }
            }
        }
    }

    fun dismissBuyModal() {
        if (_uiState.value.purchaseModalStep == PurchaseModalStep.LOADING) return
        _uiState.update {
            it.copy(purchaseModalStep = PurchaseModalStep.NONE)
        }
    }

    fun confirmBuyBook(onWalletUpdated: (String) -> Unit = {}) {
        if (_uiState.value.purchaseModalStep == PurchaseModalStep.LOADING) return
        val detail = _uiState.value.bookDetail ?: return
        if (detail.canReadBook) return
        _uiState.update { it.copy(purchaseModalStep = PurchaseModalStep.LOADING) }
        viewModelScope.launch {
            repository.buyBook(
                bookUrl = detail.bookUrl,
                slug = detail.slug,
                bookId = detail.bookId
            ).onSuccess { res ->
                if (res.ok) {
                    val cleanWalletFormatted = GranthalayParsers.stripRupeePrefix(res.walletFormatted).ifBlank {
                        GranthalayParsers.formatCleanAmount(res.walletBalance)
                    }
                    _uiState.update { state ->
                        val updatedDetail = state.bookDetail?.copy(
                            isPurchased = true,
                            canReadBook = true,
                            viewerWalletBalance = res.walletBalance,
                            viewerWalletFormatted = cleanWalletFormatted,
                            readActionUrl = res.readUrl.ifBlank { state.bookDetail.readActionUrl }
                        )
                        state.copy(
                            bookDetail = updatedDetail,
                            purchaseResult = res,
                            purchaseModalStep = PurchaseModalStep.SUCCESS
                        )
                    }
                    _uiState.value.bookDetail?.let { syncBookWithPinsAndWidgets(it) }
                    onWalletUpdated(cleanWalletFormatted)
                } else {
                    _uiState.update { state ->
                        val updatedDetail = if (res.hasWalletBalance || (res.insufficientBalance && res.walletBalance > 0.0)) {
                            val cleanBal = GranthalayParsers.stripRupeePrefix(res.walletFormatted)
                                .ifBlank { GranthalayParsers.formatCleanAmount(res.walletBalance) }
                            state.bookDetail?.copy(
                                viewerWalletBalance = res.walletBalance,
                                viewerWalletFormatted = cleanBal
                            )
                        } else state.bookDetail
                        state.copy(
                            bookDetail = updatedDetail,
                            purchaseResult = res,
                            purchaseModalStep = PurchaseModalStep.FAILED
                        )
                    }
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        purchaseResult = GranthalayPurchaseResult(
                            ok = false,
                            message = err.message ?: "नेटवर्क त्रुटि! कृपया पुनः प्रयास करें।"
                        ),
                        purchaseModalStep = PurchaseModalStep.FAILED
                    )
                }
            }
        }
    }

    fun reportReadingProgress(blockIndex: Int, totalBlocks: Int) {
        val reader = _uiState.value.readerData ?: return
        if (!reader.canRead || totalBlocks <= 0) return
        val progress = (((blockIndex + 1).toFloat() / totalBlocks.toFloat()) * 100f)
            .toInt().coerceIn(1, 100)
        // Always persist meaningful progress milestone (avoid spamming identical updates)
        if (progress == lastReportedProgressPercent && blockIndex != 0 && progress < 100) return
        lastReportedProgressPercent = progress

        val completed = progress >= 95 || blockIndex >= totalBlocks - 1
        val nowMs = System.currentTimeMillis()
        val label = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(nowMs))
        val entry = GranthalayHistoryEntry(
            id = reader.slug.ifBlank { "book_${reader.bookId}" },
            bookId = reader.bookId,
            bookCode = reader.bookCode,
            slug = reader.slug,
            title = reader.title,
            bookUrl = reader.readUrl.ifBlank { reader.detailUrl },
            coverUrl = reader.coverUrl,
            lastReadAt = label,
            progress = progress,
            completed = completed,
            lastPage = (blockIndex + 1),
            timestampMs = nowMs
        )
        viewModelScope.launch {
            repository.recordReadingHistory(
                recordUrl = reader.recordHistoryUrl,
                entry = entry,
                blockIndex = blockIndex,
                totalBlocks = totalBlocks
            )
        }
    }

    fun removeHistoryEntry(entry: GranthalayHistoryEntry) {
        repository.removeLocalHistoryEntry(entry)
        _uiState.update { state ->
            state.copy(
                historyEntries = state.historyEntries.filterNot {
                    it.id == entry.id || it.bookUrl == entry.bookUrl
                }
            )
        }
    }

    fun clearAllHistory() {
        repository.clearAllLocalHistory()
        _uiState.update { it.copy(historyEntries = emptyList()) }
    }

    fun handleGranthalayLink(
        url: String,
        fallbackTitle: String = "",
        fallbackCover: String = "",
        fallbackRoleOrType: String = "प्रोफ़ाइल",
        onExternalPortalUrl: (String) -> Unit
    ) {
        val resolved = GranthalayRepository.resolveGranthalayPageUrl(url)
        if (resolved.isBlank()) return

        if (GranthalayRepository.isSangamProfileUrl(resolved)) {
            showProfilePreview(
                GranthalayPreviewTarget(
                    name = fallbackTitle.ifBlank { "संगम प्रोफ़ाइल" },
                    roleOrType = fallbackRoleOrType,
                    photoUrl = fallbackCover,
                    profileUrl = resolved
                )
            )
            return
        }

        if (!GranthalayRepository.isGranthalayBookOrCategoryUrl(resolved)) {
            onExternalPortalUrl(resolved)
            return
        }

        val lower = resolved.lowercase()
        val path = lower.substringAfter("shrisanatanam.com").substringBefore("?").trimEnd('/')
        when {
            lower.contains("?cat=") || lower.contains("&cat=") -> {
                openCollection(
                    kind = GranthalayCollectionKind.CATEGORY,
                    title = fallbackTitle.ifBlank { "श्रेणी पुस्तकें" },
                    url = resolved
                )
            }
            path == "/granthalay" || path == "/granthalay/index.php" || path == "/granthalay/dashboard.php" -> {
                navigateTo(GranthalayDestination.Home)
            }
            path == "/granthalay/books" || path == "/granthalay/books.php" -> {
                openCollection(GranthalayCollectionKind.ALL_BOOKS, GranthalayCollectionKind.ALL_BOOKS.titleHi, resolved)
            }
            path == "/granthalay/ebooks" -> {
                openCollection(GranthalayCollectionKind.EBOOKS, GranthalayCollectionKind.EBOOKS.titleHi, resolved)
            }
            path == "/granthalay/my-books" || path == "/granthalay/my-books.php" -> {
                openCollection(GranthalayCollectionKind.MY_BOOKS, GranthalayCollectionKind.MY_BOOKS.titleHi, resolved)
            }
            path == "/granthalay/history" || path == "/granthalay/history.php" -> {
                navigateTo(GranthalayDestination.History)
            }
            path == "/granthalay/search" || path == "/granthalay/search.php" -> {
                openSearch("")
            }
            path == "/granthalay/scan-search.php" || path == "/granthalay/scan-search" -> {
                openQrScanner()
            }
            path == "/granthalay/about" -> {
                navigateTo(GranthalayDestination.About)
            }
            path.endsWith("/read") -> {
                openReader(
                    readUrl = resolved,
                    detailUrl = resolved.substringBeforeLast("/read"),
                    fallbackTitle = fallbackTitle,
                    fallbackCover = fallbackCover
                )
            }
            else -> {
                openBookDetail(resolved, fallbackTitle, fallbackCover)
            }
        }
    }

    fun showProfilePreview(target: GranthalayPreviewTarget) {
        val resolvedUrl = GranthalayRepository.resolveGranthalayPageUrl(target.profileUrl)
            .ifBlank { PortalUrls.SANGAM }
        _uiState.update { it.copy(previewTarget = null) }
        navigateTo(
            GranthalayDestination.SangamProfile(
                profileUrl = resolvedUrl,
                fallbackName = target.name,
                fallbackRole = target.roleOrType,
                fallbackPhoto = target.photoUrl
            )
        )
    }

    fun dismissProfilePreview() {
        _uiState.update { it.copy(previewTarget = null) }
    }

    fun openDeitiesFromMenu() {
        val homeData = _uiState.value.homeData
        if (homeData.maleDeities.isNotEmpty() || homeData.femaleDeities.isNotEmpty()) {
            navigateTo(GranthalayDestination.Home)
            _uiState.update { it.copy(scrollToDeitiesTick = it.scrollToDeitiesTick + 1) }
        } else {
            showProfilePreview(
                GranthalayPreviewTarget(
                    name = "देवी-देवता संगम",
                    roleOrType = "आध्यात्मिक संगम प्रोफ़ाइल",
                    profileUrl = PortalUrls.SANGAM
                )
            )
        }
    }

    fun refreshCurrent() {
        when (val dest = _uiState.value.currentDestination) {
            is GranthalayDestination.Home -> loadHome(forceRefresh = true)
            is GranthalayDestination.Search -> executeSearch(_uiState.value.searchQuery)
            is GranthalayDestination.Collection -> loadCollection(dest.url, dest.title)
            is GranthalayDestination.History -> loadHistory()
            is GranthalayDestination.BookDetail -> loadBookDetail(dest.bookUrl, dest.fallbackTitle, dest.fallbackCover)
            is GranthalayDestination.Reader -> loadReader(dest.readUrl, dest.detailUrl, dest.fallbackTitle, dest.fallbackCover)
            is GranthalayDestination.SangamProfile -> loadSangamProfile(dest.profileUrl, dest.fallbackName, dest.fallbackRole, dest.fallbackPhoto)
            is GranthalayDestination.About -> loadAbout()
            is GranthalayDestination.HomePinManager -> ensurePinCatalogLoaded(forceRefresh = true)
            is GranthalayDestination.QrScanner -> Unit
        }
    }

    private fun triggerLoadForDestination(destination: GranthalayDestination) {
        when (destination) {
            is GranthalayDestination.Home -> {
                if (!_uiState.value.homeData.hasAnyContent()) loadHome(forceRefresh = true)
            }
            is GranthalayDestination.Search -> executeSearch(destination.initialQuery)
            is GranthalayDestination.Collection -> loadCollection(destination.url, destination.title)
            is GranthalayDestination.History -> loadHistory()
            is GranthalayDestination.BookDetail -> loadBookDetail(
                destination.bookUrl,
                destination.fallbackTitle,
                destination.fallbackCover
            )
            is GranthalayDestination.Reader -> loadReader(
                destination.readUrl,
                destination.detailUrl,
                destination.fallbackTitle,
                destination.fallbackCover
            )
            is GranthalayDestination.SangamProfile -> loadSangamProfile(
                destination.profileUrl,
                destination.fallbackName,
                destination.fallbackRole,
                destination.fallbackPhoto
            )
            is GranthalayDestination.About -> loadAbout()
            is GranthalayDestination.HomePinManager -> ensurePinCatalogLoaded(forceRefresh = false)
            is GranthalayDestination.QrScanner -> Unit
        }
    }

    private fun loadSangamProfile(
        profileUrl: String,
        fallbackName: String,
        fallbackRole: String,
        fallbackPhoto: String
    ) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSangamProfileLoading = true,
                    sangamProfileError = null,
                    sangamProfile = if (it.sangamProfile?.profileUrl == profileUrl) it.sangamProfile else null
                )
            }
            repository.fetchSangamProfile(
                profileUrl = profileUrl,
                fallbackName = fallbackName,
                fallbackRole = fallbackRole,
                fallbackPhoto = fallbackPhoto
            ).onSuccess { data ->
                _uiState.update {
                    it.copy(
                        sangamProfile = data,
                        isSangamProfileLoading = false,
                        sangamProfileError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSangamProfileLoading = false,
                        sangamProfileError = err.message ?: "संगम प्रोफ़ाइल लोड नहीं हो सकी।"
                    )
                }
            }
        }
    }

    private fun loadCollection(url: String, title: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isCollectionLoading = true,
                    collectionError = null,
                    collectionResult = null
                )
            }
            repository.fetchBookCollection(url, title).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        collectionResult = result,
                        isCollectionLoading = false,
                        collectionError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isCollectionLoading = false,
                        collectionError = err.message ?: "पुस्तकें लोड नहीं हो सकीं।"
                    )
                }
            }
        }
    }

    private fun loadHistory() {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isHistoryLoading = true,
                    historyError = null
                )
            }
            repository.fetchHistory().onSuccess { list ->
                _uiState.update {
                    it.copy(
                        historyEntries = list,
                        isHistoryLoading = false,
                        historyError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isHistoryLoading = false,
                        historyError = err.message ?: "पठन इतिहास लोड नहीं हो सका।"
                    )
                }
            }
        }
    }

    private fun loadBookDetail(url: String, fallbackTitle: String, fallbackCover: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isBookDetailLoading = true,
                    bookDetailError = null,
                    purchaseModalStep = PurchaseModalStep.NONE
                )
            }
            repository.fetchBookDetail(url, fallbackTitle, fallbackCover).onSuccess { detail ->
                _uiState.update {
                    it.copy(
                        bookDetail = detail,
                        isBookDetailLoading = false,
                        bookDetailError = null
                    )
                }
                syncBookWithPinsAndWidgets(detail)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isBookDetailLoading = false,
                        bookDetailError = err.message ?: "पुस्तक विवरण लोड नहीं हो सका।"
                    )
                }
            }
        }
    }

    private fun loadReader(readUrl: String, detailUrl: String, fallbackTitle: String, fallbackCover: String) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isReaderLoading = true,
                    readerError = null,
                    readerData = null
                )
            }
            repository.fetchReader(readUrl, fallbackTitle, fallbackCover, detailUrl).onSuccess { reader ->
                _uiState.update {
                    it.copy(
                        readerData = reader,
                        isReaderLoading = false,
                        readerError = null
                    )
                }
                if (reader.canRead && reader.blocks.isNotEmpty()) {
                    reportReadingProgress(0, reader.blocks.size)
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isReaderLoading = false,
                        readerError = err.message ?: "ग्रंथ पाठ लोड नहीं हो सका।"
                    )
                }
            }
        }
    }

    private fun loadAbout() {
        viewModelScope.launch {
            _uiState.update { it.copy(isAboutLoading = true) }
            repository.fetchAboutInfo().onSuccess { text ->
                _uiState.update { it.copy(aboutText = text, isAboutLoading = false) }
            }.onFailure {
                _uiState.update { it.copy(isAboutLoading = false) }
            }
        }
    }

    fun getHomeCatalogFallbackBooks(): List<GranthalayBook> {
        val state = _uiState.value
        val home = state.homeData
        val list = buildList {
            addAll(home.featuredBooks)
            addAll(home.followingBooks)
            addAll(home.yourBooks)
            home.authorBlocks.forEach { addAll(it.books) }
            home.categoryBlocks.forEach { addAll(it.books) }
            state.collectionResult?.books?.let { addAll(it) }
        }
        return list.filter { it.title.isNotBlank() && it.bookUrl.isNotBlank() }
            .distinctBy { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) }
    }

    fun getDetailExtraEndlessRows(): List<GranthalayCategoryBlock> {
        val state = _uiState.value
        val detail = state.bookDetail ?: return emptyList()
        val currentKey = normalizeBookKey(detail.bookUrl)
        val existingTitles = detail.endlessCategoryRows.map { it.title.lowercase().trim() }.toSet()
        return state.homeData.categoryBlocks
            .filter { block -> block.title.lowercase().trim() !in existingTitles }
            .mapNotNull { block ->
                val filtered = block.books.filterNot { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) == currentKey }
                if (filtered.isEmpty()) null else block.copy(books = filtered)
            }
    }

    fun getDetailContinuousBooks(): List<GranthalayBook> {
        val state = _uiState.value
        val detail = state.bookDetail ?: return emptyList()
        val currentKey = normalizeBookKey(detail.bookUrl)
        val shownInRows = (detail.endlessCategoryRows + getDetailExtraEndlessRows())
            .flatMap { it.books }
            .map { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) }
            .toSet()

        val candidates = buildList {
            addAll(detail.relatedBooks)
            addAll(state.homeData.featuredBooks)
            addAll(state.homeData.followingBooks)
            state.homeData.authorBlocks.forEach { addAll(it.books) }
            state.searchPageData?.allBooksCatalog?.let { addAll(it) }
        }
        return candidates
            .filter { it.title.isNotBlank() && it.bookUrl.isNotBlank() }
            .distinctBy { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) }
            .filter {
                val k = normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl })
                k != currentKey && k !in shownInRows
            }
            .take(16)
    }

    fun getReaderRecommendations(): List<GranthalayBook> {
        val state = _uiState.value
        val reader = state.readerData
        val detail = state.bookDetail
        val currentUrlKey = normalizeBookKey(
            reader?.detailUrl?.ifBlank { reader.readUrl.substringBeforeLast("/read") }
                ?: detail?.bookUrl.orEmpty()
        )
        val currentTitle = reader?.title?.ifBlank { detail?.title.orEmpty() }.orEmpty()

        // Extract meaningful topic/deity/category tokens (e.g. "हनुमान", "शिव", "गीता", "दुर्गा")
        val topicTokens = buildSet {
            val stopWords = setOf("श्री", "संपूर्ण", "सरल", "बुक", "ग्रंथ", "पुस्तक", "पाठ", "चालीसा", "कथा")
            currentTitle.split(Regex("[\\s,।|:()-]+"))
                .map { it.trim().lowercase() }
                .filter { it.length >= 2 && it !in stopWords }
                .forEach { add(it) }
            detail?.deities?.forEach { deity ->
                deity.name.split(Regex("\\s+")).map { it.trim().lowercase() }.filter { it.length >= 2 }.forEach { add(it) }
            }
            detail?.categoryChips?.forEach { chip ->
                chip.nameHi.split(Regex("\\s+")).map { it.trim().lowercase() }.filter { it.length >= 2 }.forEach { add(it) }
            }
        }

        val allPool = buildList {
            if (detail != null) {
                detail.endlessCategoryRows.forEach { addAll(it.books) }
                addAll(detail.relatedBooks)
                addAll(detail.otherKhands)
            }
            addAll(state.homeData.featuredBooks)
            state.homeData.categoryBlocks.forEach { addAll(it.books) }
            state.homeData.authorBlocks.forEach { addAll(it.books) }
            addAll(state.homeData.followingBooks)
            addAll(state.homeData.yourBooks)
            state.searchPageData?.allBooksCatalog?.let { addAll(it) }
        }
            .filter { it.title.isNotBlank() && it.bookUrl.isNotBlank() }
            .distinctBy { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) }
            .filterNot { candidate ->
                val key = normalizeBookKey(candidate.detailUrl.ifBlank { candidate.bookUrl })
                (currentUrlKey.isNotBlank() && key == currentUrlKey) ||
                    (currentTitle.isNotBlank() && candidate.title.equals(currentTitle, ignoreCase = true))
            }

        val topicMatched = if (topicTokens.isEmpty()) emptyList() else {
            allPool.filter { b ->
                val hay = "${b.title} ${b.titleEn} ${b.titleSa} ${b.tagline} ${b.searchHay}".lowercase()
                topicTokens.any { token -> hay.contains(token) }
            }
        }

        return (topicMatched + allPool)
            .distinctBy { normalizeBookKey(it.detailUrl.ifBlank { it.bookUrl }) }
            .take(8)
    }

    fun ensurePinCatalogLoaded(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.update { it.copy(isPinCatalogLoading = true) }
            repository.fetchSearchPage("", forceRefresh = forceRefresh).onSuccess { pageData ->
                _uiState.update { state ->
                    state.copy(searchPageData = pageData)
                }
            }
            if (!_uiState.value.homeData.hasAnyContent() || forceRefresh) {
                repository.fetchHome(forceRefresh = forceRefresh).onSuccess { data ->
                    _uiState.update { it.copy(homeData = data) }
                }
            }
            if (_uiState.value.collectionResult == null || forceRefresh) {
                repository.fetchBookCollection(PortalUrls.GRANTHALAY_BOOKS, "सभी पुस्तकें").onSuccess { col ->
                    _uiState.update { state ->
                        if (state.collectionResult == null || forceRefresh) state.copy(collectionResult = col) else state
                    }
                }
            }
            _uiState.update { it.copy(isPinCatalogLoading = false) }
        }
    }

    fun getAllPinCatalogBooks(): List<GranthalayBook> {
        val state = _uiState.value
        val combined = buildList {
            state.searchPageData?.allBooksCatalog?.let { addAll(it) }
            addAll(getHomeCatalogFallbackBooks())
        }
        return combined
            .filter { it.title.isNotBlank() && it.bookUrl.isNotBlank() }
            .distinctBy { GranthalayPinStore.entryFromBook(it).stableId }
    }

    private fun syncBookWithPinsAndWidgets(detail: GranthalayBookDetail) {
        val appContext = getApplication<Application>().applicationContext
        val entry = GranthalayPinStore.entryFromDetail(detail)
        val syncResult = GranthalayPinStore.syncUpdatedBookMetadata(appContext, entry)
        if (!syncResult.shortcutNeedsRefresh && syncResult.affectedWidgetIds.isEmpty()) return
        viewModelScope.launch {
            if (syncResult.shortcutNeedsRefresh) {
                GranthalayShortcutHelper.refreshPinnedShortcutIfExists(appContext, entry)
            }
            if (syncResult.affectedWidgetIds.isNotEmpty()) {
                GranthalayBookWidgetProvider.updateWidgetsForBook(appContext, syncResult.affectedWidgetIds)
            }
        }
    }

    private fun normalizeBookKey(url: String): String {
        return url.trim()
            .substringBefore("?")
            .substringBefore("#")
            .trimEnd('/')
            .removeSuffix("/read")
            .lowercase()
    }
}
