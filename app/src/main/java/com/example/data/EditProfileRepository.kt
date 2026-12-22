package com.example.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.FormBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder

/**
 * Network repository wired to all endpoints of https://shrisanatanam.com/portal/edit.php.
 */
class EditProfileRepository(private val context: Context) {
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(context)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun loadEditProfile(
        fallback: DashboardProfile,
        allowReauth: Boolean = true
    ): Result<EditProfileFormData> = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(PortalUrls.EDIT_PROFILE)
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Cache-Control", "no-cache, no-store, must-revalidate")
            .header("Pragma", "no-cache")
            .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val finalPath = response.request.url.encodedPath
                val html = response.body?.string().orEmpty()
                if (EditProfileParser.isLoginRedirect(finalPath, html)) {
                    if (allowReauth && SanatanamNetworkClient.silentReauthenticateBlocking(context)) {
                        return@withContext loadEditProfile(fallback, allowReauth = false)
                    }
                    throw IllegalStateException("SESSION_EXPIRED")
                }
                EditProfileParser.parseEditPageHtml(html, fallback)
            }
        }
    }

    suspend fun checkUsername(rawUsername: String): UsernameCheckResult = withContext(Dispatchers.IO) {
        val clean = sanitizeUsername(rawUsername)
        if (clean.length < 3) {
            return@withContext UsernameCheckResult(ok = false, username = clean, message = "Min 3 chars")
        }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=check_username&u=$encoded")
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseUsernameCheck(resp.body?.string().orEmpty(), clean)
            }
        }.getOrElse {
            UsernameCheckResult(ok = false, username = clean, message = "जाँच में त्रुटि")
        }
    }

    suspend fun searchDistricts(query: String): List<EditDistrictItem> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext emptyList()
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=districts&q=$encoded")
            .get()
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseDistrictList(resp.body?.string().orEmpty())
            }
        }.getOrDefault(emptyList())
    }

    suspend fun sendEmailOtp(email: String, name: String): EditApiResult = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("sub", "send")
            .add("email", email.trim().lowercase())
            .add("name", name.trim().ifBlank { "User" })
            .build()
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=email_otp")
            .post(body)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseApiResult(
                    resp.body?.string().orEmpty(),
                    "OTP भेजने में समस्या आई (${resp.code})"
                )
            }
        }.getOrElse {
            EditApiResult(ok = false, message = "नेटवर्क त्रुटि। कृपया पुनः प्रयास करें।")
        }
    }

    suspend fun verifyEmailOtp(email: String, otp: String): EditApiResult = withContext(Dispatchers.IO) {
        val body = FormBody.Builder()
            .add("sub", "verify")
            .add("email", email.trim().lowercase())
            .add("otp", otp.trim())
            .build()
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=email_otp")
            .post(body)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()

        runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseApiResult(
                    resp.body?.string().orEmpty(),
                    "OTP सत्यापन में समस्या आई (${resp.code})"
                )
            }
        }.getOrElse {
            EditApiResult(ok = false, message = "नेटवर्क त्रुटि। कृपया पुनः प्रयास करें।")
        }
    }

    suspend fun saveProfile(
        payload: EditProfileSavePayload,
        fallbackProfile: DashboardProfile
    ): Pair<EditApiResult, DashboardProfile?> = withContext(Dispatchers.IO) {
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=save_profile")
            .post(payload.toJsonObject().toString().toRequestBody(jsonMediaType))
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", PortalUrls.EDIT_PROFILE)
            .build()

        val result = runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseApiResult(
                    resp.body?.string().orEmpty(),
                    "प्रोफ़ाइल सेव नहीं हो सकी (${resp.code})"
                )
            }
        }.getOrElse {
            EditApiResult(ok = false, message = "नेटवर्क त्रुटि। कृपया पुनः प्रयास करें।")
        }

        if (!result.ok) {
            return@withContext result to null
        }

        // Update local cached profile immediately so Dashboard stays in sync
        val updated = fallbackProfile.copy(
            naamHindi = payload.fullName.trim().ifBlank { fallbackProfile.naamHindi },
            nameEnglish = payload.fullName.trim().ifBlank { fallbackProfile.nameEnglish },
            username = sanitizeUsername(payload.username).ifBlank { fallbackProfile.username },
            bio = payload.bio.trim().take(250),
            email = payload.email.trim().lowercase().ifBlank { fallbackProfile.email },
            district = payload.districtName.trim().ifBlank { fallbackProfile.district },
            state = payload.stateName.trim().ifBlank { fallbackProfile.state },
            country = payload.countryName.trim().ifBlank { fallbackProfile.country }
        )
        SanatanamNetworkClient.saveCachedProfile(context, updated)
        result to updated
    }

    suspend fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String
    ): EditApiResult = withContext(Dispatchers.IO) {
        val json = JSONObject().apply {
            put("current_password", currentPassword)
            put("new_password", newPassword)
            put("confirm_password", confirmPassword)
        }
        val req = Request.Builder()
            .url("${PortalUrls.EDIT_PROFILE}?ajax=change_password")
            .post(json.toString().toRequestBody(jsonMediaType))
            .cacheControl(CacheControl.FORCE_NETWORK)
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .header("Referer", PortalUrls.EDIT_PROFILE)
            .build()

        val result = runCatching {
            client.newCall(req).execute().use { resp ->
                EditProfileParser.parseApiResult(
                    resp.body?.string().orEmpty(),
                    "पासवर्ड अपडेट नहीं हो सका (${resp.code})"
                )
            }
        }.getOrElse {
            EditApiResult(ok = false, message = "नेटवर्क त्रुटि। कृपया पुनः प्रयास करें।")
        }

        // Keep silent re-auth password synchronized after a successful change
        if (result.ok) {
            val savedId = SanatanamNetworkClient.prefs(context)
                .getString("persisted_auth_identifier", null).orEmpty()
            if (savedId.isNotBlank()) {
                SanatanamNetworkClient.setLoggedIn(context, savedId, newPassword)
            }
        }
        result
    }
}
