package com.example

import com.example.data.GranthalayRepository
import com.example.data.PortalUrls
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GranthalayTest {

    @Test
    fun `slideshow parser extracts slides aspect ratio and autoplay ms`() {
        val html = """
            <div class="ss-wrap" id="ss-main" style="max-width:960px;aspect-ratio:960/420;">
              <div class="ss-track">
                <div class="ss-slide">
                  <a class="ss-link" href="/granthalay/shrimad-bhagavad-gita">
                    <img src="uploads/slides/gita.jpg" alt="श्रीमद्भगवद्गीता" />
                  </a>
                </div>
                <div class="ss-slide">
                  <img src="/granthalay/uploads/slides/ramayan.png" alt="श्रीरामचरितमानस" />
                </div>
              </div>
            </div>
            <div class="format-buttons-grid"></div>
            <script>initSanatanamSlider('ss-main', 5500);</script>
        """.trimIndent()

        val slideshow = GranthalayRepository.parseSlideshow(html)
        assertEquals(2, slideshow.slides.size)
        assertEquals("https://shrisanatanam.com/granthalay/uploads/slides/gita.jpg", slideshow.slides[0].imageUrl)
        assertEquals("https://shrisanatanam.com/granthalay/shrimad-bhagavad-gita", slideshow.slides[0].linkUrl)
        assertEquals("श्रीमद्भगवद्गीता", slideshow.slides[0].caption)
        assertEquals("https://shrisanatanam.com/granthalay/uploads/slides/ramayan.png", slideshow.slides[1].imageUrl)
        assertEquals(5500L, slideshow.autoplayMs)
        assertEquals(960f / 420f, slideshow.aspectRatio, 0.02f)
    }

    @Test
    fun `home parser extracts featured deities following purchased authors and categories`() {
        val html = """
            <section class="section-block">
              <div class="section-head">
                <h2>⭐ Featured Books</h2>
                <a href="books.php">सभी देखें →</a>
              </div>
              <a class="featured-card" href="/granthalay/ramcharitmanas">
                <img src="uploads/books/manas.jpg" alt="श्रीरामचरितमानस" />
                <div class="featured-card-title">श्रीरामचरितमानस</div>
                <span class="price-tag">निःशुल्क</span>
              </a>
              <a class="featured-card" href="ved-sangrah">
                <img src="/uploads/books/ved.jpg" />
                <div class="featured-card-title">ऋग्वेद संहिता</div>
                <span class="price-tag">₹199</span>
              </a>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2>🔱 Male Deities</h2>
                <a href="https://shrisanatanam.com/sangam/">All Deities →</a>
              </div>
              <a class="deity-scroll-card" href="/sangam/mahadev">
                <img src="uploads/deity/shiva.jpg" />
                <div class="deity-scroll-name">महादेव शिव</div>
              </a>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2>🪷 Female Deities</h2>
                <a href="/sangam/">All Deities →</a>
              </div>
              <a class="deity-scroll-card" href="/sangam/maa_kali">
                <img src="uploads/deity/kali.jpg" />
                <div class="deity-scroll-name">माँ काली</div>
              </a>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2>📌 जिन लेखकों को आप फ़ॉलो करते हैं उनकी पुस्तकें</h2>
              </div>
              <div class="compact-4-grid">
                <a class="mini-book-card" href="/granthalay/hanuman-chalisa">
                  <img src="uploads/books/hanuman.jpg" />
                  <div class="mini-book-title">हनुमान चालीसा</div>
                </a>
              </div>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2>🛒 Your Books (खरीदी गई पुस्तकें)</h2>
                <a href="/granthalay/my-books">सभी देखें →</a>
              </div>
              <div class="compact-4-grid">
                <a class="mini-book-card" href="/granthalay/sundarkand">
                  <img src="uploads/books/sundar.jpg" />
                  <div class="mini-book-title">सुन्दरकाण्ड</div>
                </a>
              </div>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2>✍️ लेखक एवं उनकी पुस्तकें</h2>
              </div>
              <div class="author-box">
                <div class="author-identity">
                  <img src="uploads/authors/tulsidas.jpg" />
                  <div class="author-name">गोस्वामी तुलसीदास</div>
                  <div class="author-role">आध्यात्मिक कवि</div>
                </div>
                <a class="view-profile-btn" href="/sangam/tulsidas">View</a>
                <div class="compact-4-grid">
                  <a class="mini-book-card" href="/granthalay/vinay-patrika">
                    <img src="uploads/books/vinay.jpg" />
                    <div class="mini-book-title">विनय पत्रिका</div>
                  </a>
                </div>
              </div>
            </section>

            <section class="section-block">
              <div class="section-head">
                <h2><a class="section-heading-link" href="?cat=puran">📂 पुराण ग्रंथ</a></h2>
                <a href="?cat=puran">सभी →</a>
              </div>
              <a class="featured-card" href="/granthalay/shiv-puran">
                <img src="uploads/books/shivpuran.jpg" />
                <div class="featured-card-title">शिव महापुराण</div>
              </a>
            </section>
        """.trimIndent()

        val home = GranthalayRepository.parseHomeHtml(html)
        assertEquals(2, home.featuredBooks.size)
        assertEquals("श्रीरामचरितमानस", home.featuredBooks[0].title)
        assertTrue(home.featuredBooks[0].isFree)
        assertEquals("₹199", home.featuredBooks[1].priceText)
        assertFalse(home.featuredBooks[1].isFree)

        assertEquals(1, home.maleDeities.size)
        assertEquals("महादेव शिव", home.maleDeities[0].name)
        assertEquals(1, home.femaleDeities.size)
        assertEquals("माँ काली", home.femaleDeities[0].name)

        assertEquals(1, home.followingBooks.size)
        assertEquals("हनुमान चालीसा", home.followingBooks[0].title)

        assertEquals(1, home.yourBooks.size)
        assertEquals("सुन्दरकाण्ड", home.yourBooks[0].title)

        assertEquals(1, home.authorBlocks.size)
        assertEquals("गोस्वामी तुलसीदास", home.authorBlocks[0].name)
        assertEquals("आध्यात्मिक कवि", home.authorBlocks[0].role)
        assertEquals(1, home.authorBlocks[0].books.size)
        assertEquals("विनय पत्रिका", home.authorBlocks[0].books[0].title)

        assertEquals(1, home.categoryBlocks.size)
        assertEquals("पुराण ग्रंथ", home.categoryBlocks[0].title)
        assertEquals("puran", home.categoryBlocks[0].categoryCode)
        assertEquals(1, home.categoryBlocks[0].books.size)
        assertEquals("शिव महापुराण", home.categoryBlocks[0].books[0].title)
    }

    @Test
    fun `grid history and detail parsers extract subpage data cleanly`() {
        val gridHtml = """
            <h1>सभी ई-पुस्तकें</h1>
            <a class="featured-card" href="/granthalay/bhagavatam">
              <img src="uploads/b1.jpg" />
              <div class="featured-card-title">श्रीमद्भागवत महापुराण</div>
              <span class="price-tag">₹251</span>
            </a>
            <a rel="next" href="/granthalay/books.php?page=2">Next →</a>
        """.trimIndent()

        val grid = GranthalayRepository.parseBookGridHtml(gridHtml, "All Books")
        assertEquals("सभी ई-पुस्तकें", grid.title)
        assertEquals(1, grid.books.size)
        assertEquals("https://shrisanatanam.com/granthalay/books.php?page=2", grid.nextPageUrl)

        val historyHtml = """
            <div class="history-card">
              <a href="/granthalay/gita-sar">
                <img src="uploads/gita.jpg" />
                <div class="title">गीता सार</div>
              </a>
              <span>08 Dec 2026</span>
            </div>
        """.trimIndent()
        val history = GranthalayRepository.parseHistoryHtml(historyHtml)
        assertEquals(1, history.size)
        assertEquals("गीता सार", history[0].title)
        assertEquals("08 Dec 2026", history[0].lastReadAt)

        val detailHtml = """
            <h1>श्रीमद्भगवद्गीता</h1>
            <img class="book-cover" src="uploads/gita_cover.jpg" />
            <a href="/sangam/ved_vyas">महर्षि वेदव्यास</a>
            <span class="price-tag">निःशुल्क</span>
            <div class="book-description">कर्मयोग, भक्तियोग और ज्ञानयोग का दिव्य उपदेश।</div>
            <div class="chapter-list">
              <a href="/granthalay/gita-ch1">अध्याय 1: अर्जुनविषादयोग</a>
              <a href="/granthalay/gita-ch2">अध्याय 2: सांख्ययोग</a>
            </div>
            <div class="reader-content">
              <p>धर्मक्षेत्रे कुरुक्षेत्रे समवेता युयुत्सवः।</p>
              <p>कर्मण्येवाधिकारस्ते मा फलेषु कदाचन।</p>
            </div>
            <a href="/granthalay/pdfs/gita.pdf">Download PDF</a>
        """.trimIndent()

        val detail = GranthalayRepository.parseBookDetailHtml(
            html = detailHtml,
            bookUrl = "https://shrisanatanam.com/granthalay/gita"
        )
        assertEquals("श्रीमद्भगवद्गीता", detail.title)
        assertEquals("महर्षि वेदव्यास", detail.authorName)
        assertTrue(detail.isFree)
        assertEquals(2, detail.chapters.size)
        assertEquals(2, detail.readerParagraphs.size)
        assertEquals("https://shrisanatanam.com/granthalay/pdfs/gita.pdf", detail.pdfUrl)
    }

    @Test
    fun `url classification distinguishes sangam profiles from granthalay routes`() {
        assertTrue(GranthalayRepository.isSangamProfileUrl("https://shrisanatanam.com/sangam/mahadev"))
        assertFalse(GranthalayRepository.isGranthalayBookOrCategoryUrl("https://shrisanatanam.com/sangam/mahadev"))
        assertTrue(GranthalayRepository.isGranthalayBookOrCategoryUrl(PortalUrls.GRANTHALAY_BOOKS))
        assertEquals("veda", GranthalayRepository.extractCategoryCode("https://shrisanatanam.com/granthalay/?cat=veda"))
    }
}
