package com.example.ui.granthalay

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayBookGridResult
import com.example.data.GranthalayCollectionKind
import com.example.data.GranthalayHistoryEntry
import com.example.data.GranthalayHomeData
import com.example.data.GranthalayNavTab
import com.example.data.GranthalayPreviewTarget
import com.example.data.GranthalayRepository
import com.example.data.PortalUrls
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class GranthalayDestination {
    data object Home : GranthalayDestination()
    data class Search(val initialQuery: String = "") : GranthalayDestination()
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

    data object About : GranthalayDestination()
}

data class GranthalayUiState(
    val backStack: List<GranthalayDestination> = listOf(GranthalayDestination.Home),
    val homeData: GranthalayHomeData = GranthalayHomeData(),
    val isHomeLoading: Boolean = true,
    val homeError: String? = null,
    val searchQuery: String = "",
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
    val aboutText: String = GranthalayRepository.DEFAULT_GRANTHALAY_ABOUT,
    val isAboutLoading: Boolean = false,
    val previewTarget: GranthalayPreviewTarget? = null,
    val scrollToDeitiesTick: Int = 0
) {
    val currentDestination: GranthalayDestination
        get() = backStack.lastOrNull() ?: GranthalayDestination.Home

    val activeNavTab: GranthalayNavTab
        get() = when (val dest = currentDestination) {
            is GranthalayDestination.Home -> GranthalayNavTab.HOME
            is GranthalayDestination.Search -> GranthalayNavTab.SEARCH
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

    init {
        loadHome(forceRefresh = false)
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
                else -> (state.backStack + destination).takeLast(12)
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
        _uiState.update { it.copy(backStack = newStack) }
        val top = newStack.lastOrNull()
        if (top is GranthalayDestination.BookDetail) {
            loadBookDetail(top.bookUrl, top.fallbackTitle, top.fallbackCover)
        } else if (top is GranthalayDestination.Collection) {
            loadCollection(top.url, top.title)
        }
        return true
    }

    fun openSearch(query: String = "") {
        val trimmed = query.trim()
        _uiState.update { it.copy(searchQuery = trimmed) }
        navigateTo(GranthalayDestination.Search(trimmed))
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun executeSearch(query: String = _uiState.value.searchQuery) {
        val clean = query.trim()
        _uiState.update {
            it.copy(
                searchQuery = clean,
                isSearchLoading = true,
                searchError = null
            )
        }
        if (_uiState.value.currentDestination !is GranthalayDestination.Search) {
            navigateTo(GranthalayDestination.Search(clean))
            return
        }
        viewModelScope.launch {
            repository.searchBooks(clean).onSuccess { result ->
                _uiState.update {
                    it.copy(
                        searchResult = result,
                        isSearchLoading = false,
                        searchError = null
                    )
                }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearchLoading = false,
                        searchError = err.message ?: "खोज में त्रुटि आई।"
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
            path == "/granthalay/my-books" -> {
                openCollection(GranthalayCollectionKind.MY_BOOKS, GranthalayCollectionKind.MY_BOOKS.titleHi, resolved)
            }
            path == "/granthalay/history" || path == "/granthalay/history.php" -> {
                navigateTo(GranthalayDestination.History)
            }
            path == "/granthalay/search" || path == "/granthalay/search.php" -> {
                openSearch("")
            }
            path == "/granthalay/about" -> {
                navigateTo(GranthalayDestination.About)
            }
            else -> {
                openBookDetail(resolved, fallbackTitle, fallbackCover)
            }
        }
    }

    fun showProfilePreview(target: GranthalayPreviewTarget) {
        _uiState.update { it.copy(previewTarget = target) }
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
                    roleOrType = "आध्यात्मिक संगम प्रोफ़ाइल"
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
            is GranthalayDestination.About -> loadAbout()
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
            is GranthalayDestination.About -> loadAbout()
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
                    bookDetailError = null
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
}
