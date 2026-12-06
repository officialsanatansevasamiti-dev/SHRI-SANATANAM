package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

data class WalletSubmitResult(
    val ok: Boolean,
    val message: String,
    val updatedWallet: InrWalletData? = null
)

class InrWalletRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)

    @Volatile
    private var lastCsrfPair: Pair<String, String>? = null

    fun getCachedWallet(): InrWalletData? = SanatanamNetworkClient.loadCachedWallet(context)

    suspend fun fetchWallet(fallbackBalance: String = "0.00"): Result<InrWalletData> =
        withContext(Dispatchers.IO) {
            val cached = SanatanamNetworkClient.loadCachedWallet(context)
            val fallbackNum = cached?.balanceAmount ?: parseAmount(fallbackBalance)
            val fallbackData = cached ?: InrWalletData(
                balanceAmount = fallbackNum,
                balanceFormatted = formatMoney(fallbackNum),
                isLive = true,
                transactions = emptyList()
            )

            val request = Request.Builder()
                .url(PortalUrls.INR_WALLET)
                .get()
                .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
                .build()

            runCatching {
                client.newCall(request).execute().use { response ->
                    if (response.request.url.encodedPath.contains("login.php", ignoreCase = true)) {
                        return@use fallbackData
                    }
                    val rawBody = response.body?.string().orEmpty().trim()
                    extractCsrfToken(rawBody)?.let { lastCsrfPair = it }
                    val parsed = parseWalletResponse(rawBody, fallbackNum)
                    SanatanamNetworkClient.saveCachedWallet(context, parsed)
                    parsed
                }
            }.recoverCatching {
                fallbackData
            }
        }

    suspend fun submitAddMoney(
        amount: Double,
        bankingName: String,
        transactionId: String,
        agreed: Boolean,
        isHindi: Boolean
    ): WalletSubmitResult = withContext(Dispatchers.IO) {
        if (!agreed) {
            return@withContext WalletSubmitResult(
                ok = false,
                message = if (isHindi) {
                    "कृपया आगे बढ़ने से पहले सहमति चेकबॉक्स चुनें।"
                } else {
                    "Please accept the agreement checkbox before submitting."
                }
            )
        }

        val formattedAmt = formatMoney(amount)
        val formBuilder = FormBody.Builder()
            .add("action", "add_money")
            .add("add_money", "1")
            .add("submit_add", "1")
            .add("amount", formattedAmt)
            .add("banking_name", bankingName.trim())
            .add("transaction_id", transactionId.trim())
            .add("agree_add", "1")
        lastCsrfPair?.let { (name, value) -> formBuilder.add(name, value) }

        val request = Request.Builder()
            .url(PortalUrls.INR_WALLET)
            .post(formBuilder.build())
            .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
            .header("Referer", PortalUrls.INR_WALLET)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.request.url.encodedPath.contains("login.php", ignoreCase = true)) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = if (isHindi) {
                            "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                        } else {
                            "Your session has expired. Please login again."
                        }
                    )
                }

                val rawBody = response.body?.string().orEmpty().trim()
                val json = parseJsonSafe(rawBody)
                if (json != null) {
                    val ok = json.optBoolean("ok", false) ||
                        json.optBoolean("success", false) ||
                        json.optString("status").equals("ok", ignoreCase = true) ||
                        json.optString("status").equals("success", ignoreCase = true)
                    val serverMsg = firstNonEmpty(
                        json.optString("message"),
                        json.optString("msg"),
                        json.optString("error")
                    )
                    val updated = if (ok) parseWalletResponse(rawBody, 0.0) else null
                    if (updated != null) syncCachedBalance(updated.balanceFormatted)
                    val finalMsg = if (ok) {
                        addSuccessMessage(formattedAmt, isHindi)
                    } else {
                        serverMsg.ifBlank {
                            if (isHindi) "अनुरोध भेजने में समस्या आई।" else "Failed to submit add-money request."
                        }
                    }
                    return@use WalletSubmitResult(ok = ok, message = finalMsg, updatedWallet = updated)
                }

                val htmlError = extractHtmlError(rawBody)
                if (!response.isSuccessful || htmlError.isNotBlank()) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = htmlError.ifBlank {
                            if (isHindi) "सर्वर त्रुटि (${response.code})। कृपया पुनः प्रयास करें।"
                            else "Server error (${response.code}). Please try again."
                        }
                    )
                }

                val updated = parseWalletResponse(rawBody, 0.0)
                syncCachedBalance(updated.balanceFormatted)
                WalletSubmitResult(
                    ok = true,
                    message = addSuccessMessage(formattedAmt, isHindi),
                    updatedWallet = updated
                )
            }
        }.getOrElse { ex ->
            WalletSubmitResult(
                ok = false,
                message = ex.localizedMessage ?: if (isHindi) {
                    "नेटवर्क त्रुटि। कृपया इंटरनेट कनेक्शन जांचें।"
                } else {
                    "Network error. Please check your internet connection."
                }
            )
        }
    }

    suspend fun submitWithdrawMoney(
        amount: Double,
        bankingName: String,
        mobileOrUpi: String,
        agreed: Boolean,
        isHindi: Boolean
    ): WalletSubmitResult = withContext(Dispatchers.IO) {
        if (!agreed) {
            return@withContext WalletSubmitResult(
                ok = false,
                message = if (isHindi) {
                    "कृपया निकासी के लिए सहमति चेकबॉक्स चुनें।"
                } else {
                    "Please accept the withdrawal agreement checkbox."
                }
            )
        }

        val formattedAmt = formatMoney(amount)
        val formBuilder = FormBody.Builder()
            .add("action", "withdraw")
            .add("withdraw_money", "1")
            .add("submit_withdraw", "1")
            .add("wd_amount", formattedAmt)
            .add("wd_banking_name", bankingName.trim())
            .add("wd_mobile_or_upi", mobileOrUpi.trim())
            .add("agree_wd", "1")
        lastCsrfPair?.let { (name, value) -> formBuilder.add(name, value) }

        val request = Request.Builder()
            .url(PortalUrls.INR_WALLET)
            .post(formBuilder.build())
            .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
            .header("Referer", PortalUrls.INR_WALLET)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (response.request.url.encodedPath.contains("login.php", ignoreCase = true)) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = if (isHindi) {
                            "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
                        } else {
                            "Your session has expired. Please login again."
                        }
                    )
                }

                val rawBody = response.body?.string().orEmpty().trim()
                val json = parseJsonSafe(rawBody)
                if (json != null) {
                    val ok = json.optBoolean("ok", false) ||
                        json.optBoolean("success", false) ||
                        json.optString("status").equals("ok", ignoreCase = true) ||
                        json.optString("status").equals("success", ignoreCase = true)
                    val serverMsg = firstNonEmpty(
                        json.optString("message"),
                        json.optString("msg"),
                        json.optString("error")
                    )
                    val updated = if (ok) parseWalletResponse(rawBody, 0.0) else null
                    if (updated != null) syncCachedBalance(updated.balanceFormatted)
                    val finalMsg = if (ok) {
                        withdrawSuccessMessage(formattedAmt, isHindi)
                    } else {
                        serverMsg.ifBlank {
                            if (isHindi) "निकासी अनुरोध भेजने में समस्या आई।" else "Failed to submit withdrawal request."
                        }
                    }
                    return@use WalletSubmitResult(ok = ok, message = finalMsg, updatedWallet = updated)
                }

                val htmlError = extractHtmlError(rawBody)
                if (!response.isSuccessful || htmlError.isNotBlank()) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = htmlError.ifBlank {
                            if (isHindi) "सर्वर त्रुटि (${response.code})। कृपया पुनः प्रयास करें।"
                            else "Server error (${response.code}). Please try again."
                        }
                    )
                }

                val updated = parseWalletResponse(rawBody, 0.0)
                syncCachedBalance(updated.balanceFormatted)
                WalletSubmitResult(
                    ok = true,
                    message = withdrawSuccessMessage(formattedAmt, isHindi),
                    updatedWallet = updated
                )
            }
        }.getOrElse { ex ->
            WalletSubmitResult(
                ok = false,
                message = ex.localizedMessage ?: if (isHindi) {
                    "नेटवर्क त्रुटि। कृपया इंटरनेट कनेक्शन जांचें।"
                } else {
                    "Network error. Please check your internet connection."
                }
            )
        }
    }

    internal fun parseWalletResponse(rawBody: String, fallbackBalance: Double): InrWalletData {
        return parseWalletResponseStatic(rawBody, fallbackBalance)
    }

    private fun extractHtmlError(html: String): String {
        val errMatch = Regex(
            """<div[^>]*class=["'][^"']*(?:alert-danger|error-msg|text-danger|toast-error)[^"']*["'][^>]*>([\s\S]*?)</div>""",
            RegexOption.IGNORE_CASE
        ).find(html)
        return stripTags(errMatch?.groupValues?.getOrNull(1).orEmpty()).take(240)
    }

    private fun syncCachedBalance(formattedBalance: String) {
        val currentWallet = SanatanamNetworkClient.loadCachedWallet(context)
        if (currentWallet != null) {
            SanatanamNetworkClient.saveCachedWallet(
                context,
                currentWallet.copy(
                    balanceAmount = parseAmount(formattedBalance),
                    balanceFormatted = formattedBalance
                )
            )
        } else {
            SanatanamNetworkClient.cachedProfile = SanatanamNetworkClient.cachedProfile?.copy(
                inrWallet = formattedBalance
            )
        }
    }

    private fun extractCsrfToken(html: String): Pair<String, String>? {
        val regex = Regex(
            """<input[^>]*type=["']hidden["'][^>]*name=["'](csrf_token|_token|csrf)["'][^>]*value=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val match = regex.find(html) ?: return null
        val name = match.groupValues.getOrNull(1).orEmpty()
        val value = match.groupValues.getOrNull(2).orEmpty()
        return if (name.isNotBlank() && value.isNotBlank()) name to value else null
    }

    private fun addSuccessMessage(amt: String, isHindi: Boolean): String {
        return if (isHindi) {
            "आपका राशि जोड़ने का अनुरोध (₹$amt) प्रतीक्षाधीन सूची में भेज दिया गया है। स्वीकृति के पश्चात राशि वॉलेट में जुड़ जाएगी।"
        } else {
            "Your add-money request (₹$amt) has been submitted as pending and will be credited upon approval."
        }
    }

    private fun withdrawSuccessMessage(amt: String, isHindi: Boolean): String {
        return if (isHindi) {
            "आपका राशि निकासी अनुरोध (₹$amt) प्रतीक्षाधीन सूची में भेज दिया गया है। स्वीकृति के पश्चात राशि वॉलेट से घटा दी जाएगी।"
        } else {
            "Your withdrawal request (₹$amt) has been submitted as pending and will be deducted upon approval."
        }
    }

    companion object {
        fun parseAmount(raw: String): Double {
            val cleaned = raw.replace(",", "")
                .replace("₹", "")
                .trim()
            return cleaned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }

        fun formatMoney(amount: Double): String {
            return String.format(Locale.US, "%.2f", amount.coerceAtLeast(0.0))
        }

        fun parseWalletResponseStatic(rawBody: String, fallbackBalance: Double): InrWalletData {
            val json = parseJsonSafe(rawBody)
            if (json != null) {
                return parseWalletJson(json, fallbackBalance)
            }
            return parseWalletHtml(rawBody, fallbackBalance)
        }

        private fun parseWalletJson(root: JSONObject, fallbackBalance: Double): InrWalletData {
            val obj = root.optJSONObject("data") ?: root.optJSONObject("wallet") ?: root
            val rawBal = firstNonEmpty(
                obj.optString("balance"),
                obj.optString("inr_balance"),
                obj.optString("inr_wallet"),
                obj.optString("inrWallet"),
                obj.optString("wallet_balance")
            )
            val balAmount = if (rawBal.isNotEmpty()) parseAmount(rawBal) else fallbackBalance

            val txArray = obj.optJSONArray("transactions")
                ?: obj.optJSONArray("history")
                ?: obj.optJSONArray("tx_list")
                ?: root.optJSONArray("transactions")
                ?: JSONArray()

            val txList = buildList {
                for (i in 0 until txArray.length()) {
                    val item = txArray.optJSONObject(i) ?: continue
                    val txId = firstNonEmpty(
                        item.optString("tx_id"),
                        item.optString("txId"),
                        item.optString("transaction_id"),
                        item.optString("id")
                    )
                    val typeStr = firstNonEmpty(
                        item.optString("type"),
                        item.optString("tx_type"),
                        item.optString("direction"),
                        item.optString("action")
                    ).lowercase()
                    val titleStr = firstNonEmpty(
                        item.optString("title"),
                        item.optString("label"),
                        item.optString("description"),
                        item.optString("remarks")
                    )
                    val isCredit = when {
                        item.has("is_credit") -> item.optBoolean("is_credit", true)
                        typeStr.contains("withdraw") || typeStr.contains("debit") || typeStr.contains("out") -> false
                        titleStr.contains("निकाली") || titleStr.contains("withdraw", ignoreCase = true) -> false
                        else -> true
                    }
                    val kind = when {
                        !isCredit || typeStr.contains("withdraw") -> WalletTxKind.WITHDRAW_UPI
                        typeStr.contains("add") || typeStr.contains("deposit") || isCredit -> WalletTxKind.ADD_MONEY
                        else -> WalletTxKind.OTHER
                    }
                    val amtNum = parseAmount(
                        firstNonEmpty(item.optString("amount"), item.optString("amt"), "0")
                    )
                    val status = WalletTxStatus.fromRaw(
                        firstNonEmpty(item.optString("status"), item.optString("state"), "pending")
                    )
                    val time = firstNonEmpty(
                        item.optString("created_at"),
                        item.optString("timestamp"),
                        item.optString("date"),
                        item.optString("time")
                    )
                    val receipt = firstNonEmpty(
                        item.optString("receipt_url"),
                        item.optString("receiptUrl"),
                        PortalUrls.txReceiptUrl(txId)
                    )
                    add(
                        WalletTransaction(
                            txId = txId,
                            isCredit = isCredit,
                            amountFormatted = formatMoney(amtNum),
                            kind = kind,
                            customLabel = titleStr,
                            timestamp = time,
                            status = status,
                            receiptUrl = receipt
                        )
                    )
                }
            }

            return InrWalletData(
                balanceAmount = balAmount,
                balanceFormatted = formatMoney(balAmount),
                isLive = true,
                transactions = txList
            )
        }

        private fun parseWalletHtml(html: String, fallbackBalance: Double): InrWalletData {
            val embeddedTxMatch = Regex(
                """(?:transactions|txList|walletHistory)\s*[:=]\s*(\[[\s\S]*?])""",
                RegexOption.IGNORE_CASE
            ).find(html)

            val jsBalanceMatch = Regex(
                """["']?(?:wallet_balance|inr_balance|inrWallet|balance)["']?\s*[:=]\s*["']?([0-9,]+(?:\.[0-9]{1,2})?)["']?""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val currencyBalanceMatch = Regex(
                """(?:लाइव\s*वॉलेट|Live\s*Wallet|INR\s*Wallet)[\s\S]{0,420}?₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val anyRupeeMatch = Regex("""₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(html)

            val balString = firstNonEmpty(
                currencyBalanceMatch?.groupValues?.getOrNull(1).orEmpty(),
                jsBalanceMatch?.groupValues?.getOrNull(1).orEmpty(),
                anyRupeeMatch?.groupValues?.getOrNull(1).orEmpty()
            )
            val balAmount = if (balString.isNotEmpty()) parseAmount(balString) else fallbackBalance

            val parsedFromJsArray = embeddedTxMatch?.groupValues?.getOrNull(1)?.let { arrStr ->
                runCatching {
                    val arr = JSONArray(arrStr)
                    parseWalletJson(JSONObject().put("transactions", arr), balAmount).transactions
                }.getOrNull()
            }

            val transactions = if (!parsedFromJsArray.isNullOrEmpty()) {
                parsedFromJsArray
            } else {
                extractTransactionsFromHtml(html)
            }

            return InrWalletData(
                balanceAmount = balAmount,
                balanceFormatted = formatMoney(balAmount),
                isLive = true,
                transactions = transactions
            )
        }

        private fun extractTransactionsFromHtml(html: String): List<WalletTransaction> {
            val orderedResults = mutableListOf<Pair<Int, WalletTransaction>>()
            val seenIds = mutableSetOf<String>()
            val seenFingerprints = mutableSetOf<String>()

            // Scope after any transaction-history heading if present so hero card balance is never matched
            val historyStartMatch = Regex(
                """(?:लेन-देन\s*विवरण|Transaction\s*History|tx-list|txList|wallet-history|<table\b)""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val searchBaseOffset = historyStartMatch?.range?.first ?: 0
            val scopedHtml = html.substring(searchBaseOffset)

            fun addParsedBlock(offset: Int, block: String, explicitTxId: String = "") {
                val plainText = stripTags(block)
                if (!plainText.contains("₹")) return

                val txIdFromBlock = explicitTxId.ifBlank {
                    Regex("""(?:/portal/tx/|/tx/|[?&]tx(?:_id)?=)([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                }.trim()

                val signedAmtMatch = Regex("""([+-])\s*₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(plainText)
                val unsignedAmtMatch = Regex("""₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(plainText)
                val amtStr = signedAmtMatch?.groupValues?.getOrNull(2)
                    ?: unsignedAmtMatch?.groupValues?.getOrNull(1)
                    ?: return
                val amtNum = parseAmount(amtStr)
                if (amtNum <= 0.0) return

                val isDebit = when (signedAmtMatch?.groupValues?.getOrNull(1)) {
                    "-" -> true
                    "+" -> false
                    else -> plainText.contains("निकाली", ignoreCase = true) ||
                        plainText.contains("निकासी", ignoreCase = true) ||
                        plainText.contains("withdrawn", ignoreCase = true) ||
                        plainText.contains("withdraw", ignoreCase = true) ||
                        plainText.contains("debit", ignoreCase = true)
                }

                val status = when {
                    plainText.contains("स्वीकृत") || plainText.contains("Approved", ignoreCase = true) ||
                        plainText.contains("Completed", ignoreCase = true) || plainText.contains("Success", ignoreCase = true) -> WalletTxStatus.APPROVED
                    plainText.contains("अस्वीकृत") || plainText.contains("Rejected", ignoreCase = true) ||
                        plainText.contains("Declined", ignoreCase = true) -> WalletTxStatus.REJECTED
                    plainText.contains("असफल") || plainText.contains("Failed", ignoreCase = true) -> WalletTxStatus.FAILED
                    else -> WalletTxStatus.PENDING
                }

                val dateMatch = Regex(
                    """(\d{1,2}\s+[A-Za-z]{3,9}\s+\d{2,4}(?:,?\s*\d{1,2}:\d{2}(?:\s*[AP]M)?)?|\d{4}-\d{2}-\d{2}(?:\s+\d{2}:\d{2}(?::\d{2})?)?|\d{2}/\d{2}/\d{4}(?:\s+\d{1,2}:\d{2})?)""",
                    RegexOption.IGNORE_CASE
                ).find(plainText)
                val timestamp = dateMatch?.value.orEmpty()

                val formattedAmt = formatMoney(amtNum)
                if (txIdFromBlock.isNotBlank()) {
                    if (!seenIds.add(txIdFromBlock)) return
                }
                val fingerprint = "${txIdFromBlock}|$isDebit|$formattedAmt|$timestamp|${status.name}"
                if (!seenFingerprints.add(fingerprint)) return

                val kind = if (isDebit) WalletTxKind.WITHDRAW_UPI else WalletTxKind.ADD_MONEY
                orderedResults.add(
                    offset to WalletTransaction(
                        txId = txIdFromBlock,
                        isCredit = !isDebit,
                        amountFormatted = formattedAmt,
                        kind = kind,
                        timestamp = timestamp,
                        status = status,
                        receiptUrl = if (txIdFromBlock.isNotBlank()) PortalUrls.txReceiptUrl(txIdFromBlock) else PortalUrls.INR_WALLET
                    )
                )
            }

            // 1) Parse bounded windows around /portal/tx/<id> or ?tx=<id> links
            val anchorMatches = Regex(
                """(?:/portal/tx/|[?&]tx(?:_id)?=)([A-Za-z0-9_-]+)""",
                RegexOption.IGNORE_CASE
            ).findAll(scopedHtml).toList()

            for (i in anchorMatches.indices) {
                val match = anchorMatches[i]
                val txId = match.groupValues[1].trim()
                if (txId.isBlank()) continue

                val prevEnd = if (i == 0) 0 else anchorMatches[i - 1].range.last + 1
                val nextStart = if (i + 1 < anchorMatches.size) anchorMatches[i + 1].range.first else scopedHtml.length
                val winStart = (match.range.first - 520).coerceAtLeast(prevEnd)
                val winEnd = (match.range.last + 220).coerceAtMost(nextStart)

                val beforeRel = (match.range.first - winStart).coerceAtLeast(0)
                val rawBefore = scopedHtml.substring(winStart, winStart + beforeRel)
                val trOpenRel = rawBefore.lastIndexOf("<tr", ignoreCase = true).takeIf { it >= 0 } ?: 0

                val afterStart = match.range.last + 1
                val rawAfter = scopedHtml.substring(afterStart, winEnd)
                val trCloseRel = rawAfter.indexOf("</tr>", ignoreCase = true)
                val boundedEnd = if (trCloseRel >= 0) afterStart + trCloseRel + 5 else winEnd

                addParsedBlock(
                    offset = winStart + trOpenRel,
                    block = scopedHtml.substring(winStart + trOpenRel, boundedEnd),
                    explicitTxId = txId
                )
            }

            // 2) Also parse any <tr> table rows that have ₹ & status even without a receipt link
            val trRegex = Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
            for (trMatch in trRegex.findAll(scopedHtml)) {
                val rowHtml = trMatch.value
                if (rowHtml.contains("<th", ignoreCase = true)) continue
                addParsedBlock(offset = trMatch.range.first, block = rowHtml)
            }

            // 3) Also parse explicit tx/history card items that may lack receipt anchors
            val cardRegex = Regex(
                """<(?:div|li)\b[^>]*class=["'][^"']*(?:tx-row|tx-item|transaction-item|history-item|wallet-tx)[^"']*["'][^>]*>([\s\S]*?)</(?:div|li)>""",
                RegexOption.IGNORE_CASE
            )
            for (cardMatch in cardRegex.findAll(scopedHtml)) {
                addParsedBlock(offset = cardMatch.range.first, block = cardMatch.value)
            }

            return orderedResults
                .sortedBy { it.first }
                .map { it.second }
        }

        private fun parseJsonSafe(raw: String): JSONObject? {
            if (raw.isEmpty() || !raw.trimStart().startsWith("{")) return null
            return runCatching { JSONObject(raw) }.getOrNull()
        }

        private fun stripTags(input: String): String {
            return input
                .replace(Regex("<[^>]+>"), " ")
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&nbsp;", " ")
                .replace(Regex("\\s+"), " ")
                .trim()
        }

        private fun firstNonEmpty(vararg values: String): String {
            for (v in values) {
                val trimmed = v.trim()
                if (trimmed.isNotEmpty() && !trimmed.equals("null", ignoreCase = true)) return trimmed
            }
            return ""
        }
    }
}
