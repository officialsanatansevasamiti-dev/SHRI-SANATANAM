package com.example.data

import org.json.JSONObject

data class EditDistrictItem(
    val districtId: Int = 0,
    val districtEn: String,
    val districtHi: String = "",
    val stateEn: String,
    val stateHi: String = "",
    val countryEn: String,
    val countryHi: String = ""
)

data class EditProfileFormData(
    val fullName: String = "",
    val username: String = "",
    val identity: String = "",
    val contactNumber: String = "",
    val mobileNumber: String = "",
    val whatsappNumber: String = "",
    val bio: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val gender: String = "",
    val dateOfBirth: String = "",
    val district: String = "",
    val state: String = "",
    val country: String = "",
    val fullAddress: String = "",
    val aadhaarNumber: String = "",
    val aadhaarFrontUrl: String = "",
    val aadhaarBackUrl: String = "",
    val profileUrl: String = PortalUrls.FALLBACK_LOGO,
    val coverUrl: String = PortalUrls.FALLBACK_LOGO,
    val isMember: Boolean = false,
    val planCode: String = "sanatanam",
    val planPrice: String = "3100",
    val planTitle: String = "Sanatanam Membership",
    val isLoadedFromServer: Boolean = false
) {
    companion object {
        fun fromDashboardProfile(profile: DashboardProfile): EditProfileFormData {
            return EditProfileFormData(
                fullName = profile.displayName.takeIf { it != "सनातन सदस्य" }.orEmpty()
                    .ifBlank { profile.naamHindi.ifBlank { profile.nameEnglish } },
                username = profile.username.removePrefix("@"),
                identity = profile.identity,
                bio = profile.bio,
                email = profile.email,
                district = profile.district,
                state = profile.state,
                country = profile.country,
                profileUrl = profile.profilePhoto1x1.ifBlank { PortalUrls.FALLBACK_LOGO },
                coverUrl = profile.coverPhoto16x9.ifBlank { PortalUrls.FALLBACK_LOGO },
                isMember = profile.isSamitiUser ||
                    profile.membershipStatus.equals("active", ignoreCase = true)
            )
        }
    }
}

data class EditProfileSavePayload(
    val fullName: String,
    val username: String,
    val contactNumber: String,
    val mobileNumber: String,
    val whatsappNumber: String,
    val bio: String,
    val email: String,
    val gender: String,
    val dateOfBirth: String,
    val districtName: String,
    val stateName: String,
    val countryName: String,
    val fullAddress: String,
    val aadhaarNumber: String,
    val profileDataUrl: String = "",
    val coverDataUrl: String = "",
    val aadhaarFrontDataUrl: String = "",
    val aadhaarBackDataUrl: String = ""
) {
    fun toJsonObject(): JSONObject = JSONObject().apply {
        put("full_name", fullName.trim())
        put("username", sanitizeUsername(username))
        put("contact_number", contactNumber.trim())
        put("mobile_number", mobileNumber.trim())
        put("whatsapp_number", whatsappNumber.trim())
        put("bio", bio.trim().take(250))
        put("email", email.trim().lowercase())
        put("gender", gender.trim().lowercase())
        put("date_of_birth", dateOfBirth.trim())
        put("district_name", districtName.trim())
        put("state_name", stateName.trim())
        put("country_name", countryName.trim())
        put("full_address", fullAddress.trim())
        put("aadhaar_number", aadhaarNumber.filter { it.isDigit() }.take(12))
        put("profile_data_url", profileDataUrl)
        put("cover_data_url", coverDataUrl)
        put("aadhaar_front_data_url", aadhaarFrontDataUrl)
        put("aadhaar_back_data_url", aadhaarBackDataUrl)
    }
}

data class EditApiResult(
    val ok: Boolean,
    val message: String,
    val forgot: Boolean = false,
    val forgotUrl: String = "",
    val sessionExpired: Boolean = false
)

data class UsernameCheckResult(
    val ok: Boolean,
    val username: String,
    val message: String
)

fun sanitizeUsername(raw: String): String =
    raw.trim().lowercase().replace(Regex("[^a-z0-9_]"), "")

/**
 * Pure HTML & JSON parsers matching https://shrisanatanam.com/portal/edit.php.
 */
object EditProfileParser {

    fun isLoginRedirect(finalPath: String, html: String): Boolean {
        if (finalPath.contains("login.php", ignoreCase = true)) return true
        val looksLikeEditPage = html.contains("id=\"profileForm\"", ignoreCase = true) ||
            html.contains("id='profileForm'", ignoreCase = true) ||
            html.contains("id=\"full_name\"", ignoreCase = true)
        if (looksLikeEditPage) return false
        return html.contains("ajax=login", ignoreCase = true)
    }

    fun parseEditPageHtml(html: String, fallback: DashboardProfile): EditProfileFormData {
        val base = EditProfileFormData.fromDashboardProfile(fallback)

        val fullName = extractInputValue(html, "full_name").ifBlank { base.fullName }
        val username = extractInputValue(html, "username").ifBlank { base.username }.removePrefix("@")
        val contactNumber = extractInputValue(html, "contact_number")
        val mobileNumber = extractInputValue(html, "mobile_number")
        val whatsappNumber = extractInputValue(html, "whatsapp_number")
        val bio = extractTextareaValue(html, "bio").ifBlank { base.bio }
        val email = extractInputValue(html, "email")
            .ifBlank { extractJsString(html, "initialEmail") }
            .ifBlank { base.email }
            .trim()
            .lowercase()
        val emailVerified = Regex(
            """id=["']emailStateLabel["'][^>]*>[^<]*Verified""",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(html)

        val gender = extractSelectedOptionValue(html, "gender")
        val dateOfBirth = extractInputValue(html, "date_of_birth")
        val fullAddress = extractTextareaValue(html, "full_address")
        val aadhaarNumber = extractInputValue(html, "aadhaar_number").filter { it.isDigit() }.take(12)

        val district = extractLocStateValue(html, "district")
            .ifBlank { extractElementText(html, "lblDistrict") }
            .ifBlank { extractInputValue(html, "district_search") }
            .replace("—", "")
            .trim()
            .ifBlank { base.district }
        val state = extractLocStateValue(html, "state")
            .ifBlank { extractElementText(html, "lblState") }
            .replace("—", "")
            .trim()
            .ifBlank { base.state }
        val country = extractLocStateValue(html, "country")
            .ifBlank { extractElementText(html, "lblCountry") }
            .replace("—", "")
            .trim()
            .ifBlank { base.country }

        val profileUrl = PortalUrls.resolveAssetUrl(
            extractImgSrc(html, "profilePreview"),
            base.profileUrl
        )
        val coverUrl = PortalUrls.resolveAssetUrl(
            extractImgSrc(html, "coverPreview"),
            base.coverUrl
        )
        val aadhaarFrontRaw = extractImgSrc(html, "aadFrontPreview")
        val aadhaarBackRaw = extractImgSrc(html, "aadBackPreview")
        val aadhaarFrontUrl = if (aadhaarFrontRaw.isNotBlank()) PortalUrls.resolveAssetUrl(aadhaarFrontRaw, "") else ""
        val aadhaarBackUrl = if (aadhaarBackRaw.isNotBlank()) PortalUrls.resolveAssetUrl(aadhaarBackRaw, "") else ""

        val headerMetaMatch = Regex(
            """@[A-Za-z0-9_.-]+\s*(?:•|&bull;)\s*([A-Za-z0-9_-]+)""",
            RegexOption.IGNORE_CASE
        ).find(html)
        val identity = headerMetaMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
            .ifBlank { base.identity }

        val isMember = html.contains("Verified Member", ignoreCase = true) &&
            !html.contains("Verified Membership Available", ignoreCase = true) ||
            (html.contains("bg-emerald-600", ignoreCase = true) && html.contains("Verified Member", ignoreCase = true))

        val planPrice = Regex("""upgrade_samiti\.php[^>]*>.*?₹\s*([0-9,]+(?:\.[0-9]+)?)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
            .find(html)?.groupValues?.getOrNull(1)?.replace(",", "").orEmpty()
            .ifBlank { "3100" }
        val planCode = Regex("""Code:\s*<strong>([^<]+)</strong>""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtml).orEmpty()
            .ifBlank { "sanatanam" }
        val planTitle = Regex("""<div[^>]*text-sm font-bold[^>]*>([^<]+?)\s*(?:—|&mdash;|-)\s*₹""", RegexOption.IGNORE_CASE)
            .find(html)?.groupValues?.getOrNull(1)?.let(::decodeHtml).orEmpty()
            .ifBlank { "Sanatanam Membership" }

        return EditProfileFormData(
            fullName = fullName,
            username = username,
            identity = identity,
            contactNumber = contactNumber,
            mobileNumber = mobileNumber,
            whatsappNumber = whatsappNumber,
            bio = bio,
            email = email,
            emailVerified = emailVerified,
            gender = gender,
            dateOfBirth = dateOfBirth,
            district = district,
            state = state,
            country = country,
            fullAddress = fullAddress,
            aadhaarNumber = aadhaarNumber,
            aadhaarFrontUrl = aadhaarFrontUrl,
            aadhaarBackUrl = aadhaarBackUrl,
            profileUrl = profileUrl,
            coverUrl = coverUrl,
            isMember = isMember,
            planCode = planCode,
            planPrice = planPrice,
            planTitle = planTitle,
            isLoadedFromServer = true
        )
    }

    fun parseDistrictList(rawJson: String): List<EditDistrictItem> {
        val obj = parseJsonSafe(rawJson) ?: return emptyList()
        if (!obj.optBoolean("ok", false)) return emptyList()
        val arr = obj.optJSONArray("list") ?: return emptyList()
        val list = mutableListOf<EditDistrictItem>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val distEn = item.optString("district_en").trim()
            if (distEn.isEmpty()) continue
            list.add(
                EditDistrictItem(
                    districtId = item.optInt("district_id", 0),
                    districtEn = distEn,
                    districtHi = item.optString("district_hi").trim(),
                    stateEn = item.optString("state_en").trim(),
                    stateHi = item.optString("state_hi").trim(),
                    countryEn = item.optString("country_en").trim(),
                    countryHi = item.optString("country_hi").trim()
                )
            )
        }
        return list
    }

    fun parseUsernameCheck(rawJson: String, requested: String): UsernameCheckResult {
        val obj = parseJsonSafe(rawJson)
            ?: return UsernameCheckResult(ok = false, username = requested, message = "Error")
        return UsernameCheckResult(
            ok = obj.optBoolean("ok", false),
            username = obj.optString("username", requested).ifBlank { requested },
            message = obj.optString("msg", obj.optString("message", ""))
        )
    }

    fun parseApiResult(rawJson: String, defaultError: String): EditApiResult {
        val obj = parseJsonSafe(rawJson)
            ?: return EditApiResult(ok = false, message = defaultError)
        val ok = obj.optBoolean("ok", false) || obj.optBoolean("success", false)
        val msg = obj.optString("msg", obj.optString("message", "")).trim()
        val forgot = obj.optBoolean("forgot", false)
        val forgotUrl = obj.optString("forgot_url", "")
        val sessionExpired = !ok && (msg.contains("Session समाप्त", ignoreCase = true) ||
            msg.contains("दोबारा लॉगिन", ignoreCase = true))
        return EditApiResult(
            ok = ok,
            message = msg.ifBlank { if (ok) "सफलतापूर्वक अपडेट हो गया।" else defaultError },
            forgot = forgot,
            forgotUrl = forgotUrl,
            sessionExpired = sessionExpired
        )
    }

    private fun parseJsonSafe(raw: String): JSONObject? {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching { JSONObject(trimmed.substring(start, end + 1)) }.getOrNull()
    }

    private fun extractInputValue(html: String, id: String): String {
        val tagRegex = Regex("""<input\b[^>]*\bid\s*=\s*["']${Regex.escape(id)}["'][^>]*>""", RegexOption.IGNORE_CASE)
        val tag = tagRegex.find(html)?.value ?: return ""
        val valRegex = Regex("""\bvalue\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        return decodeHtml(valRegex.find(tag)?.groupValues?.getOrNull(1).orEmpty())
    }

    private fun extractTextareaValue(html: String, id: String): String {
        val regex = Regex(
            """<textarea\b[^>]*\bid\s*=\s*["']${Regex.escape(id)}["'][^>]*>(.*?)</textarea>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        return decodeHtml(regex.find(html)?.groupValues?.getOrNull(1).orEmpty())
    }

    private fun extractSelectedOptionValue(html: String, selectId: String): String {
        val selectRegex = Regex(
            """<select\b[^>]*\bid\s*=\s*["']${Regex.escape(selectId)}["'][^>]*>(.*?)</select>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        val body = selectRegex.find(html)?.groupValues?.getOrNull(1) ?: return ""
        val optRegex = Regex("""<option\b[^>]*\bselected\b[^>]*>""", RegexOption.IGNORE_CASE)
        val selectedTag = optRegex.find(body)?.value ?: return ""
        val valMatch = Regex("""\bvalue\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
            .find(selectedTag)?.groupValues?.getOrNull(1).orEmpty()
        return decodeHtml(valMatch)
    }

    private fun extractImgSrc(html: String, id: String): String {
        val tagRegex = Regex("""<img\b[^>]*\bid\s*=\s*["']${Regex.escape(id)}["'][^>]*>""", RegexOption.IGNORE_CASE)
        val tag = tagRegex.find(html)?.value ?: return ""
        val srcRegex = Regex("""\bsrc\s*=\s*["']([^"']*)["']""", RegexOption.IGNORE_CASE)
        return decodeHtml(srcRegex.find(tag)?.groupValues?.getOrNull(1).orEmpty())
    }

    private fun extractElementText(html: String, id: String): String {
        val regex = Regex(
            """\bid\s*=\s*["']${Regex.escape(id)}["'][^>]*>(.*?)</""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        return decodeHtml(
            regex.find(html)?.groupValues?.getOrNull(1).orEmpty()
                .replace(Regex("""<[^>]+>"""), "")
        )
    }

    private fun extractLocStateValue(html: String, key: String): String {
        val block = Regex(
            """const\s+locState\s*=\s*\{(.*?)\}""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        ).find(html)?.groupValues?.getOrNull(1) ?: return ""
        return extractJsString(block, key)
    }

    private fun extractJsString(source: String, key: String): String {
        val match = Regex(
            """\b${Regex.escape(key)}\s*[:=]\s*["']([^"']*)["']""",
            RegexOption.IGNORE_CASE
        ).find(source)
        return decodeHtml(match?.groupValues?.getOrNull(1).orEmpty())
    }

    internal fun decodeHtml(raw: String): String = raw
        .replace("&amp;", "&")
        .replace("&quot;", "\"")
        .replace("&#039;", "'")
        .replace("&#39;", "'")
        .replace("&apos;", "'")
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&nbsp;", " ")
        .trim()
}
