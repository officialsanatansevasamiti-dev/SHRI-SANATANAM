package com.example.data

import android.content.Context
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import kotlin.math.abs

data class WalletSubmitResult(
    val ok: Boolean,
    val message: String,
    val updatedWallet: InrWalletData? = null
)

internal data class ParsedHtmlForm(
    val actionUrl: String,
    val hiddenInputs: LinkedHashMap<String, String>,
    val inputNames: Set<String>,
    val submitButtons: List<Pair<String, String>>,
    val rawHtml: String
)

class InrWalletRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)

    @Volatile
    private var lastCsrfPair: Pair<String, String>? = null

    @Volatile
    private var lastWalletHtml: String = ""

    @Volatile
    private var lastLoadedEpoch: Long = SanatanamNetworkClient.activeSessionEpoch.get()

    private fun resetFormCacheIfEpochChanged() {
        val current = SanatanamNetworkClient.activeSessionEpoch.get()
        if (current != lastLoadedEpoch) {
            lastLoadedEpoch = current
            lastCsrfPair = null
            lastWalletHtml = ""
        }
    }

    private fun isSessionValid(expectedEpoch: Long, expectedAccountKey: String): Boolean {
        if (SanatanamNetworkClient.activeSessionEpoch.get() != expectedEpoch) return false
        val currentKey = AccountVault.getActiveAccountKey(context)
        return expectedAccountKey.isBlank() || currentKey.isBlank() ||
            currentKey.equals(expectedAccountKey, ignoreCase = true)
    }

    fun getCachedWallet(): InrWalletData? = SanatanamNetworkClient.loadCachedWallet(context)

    suspend fun fetchWallet(
        fallbackBalance: String = "0.00",
        expectedEpoch: Long = SanatanamNetworkClient.activeSessionEpoch.get(),
        expectedAccountKey: String = AccountVault.getActiveAccountKey(context)
    ): Result<InrWalletData> =
        withContext(Dispatchers.IO) {
            resetFormCacheIfEpochChanged()
            if (!isSessionValid(expectedEpoch, expectedAccountKey)) {
                return@withContext Result.failure(CancellationException("ACCOUNT_SWITCHED"))
            }
            val cached = SanatanamNetworkClient.loadCachedWallet(context)
            val fallbackNum = cached?.balanceAmount ?: parseAmount(fallbackBalance)
            val fallbackData = cached ?: InrWalletData(
                balanceAmount = fallbackNum,
                balanceFormatted = formatMoney(fallbackNum),
                isLive = true,
                transactions = emptyList()
            )

            val liveResult = fetchLiveWalletFromServer(
                fallbackNum = fallbackNum,
                allowReauth = true,
                expectedEpoch = expectedEpoch,
                expectedAccountKey = expectedAccountKey
            )
            val ex = liveResult.exceptionOrNull()
            if (ex is CancellationException || !isSessionValid(expectedEpoch, expectedAccountKey)) {
                Result.failure(CancellationException("ACCOUNT_SWITCHED"))
            } else {
                liveResult.recoverCatching { fallbackData }
            }
        }

    private fun fetchLiveWalletFromServer(
        fallbackNum: Double,
        allowReauth: Boolean = true,
        expectedEpoch: Long = SanatanamNetworkClient.activeSessionEpoch.get(),
        expectedAccountKey: String = AccountVault.getActiveAccountKey(context)
    ): Result<InrWalletData> {
        resetFormCacheIfEpochChanged()
        if (!isSessionValid(expectedEpoch, expectedAccountKey)) {
            return Result.failure(CancellationException("ACCOUNT_SWITCHED"))
        }
        val request = Request.Builder()
            .url(PortalUrls.INR_WALLET)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
            .build()

        return runCatching {
            client.newCall(request).execute().use { response ->
                if (!isSessionValid(expectedEpoch, expectedAccountKey)) {
                    throw CancellationException("ACCOUNT_SWITCHED")
                }
                if (response.request.url.encodedPath.contains("login.php", ignoreCase = true)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        if (!isSessionValid(expectedEpoch, expectedAccountKey)) {
                            throw CancellationException("ACCOUNT_SWITCHED")
                        }
                        return@runCatching fetchLiveWalletFromServer(
                            fallbackNum = fallbackNum,
                            allowReauth = false,
                            expectedEpoch = expectedEpoch,
                            expectedAccountKey = expectedAccountKey
                        ).getOrThrow()
                    }
                    throw IllegalStateException("SESSION_EXPIRED")
                }
                val rawBody = response.body?.string().orEmpty().trim()
                if (!isSessionValid(expectedEpoch, expectedAccountKey)) {
                    throw CancellationException("ACCOUNT_SWITCHED")
                }
                if (rawBody.isNotBlank() && !rawBody.trimStart().startsWith("{")) {
                    lastWalletHtml = rawBody
                }
                extractCsrfToken(rawBody)?.let { lastCsrfPair = it }
                val parsed = parseWalletResponse(rawBody, fallbackNum)
                persistSyncedWallet(parsed, expectedEpoch, expectedAccountKey)
                parsed
            }
        }
    }

    private fun ensureLiveHtmlLoaded(): Boolean {
        if (lastWalletHtml.isNotBlank()) return true
        return fetchLiveWalletFromServer(
            SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0
        ).isSuccess
    }

    suspend fun submitAddMoney(
        amount: Double,
        bankingName: String,
        transactionId: String,
        agreed: Boolean,
        isHindi: Boolean,
        previousTransactions: List<WalletTransaction> = emptyList()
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

        val sessionPreOk = if (lastWalletHtml.isBlank()) {
            val preResult = fetchLiveWalletFromServer(
                SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0
            )
            if (preResult.exceptionOrNull()?.message == "SESSION_EXPIRED") {
                return@withContext WalletSubmitResult(
                    ok = false,
                    message = sessionExpiredMessage(isHindi)
                )
            }
            true
        } else {
            ensureLiveHtmlLoaded()
        }
        if (!sessionPreOk && lastWalletHtml.isBlank()) {
            // Proceed anyway with standard field names if offline cache skipped pre-fetch; network call below will handle errors.
        }

        val formattedAmt = formatMoney(amount)
        val cleanName = bankingName.trim()
        val cleanTxId = transactionId.trim()
        val forms = extractFormsFromHtml(lastWalletHtml, PortalUrls.INR_WALLET)
        val matchedForm = forms.firstOrNull { f ->
            val low = f.rawHtml.lowercase()
            low.contains("transaction_id") ||
                low.contains("utr") ||
                low.contains("add_money") ||
                low.contains("submit_add") ||
                low.contains("upi.png") ||
                (low.contains("amount") && !low.contains("withdraw") && !low.contains("wd_"))
        }

        val postUrl = matchedForm?.actionUrl?.ifBlank { PortalUrls.INR_WALLET } ?: PortalUrls.INR_WALLET
        val formBody = buildAddMoneyFormBody(
            matchedForm = matchedForm,
            lastCsrf = lastCsrfPair,
            formattedAmt = formattedAmt,
            bankingName = cleanName,
            transactionId = cleanTxId
        )

        val request = Request.Builder()
            .url(postUrl)
            .post(formBody)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
            .header("Origin", PortalUrls.BASE_URL)
            .header("Referer", PortalUrls.INR_WALLET)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url
                if (finalUrl.encodedPath.contains("login.php", ignoreCase = true)) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = sessionExpiredMessage(isHindi)
                    )
                }

                val rawBody = response.body?.string().orEmpty().trim()
                if (rawBody.isNotBlank() && !rawBody.trimStart().startsWith("{")) {
                    lastWalletHtml = rawBody
                    extractCsrfToken(rawBody)?.let { lastCsrfPair = it }
                }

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
                    if (!ok) {
                        return@use WalletSubmitResult(
                            ok = false,
                            message = serverMsg.ifBlank {
                                if (isHindi) "सर्वर ने अनुरोध अस्वीकार कर दिया।" else "Server rejected the add-money request."
                            }
                        )
                    }
                    val fallbackBal = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0
                    val liveRefreshed = fetchLiveWalletFromServer(fallbackBal).getOrNull()
                        ?: parseWalletResponse(rawBody, fallbackBal).also { persistSyncedWallet(it) }
                    return@use WalletSubmitResult(
                        ok = true,
                        message = serverMsg.ifBlank { addSuccessMessage(formattedAmt, isHindi) },
                        updatedWallet = liveRefreshed
                    )
                }

                val htmlError = extractHtmlError(rawBody, finalUrl.toString())
                if (!response.isSuccessful || htmlError.isNotBlank()) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = htmlError.ifBlank {
                            if (isHindi) "सर्वर त्रुटि (${response.code})। कृपया पुनः प्रयास करें।"
                            else "Server error (${response.code}). Please try again."
                        }
                    )
                }

                val explicitSuccessMsg = extractHtmlSuccess(rawBody, finalUrl.toString())
                val fallbackBal = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0

                // Always re-fetch fresh from server after POST so sanatanam_bank_records are guaranteed live
                val verifiedWallet = fetchLiveWalletFromServer(fallbackBal).getOrNull()
                    ?: parseWalletResponse(rawBody, fallbackBal).also { persistSyncedWallet(it) }

                val recordFoundOnServer = verifiedWallet.transactions.any { tx ->
                    tx.txId.equals(cleanTxId, ignoreCase = true)
                } || (verifiedWallet.transactions.size > previousTransactions.size &&
                    verifiedWallet.transactions.any { tx ->
                        tx.isCredit && abs(parseAmount(tx.amountFormatted) - amount) < 0.01
                    })

                if (explicitSuccessMsg.isNotBlank() || recordFoundOnServer) {
                    val displaySuccessMsg = explicitSuccessMsg
                        .takeUnless { it == "__OK__" }
                        .orEmpty()
                        .ifBlank { addSuccessMessage(formattedAmt, isHindi) }
                    WalletSubmitResult(
                        ok = true,
                        message = displaySuccessMsg,
                        updatedWallet = verifiedWallet
                    )
                } else {
                    WalletSubmitResult(
                        ok = false,
                        message = if (isHindi) {
                            "सर्वर ने रिकॉर्ड सेव होने की पुष्टि नहीं की। कृपया ट्रांजेक्शन आईडी और विवरण जाँचकर पुनः प्रयास करें।"
                        } else {
                            "Server did not confirm saving this transaction. Please verify your Transaction ID and try again."
                        },
                        updatedWallet = verifiedWallet
                    )
                }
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
        isHindi: Boolean,
        previousTransactions: List<WalletTransaction> = emptyList()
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

        if (lastWalletHtml.isBlank()) {
            val preResult = fetchLiveWalletFromServer(
                SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0
            )
            if (preResult.exceptionOrNull()?.message == "SESSION_EXPIRED") {
                return@withContext WalletSubmitResult(
                    ok = false,
                    message = sessionExpiredMessage(isHindi)
                )
            }
        }

        val formattedAmt = formatMoney(amount)
        val cleanName = bankingName.trim()
        val cleanMobileOrUpi = mobileOrUpi.trim()
        val forms = extractFormsFromHtml(lastWalletHtml, PortalUrls.INR_WALLET)
        val matchedForm = forms.firstOrNull { f ->
            val low = f.rawHtml.lowercase()
            low.contains("withdraw") ||
                low.contains("wd_amount") ||
                low.contains("wd_mobile") ||
                low.contains("निकासी") ||
                low.contains("payout")
        }

        val postUrl = matchedForm?.actionUrl?.ifBlank { PortalUrls.INR_WALLET } ?: PortalUrls.INR_WALLET
        val formBody = buildWithdrawFormBody(
            matchedForm = matchedForm,
            lastCsrf = lastCsrfPair,
            formattedAmt = formattedAmt,
            bankingName = cleanName,
            mobileOrUpi = cleanMobileOrUpi
        )

        val request = Request.Builder()
            .url(postUrl)
            .post(formBody)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "application/json, text/html;q=0.9,*/*;q=0.8")
            .header("Origin", PortalUrls.BASE_URL)
            .header("Referer", PortalUrls.INR_WALLET)
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val finalUrl = response.request.url
                if (finalUrl.encodedPath.contains("login.php", ignoreCase = true)) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = sessionExpiredMessage(isHindi)
                    )
                }

                val rawBody = response.body?.string().orEmpty().trim()
                if (rawBody.isNotBlank() && !rawBody.trimStart().startsWith("{")) {
                    lastWalletHtml = rawBody
                    extractCsrfToken(rawBody)?.let { lastCsrfPair = it }
                }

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
                    if (!ok) {
                        return@use WalletSubmitResult(
                            ok = false,
                            message = serverMsg.ifBlank {
                                if (isHindi) "निकासी अनुरोध सर्वर द्वारा अस्वीकार कर दिया गया।"
                                else "Withdrawal request was rejected by server."
                            }
                        )
                    }
                    val fallbackBal = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0
                    val liveRefreshed = fetchLiveWalletFromServer(fallbackBal).getOrNull()
                        ?: parseWalletResponse(rawBody, fallbackBal).also { persistSyncedWallet(it) }
                    return@use WalletSubmitResult(
                        ok = true,
                        message = serverMsg.ifBlank { withdrawSuccessMessage(formattedAmt, isHindi) },
                        updatedWallet = liveRefreshed
                    )
                }

                val htmlError = extractHtmlError(rawBody, finalUrl.toString())
                if (!response.isSuccessful || htmlError.isNotBlank()) {
                    return@use WalletSubmitResult(
                        ok = false,
                        message = htmlError.ifBlank {
                            if (isHindi) "सर्वर त्रुटि (${response.code})। कृपया पुनः प्रयास करें।"
                            else "Server error (${response.code}). Please try again."
                        }
                    )
                }

                val explicitSuccessMsg = extractHtmlSuccess(rawBody, finalUrl.toString())
                val fallbackBal = SanatanamNetworkClient.loadCachedWallet(context)?.balanceAmount ?: 0.0

                val verifiedWallet = fetchLiveWalletFromServer(fallbackBal).getOrNull()
                    ?: parseWalletResponse(rawBody, fallbackBal).also { persistSyncedWallet(it) }

                val recordFoundOnServer = verifiedWallet.transactions.size > previousTransactions.size &&
                    verifiedWallet.transactions.any { tx ->
                        !tx.isCredit && abs(parseAmount(tx.amountFormatted) - amount) < 0.01
                    }

                if (explicitSuccessMsg.isNotBlank() || recordFoundOnServer) {
                    val displaySuccessMsg = explicitSuccessMsg
                        .takeUnless { it == "__OK__" }
                        .orEmpty()
                        .ifBlank { withdrawSuccessMessage(formattedAmt, isHindi) }
                    WalletSubmitResult(
                        ok = true,
                        message = displaySuccessMsg,
                        updatedWallet = verifiedWallet
                    )
                } else {
                    WalletSubmitResult(
                        ok = false,
                        message = if (isHindi) {
                            "सर्वर ने निकासी अनुरोध सेव होने की पुष्टि नहीं की। कृपया विवरण जाँचकर पुनः प्रयास करें।"
                        } else {
                            "Server did not confirm saving the withdrawal request. Please check your details and try again."
                        },
                        updatedWallet = verifiedWallet
                    )
                }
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

    private fun persistSyncedWallet(
        wallet: InrWalletData,
        expectedEpoch: Long = SanatanamNetworkClient.activeSessionEpoch.get(),
        expectedAccountKey: String = AccountVault.getActiveAccountKey(context)
    ) {
        if (!isSessionValid(expectedEpoch, expectedAccountKey)) return
        SanatanamNetworkClient.saveCachedWallet(context, wallet)
        val cachedProfile = SanatanamNetworkClient.loadCachedProfile(context)
        if (cachedProfile != null && cachedProfile.inrWallet != wallet.balanceFormatted) {
            SanatanamNetworkClient.saveCachedProfile(
                context,
                cachedProfile.copy(inrWallet = wallet.balanceFormatted)
            )
        }
    }

    private fun sessionExpiredMessage(isHindi: Boolean): String {
        return if (isHindi) {
            "आपका सत्र समाप्त हो गया है। कृपया पुनः लॉगिन करें।"
        } else {
            "Your session has expired. Please login again."
        }
    }

    private fun addSuccessMessage(amt: String, isHindi: Boolean): String {
        return if (isHindi) {
            "आपका राशि जोड़ने का अनुरोध (₹$amt) प्रतीक्षाधीन सूची में सेव हो गया है। स्वीकृति के पश्चात राशि वॉलेट में जुड़ जाएगी।"
        } else {
            "Your add-money request (₹$amt) has been saved as pending and will be credited upon approval."
        }
    }

    private fun withdrawSuccessMessage(amt: String, isHindi: Boolean): String {
        return if (isHindi) {
            "आपका राशि निकासी अनुरोध (₹$amt) प्रतीक्षाधीन सूची में सेव हो गया है। स्वीकृति के पश्चात राशि वॉलेट से घटा दी जाएगी।"
        } else {
            "Your withdrawal request (₹$amt) has been saved as pending and will be deducted upon approval."
        }
    }

    companion object {
        fun parseAmount(raw: String): Double {
            val cleaned = raw.replace(",", "")
                .replace("₹", "")
                .replace("Rs.", "", ignoreCase = true)
                .replace("INR", "", ignoreCase = true)
                .trim()
            return cleaned.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
        }

        fun formatMoney(amount: Double): String {
            return String.format(Locale.US, "%.2f", amount.coerceAtLeast(0.0))
        }

        internal fun extractCsrfToken(html: String): Pair<String, String>? {
            val inputTags = Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(html)
            for (tagMatch in inputTags) {
                val tag = tagMatch.value
                val name = extractAttr(tag, "name") ?: continue
                if (name.equals("csrf_token", ignoreCase = true) ||
                    name.equals("_token", ignoreCase = true) ||
                    name.equals("csrf", ignoreCase = true) ||
                    name.equals("token", ignoreCase = true)
                ) {
                    val value = extractAttr(tag, "value").orEmpty()
                    if (value.isNotBlank()) return name to value
                }
            }
            return null
        }

        internal fun extractFormsFromHtml(html: String, baseUrl: String): List<ParsedHtmlForm> {
            if (html.isBlank()) return emptyList()
            val forms = mutableListOf<ParsedHtmlForm>()
            val baseHttpUrl = baseUrl.toHttpUrlOrNull()
            val formRegex = Regex("""<form\b([^>]*)>([\s\S]*?)</form>""", RegexOption.IGNORE_CASE)
            for (m in formRegex.findAll(html)) {
                val attrs = m.groupValues[1]
                val inner = m.groupValues[2]
                val actionRaw = extractAttr("<form $attrs>", "action").orEmpty()
                val resolvedAction = when {
                    actionRaw.isBlank() -> baseUrl
                    baseHttpUrl != null -> baseHttpUrl.resolve(actionRaw)?.toString() ?: baseUrl
                    else -> baseUrl
                }
                val hiddenInputs = linkedMapOf<String, String>()
                val inputNames = linkedSetOf<String>()
                val submitButtons = mutableListOf<Pair<String, String>>()

                for (inputMatch in Regex("""<input\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(inner)) {
                    val tag = inputMatch.value
                    val name = extractAttr(tag, "name").orEmpty()
                    if (name.isBlank()) continue
                    val type = extractAttr(tag, "type")?.lowercase().orEmpty()
                    val value = extractAttr(tag, "value").orEmpty()
                    when (type) {
                        "hidden" -> hiddenInputs[name] = value
                        "submit" -> submitButtons.add(name to value.ifBlank { "1" })
                        else -> inputNames.add(name)
                    }
                }
                for (btnMatch in Regex("""<button\b[^>]*>""", RegexOption.IGNORE_CASE).findAll(inner)) {
                    val tag = btnMatch.value
                    val name = extractAttr(tag, "name").orEmpty()
                    if (name.isBlank()) continue
                    val type = extractAttr(tag, "type")?.lowercase().orEmpty()
                    val value = extractAttr(tag, "value").orEmpty()
                    if (type.isBlank() || type == "submit") {
                        submitButtons.add(name to value.ifBlank { "1" })
                    }
                }

                forms.add(
                    ParsedHtmlForm(
                        actionUrl = resolvedAction,
                        hiddenInputs = hiddenInputs,
                        inputNames = inputNames,
                        submitButtons = submitButtons,
                        rawHtml = inner
                    )
                )
            }
            return forms
        }

        internal fun buildAddMoneyFormBody(
            matchedForm: ParsedHtmlForm?,
            lastCsrf: Pair<String, String>?,
            formattedAmt: String,
            bankingName: String,
            transactionId: String
        ): FormBody {
            val fields = linkedMapOf<String, String>()
            matchedForm?.hiddenInputs?.forEach { (k, v) -> fields[k] = v }
            lastCsrf?.let { (k, v) -> fields.putIfAbsent(k, v) }

            val inputNames = matchedForm?.inputNames.orEmpty()
            val amountField = inputNames.firstOrNull {
                it.contains("amount", ignoreCase = true) || it.contains("amt", ignoreCase = true)
            }
            val nameField = inputNames.firstOrNull {
                it.contains("bank", ignoreCase = true) || it.contains("name", ignoreCase = true)
            }
            val txField = inputNames.firstOrNull {
                it.contains("transaction", ignoreCase = true) ||
                    it.contains("utr", ignoreCase = true) ||
                    it.contains("tx_id", ignoreCase = true) ||
                    it.contains("ref", ignoreCase = true)
            }
            val agreeField = inputNames.firstOrNull {
                it.contains("agree", ignoreCase = true) || it.contains("terms", ignoreCase = true)
            }

            if (amountField != null) fields[amountField] = formattedAmt
            fields.putIfAbsent("amount", formattedAmt)

            if (nameField != null) fields[nameField] = bankingName
            fields.putIfAbsent("banking_name", bankingName)

            if (txField != null) fields[txField] = transactionId
            fields.putIfAbsent("transaction_id", transactionId)

            if (agreeField != null) fields[agreeField] = "1"
            fields.putIfAbsent("agree_add", "1")

            if (matchedForm != null && matchedForm.submitButtons.isNotEmpty()) {
                matchedForm.submitButtons.forEach { (k, v) -> fields[k] = v }
            }
            fields.putIfAbsent("action", "add_money")
            fields.putIfAbsent("add_money", "1")
            fields.putIfAbsent("submit_add", "1")

            return FormBody.Builder().apply {
                fields.forEach { (k, v) -> add(k, v) }
            }.build()
        }

        internal fun buildWithdrawFormBody(
            matchedForm: ParsedHtmlForm?,
            lastCsrf: Pair<String, String>?,
            formattedAmt: String,
            bankingName: String,
            mobileOrUpi: String
        ): FormBody {
            val fields = linkedMapOf<String, String>()
            matchedForm?.hiddenInputs?.forEach { (k, v) -> fields[k] = v }
            lastCsrf?.let { (k, v) -> fields.putIfAbsent(k, v) }

            val inputNames = matchedForm?.inputNames.orEmpty()
            val amountField = inputNames.firstOrNull {
                it.contains("amount", ignoreCase = true) || it.contains("amt", ignoreCase = true)
            }
            val nameField = inputNames.firstOrNull {
                it.contains("bank", ignoreCase = true) || it.contains("name", ignoreCase = true)
            }
            val upiField = inputNames.firstOrNull {
                it.contains("upi", ignoreCase = true) ||
                    it.contains("mobile", ignoreCase = true) ||
                    it.contains("phone", ignoreCase = true) ||
                    it.contains("account", ignoreCase = true)
            }
            val agreeField = inputNames.firstOrNull {
                it.contains("agree", ignoreCase = true) || it.contains("terms", ignoreCase = true)
            }

            if (amountField != null) fields[amountField] = formattedAmt
            fields.putIfAbsent("wd_amount", formattedAmt)
            fields.putIfAbsent("amount", formattedAmt)

            if (nameField != null) fields[nameField] = bankingName
            fields.putIfAbsent("wd_banking_name", bankingName)
            fields.putIfAbsent("banking_name", bankingName)

            if (upiField != null) fields[upiField] = mobileOrUpi
            fields.putIfAbsent("wd_mobile_or_upi", mobileOrUpi)

            if (agreeField != null) fields[agreeField] = "1"
            fields.putIfAbsent("agree_wd", "1")

            if (matchedForm != null && matchedForm.submitButtons.isNotEmpty()) {
                matchedForm.submitButtons.forEach { (k, v) -> fields[k] = v }
            }
            fields.putIfAbsent("action", "withdraw")
            fields.putIfAbsent("withdraw_money", "1")
            fields.putIfAbsent("submit_withdraw", "1")

            return FormBody.Builder().apply {
                fields.forEach { (k, v) -> add(k, v) }
            }.build()
        }

        private fun extractAttr(tag: String, attrName: String): String? {
            val m = Regex(
                """\b${Regex.escape(attrName)}\s*=\s*(?:"([^"]*)"|'([^']*)'|([^\s>]+))""",
                RegexOption.IGNORE_CASE
            ).find(tag) ?: return null
            return firstNonEmpty(m.groupValues[1], m.groupValues[2], m.groupValues[3])
        }

        internal fun extractHtmlError(html: String, finalUrl: String = ""): String {
            val urlErr = Regex("""[?&](?:error|err|err_msg)=([^&]+)""", RegexOption.IGNORE_CASE)
                .find(finalUrl)?.groupValues?.getOrNull(1)
                ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrNull() }
                .orEmpty().trim()
            if (urlErr.isNotBlank()) return urlErr.take(240)

            val errBlock = Regex(
                """<(?:div|p|span|section)\b[^>]*class=["'][^"']*(?:alert-danger|alert-error|error-msg|text-danger|toast-error|bg-danger|error-box|alert-warning)[^"']*["'][^>]*>([\s\S]*?)</(?:div|p|span|section)>""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val errText = stripTags(errBlock?.groupValues?.getOrNull(1).orEmpty()).take(240)
            if (errText.isNotBlank()) return errText

            val jsErr = Regex(
                """(?:Swal\.fire|showToast|toastError|alert)\s*\(\s*["']([^"']*(?:error|fail|invalid|insufficient|duplicate|त्रुटि|अमान्य|कम|असफल|पहले)[^"']*)["']""",
                RegexOption.IGNORE_CASE
            ).find(html)?.groupValues?.getOrNull(1).orEmpty().trim()
            return jsErr.take(240)
        }

        internal fun extractHtmlSuccess(html: String, finalUrl: String = ""): String {
            val urlMsg = Regex("""[?&](?:success|msg|status_msg)=([^&]+)""", RegexOption.IGNORE_CASE)
                .find(finalUrl)?.groupValues?.getOrNull(1)
                ?.let { runCatching { java.net.URLDecoder.decode(it, "UTF-8") }.getOrNull() }
                .orEmpty().trim()
            if (urlMsg.isNotBlank() && !urlMsg.equals("1", ignoreCase = true) && !urlMsg.equals("true", ignoreCase = true)) {
                return urlMsg.take(240)
            }

            val okBlock = Regex(
                """<(?:div|p|span|section)\b[^>]*class=["'][^"']*(?:alert-success|success-msg|text-success|toast-success|bg-success|success-box)[^"']*["'][^>]*>([\s\S]*?)</(?:div|p|span|section)>""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val okText = stripTags(okBlock?.groupValues?.getOrNull(1).orEmpty()).take(240)
            if (okText.isNotBlank()) return okText

            if (Regex("""[?&](?:success|ok)=(?:1|true)\b""", RegexOption.IGNORE_CASE).containsMatchIn(finalUrl)) {
                return "__OK__"
            }
            return ""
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
                ?: obj.optJSONArray("records")
                ?: obj.optJSONArray("bank_records")
                ?: root.optJSONArray("transactions")
                ?: JSONArray()

            val txList = buildList {
                for (i in 0 until txArray.length()) {
                    val item = txArray.optJSONObject(i) ?: continue
                    val txId = firstNonEmpty(
                        item.optString("tx_id"),
                        item.optString("txId"),
                        item.optString("transaction_id"),
                        item.optString("utr"),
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
                        titleStr.contains("निकाली") || titleStr.contains("निकासी") || titleStr.contains("withdraw", ignoreCase = true) -> false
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
                        if (txId.isNotBlank()) PortalUrls.txReceiptUrl(txId) else PortalUrls.INR_WALLET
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
            val normalizedHtml = html
                .replace("&#8377;", "₹")
                .replace("&#x20b9;", "₹", ignoreCase = true)
                .replace("&rupee;", "₹", ignoreCase = true)

            val embeddedTxMatch = Regex(
                """(?:transactions|txList|walletHistory|bankRecords)\s*[:=]\s*(\[[\s\S]*?])""",
                RegexOption.IGNORE_CASE
            ).find(normalizedHtml)

            val jsBalanceMatch = Regex(
                """["']?(?:wallet_balance|inr_balance|inrWallet|balance)["']?\s*[:=]\s*["']?([0-9,]+(?:\.[0-9]{1,2})?)["']?""",
                RegexOption.IGNORE_CASE
            ).find(normalizedHtml)
            val currencyBalanceMatch = Regex(
                """(?:लाइव\s*वॉलेट|Live\s*Wallet|INR\s*Wallet|उपलब्ध\s*बैलेंस|Available\s*Balance)[\s\S]{0,420}?₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""",
                RegexOption.IGNORE_CASE
            ).find(normalizedHtml)
            val anyRupeeMatch = Regex("""₹\s*([0-9,]+(?:\.[0-9]{1,2})?)""").find(normalizedHtml)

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
                extractTransactionsFromHtml(normalizedHtml)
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
                """(?:लेन-देन\s*विवरण|लेन-देन|ट्रांजेक्शन\s*इतिहास|वॉलेट\s*इतिहास|Transaction\s*History|Wallet\s*History|Recent\s*Transactions|tx-list|txList|wallet-history|bank[-_]records|<table\b)""",
                RegexOption.IGNORE_CASE
            ).find(html)
            val searchBaseOffset = historyStartMatch?.range?.first ?: 0
            val scopedHtml = html.substring(searchBaseOffset)

            fun addParsedBlock(offset: Int, block: String, explicitTxId: String = "", allowTableNumeric: Boolean = false) {
                val plainText = stripTags(block)
                val hasCurrency = plainText.contains("₹") ||
                    Regex("""\b(?:Rs\.?|INR)\s*[0-9]""", RegexOption.IGNORE_CASE).containsMatchIn(plainText)
                if (!hasCurrency && !allowTableNumeric) return

                val txIdFromBlock = explicitTxId.ifBlank {
                    Regex("""(?:/portal/tx/|/tx/|tx\.php\?(?:[^"']*&)?(?:id|tx|tx_id)=|[?&](?:tx|tx_id)=)([A-Za-z0-9_-]+)""", RegexOption.IGNORE_CASE)
                        .find(block)?.groupValues?.getOrNull(1).orEmpty()
                }.trim()

                val signedAmtMatch = Regex("""([+-])\s*(?:₹|Rs\.?|INR)?\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE).find(plainText)
                val unsignedAmtMatch = Regex("""(?:₹|Rs\.?|INR)\s*([0-9,]+(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE).find(plainText)
                val tableCellAmtMatch = if (allowTableNumeric) {
                    Regex("""<td\b[^>]*>\s*([+-])?\s*(?:₹|Rs\.?|INR)?\s*([0-9,]+(?:\.[0-9]{2})?)\s*</td>""", RegexOption.IGNORE_CASE)
                        .find(block)
                } else null

                val amtStr = signedAmtMatch?.groupValues?.getOrNull(2)
                    ?: unsignedAmtMatch?.groupValues?.getOrNull(1)
                    ?: tableCellAmtMatch?.groupValues?.getOrNull(2)
                    ?: return
                val amtNum = parseAmount(amtStr)
                if (amtNum <= 0.0) return

                val signHint = signedAmtMatch?.groupValues?.getOrNull(1)?.ifBlank { null }
                    ?: tableCellAmtMatch?.groupValues?.getOrNull(1)?.ifBlank { null }

                val isDebit = when (signHint) {
                    "-" -> true
                    "+" -> false
                    else -> plainText.contains("निकाली", ignoreCase = true) ||
                        plainText.contains("निकासी", ignoreCase = true) ||
                        plainText.contains("withdrawn", ignoreCase = true) ||
                        plainText.contains("withdraw", ignoreCase = true) ||
                        plainText.contains("debit", ignoreCase = true) ||
                        plainText.contains("payout", ignoreCase = true)
                }

                val status = when {
                    plainText.contains("स्वीकृत") || plainText.contains("Approved", ignoreCase = true) ||
                        plainText.contains("Completed", ignoreCase = true) || plainText.contains("Success", ignoreCase = true) -> WalletTxStatus.APPROVED
                    plainText.contains("अस्वीकृत") || plainText.contains("Rejected", ignoreCase = true) ||
                        plainText.contains("Declined", ignoreCase = true) -> WalletTxStatus.REJECTED
                    plainText.contains("असफल") || plainText.contains("Failed", ignoreCase = true) -> WalletTxStatus.FAILED
                    plainText.contains("प्रतीक्षाधीन") || plainText.contains("पेंडिंग") || plainText.contains("Pending", ignoreCase = true) ||
                        plainText.contains("Processing", ignoreCase = true) || plainText.contains("Waiting", ignoreCase = true) -> WalletTxStatus.PENDING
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

            // 1) Parse bounded windows around /portal/tx/<id>, tx.php?id=<id>, or ?tx=<id> links
            val anchorMatches = Regex(
                """(?:/portal/tx/|/tx/|tx\.php\?(?:[^"']*&)?(?:id|tx|tx_id)=|[?&](?:tx|tx_id)=)([A-Za-z0-9_-]+)""",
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
                    explicitTxId = txId,
                    allowTableNumeric = rawBefore.lastIndexOf("<tr", ignoreCase = true) >= 0
                )
            }

            // 2) Parse ALL <tr> table rows (handles rows without receipt links AND numeric amount cells)
            val trRegex = Regex("""<tr\b[^>]*>([\s\S]*?)</tr>""", RegexOption.IGNORE_CASE)
            for (trMatch in trRegex.findAll(scopedHtml)) {
                val rowHtml = trMatch.value
                if (rowHtml.contains("<th", ignoreCase = true)) continue
                addParsedBlock(offset = trMatch.range.first, block = rowHtml, allowTableNumeric = true)
            }

            // 3) Parse explicit div/li tx/history card items with BALANCED nested tag matching so inner <div>s never truncate
            val cardOpenRegex = Regex(
                """<(div|li)\b[^>]*class=["'][^"']*(?:tx-row|tx-item|transaction-item|transaction-row|history-item|history-row|wallet-tx|wallet-row|record-row|record-item|bank-record|list-group-item)[^"']*["'][^>]*>""",
                RegexOption.IGNORE_CASE
            )
            for (openMatch in cardOpenRegex.findAll(scopedHtml)) {
                val tagName = openMatch.groupValues[1].lowercase()
                val fullCard = extractBalancedTagBlock(scopedHtml, openMatch.range.first, tagName)
                addParsedBlock(offset = openMatch.range.first, block = fullCard)
            }

            return orderedResults
                .sortedBy { it.first }
                .map { it.second }
        }

        private fun extractBalancedTagBlock(html: String, startIndex: Int, tagName: String): String {
            val tagRegex = Regex("""<(/?)${Regex.escape(tagName)}\b[^>]*>""", RegexOption.IGNORE_CASE)
            var depth = 0
            for (m in tagRegex.findAll(html, startIndex)) {
                val isClosing = m.groupValues[1] == "/"
                if (isClosing) {
                    depth--
                    if (depth <= 0) {
                        return html.substring(startIndex, (m.range.last + 1).coerceAtMost(html.length))
                    }
                } else {
                    depth++
                }
            }
            return html.substring(startIndex, (startIndex + 1200).coerceAtMost(html.length))
        }

        private fun parseJsonSafe(raw: String): JSONObject? {
            if (raw.isEmpty() || !raw.trimStart().startsWith("{")) return null
            return runCatching { JSONObject(raw) }.getOrNull()
        }

        private fun stripTags(input: String): String {
            return input
                .replace(Regex("<[^>]+>"), " ")
                .replace("&#8377;", "₹")
                .replace("&#x20b9;", "₹", ignoreCase = true)
                .replace("&rupee;", "₹", ignoreCase = true)
                .replace("&amp;", "&")
                .replace("&quot;", "\"")
                .replace("&#039;", "'")
                .replace("&#39;", "'")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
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
