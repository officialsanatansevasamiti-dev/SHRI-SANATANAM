package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale

data class PersonalizedLogoSyncResult(
    val ok: Boolean,
    val message: String,
    val effectiveBranding: EffectiveBrandingState
)

/**
 * Manages per-user personalized Isht Devta logo preference, server API sync
 * (`/app/personalized_logo_api.php`), expiry/logout revert enforcement, and
 * first-time Granthalay shortcut prompt persistence.
 */
object PersonalizedLogoStore {
    private const val PREFS_NAME = "sanatanam_personalized_logo_v1"
    private const val KEY_ACTIVE_USER_KEY = "active_user_key"
    private const val KEY_DEITY_PREFIX = "user_deity_"
    private const val KEY_ACTIVATED_AT_PREFIX = "user_logo_activated_at_"
    private const val KEY_GRANTHALAY_PROMPT_ANSWERED = "granthalay_home_prompt_answered_v1"
    private const val KEY_GRANTHALAY_SHORTCUT_ADDED = "granthalay_home_shortcut_added_v1"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun userKeyFor(profile: DashboardProfile?): String {
        if (profile == null) return ""
        val raw = profile.identity.trim()
            .ifBlank { profile.username.trim() }
            .ifBlank { profile.email.trim() }
        return raw.lowercase(Locale.ROOT)
    }

    fun getActiveUserKey(context: Context): String =
        prefs(context).getString(KEY_ACTIVE_USER_KEY, "").orEmpty()

    fun getSavedDeityForUser(context: Context, userKey: String): String {
        if (userKey.isBlank()) return ""
        return prefs(context).getString("$KEY_DEITY_PREFIX$userKey", "").orEmpty()
    }

    fun getSavedActivatedAtForUser(context: Context, userKey: String): String {
        if (userKey.isBlank()) return ""
        return prefs(context).getString("$KEY_ACTIVATED_AT_PREFIX$userKey", "").orEmpty()
    }

    fun saveDeityForUser(
        context: Context,
        userKey: String,
        deityCode: String,
        activatedAt: String = ""
    ) {
        if (userKey.isBlank()) return
        prefs(context).edit().apply {
            putString(KEY_ACTIVE_USER_KEY, userKey)
            if (deityCode.isBlank()) {
                remove("$KEY_DEITY_PREFIX$userKey")
                remove("$KEY_ACTIVATED_AT_PREFIX$userKey")
            } else {
                putString("$KEY_DEITY_PREFIX$userKey", deityCode)
                if (activatedAt.isNotBlank()) {
                    putString("$KEY_ACTIVATED_AT_PREFIX$userKey", activatedAt)
                }
            }
            apply()
        }
    }

    fun clearActiveSessionBranding(context: Context) {
        prefs(context).edit()
            .remove(KEY_ACTIVE_USER_KEY)
            .apply()
    }

    fun resolveCurrentBranding(
        context: Context,
        profile: DashboardProfile? = SanatanamNetworkClient.loadCachedProfile(context),
        isLoggedIn: Boolean = SanatanamNetworkClient.isLoggedIn(context),
        nowMs: Long = System.currentTimeMillis()
    ): EffectiveBrandingState {
        val safeProfile = profile ?: DashboardProfile()
        val key = userKeyFor(safeProfile).ifBlank { getActiveUserKey(context) }
        val savedForUser = if (isLoggedIn && key.isNotBlank()) {
            getSavedDeityForUser(context, key)
        } else {
            ""
        }
        return MembershipPersonalizationPolicy.resolveEffectiveBranding(
            profile = safeProfile,
            savedDeityCodeOrUrl = savedForUser,
            isLoggedIn = isLoggedIn,
            nowMs = nowMs
        )
    }

    // ---- First-Time Granthalay App Shortcut Prompt ----

    fun hasRespondedToGranthalayPrompt(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRANTHALAY_PROMPT_ANSWERED, false)

    fun markGranthalayPromptResponded(context: Context, accepted: Boolean) {
        prefs(context).edit().apply {
            putBoolean(KEY_GRANTHALAY_PROMPT_ANSWERED, true)
            if (accepted) putBoolean(KEY_GRANTHALAY_SHORTCUT_ADDED, true)
            apply()
        }
    }

    fun isGranthalayShortcutMarkedAdded(context: Context): Boolean =
        prefs(context).getBoolean(KEY_GRANTHALAY_SHORTCUT_ADDED, false)

    fun setGranthalayShortcutAdded(context: Context, added: Boolean) {
        prefs(context).edit()
            .putBoolean(KEY_GRANTHALAY_SHORTCUT_ADDED, added)
            .apply()
    }
}

class PersonalizedLogoRepository(private val context: Context) {
    private val appContext: Context = context.applicationContext
    private val client: OkHttpClient = SanatanamNetworkClient.okHttpClient(appContext)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    /**
     * Fetches server-side personalized logo state (`/app/personalized_logo_api.php`) if available,
     * falling back gracefully to dashboard profile evaluation when endpoint is offline or unauthenticated.
     */
    suspend fun syncFromServerAndResolve(profileHint: DashboardProfile? = null): EffectiveBrandingState =
        withContext(Dispatchers.IO) {
            val isLoggedIn = SanatanamNetworkClient.isLoggedIn(appContext)
            var currentProfile = profileHint ?: SanatanamNetworkClient.loadCachedProfile(appContext) ?: DashboardProfile()
            val activeKey = PersonalizedLogoStore.userKeyFor(currentProfile)
            if (isLoggedIn && activeKey.isNotBlank()) {
                val prevActive = PersonalizedLogoStore.getActiveUserKey(appContext)
                if (prevActive.isNotBlank() && prevActive != activeKey) {
                    // Switched user accounts cleanly — never inherit previous account's branding
                    PersonalizedLogoStore.clearActiveSessionBranding(appContext)
                }
                PersonalizedLogoStore.saveDeityForUser(
                    appContext,
                    activeKey,
                    PersonalizedLogoStore.getSavedDeityForUser(appContext, activeKey)
                )
            }

            if (isLoggedIn) {
                val remoteJson = fetchPreferenceJsonWithReauth()
                if (remoteJson != null) {
                    val dataObj = remoteJson.optJSONObject("data") ?: remoteJson
                    val updatedProfile = mergeServerProfileFields(currentProfile, dataObj)
                    currentProfile = updatedProfile
                    SanatanamNetworkClient.saveCachedProfile(appContext, updatedProfile)

                    val userKey = PersonalizedLogoStore.userKeyFor(updatedProfile)
                    val serverEligible = dataObj.optBoolean("eligible", true)
                    val serverDeity = dataObj.optString("selected_deity", "").trim()
                    val serverLogoUrl = dataObj.optString("selected_logo", "").trim()
                    val option = IshtDevtaOption.fromCodeOrUrl(serverDeity.ifBlank { serverLogoUrl })
                    if (userKey.isNotBlank() && dataObj.has("selected_deity")) {
                        PersonalizedLogoStore.saveDeityForUser(
                            context = appContext,
                            userKey = userKey,
                            deityCode = if (serverEligible && option != null) option.code else "",
                            activatedAt = dataObj.optString("logo_activated_at", "")
                        )
                    }
                    if (dataObj.optBoolean("granthalay_shortcut_enabled", false)) {
                        PersonalizedLogoStore.setGranthalayShortcutAdded(appContext, true)
                    }
                } else {
                    // Server dashboard also may provide selected_deity; store it for this user
                    val option = IshtDevtaOption.fromCodeOrUrl(
                        currentProfile.selectedDeityCode.ifBlank { currentProfile.selectedDeityLogoUrl }
                    )
                    if (activeKey.isNotBlank() && option != null) {
                        val eligibility = MembershipPersonalizationPolicy.evaluateEligibility(currentProfile, true)
                        if (eligibility.isEligible) {
                            PersonalizedLogoStore.saveDeityForUser(
                                appContext,
                                activeKey,
                                option.code,
                                currentProfile.logoActivatedAt
                            )
                        }
                    }
                }
            }

            PersonalizedLogoStore.resolveCurrentBranding(
                context = appContext,
                profile = currentProfile,
                isLoggedIn = isLoggedIn
            )
        }

    /**
     * Saves or resets the user's selected Isht Devta logo.
     * Enforces local + backend verified membership eligibility.
     */
    suspend fun saveSelectedIshtDevta(
        option: IshtDevtaOption?,
        profile: DashboardProfile
    ): PersonalizedLogoSyncResult = withContext(Dispatchers.IO) {
        val isLoggedIn = SanatanamNetworkClient.isLoggedIn(appContext)
        val eligibility = MembershipPersonalizationPolicy.evaluateEligibility(profile, isLoggedIn = isLoggedIn)
        if (!eligibility.isEligible) {
            val defaultBranding = MembershipPersonalizationPolicy.resolveEffectiveBranding(
                profile = profile,
                savedDeityCodeOrUrl = null,
                isLoggedIn = isLoggedIn
            )
            return@withContext PersonalizedLogoSyncResult(
                ok = false,
                message = eligibility.reasonHi,
                effectiveBranding = defaultBranding
            )
        }

        val userKey = PersonalizedLogoStore.userKeyFor(profile)
        val payload = JSONObject().apply {
            put("action", if (option == null) "reset_logo" else "set_logo")
            put("selected_deity", option?.code ?: "")
            put("selected_logo", option?.logoUrl ?: "")
            put("identity", profile.identity)
        }

        val serverResponse = postPreferenceJsonWithReauth(payload)
        if (serverResponse != null && serverResponse.has("ok") && !serverResponse.optBoolean("ok", true)) {
            val msg = serverResponse.optString("message").ifBlank {
                "सर्वर सत्यापन असफल रहा। कृपया सदस्यता स्थिति जांचें।"
            }
            // If server explicitly denied due to membership expiry/ineligibility, revert local state
            if (serverResponse.optBoolean("revert_to_default", false)) {
                PersonalizedLogoStore.saveDeityForUser(appContext, userKey, "")
            }
            return@withContext PersonalizedLogoSyncResult(
                ok = false,
                message = msg,
                effectiveBranding = PersonalizedLogoStore.resolveCurrentBranding(appContext, profile, isLoggedIn)
            )
        }

        val nowIso = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            .format(java.util.Date())
        val finalDeityCode = option?.code.orEmpty()
        if (userKey.isNotBlank()) {
            PersonalizedLogoStore.saveDeityForUser(
                context = appContext,
                userKey = userKey,
                deityCode = finalDeityCode,
                activatedAt = if (option != null) nowIso else ""
            )
        }

        val updatedProfile = profile.copy(
            selectedDeityCode = finalDeityCode,
            selectedDeityLogoUrl = option?.logoUrl.orEmpty(),
            logoActivatedAt = if (option != null) nowIso else ""
        )
        SanatanamNetworkClient.saveCachedProfile(appContext, updatedProfile)

        if (option != null) {
            SanatanamNetworkClient.preloadImages(appContext, option.logoUrl)
        }

        val effective = MembershipPersonalizationPolicy.resolveEffectiveBranding(
            profile = updatedProfile,
            savedDeityCodeOrUrl = finalDeityCode,
            isLoggedIn = isLoggedIn
        )
        val successMsg = if (option != null) {
            "🙏 ${option.titleBadge} सफलतापूर्वक सक्रिय हो गया!"
        } else {
            "डिफ़ॉल्ट श्री सनातनम् लोगो पुनः सक्रिय कर दिया गया है।"
        }

        PersonalizedLogoSyncResult(
            ok = true,
            message = successMsg,
            effectiveBranding = effective
        )
    }

    suspend fun syncGranthalayShortcutEnabled(enabled: Boolean) = withContext(Dispatchers.IO) {
        PersonalizedLogoStore.setGranthalayShortcutAdded(appContext, enabled)
        if (!SanatanamNetworkClient.isLoggedIn(appContext)) return@withContext
        val payload = JSONObject().apply {
            put("action", "set_granthalay_shortcut")
            put("granthalay_shortcut_enabled", enabled)
        }
        postPreferenceJsonWithReauth(payload)
        SanatanamNetworkClient.loadCachedProfile(appContext)?.let { cached ->
            SanatanamNetworkClient.saveCachedProfile(
                appContext,
                cached.copy(granthalayShortcutEnabled = enabled)
            )
        }
    }

    private fun fetchPreferenceJsonWithReauth(): JSONObject? {
        val first = executeGetJson()
        if (first != null) return first
        if (SanatanamNetworkClient.silentReauthenticateBlocking(appContext)) {
            return executeGetJson()
        }
        return null
    }

    private fun postPreferenceJsonWithReauth(payload: JSONObject): JSONObject? {
        val first = executePostJson(payload)
        if (first != null) return first
        if (SanatanamNetworkClient.silentReauthenticateBlocking(appContext)) {
            return executePostJson(payload)
        }
        return null
    }

    private fun executeGetJson(): JSONObject? {
        val req = Request.Builder()
            .url(PortalUrls.PERSONALIZED_LOGO_API)
            .get()
            .header("Accept", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty().trim()
                if (!raw.startsWith("{")) return@use null
                JSONObject(raw)
            }
        }.getOrNull()
    }

    private fun executePostJson(payload: JSONObject): JSONObject? {
        val req = Request.Builder()
            .url(PortalUrls.PERSONALIZED_LOGO_API)
            .post(payload.toString().toRequestBody(jsonMediaType))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("X-Requested-With", "XMLHttpRequest")
            .build()
        return runCatching {
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@use null
                val raw = resp.body?.string().orEmpty().trim()
                if (!raw.startsWith("{")) return@use null
                JSONObject(raw)
            }
        }.getOrNull()
    }

    private fun mergeServerProfileFields(base: DashboardProfile, dataObj: JSONObject): DashboardProfile {
        val status = dataObj.optString("membership_status").trim().ifBlank { base.membershipStatus }
        val planCode = dataObj.optString("current_plan_code").trim()
            .ifBlank { dataObj.optString("plan_code").trim() }
            .ifBlank { base.currentPlanCode }
        val planTitle = dataObj.optString("plan_title").trim().ifBlank { base.membershipLabel }
        val expiresAt = dataObj.optString("membership_expires_at").trim().ifBlank { base.membershipExpiresAt }
        val verified = if (dataObj.has("verified")) dataObj.optBoolean("verified", base.isVerified) else base.isVerified
        val deity = dataObj.optString("selected_deity").trim().ifBlank { base.selectedDeityCode }
        val logo = PortalUrls.resolveAssetUrl(dataObj.optString("selected_logo").trim(), base.selectedDeityLogoUrl)
        val activatedAt = dataObj.optString("logo_activated_at").trim().ifBlank { base.logoActivatedAt }
        val glShortcut = if (dataObj.has("granthalay_shortcut_enabled")) {
            dataObj.optBoolean("granthalay_shortcut_enabled", base.granthalayShortcutEnabled)
        } else {
            base.granthalayShortcutEnabled
        }
        return base.copy(
            membershipStatus = status,
            currentPlanCode = planCode,
            membershipLabel = planTitle,
            membershipExpiresAt = expiresAt,
            isVerified = verified,
            selectedDeityCode = deity,
            selectedDeityLogoUrl = logo,
            logoActivatedAt = activatedAt,
            granthalayShortcutEnabled = glShortcut
        )
    }
}
