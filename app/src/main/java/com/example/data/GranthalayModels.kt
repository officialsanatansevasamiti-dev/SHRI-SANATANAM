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
    val categoryName: String = ""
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

data class GranthalayBookGridResult(
    val title: String,
    val query: String = "",
    val books: List<GranthalayBook> = emptyList(),
    val nextPageUrl: String = "",
    val pageUrl: String = ""
)

data class GranthalayHistoryEntry(
    val title: String,
    val bookUrl: String,
    val coverUrl: String = "",
    val subtitle: String = "",
    val lastReadAt: String = ""
)

data class GranthalayChapter(
    val title: String,
    val url: String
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
    val relatedBooks: List<GranthalayBook> = emptyList()
)

data class GranthalayPreviewTarget(
    val name: String,
    val roleOrType: String,
    val photoUrl: String = "",
    val profileUrl: String = ""
)
