package com.example.data

import android.content.Context
import okhttp3.Cookie
import org.json.JSONArray
import org.json.JSONObject

data class SavedAccountSession(
    val accountKey: String,
    val username: String,
    val identity: String,
    val email: String,
    val displayName: String,
    val photoUrl: String,
    val authIdentifier: String,
    val authPassword: String,
    val cookiesJson: String,
    val profileJson: String,
    val walletJson: String = "",
    val lastUsedAtMs: Long
)

data class AccountVaultSaveResult(
    val saved: Boolean,
    val limitReached: Boolean = false,
    val totalCount: Int = 0
)

/**
 * Multi-account session vault supporting up to [MAX_SAVED_ACCOUNTS] (10) simultaneously
 * logged-in Shri Sanatanam accounts on one device.
 *
 * Each account keeps its own isolated OkHttp cookie snapshot, cached DashboardProfile,
 * and credentials so switching accounts swaps the active session instantaneously and
 * logging out removes ONLY the active account.
 */
object AccountVault {
    const val MAX_SAVED_ACCOUNTS = 10

    private const val KEY_VAULT_JSON = "saved_accounts_vault_v1"
    private const val KEY_ACTIVE_KEY = "active_account_key_v1"

    private fun prefs(context: Context) = SanatanamNetworkClient.prefs(context)

    fun computeAccountKey(
        profile: DashboardProfile?,
        authIdentifier: String = ""
    ): String {
        val raw = profile?.username?.takeIf { it.isNotBlank() && it != "sanatan_member" }
            ?: profile?.identity?.takeIf { it.isNotBlank() }
            ?: profile?.email?.takeIf { it.isNotBlank() }
            ?: authIdentifier.takeIf { it.isNotBlank() }
            ?: return ""
        return raw.trim().trimStart('@').lowercase()
    }

    fun getActiveAccountKey(context: Context): String {
        migrateLegacySessionIfNeeded(context)
        return prefs(context).getString(KEY_ACTIVE_KEY, "").orEmpty()
    }

    fun isMatchingActiveAccount(context: Context, profile: DashboardProfile?): Boolean {
        if (profile == null) return false
        val activeKey = getActiveAccountKey(context)
        if (activeKey.isBlank()) return true
        val candidateKey = computeAccountKey(profile)
        return candidateKey.isNotBlank() && candidateKey.equals(activeKey, ignoreCase = true)
    }

    fun getSavedAccounts(context: Context): List<SavedAccountSession> {
        migrateLegacySessionIfNeeded(context)
        return readAllRaw(context).sortedByDescending { it.lastUsedAtMs }
    }

    fun count(context: Context): Int = getSavedAccounts(context).size

    fun canAddAnotherAccount(context: Context, candidateKey: String = ""): Boolean {
        val list = getSavedAccounts(context)
        if (candidateKey.isNotBlank() && list.any { it.accountKey == candidateKey.lowercase() }) {
            return true
        }
        return list.size < MAX_SAVED_ACCOUNTS
    }

    /**
     * Migrates a pre-existing single-account session seamlessly into the vault
     * so upgrading users keep their logged-in account automatically.
     */
    private fun migrateLegacySessionIfNeeded(context: Context) {
        val p = prefs(context)
        val existingRaw = p.getString(KEY_VAULT_JSON, null)
        if (!existingRaw.isNullOrBlank()) return
        if (!SanatanamNetworkClient.isLoggedIn(context)) return
        val profile = SanatanamNetworkClient.loadCachedProfile(context) ?: return
        val authId = p.getString("persisted_auth_identifier", "").orEmpty()
        val authPass = p.getString("persisted_auth_password", "").orEmpty()
        val key = computeAccountKey(profile, authId)
        if (key.isBlank()) return

        val cookiesJson = SanatanamNetworkClient.cookieJar(context).exportCookiesJson()
        val walletJson = p.getString("cached_wallet_json", "").orEmpty()
        val session = SavedAccountSession(
            accountKey = key,
            username = profile.username,
            identity = profile.identity,
            email = profile.email,
            displayName = profile.displayName.ifBlank { profile.username },
            photoUrl = profile.profilePhoto1x1,
            authIdentifier = authId.ifBlank { profile.username.ifBlank { profile.email } },
            authPassword = authPass,
            cookiesJson = cookiesJson,
            profileJson = SanatanamNetworkClient.encodeProfileJson(profile),
            walletJson = walletJson,
            lastUsedAtMs = System.currentTimeMillis()
        )
        writeAllRaw(context, listOf(session))
        p.edit().putString(KEY_ACTIVE_KEY, key).apply()
    }

    /**
     * Snapshots the currently active account's latest cookies and profile back into the vault.
     */
    @Synchronized
    fun snapshotActiveSession(context: Context) {
        migrateLegacySessionIfNeeded(context)
        val p = prefs(context)
        val activeKey = p.getString(KEY_ACTIVE_KEY, "").orEmpty()
        val profile = SanatanamNetworkClient.loadCachedProfile(context) ?: return
        if (!SanatanamNetworkClient.isLoggedIn(context)) return

        val key = activeKey.ifBlank { computeAccountKey(profile, p.getString("persisted_auth_identifier", "").orEmpty()) }
        if (key.isBlank()) return

        val cookiesJson = SanatanamNetworkClient.cookieJar(context).exportCookiesJson()
        val walletJson = p.getString("cached_wallet_json", "").orEmpty()
        val authId = p.getString("persisted_auth_identifier", "").orEmpty()
        val authPass = p.getString("persisted_auth_password", "").orEmpty()
        val existingList = readAllRaw(context).toMutableList()
        val idx = existingList.indexOfFirst { it.accountKey == key || matchesProfile(it, profile) }

        val updated = SavedAccountSession(
            accountKey = if (idx >= 0) existingList[idx].accountKey else key,
            username = profile.username.ifBlank { if (idx >= 0) existingList[idx].username else "" },
            identity = profile.identity.ifBlank { if (idx >= 0) existingList[idx].identity else "" },
            email = profile.email.ifBlank { if (idx >= 0) existingList[idx].email else "" },
            displayName = profile.displayName.ifBlank { if (idx >= 0) existingList[idx].displayName else key },
            photoUrl = profile.profilePhoto1x1.ifBlank { if (idx >= 0) existingList[idx].photoUrl else PortalUrls.FALLBACK_LOGO },
            authIdentifier = authId.ifBlank { if (idx >= 0) existingList[idx].authIdentifier else key },
            authPassword = authPass.ifEmpty { if (idx >= 0) existingList[idx].authPassword else "" },
            cookiesJson = if (cookiesJson.length > 2) cookiesJson else if (idx >= 0) existingList[idx].cookiesJson else "[]",
            profileJson = SanatanamNetworkClient.encodeProfileJson(profile),
            walletJson = walletJson.ifBlank { if (idx >= 0) existingList[idx].walletJson else "" },
            lastUsedAtMs = System.currentTimeMillis()
        )
        if (idx >= 0) {
            existingList[idx] = updated
        } else if (existingList.size < MAX_SAVED_ACCOUNTS) {
            existingList.add(updated)
        }
        writeAllRaw(context, existingList)
        p.edit().putString(KEY_ACTIVE_KEY, updated.accountKey).apply()
    }

    /**
     * Adds or updates an account in the vault and immediately activates it.
     * Enforces [MAX_SAVED_ACCOUNTS] = 10 unique accounts.
     */
    @Synchronized
    fun upsertAndActivate(
        context: Context,
        profile: DashboardProfile,
        authIdentifier: String,
        authPassword: String,
        cookies: List<Cookie>? = null
    ): AccountVaultSaveResult {
        migrateLegacySessionIfNeeded(context)
        val p = prefs(context)
        val key = computeAccountKey(profile, authIdentifier)
        if (key.isBlank()) {
            return AccountVaultSaveResult(saved = false, totalCount = readAllRaw(context).size)
        }

        val list = readAllRaw(context).toMutableList()
        val existingIdx = list.indexOfFirst { it.accountKey == key || matchesProfile(it, profile) }

        if (existingIdx < 0 && list.size >= MAX_SAVED_ACCOUNTS) {
            return AccountVaultSaveResult(saved = false, limitReached = true, totalCount = list.size)
        }

        val cookieJson = if (cookies != null) {
            PersistentCookieJar.serializeCookies(cookies)
        } else {
            SanatanamNetworkClient.cookieJar(context).exportCookiesJson()
        }

        val resolvedAuthId = authIdentifier.trim().ifBlank {
            if (existingIdx >= 0) list[existingIdx].authIdentifier else profile.username.ifBlank { profile.email }
        }
        val resolvedPass = authPassword.ifEmpty {
            if (existingIdx >= 0) list[existingIdx].authPassword else ""
        }

        val entry = SavedAccountSession(
            accountKey = key,
            username = profile.username,
            identity = profile.identity,
            email = profile.email,
            displayName = profile.displayName.ifBlank { profile.username.ifBlank { resolvedAuthId } },
            photoUrl = profile.profilePhoto1x1.ifBlank { PortalUrls.FALLBACK_LOGO },
            authIdentifier = resolvedAuthId,
            authPassword = resolvedPass,
            cookiesJson = cookieJson,
            profileJson = SanatanamNetworkClient.encodeProfileJson(profile),
            walletJson = if (existingIdx >= 0) list[existingIdx].walletJson else "",
            lastUsedAtMs = System.currentTimeMillis()
        )

        if (existingIdx >= 0) {
            list[existingIdx] = entry
        } else {
            list.add(entry)
        }
        writeAllRaw(context, list)

        // Isolate session strictly for the newly activated account
        SanatanamNetworkClient.bumpSessionEpoch()
        SanatanamNetworkClient.cancelPendingNetworkCalls()
        SangamRepository.clearCachedAccountIds()
        if (cookies != null) {
            SanatanamNetworkClient.cookieJar(context).replaceAll(cookies)
        }
        SanatanamNetworkClient.cachedProfile = null
        SanatanamNetworkClient.cachedWallet = null
        val edit = p.edit()
            .putString(KEY_ACTIVE_KEY, entry.accountKey)
            .remove("cached_wallet_json")
        if (entry.walletJson.isNotBlank()) {
            edit.putString("cached_wallet_json", entry.walletJson)
            SanatanamNetworkClient.cachedWallet = SanatanamNetworkClient.decodeWalletJson(entry.walletJson)
        }
        edit.commit()

        SanatanamNetworkClient.saveCachedProfile(context, profile)
        SanatanamNetworkClient.setLoggedIn(context, resolvedAuthId, resolvedPass)
        SanatanamNetworkClient.syncCookiesToWebView(context, clearFirst = true)

        return AccountVaultSaveResult(saved = true, limitReached = false, totalCount = list.size)
    }

    /**
     * Switches the active app session to [targetAccountKey].
     * Snapshots the current account first so switching back preserves it cleanly.
     */
    @Synchronized
    fun switchToAccount(context: Context, targetAccountKey: String): DashboardProfile? {
        snapshotActiveSession(context)
        val p = prefs(context)
        val list = readAllRaw(context).toMutableList()
        val idx = list.indexOfFirst { it.accountKey.equals(targetAccountKey, ignoreCase = true) }
        if (idx < 0) return null

        val target = list[idx].copy(lastUsedAtMs = System.currentTimeMillis())
        list[idx] = target
        writeAllRaw(context, list)

        // Cancel in-flight requests and bump epoch BEFORE swapping cookies/caches
        SanatanamNetworkClient.bumpSessionEpoch()
        SanatanamNetworkClient.cancelPendingNetworkCalls()
        SangamRepository.clearCachedAccountIds()

        val cookies = PersistentCookieJar.deserializeCookies(target.cookiesJson)
        SanatanamNetworkClient.cookieJar(context).replaceAll(cookies)
        SanatanamNetworkClient.cachedProfile = null
        SanatanamNetworkClient.cachedWallet = null

        val restoredWallet = SanatanamNetworkClient.decodeWalletJson(target.walletJson)
        val edit = p.edit()
            .putString(KEY_ACTIVE_KEY, target.accountKey)
            .remove("cached_wallet_json")
        if (restoredWallet != null) {
            edit.putString("cached_wallet_json", target.walletJson)
            SanatanamNetworkClient.cachedWallet = restoredWallet
        }
        edit.commit()

        val baseProfile = SanatanamNetworkClient.decodeProfileJson(target.profileJson) ?: DashboardProfile(
            identity = target.identity,
            email = target.email,
            naamHindi = target.displayName,
            nameEnglish = target.displayName,
            username = target.username,
            profilePhoto1x1 = target.photoUrl
        )
        val profile = if (restoredWallet != null) {
            baseProfile.copy(inrWallet = restoredWallet.balanceFormatted)
        } else {
            baseProfile
        }
        SanatanamNetworkClient.saveCachedProfile(context, profile)
        SanatanamNetworkClient.setLoggedIn(context, target.authIdentifier, target.authPassword)
        SanatanamNetworkClient.syncCookiesToWebView(context, clearFirst = true)
        return profile
    }

    /**
     * Removes ONLY the currently active account from the vault.
     * If other saved accounts remain, seamlessly activates the most recently used one and returns its profile.
     * Otherwise clears session completely and returns null.
     */
    @Synchronized
    fun removeActiveAccountOnLogout(context: Context): DashboardProfile? {
        migrateLegacySessionIfNeeded(context)
        val p = prefs(context)
        val activeKey = p.getString(KEY_ACTIVE_KEY, "").orEmpty()
        val list = readAllRaw(context).toMutableList()
        if (activeKey.isNotBlank()) {
            list.removeAll { it.accountKey.equals(activeKey, ignoreCase = true) }
        } else {
            val cached = SanatanamNetworkClient.loadCachedProfile(context)
            val fallbackKey = computeAccountKey(cached)
            if (fallbackKey.isNotBlank()) {
                list.removeAll { it.accountKey.equals(fallbackKey, ignoreCase = true) }
            }
        }
        writeAllRaw(context, list)

        SanatanamNetworkClient.bumpSessionEpoch()
        SanatanamNetworkClient.cancelPendingNetworkCalls()
        SangamRepository.clearCachedAccountIds()

        val next = list.maxByOrNull { it.lastUsedAtMs }
        if (next != null) {
            val cookies = PersistentCookieJar.deserializeCookies(next.cookiesJson)
            SanatanamNetworkClient.cookieJar(context).replaceAll(cookies)
            SanatanamNetworkClient.cachedProfile = null
            SanatanamNetworkClient.cachedWallet = null
            val restoredWallet = SanatanamNetworkClient.decodeWalletJson(next.walletJson)
            val edit = p.edit()
                .putString(KEY_ACTIVE_KEY, next.accountKey)
                .remove("cached_wallet_json")
            if (restoredWallet != null) {
                edit.putString("cached_wallet_json", next.walletJson)
                SanatanamNetworkClient.cachedWallet = restoredWallet
            }
            edit.commit()
            val baseProfile = SanatanamNetworkClient.decodeProfileJson(next.profileJson) ?: DashboardProfile(
                identity = next.identity,
                email = next.email,
                naamHindi = next.displayName,
                nameEnglish = next.displayName,
                username = next.username,
                profilePhoto1x1 = next.photoUrl
            )
            val profile = if (restoredWallet != null) {
                baseProfile.copy(inrWallet = restoredWallet.balanceFormatted)
            } else {
                baseProfile
            }
            SanatanamNetworkClient.saveCachedProfile(context, profile)
            SanatanamNetworkClient.setLoggedIn(context, next.authIdentifier, next.authPassword)
            SanatanamNetworkClient.syncCookiesToWebView(context, clearFirst = true)
            return profile
        }

        SanatanamNetworkClient.cookieJar(context).clear()
        SanatanamNetworkClient.clearSessionCache(context)
        p.edit().remove(KEY_ACTIVE_KEY).commit()
        return null
    }

    /**
     * Removes a specific account by key. If it was the active account, activates the next available
     * account or clears session completely. Returns Pair(wasActive, nextActiveProfileOrNull).
     */
    @Synchronized
    fun removeAccountByKey(context: Context, accountKey: String): Pair<Boolean, DashboardProfile?> {
        migrateLegacySessionIfNeeded(context)
        val p = prefs(context)
        val activeKey = p.getString(KEY_ACTIVE_KEY, "").orEmpty()
        if (activeKey.equals(accountKey, ignoreCase = true)) {
            return true to removeActiveAccountOnLogout(context)
        }
        val list = readAllRaw(context).toMutableList()
        list.removeAll { it.accountKey.equals(accountKey, ignoreCase = true) }
        writeAllRaw(context, list)
        return false to SanatanamNetworkClient.loadCachedProfile(context)
    }

    private fun matchesProfile(item: SavedAccountSession, profile: DashboardProfile): Boolean {
        if (profile.identity.isNotBlank() && item.identity.equals(profile.identity, ignoreCase = true)) return true
        if (profile.username.isNotBlank() && profile.username != "sanatan_member" &&
            item.username.equals(profile.username, ignoreCase = true)
        ) return true
        if (profile.email.isNotBlank() && item.email.equals(profile.email, ignoreCase = true)) return true
        return false
    }

    private fun readAllRaw(context: Context): List<SavedAccountSession> {
        val raw = prefs(context).getString(KEY_VAULT_JSON, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    val key = o.optString("accountKey").trim().lowercase()
                    if (key.isBlank()) continue
                    add(
                        SavedAccountSession(
                            accountKey = key,
                            username = o.optString("username"),
                            identity = o.optString("identity"),
                            email = o.optString("email"),
                            displayName = o.optString("displayName", key),
                            photoUrl = o.optString("photoUrl", PortalUrls.FALLBACK_LOGO),
                            authIdentifier = o.optString("authIdentifier"),
                            authPassword = o.optString("authPassword"),
                            cookiesJson = o.optString("cookiesJson", "[]"),
                            profileJson = o.optString("profileJson", "{}"),
                            walletJson = o.optString("walletJson", ""),
                            lastUsedAtMs = o.optLong("lastUsedAtMs", 0L)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun writeAllRaw(context: Context, list: List<SavedAccountSession>) {
        val arr = JSONArray()
        list.take(MAX_SAVED_ACCOUNTS).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("accountKey", s.accountKey)
                    put("username", s.username)
                    put("identity", s.identity)
                    put("email", s.email)
                    put("displayName", s.displayName)
                    put("photoUrl", s.photoUrl)
                    put("authIdentifier", s.authIdentifier)
                    put("authPassword", s.authPassword)
                    put("cookiesJson", s.cookiesJson)
                    put("profileJson", s.profileJson)
                    put("walletJson", s.walletJson)
                    put("lastUsedAtMs", s.lastUsedAtMs)
                }
            )
        }
        prefs(context).edit().putString(KEY_VAULT_JSON, arr.toString()).commit()
    }
}
