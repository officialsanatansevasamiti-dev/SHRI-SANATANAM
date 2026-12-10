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

    @Test
    fun `search page parser extracts embedded BOOKS_DATA PROFILES_DATA and 2x2 browse grids`() {
        val html = """
            <script>
              const BOOKS_DATA = [
                {"id": 10, "title": "श्रीमद्भगवद्गीता", "title_en": "Bhagavad Gita", "code": "BG-101", "url": "/granthalay/gita", "image": "uploads/gita.jpg"},
                {"id": 11, "title": "हनुमान चालीसा", "title_en": "Hanuman Chalisa", "code": "HC-202", "url": "/granthalay/hanuman", "image": "uploads/hanuman.jpg"}
              ];
              const PROFILES_DATA = [
                {"type": "लेखक", "name": "गोस्वामी तुलसीदास", "sub": "कवि", "photo": "uploads/tulsi.jpg", "url": "/sangam/tulsidas", "search": "tulsidas"}
              ];
            </script>
            <section class="dir-sec">
              <h2 class="dir-sec-title">📂 श्रेणियाँ (Categories)</h2>
              <a class="cat-card" href="?cat=gita"><span class="cat-ico">📜</span><span class="cat-name">गीता ज्ञान</span></a>
            </section>
            <section class="dir-sec">
              <h2 class="dir-sec-title">🙏 देवी-देवता (Deities)</h2>
              <a class="profile-card" href="/sangam/mahadev"><img src="uploads/shiva.jpg" /><div class="profile-name">महादेव शिव</div><div class="profile-role">देव</div></a>
            </section>
            <section class="dir-sec">
              <h2 class="dir-sec-title">✍️ जिन लेखकों को आपने फ़ॉलो किया है</h2>
              <a class="profile-card" href="/sangam/vyas"><img src="uploads/vyas.jpg" /><div class="profile-name">वेदव्यास</div><div class="profile-role">ऋषि</div></a>
            </section>
        """.trimIndent()

        val data = GranthalayRepository.parseSearchPageHtml(html, "")
        assertEquals(2, data.allBooksCatalog.size)
        assertEquals("BG-101", data.allBooksCatalog[0].bookCode)
        assertEquals("https://shrisanatanam.com/granthalay/gita", data.allBooksCatalog[0].bookUrl)
        assertEquals(1, data.allProfilesCatalog.size)
        assertEquals(1, data.categories.size)
        assertEquals("gita", data.categories[0].code)
        assertEquals(1, data.deities.size)
        assertEquals("महादेव शिव", data.deities[0].name)
        assertEquals(1, data.followedAuthors.size)
        assertEquals("वेदव्यास", data.followedAuthors[0].name)
    }

    @Test
    fun `all books my books server history and category view parsers extract structured data`() {
        val allBooksHtml = """
            <script>
              const ALL_BOOKS = [
                {"id": 1, "code": "A-1", "title": "सुन्दरकाण्ड", "authors": "तुलसीदास", "slug": "sundarkand", "image": "uploads/s.jpg", "price": 0, "is_free": true, "is_purchased": false, "is_unlocked": true, "target_url": "/granthalay/sundarkand/read/", "detail_url": "/granthalay/sundarkand", "created_ts": 1700000200, "search_hay": "sundarkand"},
                {"id": 2, "code": "P-9", "title": "शिव पुराण", "authors": "व्यास जी", "slug": "shivpuran", "image": "uploads/sp.jpg", "price": 151, "is_free": false, "is_purchased": false, "is_unlocked": false, "target_url": "/granthalay/shivpuran", "detail_url": "/granthalay/shivpuran", "created_ts": 1700000100, "search_hay": "shiv"}
              ];
            </script>
        """.trimIndent()
        val allRes = GranthalayRepository.parseAllBooksHtml(allBooksHtml)
        assertTrue(allRes.isAllBooksMode)
        assertEquals(2, allRes.books.size)
        assertTrue(allRes.books[0].isUnlocked)
        assertFalse(allRes.books[1].isUnlocked)
        assertEquals("₹151", allRes.books[1].priceText)

        val myBooksHtml = """
            <div class="sum-label">कुल खरीदी गई पुस्तकें (आचार्य राम)</div>
            <div class="sum-val">1</div>
            <div class="sum-val">₹251.00</div>
            <script>
              const PURCHASED_BOOKS = [
                {"id": 5, "code": "G-5", "title": "महाभारत", "slug": "mahabharat", "detail_url": "/granthalay/mahabharat", "read_url": "/granthalay/mahabharat/read/", "image": "uploads/mb.jpg", "paid_amount": 251, "purchased_at": "08 Dec 2026", "purchased_ts": 1700000500, "search_hay": "mahabharat"}
              ];
            </script>
        """.trimIndent()
        val myRes = GranthalayRepository.parseMyBooksHtml(myBooksHtml)
        assertEquals(1, myRes.books.size)
        assertEquals("आचार्य राम", myRes.purchasedData?.viewerName)
        assertEquals("251.00", myRes.purchasedData?.totalSpentFormatted)

        val historyHtml = """
            <script>
              const SERVER_HISTORY = [
                {"id": "gita", "book_id": 10, "code": "BG-1", "title": "श्रीमद्भगवद्गीता", "slug": "gita", "url": "/granthalay/gita/read/", "image": "uploads/g.jpg", "progress": 65, "completed": false, "last_page": 7, "read_at_label": "आज", "timestamp_ms": 1700001000000}
              ];
            </script>
        """.trimIndent()
        val hist = GranthalayRepository.parseHistoryHtml(historyHtml)
        assertEquals(1, hist.size)
        assertEquals(65, hist[0].progress)
        assertEquals("BG-1", hist[0].bookCode)

        val catHtml = """
            <section class="cat-hero"><h1>📜 वेद ग्रंथ</h1><p class="cat-sub">Vedas</p><p class="cat-desc">चारों वेदों का संग्रह</p></section>
            <a class="cat-chip" href="?cat=veda">वेद</a>
            <a class="book-card" href="/granthalay/rigveda">
              <span class="featured-ribbon">Featured</span>
              <img src="uploads/rv.jpg" />
              <div class="book-title">ऋग्वेद</div>
              <div class="book-tag">प्रथम वेद</div>
              <span class="p-amt">₹108</span>
              <span class="p-old">₹200</span>
            </a>
        """.trimIndent()
        val catRes = GranthalayRepository.parseCategoryViewHtml(catHtml, "https://shrisanatanam.com/granthalay/?cat=veda")
        assertEquals("veda", catRes.categoryData?.categoryCode)
        assertEquals(1, catRes.books.size)
        assertTrue(catRes.books[0].isFeatured)
        assertEquals("₹200", catRes.books[0].originalPriceText)
    }

    @Test
    fun `book purchase json reader blocks and hierarchical TOC parse correctly`() {
        val purchaseJson = """{"ok": false, "insufficient_balance": true, "message": "अपरयाप्त शेष", "wallet_balance": 25.0, "wallet_formatted": "25.00"}"""
        val purchaseRes = com.example.data.GranthalayParsers.parsePurchaseResponse(purchaseJson)
        assertFalse(purchaseRes.ok)
        assertTrue(purchaseRes.insufficientBalance)
        assertEquals("25.00", purchaseRes.walletFormatted)

        val readerHtml = """
            <script>
              const CAN_READ_BOOK = true;
              const BOOK_LANG = "hi";
              const BOOK_META = {"id": 99, "code": "RM-01", "slug": "ramayan", "title": "बालकाण्ड", "url": "/granthalay/ramayan", "image": "uploads/ram.jpg", "recordUrl": "/granthalay/ramayan/read/?action=record_reading_history"};
            </script>
            <div class="reader-content">
              <div class="r-block" id="blk-0" data-tag="h1">अध्याय 1: मंगलाचरण</div>
              <div class="r-block" id="blk-1" data-tag="h2">प्रथम श्लोक</div>
              <div class="r-block" id="blk-2" data-tag="p">वन्दे बोधमयं नित्यं गुरुं शङ्कररूपिणम्।</div>
            </div>
        """.trimIndent()
        val reader = GranthalayRepository.parseReaderHtml(readerHtml, "https://shrisanatanam.com/granthalay/ramayan/read/")
        assertTrue(reader.canRead)
        assertEquals("RM-01", reader.bookCode)
        assertEquals(3, reader.blocks.size)
        assertEquals(1, reader.tocTree.size)
        assertEquals(1, reader.tocTree[0].children.size)
        assertEquals("प्रथम श्लोक", reader.tocTree[0].children[0].title)
    }

    @Test
    fun `book php real css classes wallet normalization sanskrit search and endless section cards parse properly`() {
        val bookPhpHtml = """
            <div class="sacred-ribbon">
              <span>📖 केवल ई-बुक डिजिटल पाठ</span>
              <span class="code-badge">कोड: BK-108</span>
            </div>
            <div class="book-type-pill">✨ दिव्य ग्रंथ</div>
            <h1 class="book-title">श्रीमद्देवीभागवत महापुराण</h1>
            <p class="tagline">नवरात्रि एवं शक्ति उपासना का महान ग्रंथ</p>
            <div class="category-row">
              <a class="cat-chip" href="/granthalay/?cat=puran">पुराण</a>
              <a class="cat-chip" href="/granthalay/?cat=shakti">शक्ति</a>
            </div>
            <div class="quick-stats">
              <div class="stat-item"><div class="stat-label">भाषा</div><div class="stat-val">संस्कृत एवं हिन्दी</div></div>
              <div class="stat-item"><div class="stat-label">पृष्ठ संख्या</div><div class="stat-val">540 पृष्ठ</div></div>
              <div class="stat-item"><div class="stat-label">कुल शब्द</div><div class="stat-val">1,25,000 शब्द</div></div>
              <div class="stat-item"><div class="stat-label">मूल्य</div><div class="stat-val">₹151 <span class="price-orig">₹251</span></div></div>
            </div>
            <div class="wallet-info-bar">आपका शेष: <strong>₹120.50</strong></div>
            <div id="panel-intro">
              <div class="intro-text">इस ग्रंथ में आद्यशक्ति भगवती के दिव्य चरित्र का वर्णन है।</div>
            </div>
            <div id="panel-authors">
              <a class="person-card" href="/sangam/ved_vyas">
                <img src="uploads/vyas.jpg" />
                <div class="person-role">मूल रचयिता</div>
                <div class="person-name">महर्षि वेदव्यास</div>
                <div class="person-bio">अष्टादश पुराणों के रचयिता</div>
              </a>
            </div>
            <div id="panel-publisher">
              <div class="pub-banner"><img src="uploads/pub_banner.jpg" /></div>
              <a class="pub-link-btn" href="/sangam/sanatanam_press"><img src="uploads/pub.jpg" /><span>श्री सनातनम् प्रकाशन</span></a>
              <div class="meta-row"><span class="meta-key">प्रकाशन वर्ष</span><span class="meta-val">2026</span></div>
            </div>
            <div id="panel-khands">
              <a class="khand-item" href="/granthalay/devi-bhagavat-2">
                <span class="khand-num">खंड 2</span>
                <strong>द्वितीय स्कन्ध</strong>
                <span>₹151</span>
              </a>
            </div>
            <section class="section-card">
              <h2 class="sec-title">📂 पुराण संग्रह <a href="/granthalay/?cat=puran">सभी देखें →</a></h2>
              <a class="sug-book-card" href="/granthalay/shiv-puran">
                <img src="uploads/sp.jpg" />
                <div class="sug-book-title">शिव महापुराण</div>
                <span class="sug-read-tag">₹108</span>
              </a>
            </section>
            <script>
              const MEDIA = [{"type":"image","label":"मुख्य आवरण","src":"uploads/db_cover.jpg"}];
              const IS_LOGGED_IN = true;
              const WALLET_BAL_NUM = 120.50;
              const BOOK_PRICE_NUM = 151;
            </script>
        """.trimIndent()

        val detail = GranthalayRepository.parseBookDetailHtml(
            html = bookPhpHtml,
            bookUrl = "https://shrisanatanam.com/granthalay/devi-bhagavat"
        )
        assertEquals("BK-108", detail.bookCode)
        assertEquals("✨ दिव्य ग्रंथ", detail.bookTypeLabel)
        assertEquals("नवरात्रि एवं शक्ति उपासना का महान ग्रंथ", detail.tagline)
        assertEquals(2, detail.categoryChips.size)
        assertEquals("संस्कृत एवं हिन्दी", detail.languageLabel)
        assertEquals("540 पृष्ठ", detail.pageCountText)
        assertEquals("1,25,000 शब्द", detail.wordCountText)
        assertEquals("₹151", detail.priceLabel)
        assertEquals("₹251", detail.originalPriceText)
        assertEquals("120.50", detail.viewerWalletFormatted)
        assertFalse(detail.canReadBook)
        assertEquals(1, detail.contributors.size)
        assertEquals("महर्षि वेदव्यास", detail.contributors[0].name)
        assertEquals("श्री सनातनम् प्रकाशन", detail.publisherName)
        assertEquals(1, detail.metadataRows.size)
        assertEquals("2026", detail.metadataRows[0].value)
        assertEquals(1, detail.otherKhands.size)
        assertEquals("द्वितीय स्कन्ध", detail.otherKhands[0].title)
        assertEquals(1, detail.endlessCategoryRows.size)
        assertEquals("शिव महापुराण", detail.endlessCategoryRows[0].books[0].title)

        val purchaseJson = """{"ok": true, "message": "खरीदी सफल", "amount_formatted": "₹151.00", "wallet_balance": 49.0, "wallet_formatted": "₹49.00", "tx_id": "TX99", "read_url": "/granthalay/devi-bhagavat/read/"}"""
        val purchaseRes = com.example.data.GranthalayParsers.parsePurchaseResponse(purchaseJson)
        assertTrue(purchaseRes.ok)
        assertEquals("151.00", purchaseRes.amountFormatted)
        assertEquals("49.00", purchaseRes.walletFormatted)

        val searchHtml = """
            <script>
              const BOOKS_DATA = [
                {"id": 21, "title": "गीता", "title_en": "Gita", "title_sa": "श्रीमद्भगवद्गीता", "authors": "वेदव्यास", "code": "G-01", "url": "/granthalay/gita", "image": "uploads/g.jpg"}
              ];
            </script>
        """.trimIndent()
        val searchData = GranthalayRepository.parseSearchPageHtml(searchHtml, "")
        assertEquals(1, searchData.allBooksCatalog.size)
        assertEquals("श्रीमद्भगवद्गीता", searchData.allBooksCatalog[0].titleSa)
        assertEquals("वेदव्यास", searchData.allBooksCatalog[0].authorName)
    }

    @Test
    fun `json rich intro blocks parse EditorJS nested objects and arrays cleanly without raw braces`() {
        val htmlWithEditorJson = """
            <h1 class="book-title">श्रीमद्भगवद्गीता</h1>
            <div id="panel-intro">
              <p class="intro-short">कर्मयोग, भक्तियोग और ज्ञानयोग का परम शास्त्र।</p>
              <div class="intro-text">{<br />
                &quot;blocks&quot;: [<br />
                  {&quot;type&quot;: &quot;header&quot;, &quot;data&quot;: {&quot;text&quot;: &quot;प्रमुख विषय-वस्तु&quot;, &quot;level&quot;: 2}},<br />
                  {&quot;type&quot;: &quot;quote&quot;, &quot;data&quot;: {&quot;text&quot;: &quot;कर्मण्येवाधिकारस्ते मा फलेषु कदाचन।&quot;, &quot;caption&quot;: &quot;अध्याय २, श्लोक ४७&quot;}},<br />
                  {&quot;type&quot;: &quot;list&quot;, &quot;data&quot;: {&quot;items&quot;: [&quot;१८ अध्याय&quot;, &quot;७०० श्लोक&quot;, &quot;सरल हिंदी भावार्थ&quot;]}}<br />
                ]<br />
              }</div>
            </div>
        """.trimIndent()

        val detail = GranthalayRepository.parseBookDetailHtml(
            html = htmlWithEditorJson,
            bookUrl = "https://shrisanatanam.com/granthalay/bhagavad-gita"
        )
        assertTrue(detail.introBlocks.any { it.type == "highlight" && it.text.contains("कर्मयोग") })
        assertTrue(detail.introBlocks.any { it.type == "heading" && it.text == "प्रमुख विषय-वस्तु" })
        assertTrue(detail.introBlocks.any { it.type == "quote" && it.text.contains("कर्मण्येवाधिकारस्ते") && it.title.contains("अध्याय २") })
        assertTrue(detail.introBlocks.any { it.type == "list" && it.items.size == 3 && it.items.contains("७०० श्लोक") })
        assertFalse(detail.description.contains("{"))
        assertFalse(detail.description.contains("\"blocks\""))

        val kvJson = """
            {
              "title": "ग्रंथ विशेषताएँ",
              "summary": "पावन पठन के लिए प्रामाणिक संस्करण",
              "भाषा": "संस्कृत एवं हिन्दी",
              "पठन लाभ": ["शांति प्राप्ति", "धर्म ज्ञान"]
            }
        """.trimIndent()
        val kvBlocks = com.example.data.GranthalayParsers.parseIntroBlocks("", kvJson)
        assertTrue(kvBlocks.any { it.type == "heading" && it.text == "ग्रंथ विशेषताएँ" })
        assertTrue(kvBlocks.any { it.type == "highlight" && it.text.contains("प्रामाणिक") })
        assertTrue(kvBlocks.any { it.type == "key_value" && it.title == "भाषा" && it.text == "संस्कृत एवं हिन्दी" })
        assertTrue(kvBlocks.any { it.type == "list" && it.items == listOf("शांति प्राप्ति", "धर्म ज्ञान") })

        val insufficientRes = com.example.data.GranthalayParsers.parsePurchaseResponse(
            """{"ok":false,"insufficient_balance":true,"message":"वॉलेट में पर्याप्त राशि नहीं है","wallet_balance":25.0,"wallet_formatted":"₹25.00"}"""
        )
        assertFalse(insufficientRes.ok)
        assertTrue(insufficientRes.insufficientBalance)
        assertEquals(25.0, insufficientRes.walletBalance, 0.01)
        assertEquals("25.00", insufficientRes.walletFormatted)
    }

    @Test
    fun `access and buy visibility rules ignore script functions and endless suggestions while honoring offer price and free plans`() {
        val paidBookWithSuggestionsAndScript = """
            <h1 class="book-title">वेदान्त दर्शन</h1>
            <div class="stat-item"><div class="stat-label">मूल्य</div><div class="stat-val">₹108 <span class="price-orig">₹200</span></div></div>
            <div class="action-box">
              <button class="btn-buy" onclick="openBuyConfirmModal()">पुस्तक खरीदें — ₹108</button>
            </div>
            <section class="section-card">
              <h2 class="sec-title">अन्य पुस्तकें</h2>
              <a class="sug-book-card" href="/granthalay/free-gita">
                <img src="uploads/fg.jpg" />
                <div class="sug-book-title">सरल गीता</div>
                <span class="sug-read-tag">अभी पढ़ें</span>
              </a>
            </section>
            <script>
              const BOOK_ID = 42;
              const PRICE_ORIGINAL = 200;
              const PRICE_OFFER = 108;
              const BOOK_PRICE_NUM = 108;
              const IS_FREE_FOR_USER = false;
              const HAS_PURCHASED_BOOK = false;
              const CAN_READ_BOOK = false;
              const FREE_PLAN_CODES = ["SANATAN_GOLD", "VIP_SADAK"];
              function openBuyConfirmModal() { return true; }
            </script>
        """.trimIndent()

        val paidDetail = GranthalayRepository.parseBookDetailHtml(
            html = paidBookWithSuggestionsAndScript,
            bookUrl = "https://shrisanatanam.com/granthalay/vedant"
        )
        assertEquals(42, paidDetail.bookId)
        assertEquals(108.0, paidDetail.priceNum, 0.01)
        assertFalse(paidDetail.canReadBook)
        assertFalse(paidDetail.isFreeForUser)
        assertFalse(paidDetail.isPurchased)
        assertEquals(listOf("SANATAN_GOLD", "VIP_SADAK"), paidDetail.freePlanCodes)

        val membershipFreeHtml = paidBookWithSuggestionsAndScript
            .replace("const IS_FREE_FOR_USER = false;", "const IS_FREE_FOR_USER = true;")
            .replace("const CAN_READ_BOOK = false;", "const CAN_READ_BOOK = true;")
        val freeDetail = GranthalayRepository.parseBookDetailHtml(
            html = membershipFreeHtml,
            bookUrl = "https://shrisanatanam.com/granthalay/vedant"
        )
        assertTrue(freeDetail.isFreeForUser)
        assertTrue(freeDetail.canReadBook)

        val notLoggedInRes = com.example.data.GranthalayParsers.parsePurchaseResponse(
            """{"ok":false,"not_logged_in":true,"message":"कृपया लॉगिन करें"}"""
        )
        assertFalse(notLoggedInRes.ok)
        assertTrue(notLoggedInRes.notLoggedIn)
    }

    @Test
    fun `real book php section tags separate deities from authors clean publisher name and parse buy state and sangam profile`() {
        val realBookPhpHtml = """
            <h1 class="book-title">श्री हनुमान चालीसा भाष्य</h1>
            <div class="cta-box">
              <form id="buyBookForm" method="post">
                <input type="hidden" name="slug" value="hanuman-chalisa-bhashya" />
                <input type="hidden" name="book_id" value="77" />
                <button type="button" class="btn-buy-now" onclick="openBuyModal()">पुस्तक खरीदें — ₹51</button>
              </form>
              <a class="btn-locked-read" href="#buyConfirmModal">लॉक — पहले खरीदें</a>
              <div id="buyConfirmModal" style="display:none">
                <a class="btn-read-now" href="/granthalay/hanuman-chalisa-bhashya/read/">अभी पढ़ें</a>
              </div>
            </div>
            <div class="wallet-info-bar">मुख्य वॉलेट शेष: <strong>₹150.00</strong></div>

            <div class="deity-grid">
              <a class="deity-card" href="/sangam/lord_hanuman">
                <img src="uploads/hanuman.jpg" />
                <div class="deity-name">श्री हनुमान जी</div>
              </a>
              <a class="deity-card" href="/sangam/lord_ram">
                <img src="uploads/ram.jpg" />
                <div class="deity-name">प्रभु श्रीराम</div>
              </a>
            </div>

            <section class="section-card tab-panel" id="panel-intro">
              <p class="intro-short">संकटमोचन श्री हनुमान जी की महिमा का सरल भाष्य।</p>
            </section>

            <section class="section-card tab-panel" id="panel-authors">
              <a class="person-card" href="/sangam/acharya_sharma">
                <img src="uploads/acharya.jpg" />
                <div class="person-role">टीकाकार एवं लेखक</div>
                <div class="person-name">आचार्य राघवेन्द्र शर्मा</div>
                <div class="person-bio">वैदिक वाङ्मय के विद्वान लेखक</div>
              </a>
            </section>

            <section class="section-card tab-panel" id="panel-publisher">
              <div class="pub-banner">
                <div>
                  <div style="font-size:11px">प्रकाशक संस्था</div>
                  <div style="font-weight:700">सनातन धर्म ग्रंथालय ट्रस्ट</div>
                </div>
                <a class="pub-link-btn" href="/sangam/sanatan_trust">संस्था प्रोफ़ाइल →</a>
              </div>
              <div class="meta-row"><span class="meta-key">संस्करण</span><span class="meta-val">तृतीय संस्करण</span></div>
            </section>

            <section class="section-card tab-panel" id="panel-khands">
              <a class="khand-item" href="/granthalay/hanuman-bahuk">
                <span class="khand-num">खंड 2</span>
                <strong>हनुमान बाहुक</strong>
              </a>
            </section>

            <script>
              const BOOK_ID = 77;
              const BOOK_SLUG = "hanuman-chalisa-bhashya";
              const IS_LOGGED_IN = true;
            </script>
        """.trimIndent()

        val paidDetail = GranthalayRepository.parseBookDetailHtml(
            html = realBookPhpHtml,
            bookUrl = "https://shrisanatanam.com/granthalay/hanuman-chalisa-bhashya"
        )
        assertEquals(77, paidDetail.bookId)
        assertEquals("hanuman-chalisa-bhashya", paidDetail.slug)
        assertFalse("Locked book with btn-buy-now should not be readable yet", paidDetail.canReadBook)
        assertEquals(2, paidDetail.deities.size)
        assertEquals("श्री हनुमान जी", paidDetail.deities[0].name)
        assertEquals(1, paidDetail.contributors.size)
        assertEquals("आचार्य राघवेन्द्र शर्मा", paidDetail.contributors[0].name)
        assertEquals("आचार्य राघवेन्द्र शर्मा", paidDetail.authorName)
        assertFalse("Deity name must never leak into authorName", paidDetail.authorName.contains("हनुमान"))
        assertEquals("https://shrisanatanam.com/sangam/acharya_sharma", paidDetail.authorProfileUrl)
        assertEquals("सनातन धर्म ग्रंथालय ट्रस्ट", paidDetail.publisherName)
        assertEquals("https://shrisanatanam.com/sangam/sanatan_trust", paidDetail.publisherProfileUrl)
        assertEquals(1, paidDetail.otherKhands.size)

        val unlockedHtml = """
            <h1 class="book-title">श्री हनुमान चालीसा भाष्य</h1>
            <div class="cta-box">
              <a class="btn-read-now" href="/granthalay/hanuman-chalisa-bhashya/read/">अभी पढ़ें (Read Now)</a>
            </div>
            <script>
              const BOOK_ID = 77;
              const CAN_READ_BOOK = true;
            </script>
        """.trimIndent()
        val unlockedDetail = GranthalayRepository.parseBookDetailHtml(
            html = unlockedHtml,
            bookUrl = "https://shrisanatanam.com/granthalay/hanuman-chalisa-bhashya"
        )
        assertTrue(unlockedDetail.canReadBook)

        val wrappedJson = """
            <br/><b>Warning</b>: test notice
            {"ok":true,"message":"क्रय सफल","amount":51,"amount_formatted":"₹51.00","wallet_balance":99.0,"wallet_formatted":"₹99.00","tx_id":"GLTX-77","read_url":"/granthalay/hanuman-chalisa-bhashya/read/"}
        """.trimIndent()
        val parsedBuy = com.example.data.GranthalayParsers.parsePurchaseResponse(wrappedJson)
        assertTrue(parsedBuy.ok)
        assertEquals("51.00", parsedBuy.amountFormatted)
        assertEquals("99.00", parsedBuy.walletFormatted)
        assertEquals("GLTX-77", parsedBuy.txId)
        assertEquals("https://shrisanatanam.com/granthalay/hanuman-chalisa-bhashya/read/", parsedBuy.readUrl)

        val sangamHtml = """
            <meta property="og:description" content="सनातन धर्म के प्रचार-प्रसार को समर्पित संस्था।" />
            <div class="profile-cover"><img src="uploads/trust_cover.jpg" /></div>
            <img class="profile-avatar" src="uploads/trust_logo.jpg" />
            <h1 class="profile-name">सनातन धर्म ग्रंथालय ट्रस्ट <span class="verified-badge">✓</span></h1>
            <div class="profile-handle">@sanatan_trust</div>
            <span class="role-badge">प्रकाशक संस्था</span>
            <div class="profile-location">अयोध्या धाम, उत्तर प्रदेश</div>
            <p class="profile-bio">पावन वैदिक साहित्य का विश्वसनीय डिजिटल प्रकाशन।</p>
            <div class="stat-item"><div class="stat-val">42</div><div class="stat-label">ग्रंथ</div></div>
            <div class="stat-item"><div class="stat-val">10,800</div><div class="stat-label">पाठक</div></div>
            <div class="meta-row"><span class="meta-key">स्थापना</span><span class="meta-val">2022</span></div>
            <a class="featured-card" href="/granthalay/hanuman-chalisa-bhashya">
              <img src="uploads/hc.jpg" />
              <div class="featured-card-title">श्री हनुमान चालीसा भाष्य</div>
              <span class="price-tag">₹51</span>
            </a>
        """.trimIndent()
        val sangam = GranthalayRepository.parseSangamProfileHtml(
            html = sangamHtml,
            profileUrl = "https://shrisanatanam.com/sangam/sanatan_trust"
        )
        assertEquals("सनातन धर्म ग्रंथालय ट्रस्ट", sangam.name)
        assertEquals("sanatan_trust", sangam.username)
        assertEquals("प्रकाशक संस्था", sangam.roleOrBadge)
        assertTrue(sangam.isVerified)
        assertEquals("अयोध्या धाम, उत्तर प्रदेश", sangam.locationText)
        assertEquals(2, sangam.stats.size)
        assertEquals(1, sangam.infoRows.size)
        assertEquals(1, sangam.books.size)
        assertEquals("श्री हनुमान चालीसा भाष्य", sangam.books[0].title)
    }

    @Test
    fun `wallet balance validation matrix and book php purchase json response variants behave accurately`() {
        // Required balance validation matrix for ₹2 book
        assertTrue("₹10010 >= ₹2 must succeed", com.example.data.GranthalayParsers.hasSufficientBalance(10010.0, 2.0))
        assertTrue("₹10 >= ₹2 must succeed", com.example.data.GranthalayParsers.hasSufficientBalance(10.0, 2.0))
        assertTrue("₹2 >= ₹2 exact equality must succeed", com.example.data.GranthalayParsers.hasSufficientBalance(2.0, 2.0))
        assertFalse("₹1 < ₹2 must flag insufficient balance", com.example.data.GranthalayParsers.hasSufficientBalance(1.0, 2.0))
        assertFalse("₹0 < ₹2 must flag insufficient balance", com.example.data.GranthalayParsers.hasSufficientBalance(0.0, 2.0))

        // Live book.php unauthenticated 401 JSON uses loggedIn:false + msg (must NOT look like insufficient balance!)
        val live401 = com.example.data.GranthalayParsers.parsePurchaseResponse(
            """{"ok":false,"loggedIn":false,"msg":"Please login first","redirect":"\/login.php?redirect=%2Fgranthalay%2Fbook.php%3Fslug%3Dshri-hanuman-chalisa"}"""
        )
        assertFalse(live401.ok)
        assertTrue(live401.notLoggedIn)
        assertFalse(live401.insufficientBalance)
        assertFalse(live401.hasWalletBalance)
        assertTrue(live401.message.isNotBlank())

        // Successful ₹2 purchase with ₹10010.00 balance -> ₹10008.00 remaining
        val successJson = """{"ok":true,"msg":"पुस्तक क्रय सफल","amount":2,"new_balance":"₹10,008.00","tx_id":"TX10008","read_url":"/granthalay/test/read/"}"""
        val successRes = com.example.data.GranthalayParsers.parsePurchaseResponse(successJson)
        assertTrue(successRes.ok)
        assertFalse(successRes.insufficientBalance)
        assertFalse(successRes.notLoggedIn)
        assertTrue(successRes.hasWalletBalance)
        assertEquals(10008.0, successRes.walletBalance, 0.01)
        assertEquals("10008", successRes.walletFormatted)
        assertEquals("2", successRes.amountFormatted)

        val formattedSuccessJson = """{"ok":true,"msg":"खरीदी सफल","amount":2,"wallet_balance":10008.0,"wallet_formatted":"₹10,008.00"}"""
        val formattedSuccessRes = com.example.data.GranthalayParsers.parsePurchaseResponse(formattedSuccessJson)
        assertTrue(formattedSuccessRes.ok)
        assertEquals("10,008.00", formattedSuccessRes.walletFormatted)

        // Insufficient balance with explicit 0.00 balance and msg field
        val zeroBalJson = """{"ok":false,"insufficient_balance":true,"msg":"आपके वॉलेट में पर्याप्त राशि नहीं है","wallet_balance":0}"""
        val zeroBalRes = com.example.data.GranthalayParsers.parsePurchaseResponse(zeroBalJson)
        assertFalse(zeroBalRes.ok)
        assertTrue(zeroBalRes.insufficientBalance)
        assertFalse(zeroBalRes.notLoggedIn)
        assertTrue(zeroBalRes.hasWalletBalance)
        assertEquals(0.0, zeroBalRes.walletBalance, 0.001)
        assertEquals("0", zeroBalRes.walletFormatted)

        // Quoted JS WALLET_BAL_NUM and comma formatting in book.php
        val bookWithCommas = """
            <h1 class="book-title">हनुमान चालीसा</h1>
            <div class="stat-item"><div class="stat-label">मूल्य</div><div class="stat-val">₹2</div></div>
            <div class="wallet-info-bar">आपका शेष: <strong>₹10,010.00</strong></div>
            <div class="cta-box"><button class="btn-buy">पुस्तक खरीदें — ₹2</button></div>
            <script>
              const BOOK_ID = "88";
              const WALLET_BAL_NUM = "10,010.00";
              const BOOK_PRICE_NUM = "2";
              const IS_LOGGED_IN = true;
            </script>
        """.trimIndent()
        val parsedBook = GranthalayRepository.parseBookDetailHtml(bookWithCommas, "https://shrisanatanam.com/granthalay/hanuman-chalisa")
        assertEquals(88, parsedBook.bookId)
        assertEquals(10010.0, parsedBook.viewerWalletBalance, 0.01)
        assertEquals(2.0, parsedBook.priceNum, 0.01)
        assertTrue(com.example.data.GranthalayParsers.hasSufficientBalance(parsedBook.viewerWalletBalance, parsedBook.priceNum))
    }
}
