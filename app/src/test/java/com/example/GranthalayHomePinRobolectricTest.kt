package com.example

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.GranthalayBook
import com.example.data.GranthalayPinStore
import com.example.data.PinnedBookEntry
import com.example.ui.granthalay.filterBooksForPinManager
import com.example.widget.GranthalayShortcutHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GranthalayHomePinRobolectricTest {

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences("sanatanam_granthalay_pins_v1", Context.MODE_PRIVATE)
            .edit()
            .clear()
            .commit()
    }

    @Test
    fun stableBookIdPreventsDuplicatesAcrossDifferentUrlForms() {
        val idFromCleanSlug = GranthalayPinStore.stableBookId(
            bookId = 101,
            slug = "shri-hanuman-chalisa",
            bookUrl = "https://shrisanatanam.com/granthalay/shri-hanuman-chalisa"
        )
        val idFromQueryPhp = GranthalayPinStore.stableBookId(
            bookId = 101,
            slug = "",
            bookUrl = "https://shrisanatanam.com/granthalay/book.php?slug=shri-hanuman-chalisa"
        )
        val idFromReaderUrl = GranthalayPinStore.stableBookId(
            bookId = 101,
            slug = "",
            bookUrl = "https://shrisanatanam.com/granthalay/shri-hanuman-chalisa/read"
        )

        assertEquals(idFromCleanSlug, idFromQueryPhp)
        assertEquals(idFromCleanSlug, idFromReaderUrl)
    }

    @Test
    fun unlimitedShortcutsStoredWithoutDuplicatesAndSupportRemoveReadd() {
        val books = (1..12).map { index ->
            PinnedBookEntry(
                stableId = GranthalayPinStore.stableBookId(
                    bookId = index,
                    slug = "divine-book-$index",
                    bookUrl = "https://shrisanatanam.com/granthalay/divine-book-$index"
                ),
                bookId = index,
                slug = "divine-book-$index",
                title = "ग्रंथ $index",
                coverUrl = "https://shrisanatanam.com/uploads/cover-$index.jpg",
                bookUrl = "https://shrisanatanam.com/granthalay/divine-book-$index"
            )
        }

        books.forEach { GranthalayPinStore.savePinnedShortcutRecord(context, it) }
        assertEquals(12, GranthalayPinStore.getPinnedShortcutRecords(context).size)

        // Saving the same book again updates it without creating a duplicate
        val updatedBook5 = books[4].copy(title = "ग्रंथ 5 (नया संस्करण)")
        GranthalayPinStore.savePinnedShortcutRecord(context, updatedBook5)
        val allAfterUpdate = GranthalayPinStore.getPinnedShortcutRecords(context)
        assertEquals(12, allAfterUpdate.size)
        assertEquals("ग्रंथ 5 (नया संस्करण)", allAfterUpdate.first { it.bookId == 5 }.title)

        // Remove and re-add cleanly
        GranthalayPinStore.removePinnedShortcutRecord(context, updatedBook5.stableId)
        assertEquals(11, GranthalayPinStore.getPinnedShortcutRecords(context).size)
        assertFalse(GranthalayPinStore.getPinnedShortcutRecords(context).any { it.bookId == 5 })

        GranthalayPinStore.savePinnedShortcutRecord(context, updatedBook5)
        assertEquals(12, GranthalayPinStore.getPinnedShortcutRecords(context).size)
        assertTrue(GranthalayPinStore.getPinnedShortcutRecords(context).any { it.bookId == 5 })
    }

    @Test
    fun multipleWidgetsBindDistinctBooksIndependently() {
        val gita = PinnedBookEntry(
            stableId = "s_gita",
            bookId = 1,
            slug = "bhagavad-gita",
            title = "श्रीमद्भगवद्गीता",
            coverUrl = "https://shrisanatanam.com/uploads/gita.jpg",
            bookUrl = "https://shrisanatanam.com/granthalay/bhagavad-gita"
        )
        val manas = PinnedBookEntry(
            stableId = "s_manas",
            bookId = 2,
            slug = "ramcharitmanas",
            title = "श्रीरामचरितमानस",
            coverUrl = "https://shrisanatanam.com/uploads/manas.jpg",
            bookUrl = "https://shrisanatanam.com/granthalay/ramcharitmanas"
        )

        GranthalayPinStore.bindWidget(context, 401, gita)
        GranthalayPinStore.bindWidget(context, 402, manas)

        assertEquals("श्रीमद्भगवद्गीता", GranthalayPinStore.getWidgetBinding(context, 401)?.title)
        assertEquals("श्रीरामचरितमानस", GranthalayPinStore.getWidgetBinding(context, 402)?.title)
        assertEquals(listOf(401), GranthalayPinStore.getWidgetIdsForBook(context, "s_gita"))
        assertEquals(listOf(402), GranthalayPinStore.getWidgetIdsForBook(context, "s_manas"))

        GranthalayPinStore.removeWidgetBinding(context, 401)
        assertNull(GranthalayPinStore.getWidgetBinding(context, 401))
        assertNotNull(GranthalayPinStore.getWidgetBinding(context, 402))
    }

    @Test
    fun coverOrTitleUpdateFlagsAffectedShortcutAndWidgets() {
        val initial = PinnedBookEntry(
            stableId = "s_shiv_puran",
            bookId = 15,
            slug = "shiv-puran",
            title = "शिव पुराण",
            coverUrl = "https://shrisanatanam.com/uploads/old-cover.jpg",
            bookUrl = "https://shrisanatanam.com/granthalay/shiv-puran"
        )
        GranthalayPinStore.savePinnedShortcutRecord(context, initial)
        GranthalayPinStore.bindWidget(context, 901, initial)
        GranthalayPinStore.bindWidget(context, 902, initial.copy(stableId = "s_other", slug = "other"))

        val updated = initial.copy(coverUrl = "https://shrisanatanam.com/uploads/new-cover.jpg")
        val diff = GranthalayPinStore.syncUpdatedBookMetadata(context, updated)

        assertTrue(diff.shortcutNeedsRefresh)
        assertEquals(listOf(901), diff.affectedWidgetIds)
        assertEquals(
            "https://shrisanatanam.com/uploads/new-cover.jpg",
            GranthalayPinStore.getWidgetBinding(context, 901)?.coverUrl
        )
    }

    @Test
    fun launchIntentAndHttpsDeepLinkResolveToTargetBook() {
        val entry = PinnedBookEntry(
            stableId = "s_sundarkand",
            bookId = 25,
            slug = "sundarkand",
            title = "सुन्दरकाण्ड",
            coverUrl = "https://shrisanatanam.com/uploads/sundarkand.jpg",
            bookUrl = "https://shrisanatanam.com/granthalay/sundarkand",
            readUrl = "https://shrisanatanam.com/granthalay/sundarkand/read"
        )

        val detailIntent = GranthalayPinStore.buildLaunchBookIntent(context, entry, openReader = false)
        val parsedDetail = GranthalayPinStore.extractBookTargetFromIntent(detailIntent)
        assertNotNull(parsedDetail)
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand", parsedDetail?.url)
        assertFalse(parsedDetail?.openReaderDirectly ?: true)

        val readerIntent = GranthalayPinStore.buildLaunchBookIntent(context, entry, openReader = true)
        val parsedReader = GranthalayPinStore.extractBookTargetFromIntent(readerIntent)
        assertNotNull(parsedReader)
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand/read", parsedReader?.url)
        assertTrue(parsedReader?.openReaderDirectly == true)

        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://shrisanatanam.com/granthalay/sundarkand")
        )
        val parsedWeb = GranthalayPinStore.extractBookTargetFromIntent(webIntent)
        assertNotNull(parsedWeb)
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand", parsedWeb?.url)
    }

    @Test
    fun compositeShortcutBitmapIncludesCoverAndLogoBadge() {
        val cover = Bitmap.createBitmap(120, 160, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(255, 220, 140))
        }
        val logo = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888).apply {
            eraseColor(Color.rgb(160, 32, 16))
        }

        val composite = GranthalayShortcutHelper.createShortcutCompositeBitmap(
            coverBitmap = cover,
            logoBitmap = logo,
            sizePx = 256
        )
        assertEquals(256, composite.width)
        assertEquals(256, composite.height)
        // Center pixel lies inside cover area (bright warm gold-cream tint), not transparent
        assertTrue(Color.alpha(composite.getPixel(128, 128)) == 255)
        assertTrue(Color.red(composite.getPixel(128, 128)) > 150)

        val roundedWidgetCover = GranthalayShortcutHelper.createRoundedWidgetCoverBitmap(cover)
        assertEquals(260, roundedWidgetCover.width)
        assertEquals(360, roundedWidgetCover.height)
    }

    @Test
    fun catalogSearchFilterFindsHindiEnglishAuthorAndPinState() {
        val gitaBook = GranthalayBook(
            id = 1,
            title = "श्रीमद्भगवद्गीता",
            titleEn = "Bhagavad Gita",
            authorName = "महर्षि वेदव्यास",
            slug = "bhagavad-gita",
            bookUrl = "https://shrisanatanam.com/granthalay/bhagavad-gita",
            isFree = true
        )
        val chalisaBook = GranthalayBook(
            id = 2,
            title = "श्री हनुमान चालीसा",
            titleEn = "Hanuman Chalisa",
            authorName = "गोस्वामी तुलसीदास",
            slug = "hanuman-chalisa",
            bookUrl = "https://shrisanatanam.com/granthalay/hanuman-chalisa",
            priceText = "₹2",
            isFree = false
        )

        val gitaEntry = GranthalayPinStore.entryFromBook(gitaBook)
        val books = listOf(gitaBook, gitaBook, chalisaBook) // deliberate duplicate test

        val searchByEn = filterBooksForPinManager(
            books = books,
            query = "hanuman",
            onlyShortcuts = false,
            onlyWidgets = false,
            isShortcutActive = { it.stableId == gitaEntry.stableId },
            hasWidgets = { false }
        )
        assertEquals(1, searchByEn.size)
        assertEquals("hanuman-chalisa", searchByEn.first().slug)

        val shortcutsOnly = filterBooksForPinManager(
            books = books,
            query = "",
            onlyShortcuts = true,
            onlyWidgets = false,
            isShortcutActive = { it.stableId == gitaEntry.stableId },
            hasWidgets = { false }
        )
        assertEquals(1, shortcutsOnly.size)
        assertEquals("bhagavad-gita", shortcutsOnly.first().slug)
    }
}
