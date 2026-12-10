package com.example

import com.example.data.GranthalayBook
import com.example.data.GranthalayBookDetail
import com.example.data.GranthalayPinStore
import com.example.data.PinnedBookEntry
import com.example.ui.granthalay.filterBooksForPinManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GranthalayHomePinUnitTest {

    @Test
    fun extractSlugAndStableBookIdDeduplicateAllBookUrlForms() {
        val clean = "https://shrisanatanam.com/granthalay/shri-ramcharitmanas"
        val queryPhp = "https://shrisanatanam.com/granthalay/book.php?slug=shri-ramcharitmanas"
        val readPath = "https://shrisanatanam.com/granthalay/shri-ramcharitmanas/read"

        assertEquals("shri-ramcharitmanas", GranthalayPinStore.extractSlugFromUrl(clean))
        assertEquals("shri-ramcharitmanas", GranthalayPinStore.extractSlugFromUrl(queryPhp))
        assertEquals("shri-ramcharitmanas", GranthalayPinStore.extractSlugFromUrl(readPath))

        val id1 = GranthalayPinStore.stableBookId(bookId = 12, slug = "", bookUrl = clean)
        val id2 = GranthalayPinStore.stableBookId(bookId = 12, slug = "", bookUrl = queryPhp)
        val id3 = GranthalayPinStore.stableBookId(bookId = 12, slug = "", bookUrl = readPath)
        assertEquals(id1, id2)
        assertEquals(id1, id3)
        assertEquals("sanatanam_book_$id1", GranthalayPinStore.shortcutIdFor(id1))
    }

    @Test
    fun entryFromDetailResolvesCoverSlugReadUrlAndCanonicalWebLink() {
        val detail = GranthalayBookDetail(
            bookId = 77,
            slug = "shrimad-bhagavad-gita",
            title = "श्रीमद्भगवद्गीता",
            authorName = "महर्षि वेदव्यास",
            coverUrl = "/uploads/covers/gita.jpg",
            bookUrl = "https://shrisanatanam.com/granthalay/shrimad-bhagavad-gita",
            readActionUrl = "/granthalay/shrimad-bhagavad-gita/read",
            priceNum = 2.0,
            priceLabel = "₹2",
            isFree = false,
            isPurchased = false
        )

        val entry = GranthalayPinStore.entryFromDetail(detail, openReaderDirectly = true)
        assertEquals("https://shrisanatanam.com/uploads/covers/gita.jpg", entry.coverUrl)
        assertEquals("https://shrisanatanam.com/granthalay/shrimad-bhagavad-gita/read", entry.readUrl)
        assertEquals("https://shrisanatanam.com/granthalay/shrimad-bhagavad-gita", entry.canonicalWebUrl)
        assertEquals("₹2", entry.priceText)
        assertTrue(entry.openReaderDirectly)
    }

    @Test
    fun filterBooksForPinManagerDeduplicatesAndFiltersCorrectly() {
        val book1 = GranthalayBook(
            id = 1,
            title = "हनुमान चालीसा",
            titleEn = "Hanuman Chalisa",
            authorName = "तुलसीदास",
            slug = "hanuman-chalisa",
            bookUrl = "https://shrisanatanam.com/granthalay/hanuman-chalisa",
            isFree = true
        )
        val book2 = GranthalayBook(
            id = 2,
            title = "शिव तांडव स्तोत्रम्",
            titleEn = "Shiv Tandav Stotram",
            authorName = "रावण",
            slug = "shiv-tandav",
            bookUrl = "https://shrisanatanam.com/granthalay/shiv-tandav",
            priceText = "₹5",
            isFree = false
        )
        val entry1 = GranthalayPinStore.entryFromBook(book1)
        val entry2 = GranthalayPinStore.entryFromBook(book2)

        val searched = filterBooksForPinManager(
            books = listOf(book1, book1, book2),
            query = "tandav",
            onlyShortcuts = false,
            onlyWidgets = false,
            isShortcutActive = { false },
            hasWidgets = { false }
        )
        assertEquals(1, searched.size)
        assertEquals("shiv-tandav", searched.first().slug)

        val widgetsOnly = filterBooksForPinManager(
            books = listOf(book1, book2),
            query = "",
            onlyShortcuts = false,
            onlyWidgets = true,
            isShortcutActive = { it.stableId == entry1.stableId },
            hasWidgets = { it.stableId == entry2.stableId }
        )
        assertEquals(1, widgetsOnly.size)
        assertEquals("shiv-tandav", widgetsOnly.first().slug)
    }
}
