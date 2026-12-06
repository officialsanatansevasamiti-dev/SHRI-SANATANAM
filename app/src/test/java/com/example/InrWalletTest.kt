package com.example

import com.example.data.InrWalletRepository
import com.example.data.PortalUrls
import com.example.data.WalletTxKind
import com.example.data.WalletTxStatus
import com.example.ui.onboarding.AppLanguage
import com.example.ui.wallet.InrWalletStrings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InrWalletTest {

    @Test
    fun `wallet urls and receipt builder match exact portal paths`() {
        assertEquals("https://shrisanatanam.com/admin/assets/upi.png", PortalUrls.UPI_QR_IMAGE)
        assertEquals(
            "https://shrisanatanam.com/portal/tx/TXN987654",
            PortalUrls.txReceiptUrl("TXN987654")
        )
    }

    @Test
    fun `html wallet parsing extracts live balance and credit debit transactions`() {
        val html = """
            <div class="live-wallet">लाइव वॉलेट ₹1,450.5</div>
            <div class="tx-list">
              <div class="tx-row">
                <span>आपके द्वारा जोड़ी गई राशि</span>
                <span>+₹500.00</span>
                <span>06 Dec 2026</span>
                <span class="badge">स्वीकृत</span>
                <a href="/portal/tx/TX101">रसीद देखें</a>
              </div>
              <div class="tx-row">
                <span>आपके द्वारा निकाली गई राशि (यूपीआई)</span>
                <span>-₹200</span>
                <span>05 Dec 2026</span>
                <span class="badge">प्रतीक्षाधीन</span>
                <a href="/portal/tx/TX102">रसीद देखें</a>
              </div>
            </div>
        """.trimIndent()

        val parsed = InrWalletRepository.parseWalletResponseStatic(html, 0.0)
        assertEquals("1450.50", parsed.balanceFormatted)
        assertEquals(2, parsed.transactions.size)

        val tx1 = parsed.transactions[0]
        assertEquals("TX101", tx1.txId)
        assertTrue(tx1.isCredit)
        assertEquals("500.00", tx1.amountFormatted)
        assertEquals(WalletTxKind.ADD_MONEY, tx1.kind)
        assertEquals(WalletTxStatus.APPROVED, tx1.status)
        assertEquals("https://shrisanatanam.com/portal/tx/TX101", tx1.receiptUrl)

        val tx2 = parsed.transactions[1]
        assertEquals("TX102", tx2.txId)
        assertFalse(tx2.isCredit)
        assertEquals("200.00", tx2.amountFormatted)
        assertEquals(WalletTxKind.WITHDRAW_UPI, tx2.kind)
        assertEquals(WalletTxStatus.PENDING, tx2.status)
    }

    @Test
    fun `bilingual wallet strings provide accurate HI and EN labels and status`() {
        val hi = InrWalletStrings.forLanguage(AppLanguage.HI)
        val en = InrWalletStrings.forLanguage(AppLanguage.EN)

        assertEquals("लाइव वॉलेट", hi.liveWallet)
        assertEquals("Live Wallet", en.liveWallet)
        assertEquals("सक्रिय", hi.liveBadge)
        assertEquals("Live", en.liveBadge)
        assertEquals("प्रतीक्षाधीन", hi.statusText(WalletTxStatus.PENDING))
        assertEquals("Pending", en.statusText(WalletTxStatus.PENDING))
        assertEquals("स्वीकृत", hi.statusText(WalletTxStatus.APPROVED))
        assertEquals("Approved", en.statusText(WalletTxStatus.APPROVED))
        assertEquals("रसीद देखें", hi.viewReceipt)
        assertEquals("View Receipt", en.viewReceipt)
        assertEquals("अभी तक कोई लेन-देन दर्ज नहीं है।", hi.emptyTxHistory)
        assertEquals("No transactions recorded yet.", en.emptyTxHistory)
    }
}
