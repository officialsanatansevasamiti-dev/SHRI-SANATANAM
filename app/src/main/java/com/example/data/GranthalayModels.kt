package com.example.data

enum class GranthalayNavTab {
    HOME,
    SEARCH,
    SANATANAM,
    HISTORY,
    ALL_BOOKS
}

enum class GranthalayCollectionKind(
    val titleHi: String,
    val titleEn: String,
    val defaultUrl: String
) {
    ALL_BOOKS(
        titleHi = "सभी पुस्तकें",
        titleEn = "All Books",
        defaultUrl = PortalUrls.GRANTHALAY_BOOKS
    ),
    EBOOKS(
        titleHi = "ई-पुस्तकें (E-Books)",
        titleEn = "E-Books",
        defaultUrl = PortalUrls.GRANTHALAY_EBOOKS
    ),
    MY_BOOKS(
        titleHi = "खरीदी गई पुस्तकें",
        titleEn = "My Purchased Books",
        defaultUrl = PortalUrls.GRANTHALAY_MY_BOOKS
    ),
    CATEGORY(
        titleHi = "श्रेणी पुस्तकें",
        titleEn = "Category Books",
        defaultUrl = PortalUrls.GRANTHALAY_INDEX
    )
}

data class GranthalaySlide(
    val imageUrl: String,
    val caption: String = "",
    val linkUrl: String = ""
)

data class GranthalaySlideshow(
    val slides: List<GranthalaySlide> = emptyList(),
    val aspectRatio: Float = 16f / 7f,
    val autoplayMs: Long = 4000L
)

data class GranthalayBook(
    val title: String,
    val bookUrl: String,
    val coverUrl: String = "",
    val priceText: String = "",
    val isFree: Boolean = false,
    val hasAccess: Boolean = false,
    val authorName: String = "",
    val categoryName: String = "",
    val id: Int = 0,
    val titleEn: String = "",
    val titleSa: String = "",
    val bookCode: String = "",
    val slug: String = "",
    val priceNum: Double = 0.0,
    val originalPriceText: String = "",
    val isPurchased: Boolean = false,
    val isUnlocked: Boolean = false,
    val targetUrl: String = "",
    val detailUrl: String = "",
    val readUrl: String = "",
    val createdTimestamp: Long = 0L,
    val isFeatured: Boolean = false,
    val tagline: String = "",
    val searchHay: String = "",
    val purchasedAt: String = "",
    val purchasedTimestamp: Long = 0L,
    val paidAmountText: String = ""
)

data class GranthalayDeity(
    val name: String,
    val photoUrl: String,
    val profileUrl: String,
    val isMale: Boolean
)

data class GranthalayAuthorBlock(
    val name: String,
    val role: String = "",
    val photoUrl: String = "",
    val profileUrl: String = "",
    val books: List<GranthalayBook> = emptyList()
)

data class GranthalayCategoryBlock(
    val title: String,
    val categoryCode: String = "",
    val categoryUrl: String = "",
    val books: List<GranthalayBook> = emptyList()
)

data class GranthalayCategoryItem(
    val code: String,
    val icon: String = "📂",
    val nameHi: String,
    val nameEn: String = "",
    val descHi: String = "",
    val url: String = "",
    val bookCount: Int = 0
)

data class GranthalayProfileItem(
    val type: String = "profile",
    val name: String,
    val roleOrTitle: String = "",
    val subtitle: String = "",
    val photoUrl: String = "",
    val profileUrl: String = "",
    val searchText: String = ""
)

data class GranthalayHomeData(
    val slideshow: GranthalaySlideshow = GranthalaySlideshow(),
    val featuredBooks: List<GranthalayBook> = emptyList(),
    val featuredSeeAllUrl: String = PortalUrls.GRANTHALAY_BOOKS,
    val maleDeities: List<GranthalayDeity> = emptyList(),
    val maleDeitiesSeeAllUrl: String = "",
    val femaleDeities: List<GranthalayDeity> = emptyList(),
    val femaleDeitiesSeeAllUrl: String = "",
    val followingBooks: List<GranthalayBook> = emptyList(),
    val yourBooks: List<GranthalayBook> = emptyList(),
    val yourBooksSeeAllUrl: String = PortalUrls.GRANTHALAY_MY_BOOKS,
    val authorBlocks: List<GranthalayAuthorBlock> = emptyList(),
    val categoryBlocks: List<GranthalayCategoryBlock> = emptyList(),
    val isLive: Boolean = false
) {
    fun hasAnyContent(): Boolean {
        return slideshow.slides.isNotEmpty() ||
            featuredBooks.isNotEmpty() ||
            maleDeities.isNotEmpty() ||
            femaleDeities.isNotEmpty() ||
            followingBooks.isNotEmpty() ||
            yourBooks.isNotEmpty() ||
            authorBlocks.isNotEmpty() ||
            categoryBlocks.isNotEmpty()
    }
}

data class GranthalaySearchPageData(
    val query: String = "",
    val categories: List<GranthalayCategoryItem> = emptyList(),
    val deities: List<GranthalayProfileItem> = emptyList(),
    val followedAuthors: List<GranthalayProfileItem> = emptyList(),
    val allBooksCatalog: List<GranthalayBook> = emptyList(),
    val allProfilesCatalog: List<GranthalayProfileItem> = emptyList(),
    val serverMatchedBooks: List<GranthalayBook> = emptyList(),
    val serverMatchedProfiles: List<GranthalayProfileItem> = emptyList()
)

data class GranthalayBookGridResult(
    val title: String,
    val query: String = "",
    val books: List<GranthalayBook> = emptyList(),
    val nextPageUrl: String = "",
    val pageUrl: String = "",
    val isAllBooksMode: Boolean = false,
    val purchasedData: GranthalayPurchasedBooksData? = null,
    val categoryData: GranthalayCategoryPageData? = null
)

data class GranthalayPurchasedBooksData(
    val viewerName: String = "पाठक",
    val totalPurchasedCount: Int = 0,
    val totalSpentFormatted: String = "0.00",
    val books: List<GranthalayBook> = emptyList()
)

data class GranthalayCategoryPageData(
    val categoryCode: String = "",
    val titleHi: String = "",
    val titleEn: String = "",
    val icon: String = "📂",
    val descHi: String = "",
    val query: String = "",
    val formatFilter: String = "all",
    val sortOption: String = "latest",
    val categories: List<GranthalayCategoryItem> = emptyList(),
    val books: List<GranthalayBook> = emptyList(),
    val totalCount: Int = 0
)

data class GranthalayHistoryEntry(
    val title: String,
    val bookUrl: String,
    val coverUrl: String = "",
    val subtitle: String = "",
    val lastReadAt: String = "",
    val id: String = "",
    val bookId: Int = 0,
    val bookCode: String = "",
    val slug: String = "",
    val progress: Int = 0,
    val completed: Boolean = false,
    val lastPage: Int = 1,
    val timestampMs: Long = 0L
)

data class GranthalayChapter(
    val title: String,
    val url: String
)

data class GranthalayMediaItem(
    val type: String = "image",
    val label: String = "",
    val src: String = ""
)

data class GranthalayContributor(
    val name: String,
    val role: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val profileUrl: String = ""
)

data class GranthalayMetaRow(
    val label: String,
    val value: String
)

data class GranthalayIntroBlock(
    val type: String = "paragraph",
    val title: String = "",
    val text: String = "",
    val items: List<String> = emptyList()
)

data class GranthalayBookDetail(
    val title: String,
    val bookUrl: String,
    val coverUrl: String = "",
    val authorName: String = "",
    val authorProfileUrl: String = "",
    val categoryLabel: String = "",
    val priceLabel: String = "",
    val isFree: Boolean = false,
    val isPurchased: Boolean = false,
    val description: String = "",
    val chapters: List<GranthalayChapter> = emptyList(),
    val readerParagraphs: List<String> = emptyList(),
    val readActionUrl: String = "",
    val pdfUrl: String = "",
    val relatedBooks: List<GranthalayBook> = emptyList(),
    val bookId: Int = 0,
    val slug: String = "",
    val bookCode: String = "",
    val bookTypeLabel: String = "",
    val khandNumber: String = "",
    val tagline: String = "",
    val mediaItems: List<GranthalayMediaItem> = emptyList(),
    val categoryChips: List<GranthalayCategoryItem> = emptyList(),
    val languageLabel: String = "हिन्दी",
    val pageCountText: String = "",
    val wordCountText: String = "",
    val originalPriceText: String = "",
    val priceNum: Double = 0.0,
    val canReadBook: Boolean = false,
    val isFreeForUser: Boolean = false,
    val freePlanCodes: List<String> = emptyList(),
    val viewerWalletBalance: Double = 0.0,
    val viewerWalletFormatted: String = "0.00",
    val isLoggedIn: Boolean = true,
    val shortIntro: String = "",
    val fullIntro: String = "",
    val introBlocks: List<GranthalayIntroBlock> = emptyList(),
    val deities: List<GranthalayProfileItem> = emptyList(),
    val contributors: List<GranthalayContributor> = emptyList(),
    val publisherName: String = "",
    val publisherRole: String = "",
    val publisherPhotoUrl: String = "",
    val publisherProfileUrl: String = "",
    val publisherBannerUrl: String = "",
    val metadataRows: List<GranthalayMetaRow> = emptyList(),
    val otherKhands: List<GranthalayBook> = emptyList(),
    val endlessCategoryRows: List<GranthalayCategoryBlock> = emptyList(),
    val shareText: String = "",
    val shareUrl: String = "",
    val bannerUrl: String = "",
    val videoUrl: String = ""
)

data class GranthalayPurchaseResult(
    val ok: Boolean,
    val insufficientBalance: Boolean = false,
    val notLoggedIn: Boolean = false,
    val message: String = "",
    val amountFormatted: String = "",
    val walletBalance: Double = 0.0,
    val walletFormatted: String = "",
    val txId: String = "",
    val readUrl: String = "",
    val hasWalletBalance: Boolean = false
)

data class GranthalayReaderBlock(
    val index: Int,
    val id: String,
    val tag: String,
    val text: String
)

data class GranthalayTocNode(
    val id: String,
    val blockIndex: Int,
    val title: String,
    val level: Int,
    val children: List<GranthalayTocNode> = emptyList()
)

data class GranthalayReaderData(
    val bookId: Int = 0,
    val bookCode: String = "",
    val slug: String = "",
    val title: String = "",
    val coverUrl: String = "",
    val detailUrl: String = "",
    val readUrl: String = "",
    val langCode: String = "hi",
    val canRead: Boolean = true,
    val lockedMessage: String = "",
    val displayPrice: String = "",
    val recordHistoryUrl: String = "",
    val blocks: List<GranthalayReaderBlock> = emptyList(),
    val tocTree: List<GranthalayTocNode> = emptyList()
)

data class GranthalayPreviewTarget(
    val name: String,
    val roleOrType: String,
    val photoUrl: String = "",
    val profileUrl: String = ""
)

data class SangamProfileStat(
    val label: String,
    val value: String
)

data class SangamProfileData(
    val profileUrl: String,
    val username: String = "",
    val name: String,
    val roleOrBadge: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val coverUrl: String = "",
    val locationText: String = "",
    val isVerified: Boolean = false,
    val stats: List<SangamProfileStat> = emptyList(),
    val infoRows: List<GranthalayMetaRow> = emptyList(),
    val books: List<GranthalayBook> = emptyList(),
    val rawHtmlAvailable: Boolean = false
)

