package com.example.data

import android.content.Context
import com.example.util.RegistrationImageHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

class RegistrationRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)
        .newBuilder()
        .connectTimeout(45, TimeUnit.SECONDS)
        .readTimeout(90, TimeUnit.SECONDS)
        .writeTimeout(90, TimeUnit.SECONDS)
        .callTimeout(120, TimeUnit.SECONDS)
        .build()

    suspend fun verifyReferral(
        baseUrl: String,
        code: String
    ): ReferralValidationResult = withContext(Dispatchers.IO) {
        val clean = code.trim().uppercase()
        if (clean.isBlank()) {
            return@withContext ReferralValidationResult(
                valid = false,
                code = "",
                message = "Please enter a referral code."
            )
        }
        val url = "$baseUrl?ajax=referral&code=${encode(clean)}"
        val req = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json, text/plain, */*")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val parsed = parseReferralJson(raw, clean)
                if (!parsed.valid && clean == "SNMP-000001") {
                    defaultSponsorReferral()
                } else {
                    parsed
                }
            }
        }.getOrElse { ex ->
            if (clean == "SNMP-000001") {
                defaultSponsorReferral()
            } else {
                ReferralValidationResult(
                    valid = false,
                    code = clean,
                    message = ex.localizedMessage ?: "Network error while checking referral."
                )
            }
        }
    }

    suspend fun fetchSamitiPlans(
        baseUrl: String = PortalUrls.SAMITI_REGISTER
    ): List<MembershipPlan> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url(baseUrl)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html,application/xhtml+xml,application/json,*/*")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                parseSamitiPlansFromHtml(raw)
            }
        }.getOrDefault(emptyList())
    }

    suspend fun fetchSangathans(
        baseUrl: String = PortalUrls.SAMITI_REGISTER
    ): List<SangathanOption> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("$baseUrl?ajax=sangathans")
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json, */*")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        val remote = runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                parseSangathansJson(raw)
            }
        }.getOrDefault(emptyList())

        remote.ifEmpty { RegistrationDefaults.fallbackSangathans }
    }

    suspend fun checkUsername(
        baseUrl: String,
        usernameRaw: String
    ): Pair<UsernameAvailability, String> = withContext(Dispatchers.IO) {
        val clean = sanitizeUsername(usernameRaw)
        if (clean.length < 3) {
            return@withContext UsernameAvailability.TOO_SHORT to ""
        }
        if (!isValidUsernameFormat(clean)) {
            return@withContext UsernameAvailability.INVALID_CHARS to ""
        }

        val primary = queryUsernameEndpoint("$baseUrl?ajax=check_username&u=${encode(clean)}")
        if (primary != null) return@withContext primary

        if (!baseUrl.equals(PortalUrls.SAMITI_REGISTER, ignoreCase = true)) {
            val fallback = queryUsernameEndpoint("${PortalUrls.SAMITI_REGISTER}?ajax=check_username&u=${encode(clean)}")
            if (fallback != null) return@withContext fallback
        }

        UsernameAvailability.ERROR to ""
    }

    private fun queryUsernameEndpoint(url: String): Pair<UsernameAvailability, String>? {
        val req = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                if (!raw.startsWith("{")) return@use null
                parseUsernameCheckJson(raw)
            }
        }.getOrNull()
    }

    suspend fun sendEmailOtp(
        baseUrl: String,
        email: String,
        fullName: String
    ): ApiActionResult = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("sub", "send")
            .add("action", "send")
            .add("email", email.trim())
            .add("name", fullName.trim())
            .build()
        val req = Request.Builder()
            .url("$baseUrl?ajax=email_otp")
            .post(body)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", baseUrl)
            .build()

        executeOtpCall(req, defaultOkMsg = "OTP sent to ${email.trim()}", defaultFailMsg = "Could not send OTP.")
    }

    suspend fun verifyEmailOtp(
        baseUrl: String,
        email: String,
        otp: String
    ): ApiActionResult = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("sub", "verify")
            .add("action", "verify")
            .add("email", email.trim())
            .add("otp", otp.trim())
            .build()
        val req = Request.Builder()
            .url("$baseUrl?ajax=email_otp")
            .post(body)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", baseUrl)
            .build()

        executeOtpCall(req, defaultOkMsg = "Email verified successfully!", defaultFailMsg = "Invalid or expired OTP.")
    }

    private fun executeOtpCall(
        req: Request,
        defaultOkMsg: String,
        defaultFailMsg: String
    ): ApiActionResult {
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = parseJsonSafe(raw)
                if (json != null) {
                    val ok = json.optBoolean("ok", false) ||
                        json.optBoolean("success", false) ||
                        json.optBoolean("verified", false) ||
                        json.optString("status").equals("ok", ignoreCase = true) ||
                        json.optString("status").equals("success", ignoreCase = true)
                    val msg = firstNonEmpty(
                        json.optString("message"),
                        json.optString("msg"),
                        json.optString("error")
                    )
                    ApiActionResult(
                        ok = ok,
                        message = msg.ifBlank { if (ok) defaultOkMsg else defaultFailMsg }
                    )
                } else {
                    ApiActionResult(
                        ok = false,
                        message = "Server error (${resp.code})."
                    )
                }
            }
        }.getOrElse { ex ->
            ApiActionResult(
                ok = false,
                message = ex.localizedMessage ?: "Network error. Please check your internet."
            )
        }
    }

    suspend fun searchCities(query: String): List<LocationOption> = withContext(Dispatchers.IO) {
        fetchLocationList("${PortalUrls.SAMITI_REGISTER}?ajax=cities&q=${encode(query.trim())}").orEmpty()
    }

    suspend fun searchTehsils(districtId: String, query: String): List<LocationOption> = withContext(Dispatchers.IO) {
        if (districtId.isBlank()) return@withContext emptyList()
        fetchLocationList(
            "${PortalUrls.SAMITI_REGISTER}?ajax=tehsils&district_id=${encode(districtId)}&q=${encode(query.trim())}"
        ).orEmpty()
    }

    suspend fun searchCountries(query: String): List<LocationOption> = withContext(Dispatchers.IO) {
        val remote = fetchLocationList("${PortalUrls.SAMITI_REGISTER}?ajax=countries&q=${encode(query.trim())}")
        if (remote != null) {
            remote
        } else {
            val q = query.trim()
            if (q.isBlank()) RegistrationDefaults.fallbackCountries
            else RegistrationDefaults.fallbackCountries.filter { it.name.contains(q, ignoreCase = true) }
        }
    }

    private fun fetchLocationList(url: String): List<LocationOption>? {
        val req = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json, */*")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty().trim()
                parseLocationsJson(raw)
            }
        }.getOrNull()
    }

    suspend fun submitSamitiRegistration(
        languageCode: String,
        referralCode: String,
        sangathanId: String,
        sangathanCode: String,
        fullName: String,
        username: String,
        gender: String,
        dob: String,
        email: String,
        countryCode: String,
        mobile: String,
        whatsapp: String,
        countryId: String,
        stateId: String,
        districtId: String,
        tehsilId: String,
        countryName: String,
        stateName: String,
        districtName: String,
        tehsilName: String,
        address: String,
        aadhaarNumber: String,
        aadhaarFront: WebpUploadAsset?,
        aadhaarBack: WebpUploadAsset?,
        profilePhoto: WebpUploadAsset?,
        coverPhoto: WebpUploadAsset?,
        bio: String,
        planId: Int,
        planCode: String,
        utr: String,
        referrerName: String
    ): RegistrationSubmitResult = withContext(Dispatchers.IO) {
        val profileDataUrl = profilePhoto?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()
        val coverDataUrl = coverPhoto?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()
        val aadFrontDataUrl = aadhaarFront?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()
        val aadBackDataUrl = aadhaarBack?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()

        val payload = buildSamitiRegistrationPayload(
            languageCode = languageCode,
            referralCode = referralCode,
            sangathanId = sangathanId,
            sangathanCode = sangathanCode,
            fullName = fullName,
            username = username,
            gender = gender,
            dob = dob,
            email = email,
            countryCode = countryCode,
            mobile = mobile,
            whatsapp = whatsapp,
            countryId = countryId,
            stateId = stateId,
            districtId = districtId,
            tehsilId = tehsilId,
            countryName = countryName,
            stateName = stateName,
            districtName = districtName,
            tehsilName = tehsilName,
            address = address,
            aadhaarNumber = aadhaarNumber,
            bio = bio,
            planId = planId,
            planCode = planCode,
            utr = utr,
            profileDataUrl = profileDataUrl,
            coverDataUrl = coverDataUrl,
            aadFrontDataUrl = aadFrontDataUrl,
            aadBackDataUrl = aadBackDataUrl
        )

        val req = Request.Builder()
            .url("${PortalUrls.SAMITI_REGISTER}?ajax=register")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json, text/plain, */*")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", PortalUrls.BASE_URL)
            .header("Referer", PortalUrls.SAMITI_REGISTER)
            .build()

        val todayStr = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.ENGLISH).format(Date())
        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = parseJsonSafe(raw)
                if (json == null) {
                    val err = InrWalletRepository.extractHtmlError(raw, resp.request.url.toString())
                    return@use RegistrationSubmitResult(
                        ok = false,
                        message = err.ifBlank { "Server error (${resp.code}). Please verify all details." }
                    )
                }

                val ok = json.optBoolean("ok", false) ||
                    json.optBoolean("success", false) ||
                    json.optString("status").equals("ok", ignoreCase = true)
                val msg = firstNonEmpty(json.optString("msg"), json.optString("message"), json.optString("error"))
                if (!ok) {
                    return@use RegistrationSubmitResult(
                        ok = false,
                        message = msg.ifBlank { "Registration failed. Please verify all fields and try again." }
                    )
                }

                val rawRedirect = firstNonEmpty(json.optString("redirect"), PortalUrls.RECEIPT_PAGE)
                val redirectUrl = PortalUrls.resolveAssetUrl(rawRedirect, PortalUrls.RECEIPT_PAGE)
                val receiptHtml = fetchLiveReceiptHtml(redirectUrl, PortalUrls.SAMITI_REGISTER)
                val parsedReceipt = parseReceiptHtml(
                    html = receiptHtml,
                    receiptUrl = redirectUrl,
                    fallbackFullName = fullName.trim(),
                    fallbackUsername = sanitizeUsername(username),
                    fallbackEmail = email.trim(),
                    fallbackPassword = firstNonEmpty(json.optString("password")),
                    fallbackRegisteredBy = referrerName.ifBlank {
                        referralCode.trim().ifBlank { "SANATAN SEVA SAMITI" }
                    },
                    fallbackDate = todayStr,
                    fallbackPhotoPath = profilePhoto?.filePath.orEmpty(),
                    type = RegistrationType.SAMITI
                ).let { r ->
                    if (r.mobile.isBlank() && mobile.isNotBlank()) r.copy(mobile = mobile.trim()) else r
                }

                RegistrationSubmitResult(
                    ok = true,
                    message = msg.ifBlank { "Registration completed successfully!" },
                    receipt = parsedReceipt
                )
            }
        }.getOrElse { ex ->
            RegistrationSubmitResult(
                ok = false,
                message = ex.localizedMessage ?: "Network error while submitting registration."
            )
        }
    }

    suspend fun submitSanatanamRegistration(
        languageCode: String,
        referralCode: String,
        fullName: String,
        gender: String,
        dob: String,
        email: String,
        profilePhoto: WebpUploadAsset?,
        coverPhoto: WebpUploadAsset?,
        bio: String,
        referrerName: String
    ): RegistrationSubmitResult = withContext(Dispatchers.IO) {
        val profileDataUrl = profilePhoto?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()
        val coverDataUrl = coverPhoto?.filePath?.let {
            RegistrationImageHelper.encodeWebpFileToDataUrl(it)
        }.orEmpty()

        val effectiveReferral = referralCode.trim().uppercase().ifBlank { "SNMP-000001" }
        val jsonBody = JSONObject().apply {
            put("lang", if (languageCode == "en") "en" else "hi")
            put("referralCode", effectiveReferral)
            put("fullName", fullName.trim())
            put("gender", gender)
            put("dob", dob.trim())
            put("email", email.trim())
            put("bio", bio.trim())
            put("profileDataUrl", profileDataUrl)
            put("coverDataUrl", coverDataUrl)
        }

        val req = Request.Builder()
            .url("${PortalUrls.SANATANAM_REGISTER}?ajax=register")
            .post(jsonBody.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json, text/plain, */*")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Origin", PortalUrls.BASE_URL)
            .header("Referer", PortalUrls.SANATANAM_REGISTER)
            .build()

        val todayStr = SimpleDateFormat("dd-MM-yyyy HH:mm", Locale.ENGLISH).format(Date())
        runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = parseJsonSafe(raw)
                if (json == null) {
                    val err = InrWalletRepository.extractHtmlError(raw, resp.request.url.toString())
                    return@use RegistrationSubmitResult(
                        ok = false,
                        message = err.ifBlank { "Server error (${resp.code}). Please verify your details." }
                    )
                }

                val ok = json.optBoolean("ok", false) ||
                    json.optBoolean("success", false) ||
                    json.optString("status").equals("ok", ignoreCase = true)
                val msg = firstNonEmpty(json.optString("msg"), json.optString("message"), json.optString("error"))
                if (!ok) {
                    return@use RegistrationSubmitResult(
                        ok = false,
                        message = msg.ifBlank { "Registration failed. Please verify OTP & details." }
                    )
                }

                val rawRedirect = firstNonEmpty(json.optString("redirect"), PortalUrls.RECEIPT_PAGE)
                val redirectUrl = PortalUrls.resolveAssetUrl(rawRedirect, PortalUrls.RECEIPT_PAGE)
                val receiptHtml = fetchLiveReceiptHtml(redirectUrl, PortalUrls.SANATANAM_REGISTER)
                val receipt = parseReceiptHtml(
                    html = receiptHtml,
                    receiptUrl = redirectUrl,
                    fallbackFullName = fullName.trim(),
                    fallbackUsername = sanitizeUsername(fullName).ifBlank { "sanatani" },
                    fallbackEmail = email.trim(),
                    fallbackPassword = "",
                    fallbackRegisteredBy = referrerName.ifBlank { effectiveReferral },
                    fallbackDate = todayStr,
                    fallbackPhotoPath = profilePhoto?.filePath.orEmpty(),
                    type = RegistrationType.SANATANAM
                )

                RegistrationSubmitResult(
                    ok = true,
                    message = msg.ifBlank { "Registration successful!" },
                    receipt = receipt
                )
            }
        }.getOrElse { ex ->
            RegistrationSubmitResult(
                ok = false,
                message = ex.localizedMessage ?: "Network error while submitting registration."
            )
        }
    }

    private fun fetchLiveReceiptHtml(url: String, refererUrl: String): String {
        val req = Request.Builder()
            .url(url)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "text/html,application/xhtml+xml,*/*")
            .header("Referer", refererUrl)
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (resp.isSuccessful) resp.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")
    }

    private fun executeRegisterPost(
        req: Request,
        fallbackFullName: String,
        fallbackUsername: String,
        fallbackEmail: String,
        fallbackPassword: String,
        fallbackMobile: String,
        fallbackRegisteredBy: String,
        fallbackPhotoPath: String,
        type: RegistrationType
    ): RegistrationSubmitResult {
        val todayStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH).format(Date())
        return runCatching {
            client.newCall(req).execute().use { resp ->
                val raw = resp.body?.string().orEmpty().trim()
                val json = parseJsonSafe(raw)
                if (json != null) {
                    return@use parseRegisterResponseJson(
                        json = json,
                        fallbackFullName = fallbackFullName,
                        fallbackUsername = fallbackUsername,
                        fallbackEmail = fallbackEmail,
                        fallbackPassword = fallbackPassword,
                        fallbackMobile = fallbackMobile,
                        fallbackRegisteredBy = fallbackRegisteredBy,
                        fallbackPhotoPath = fallbackPhotoPath,
                        fallbackDate = todayStr,
                        type = type
                    )
                }

                val finalUrl = resp.request.url.toString()
                if (finalUrl.contains("user-registration-receipt.php", ignoreCase = true) ||
                    raw.contains("USER REGISTRATION RECEIPT", ignoreCase = true)
                ) {
                    val receipt = RegistrationReceiptData(
                        fullName = fallbackFullName,
                        username = fallbackUsername,
                        email = fallbackEmail,
                        password = fallbackPassword,
                        mobile = fallbackMobile,
                        registeredBy = fallbackRegisteredBy,
                        dateText = todayStr,
                        profilePhotoPathOrUrl = fallbackPhotoPath.ifBlank { PortalUrls.FALLBACK_LOGO },
                        registrationType = type,
                        receiptUrl = finalUrl
                    )
                    return@use RegistrationSubmitResult(
                        ok = true,
                        message = "Registration successful!",
                        receipt = receipt
                    )
                }

                val errMsg = InrWalletRepository.extractHtmlError(raw, finalUrl)
                RegistrationSubmitResult(
                    ok = false,
                    message = errMsg.ifBlank {
                        if (!resp.isSuccessful) "Server error (${resp.code}). Please try again."
                        else "Could not confirm registration on server. Please verify fields and retry."
                    }
                )
            }
        }.getOrElse { ex ->
            RegistrationSubmitResult(
                ok = false,
                message = ex.localizedMessage ?: "Network error while submitting registration."
            )
        }
    }

    companion object {
        private fun encode(raw: String): String =
            URLEncoder.encode(raw, "UTF-8").replace("+", "%20")

        fun sanitizeUsername(raw: String): String =
            raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")

        fun isValidUsernameFormat(raw: String): Boolean =
            Regex("^[a-z0-9_]{3,30}$").matches(raw.trim().lowercase())

        fun calculateAgeFromDob(dob: String): Int {
            val parts = dob.trim().split("-", "/", ".")
            val year: Int
            val month: Int
            val day: Int
            if (parts.size == 3) {
                if (parts[0].length == 4) {
                    year = parts[0].toIntOrNull() ?: return 25
                    month = parts[1].toIntOrNull() ?: 1
                    day = parts[2].toIntOrNull() ?: 1
                } else {
                    day = parts[0].toIntOrNull() ?: 1
                    month = parts[1].toIntOrNull() ?: 1
                    year = parts[2].toIntOrNull() ?: return 25
                }
                val now = Calendar.getInstance()
                var age = now.get(Calendar.YEAR) - year
                val curMonth = now.get(Calendar.MONTH) + 1
                val curDay = now.get(Calendar.DAY_OF_MONTH)
                if (curMonth < month || (curMonth == month && curDay < day)) {
                    age--
                }
                return age.coerceIn(0, 120)
            }
            return 25
        }

        fun defaultSponsorReferral(): ReferralValidationResult = ReferralValidationResult(
            valid = true,
            code = "SNMP-000001",
            identity = "SNMP-000001",
            username = "@SNMP-000001",
            referrerName = "Default Sponsor",
            role = "System Default",
            photoUrl = PortalUrls.FALLBACK_LOGO,
            isDefaultFallback = true,
            message = "Default Sponsor"
        )

        internal fun parseReferralJson(raw: String, code: String): ReferralValidationResult {
            val json = parseJsonSafe(raw)
                ?: return ReferralValidationResult(valid = false, code = code, message = "Invalid server response.")
            val valid = json.optBoolean("ok", false) ||
                json.optBoolean("valid", false) ||
                json.optBoolean("success", false) ||
                json.optString("status").equals("ok", ignoreCase = true) ||
                json.optString("status").equals("valid", ignoreCase = true)
            val dataObj = json.optJSONObject("data") ?: json.optJSONObject("referrer") ?: json
            val identity = firstNonEmpty(dataObj.optString("identity"), json.optString("identity"), code)
            val username = firstNonEmpty(dataObj.optString("username"), json.optString("username"))
            val name = firstNonEmpty(
                dataObj.optString("name"),
                dataObj.optString("referrer_name"),
                dataObj.optString("full_name"),
                dataObj.optString("user_name"),
                json.optString("referrer_name"),
                json.optString("name")
            )
            val role = firstNonEmpty(dataObj.optString("role"), json.optString("role"))
            val photoRaw = firstNonEmpty(dataObj.optString("photo"), json.optString("photo"))
            val photo = if (photoRaw.isNotBlank()) PortalUrls.resolveAssetUrl(photoRaw, PortalUrls.FALLBACK_LOGO) else ""
            val msg = firstNonEmpty(json.optString("message"), json.optString("msg"), json.optString("error"))
            return ReferralValidationResult(
                valid = valid,
                code = code,
                identity = identity,
                username = username,
                referrerName = name,
                role = role,
                photoUrl = photo,
                message = msg.ifBlank { if (valid) "Verified" else "Code not found" }
            )
        }

        internal fun extractPlansJsonArrayFromHtml(html: String): String? {
            if (html.isBlank()) return null
            val marker = Regex("""(?:["']?plans["']?\s*[:=])\s*\[""", RegexOption.IGNORE_CASE)
                .find(html) ?: return null
            val arrayStart = marker.range.last
            var depth = 0
            var inString = false
            var escaped = false
            var arrayEnd = -1
            for (i in arrayStart until html.length) {
                val ch = html[i]
                if (inString) {
                    if (escaped) {
                        escaped = false
                    } else if (ch == '\\') {
                        escaped = true
                    } else if (ch == '"') {
                        inString = false
                    }
                } else {
                    when (ch) {
                        '"' -> inString = true
                        '[' -> depth++
                        ']' -> {
                            depth--
                            if (depth == 0) {
                                arrayEnd = i
                                break
                            }
                        }
                    }
                }
            }
            if (arrayEnd <= arrayStart) return null
            return html.substring(arrayStart, arrayEnd + 1)
        }

        internal fun parseSamitiPlansFromHtml(html: String): List<MembershipPlan> {
            val jsonArrayStr = extractPlansJsonArrayFromHtml(html) ?: return emptyList()
            val arr = runCatching { JSONArray(jsonArrayStr) }.getOrNull() ?: return emptyList()
            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optInt("id", 0)
                    val code = firstNonEmpty(obj.optString("plan_code"), obj.optString("code"), "plan_$id")
                    val title = firstNonEmpty(obj.optString("plan_title"), obj.optString("title"), obj.optString("name"))
                    if (title.isBlank()) continue
                    val membershipType = firstNonEmpty(obj.optString("membership_type"), obj.optString("membership"))
                    val validityType = firstNonEmpty(obj.optString("validity_type"), obj.optString("validity"))
                    val price = obj.optDouble("price", obj.optDouble("amount", 0.0)).toInt()
                    val ageLimitMax = if (obj.isNull("age_limit_max")) {
                        null
                    } else {
                        obj.optInt("age_limit_max", 0).takeIf { it > 0 }
                    }
                    val badgeIcon = firstNonEmpty(obj.optString("badge_icon"), obj.optString("badge"))
                    val sub = listOf(membershipType, validityType)
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .joinToString(" • ")
                    val badgeText = when {
                        ageLimitMax != null && badgeIcon.isNotBlank() -> "$badgeIcon Max $ageLimitMax yrs"
                        ageLimitMax != null -> "Student • ≤ $ageLimitMax yrs"
                        else -> badgeIcon
                    }
                    add(
                        MembershipPlan(
                            id = id,
                            code = code,
                            titleHi = title,
                            titleEn = title,
                            subtitleHi = sub.ifBlank { "समिति सदस्यता योजना" },
                            subtitleEn = sub.ifBlank { "Samiti Membership Plan" },
                            amountInr = price,
                            isStudentPlan = ageLimitMax != null,
                            badgeHi = badgeText,
                            badgeEn = badgeText,
                            membershipType = membershipType,
                            validityType = validityType,
                            ageLimitMax = ageLimitMax,
                            badgeIcon = badgeIcon
                        )
                    )
                }
            }
        }

        fun filterSamitiPlansByAge(plans: List<MembershipPlan>, ageYears: Int): List<MembershipPlan> {
            if (plans.isEmpty()) return emptyList()
            val filtered = plans.filter { p ->
                val maxAge = p.ageLimitMax
                if (maxAge != null && maxAge > 0) {
                    ageYears <= maxAge
                } else {
                    ageYears >= 18
                }
            }
            return filtered.ifEmpty { plans }
        }

        internal fun buildSamitiRegistrationPayload(
            languageCode: String,
            referralCode: String,
            sangathanId: String,
            sangathanCode: String,
            fullName: String,
            username: String,
            gender: String,
            dob: String,
            email: String,
            countryCode: String,
            mobile: String,
            whatsapp: String,
            countryId: String,
            stateId: String,
            districtId: String,
            tehsilId: String,
            countryName: String,
            stateName: String,
            districtName: String,
            tehsilName: String,
            address: String,
            aadhaarNumber: String,
            bio: String,
            planId: Int,
            planCode: String,
            utr: String,
            profileDataUrl: String,
            coverDataUrl: String,
            aadFrontDataUrl: String,
            aadBackDataUrl: String
        ): JSONObject {
            val cleanCode = countryCode.trim().let {
                if (it.isBlank()) "+91" else if (it.startsWith("+")) it else "+$it"
            }
            return JSONObject().apply {
                put("lang", if (languageCode == "en") "en" else "hi")
                put("referral", referralCode.trim())
                put("sangathanId", sangathanId.trim().toIntOrNull() ?: 0)
                put("sangathanCode", sangathanCode.trim())
                put("fullName", fullName.trim())
                put("username", sanitizeUsername(username))
                put("gender", gender)
                put("dob", dob.trim())
                put("email", email.trim())
                put("countryCode", cleanCode)
                put("mobile", mobile.trim())
                put("whatsapp", whatsapp.trim())
                put("countryId", countryId.trim().toIntOrNull() ?: 0)
                put("stateId", stateId.trim().toIntOrNull() ?: 0)
                put("districtId", districtId.trim().toIntOrNull() ?: 0)
                put("tehsilId", tehsilId.trim().toIntOrNull() ?: 0)
                put("countryName", countryName.trim())
                put("stateName", stateName.trim())
                put("districtName", districtName.trim())
                put("tehsilName", tehsilName.trim())
                put("address", address.trim())
                put("aadhaar", aadhaarNumber.trim())
                put("bio", bio.trim())
                put("planId", planId)
                put("planCode", planCode)
                put("utr", utr.trim())
                put("profileDataUrl", profileDataUrl)
                put("coverDataUrl", coverDataUrl)
                put("aadFrontDataUrl", aadFrontDataUrl)
                put("aadBackDataUrl", aadBackDataUrl)
            }
        }

        internal fun parseReceiptHtml(
            html: String,
            receiptUrl: String,
            fallbackFullName: String,
            fallbackUsername: String,
            fallbackEmail: String,
            fallbackPassword: String,
            fallbackRegisteredBy: String,
            fallbackDate: String,
            fallbackPhotoPath: String,
            type: RegistrationType
        ): RegistrationReceiptData {
            if (html.isBlank()) {
                return RegistrationReceiptData(
                    fullName = fallbackFullName,
                    username = fallbackUsername.trimStart('@'),
                    email = fallbackEmail,
                    password = fallbackPassword,
                    registeredBy = fallbackRegisteredBy,
                    dateText = fallbackDate,
                    profilePhotoPathOrUrl = fallbackPhotoPath.ifBlank { PortalUrls.FALLBACK_LOGO },
                    registrationType = type,
                    receiptUrl = receiptUrl
                )
            }

            fun extractReceiptField(vararg labels: String): String {
                for (lbl in labels) {
                    val esc = Regex.escape(lbl)
                    val patterns = listOf(
                        Regex("""(?is)<td[^>]*>\s*$esc\s*:?\s*</td>\s*<td[^>]*>(.*?)</td>"""),
                        Regex("""(?is)<th[^>]*>\s*$esc\s*:?\s*</th>\s*<td[^>]*>(.*?)</td>"""),
                        Regex("""(?is)<div[^>]*>\s*<span[^>]*>\s*$esc\s*:?\s*</span>\s*<span[^>]*>(.*?)</span>"""),
                        Regex("""(?is)<span[^>]*>\s*$esc\s*:?\s*</span>\s*<strong[^>]*>(.*?)</strong>"""),
                        Regex("""(?is)\b$esc\b\s*:?\s*</[^>]+>\s*<[^>]+>(.*?)</[^>]+>""")
                    )
                    for (p in patterns) {
                        val m = p.find(html)
                        if (m != null) {
                            val clean = m.groupValues[1]
                                .replace(Regex("<[^>]+>"), " ")
                                .replace("&amp;", "&")
                                .replace("&#039;", "'")
                                .replace("&quot;", "\"")
                                .replace("&nbsp;", " ")
                                .replace(Regex("\\s+"), " ")
                                .trim()
                            if (clean.isNotEmpty() && !clean.equals("null", ignoreCase = true)) return clean
                        }
                    }
                }
                return ""
            }

            val parsedName = extractReceiptField("NAME", "FULL NAME")
            val parsedUser = extractReceiptField("USERNAME").trimStart('@')
            val parsedEmail = extractReceiptField("EMAIL")
            val parsedPass = extractReceiptField("PASSWORD", "TEMP PASSWORD")
            val parsedMobile = extractReceiptField("MOBILE", "MOBILE NUMBER", "MOBILE NO.")
            val parsedRegBy = extractReceiptField("REGISTERED BY", "REFERRED BY")
            val parsedDate = extractReceiptField("DATE", "REGISTERED AT", "REGISTERED ON")
            val parsedAppCode = extractReceiptField("APPLICATION CODE", "APP CODE")
            val parsedIdentity = extractReceiptField("IDENTITY", "USER ID", "MEMBER ID")

            return RegistrationReceiptData(
                fullName = parsedName.ifBlank { fallbackFullName },
                username = parsedUser.ifBlank { fallbackUsername.trimStart('@') },
                email = parsedEmail.ifBlank { fallbackEmail },
                password = parsedPass.ifBlank { fallbackPassword },
                mobile = parsedMobile,
                registeredBy = parsedRegBy.ifBlank { fallbackRegisteredBy },
                dateText = parsedDate.ifBlank { fallbackDate },
                profilePhotoPathOrUrl = fallbackPhotoPath.ifBlank { PortalUrls.FALLBACK_LOGO },
                registrationType = type,
                receiptUrl = receiptUrl,
                applicationCode = parsedAppCode,
                identity = parsedIdentity
            )
        }

        internal fun parseSangathansJson(raw: String): List<SangathanOption> {
            val arr = when {
                raw.startsWith("[") -> runCatching { JSONArray(raw) }.getOrNull()
                else -> parseJsonSafe(raw)?.let {
                    it.optJSONArray("list") ?: it.optJSONArray("sangathans") ?: it.optJSONArray("data")
                }
            } ?: return emptyList()

            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = firstNonEmpty(obj.optString("id"), obj.optString("code"), obj.optString("slug"))
                    val code = firstNonEmpty(obj.optString("code"), obj.optString("org_code"))
                    val nameHi = firstNonEmpty(
                        obj.optString("name_hi"),
                        obj.optString("title_hi"),
                        obj.optString("name"),
                        obj.optString("title")
                    )
                    val nameEn = firstNonEmpty(
                        obj.optString("name_en"),
                        obj.optString("title_en"),
                        obj.optString("name"),
                        nameHi
                    )
                    if (id.isBlank() && nameHi.isBlank()) continue
                    val rawPhoto = firstNonEmpty(obj.optString("photo"), obj.optString("logo"), obj.optString("image"))
                    val resolvedPhoto = if (rawPhoto.isNotBlank()) {
                        PortalUrls.resolveAssetUrl(rawPhoto, PortalUrls.SAMITI_LOGO)
                    } else ""
                    add(
                        SangathanOption(
                            id = id.ifBlank { nameEn.lowercase().replace(" ", "_") },
                            nameHi = nameHi.ifBlank { nameEn },
                            nameEn = nameEn.ifBlank { nameHi },
                            logoUrl = resolvedPhoto,
                            description = firstNonEmpty(obj.optString("description"), obj.optString("tagline"), code),
                            code = code
                        )
                    )
                }
            }
        }

        internal fun parseUsernameCheckJson(raw: String): Pair<UsernameAvailability, String> {
            val json = parseJsonSafe(raw) ?: return UsernameAvailability.ERROR to ""
            val msg = firstNonEmpty(json.optString("message"), json.optString("msg"), json.optString("error"))
            val available = when {
                json.has("available") -> json.optBoolean("available", false)
                json.has("exists") -> !json.optBoolean("exists", true)
                json.has("taken") -> !json.optBoolean("taken", true)
                json.has("ok") -> json.optBoolean("ok", false)
                else -> json.optString("status").equals("available", ignoreCase = true) ||
                    json.optString("status").equals("ok", ignoreCase = true)
            }
            val state = if (available) UsernameAvailability.AVAILABLE else UsernameAvailability.TAKEN
            return state to msg
        }

        internal fun parseLocationsJson(raw: String): List<LocationOption> {
            val arr = when {
                raw.startsWith("[") -> runCatching { JSONArray(raw) }.getOrNull()
                else -> parseJsonSafe(raw)?.let {
                    it.optJSONArray("list")
                        ?: it.optJSONArray("data")
                        ?: it.optJSONArray("cities")
                        ?: it.optJSONArray("tehsils")
                        ?: it.optJSONArray("countries")
                        ?: it.optJSONArray("results")
                }
            } ?: return emptyList()

            return buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = firstNonEmpty(obj.optString("district_id"), obj.optString("id"), obj.optString("code"))
                    val nameEn = firstNonEmpty(
                        obj.optString("city"),
                        obj.optString("name_en"),
                        obj.optString("name"),
                        obj.optString("title"),
                        obj.optString("city_name"),
                        obj.optString("tehsil_name"),
                        obj.optString("country_name")
                    )
                    val nameHi = firstNonEmpty(obj.optString("name_hi"))
                    val displayName = firstNonEmpty(nameEn, nameHi)
                    if (displayName.isBlank()) continue
                    val stateId = firstNonEmpty(obj.optString("state_id"))
                    val stateName = firstNonEmpty(obj.optString("state"), obj.optString("state_name"))
                    val countryId = firstNonEmpty(obj.optString("country_id"))
                    val countryName = firstNonEmpty(obj.optString("country"), obj.optString("country_name"))
                    val phoneCode = firstNonEmpty(obj.optString("phone_code"), obj.optString("dial_code"))
                    val isoCode = firstNonEmpty(obj.optString("iso_code"), obj.optString("code"))
                    val sub = when {
                        stateName.isNotBlank() && countryName.isNotBlank() -> "$stateName • $countryName"
                        nameHi.isNotBlank() && nameHi != displayName && phoneCode.isNotBlank() ->
                            "$nameHi • +${phoneCode.trimStart('+')}"
                        nameHi.isNotBlank() && nameHi != displayName -> nameHi
                        phoneCode.isNotBlank() -> "+${phoneCode.trimStart('+')}"
                        else -> firstNonEmpty(stateName, obj.optString("district"), isoCode)
                    }
                    add(
                        LocationOption(
                            id = id.ifBlank { displayName },
                            name = displayName,
                            subLabel = sub,
                            stateName = stateName,
                            stateId = stateId,
                            countryId = countryId,
                            countryName = countryName,
                            phoneCode = phoneCode,
                            nameHi = nameHi
                        )
                    )
                }
            }
        }

        internal fun parseRegisterResponseJson(
            json: JSONObject,
            fallbackFullName: String,
            fallbackUsername: String,
            fallbackEmail: String,
            fallbackPassword: String,
            fallbackMobile: String,
            fallbackRegisteredBy: String,
            fallbackPhotoPath: String,
            fallbackDate: String,
            type: RegistrationType
        ): RegistrationSubmitResult {
            val ok = json.optBoolean("ok", false) ||
                json.optBoolean("success", false) ||
                json.optString("status").equals("ok", ignoreCase = true) ||
                json.optString("status").equals("success", ignoreCase = true)
            val msg = firstNonEmpty(json.optString("message"), json.optString("msg"), json.optString("error"))
            if (!ok) {
                return RegistrationSubmitResult(
                    ok = false,
                    message = msg.ifBlank { "Registration failed. Please check your details and try again." }
                )
            }

            val data = json.optJSONObject("receipt")
                ?: json.optJSONObject("user")
                ?: json.optJSONObject("data")
                ?: json

            val receipt = RegistrationReceiptData(
                fullName = firstNonEmpty(data.optString("full_name"), data.optString("name"), fallbackFullName),
                username = firstNonEmpty(data.optString("username"), fallbackUsername).trimStart('@'),
                email = firstNonEmpty(data.optString("email"), fallbackEmail),
                password = firstNonEmpty(data.optString("password"), fallbackPassword),
                mobile = firstNonEmpty(data.optString("mobile"), fallbackMobile),
                registeredBy = firstNonEmpty(
                    data.optString("registered_by"),
                    data.optString("referrer_name"),
                    fallbackRegisteredBy
                ),
                dateText = firstNonEmpty(data.optString("date"), data.optString("created_at"), fallbackDate),
                profilePhotoPathOrUrl = firstNonEmpty(
                    fallbackPhotoPath,
                    data.optString("profile_photo"),
                    PortalUrls.FALLBACK_LOGO
                ),
                registrationType = type,
                receiptUrl = firstNonEmpty(
                    data.optString("receipt_url"),
                    json.optString("redirect"),
                    PortalUrls.RECEIPT_PAGE
                ),
                serverMessage = msg
            )

            return RegistrationSubmitResult(
                ok = true,
                message = msg.ifBlank { "Registration completed successfully!" },
                receipt = receipt
            )
        }

        private fun parseJsonSafe(raw: String): JSONObject? {
            if (raw.isEmpty() || (!raw.trimStart().startsWith("{") && !raw.contains("{"))) return null
            val start = raw.indexOf('{')
            val end = raw.lastIndexOf('}')
            if (start < 0 || end <= start) return null
            return runCatching { JSONObject(raw.substring(start, end + 1)) }.getOrNull()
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
