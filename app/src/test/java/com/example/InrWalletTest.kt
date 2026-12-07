package com.example

import com.example.data.InrWalletRepository
import com.example.data.PortalUrls
import com.example.data.WalletTransaction
import com.example.data.WalletTxKind
import com.example.data.WalletTxStatus
import com.example.ui.onboarding.AppLanguage
import com.example.ui.wallet.InrWalletStrings
import com.example.ui.wallet.InrWalletViewModel
import com.example.ui.wallet.WalletTxFilter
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
    fun `html wallet parsing captures complete history across table rows with and without receipt links`() {
        val html = """
            <div class="wallet-hero">Live Wallet ₹2,100.00</div>
            <h3>Transaction History</h3>
            <table>
              <tr><th>Type</th><th>Amount</th><th>Status</th><th>Action</th></tr>
              <tr>
                <td>Amount Added by You</td>
                <td>+₹1,000.00</td>
                <td>01 Dec 2026</td>
                <td>Approved</td>
                <td><a href="/portal/tx/TXA1">View Receipt</a></td>
              </tr>
              <tr>
                <td>Amount Withdrawn by You (UPI)</td>
                <td>-₹300.00</td>
                <td>02 Dec 2026</td>
                <td>Pending</td>
              </tr>
              <tr>
                <td>Amount Added by You</td>
                <td>+₹150.00</td>
                <td>03 Dec 2026</td>
                <td>Rejected</td>
              </tr>
            </table>
        """.trimIndent()

        val parsed = InrWalletRepository.parseWalletResponseStatic(html, 0.0)
        assertEquals("2100.00", parsed.balanceFormatted)
        assertEquals(3, parsed.transactions.size)
        assertEquals("1000.00", parsed.transactions[0].amountFormatted)
        assertEquals(WalletTxStatus.APPROVED, parsed.transactions[0].status)
        assertEquals("300.00", parsed.transactions[1].amountFormatted)
        assertFalse(parsed.transactions[1].isCredit)
        assertEquals(WalletTxStatus.PENDING, parsed.transactions[1].status)
        assertEquals("150.00", parsed.transactions[2].amountFormatted)
        assertEquals(WalletTxStatus.REJECTED, parsed.transactions[2].status)
    }

    @Test
    fun `wallet transaction filters accurately separate credit debit and statuses`() {
        val txs = listOf(
            WalletTransaction(txId = "1", isCredit = true, amountFormatted = "100.00", kind = WalletTxKind.ADD_MONEY, status = WalletTxStatus.APPROVED),
            WalletTransaction(txId = "2", isCredit = false, amountFormatted = "50.00", kind = WalletTxKind.WITHDRAW_UPI, status = WalletTxStatus.PENDING),
            WalletTransaction(txId = "3", isCredit = true, amountFormatted = "75.00", kind = WalletTxKind.ADD_MONEY, status = WalletTxStatus.REJECTED),
            WalletTransaction(txId = "4", isCredit = false, amountFormatted = "25.00", kind = WalletTxKind.WITHDRAW_UPI, status = WalletTxStatus.FAILED)
        )

        assertEquals(4, InrWalletViewModel.filterTransactions(txs, WalletTxFilter.ALL).size)
        assertEquals(listOf("1", "3"), InrWalletViewModel.filterTransactions(txs, WalletTxFilter.CREDIT).map { it.txId })
        assertEquals(listOf("2", "4"), InrWalletViewModel.filterTransactions(txs, WalletTxFilter.DEBIT).map { it.txId })
        assertEquals(listOf("2"), InrWalletViewModel.filterTransactions(txs, WalletTxFilter.PENDING).map { it.txId })
        assertEquals(listOf("1"), InrWalletViewModel.filterTransactions(txs, WalletTxFilter.APPROVED).map { it.txId })
        assertEquals(listOf("3", "4"), InrWalletViewModel.filterTransactions(txs, WalletTxFilter.REJECTED_FAILED).map { it.txId })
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
        assertEquals("सभी", hi.filterAll)
        assertEquals("All", en.filterAll)
    }

    @Test
    fun `nested div tx cards with html rupee entity and pending status are fully parsed`() {
        val html = """
            <div class="live-wallet">Live Wallet &#8377;3,250.00</div>
            <div class="bank-records-section">
              <h4>sanatanam_bank_records</h4>
              <div class="tx-item">
                <div class="left">
                  <div class="title">आपके द्वारा जोड़ी गई राशि</div>
                  <div class="date">06 Dec 2026, 07:15 PM</div>
                </div>
                <div class="right">
                  <div class="amt">+&#8377;750.00</div>
                  <div class="status badge">प्रतीक्षाधीन</div>
                  <a href="/portal/tx/UTR998877">रसीद देखें</a>
                </div>
              </div>
            </div>
        """.trimIndent()

        val parsed = InrWalletRepository.parseWalletResponseStatic(html, 0.0)
        assertEquals("3250.00", parsed.balanceFormatted)
        assertEquals(1, parsed.transactions.size)
        val tx = parsed.transactions[0]
        assertEquals("UTR998877", tx.txId)
        assertTrue(tx.isCredit)
        assertEquals("750.00", tx.amountFormatted)
        assertEquals(WalletTxStatus.PENDING, tx.status)
    }

    @Test
    fun `form and csrf extraction handles attribute order independence and error success checks`() {
        val html = """
            <form action="/portal/inr-wallet.php" method="post">
              <input value="tok_abc_123" name="csrf_token" type="hidden" />
              <input type="number" name="amount" />
              <input type="text" name="banking_name" />
              <input type="text" name="transaction_id" />
              <input type="checkbox" name="agree_add" />
              <button type="submit" name="submit_add" value="1">Submit</button>
            </form>
        """.trimIndent()

        val csrf = InrWalletRepository.extractCsrfToken(html)
        assertEquals("csrf_token" to "tok_abc_123", csrf)

        val forms = InrWalletRepository.extractFormsFromHtml(html, PortalUrls.INR_WALLET)
        assertEquals(1, forms.size)
        assertEquals("https://shrisanatanam.com/portal/inr-wallet.php", forms[0].actionUrl)
        assertEquals("tok_abc_123", forms[0].hiddenInputs["csrf_token"])

        val errHtml = """<div class="alert alert-danger">Duplicate UTR already submitted.</div>"""
        assertEquals("Duplicate UTR already submitted.", InrWalletRepository.extractHtmlError(errHtml))

        val okHtml = """<div class="alert alert-success">Request submitted successfully.</div>"""
        assertEquals("Request submitted successfully.", InrWalletRepository.extractHtmlSuccess(okHtml))
    }
}
