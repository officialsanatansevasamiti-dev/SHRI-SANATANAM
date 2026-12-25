package com.example.data

import android.content.Context
import com.example.ui.onboarding.AppLanguage
import com.example.ui.registration.SamitiRegistrationUiState
import com.example.ui.registration.SanatanamRegistrationUiState
import org.json.JSONObject
import java.io.File

/**
 * Persists in-progress registration drafts (all form fields, step, OTP verification flags,
 * and persistent cropped WebP photo paths) so backgrounding, timeouts, camera switches,
 * or process restarts never wipe the user's registration form.
 */
object RegistrationDraftStore {
    private const val PREF_NAME = "shri_sanatanam_reg_drafts"
    private const val KEY_SANATANAM = "draft_sanatanam_v1"
    private const val KEY_SAMITI = "draft_samiti_v1"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    private fun assetToJson(asset: WebpUploadAsset?): JSONObject? {
        if (asset == null) return null
        if (asset.filePath.isBlank() || !File(asset.filePath).exists()) return null
        return JSONObject().apply {
            put("filePath", asset.filePath)
            put("sizeBytes", asset.sizeBytes)
            put("label", asset.label)
            put("sourceUri", asset.sourceUri)
        }
    }

    private fun jsonToAsset(obj: JSONObject?): WebpUploadAsset? {
        if (obj == null) return null
        val path = obj.optString("filePath").trim()
        if (path.isBlank() || !File(path).exists() || File(path).length() <= 0L) return null
        return WebpUploadAsset(
            filePath = path,
            sizeBytes = obj.optInt("sizeBytes", File(path).length().toInt()),
            label = obj.optString("label"),
            sourceUri = obj.optString("sourceUri")
        )
    }

    fun saveSanatanamDraft(context: Context, state: SanatanamRegistrationUiState) {
        runCatching {
            val j = JSONObject().apply {
                put("currentStep", state.currentStep)
                put("language", state.language.name)
                put("referralCode", state.referralCode)
                put("skippedReferral", state.skippedReferral)
                put("fullName", state.fullName)
                put("selectedGender", state.selectedGender?.name.orEmpty())
                put("dob", state.dob)
                put("email", state.email)
                put("otpSent", state.otpSent)
                put("emailVerified", state.emailVerified)
                put("bio", state.bio)
                assetToJson(state.profilePhoto)?.let { put("profilePhoto", it) }
                assetToJson(state.coverPhoto)?.let { put("coverPhoto", it) }
            }
            prefs(context).edit().putString(KEY_SANATANAM, j.toString()).apply()
        }
    }

    fun loadSanatanamDraft(context: Context): SanatanamRegistrationUiState? {
        val raw = prefs(context).getString(KEY_SANATANAM, null) ?: return null
        return runCatching {
            val j = JSONObject(raw)
            val genderName = j.optString("selectedGender")
            val gender = GenderOption.entries.firstOrNull { it.name == genderName }
            val lang = runCatching { AppLanguage.valueOf(j.optString("language", "HI")) }
                .getOrDefault(AppLanguage.HI)
            SanatanamRegistrationUiState(
                currentStep = j.optInt("currentStep", 1).coerceIn(1, 6),
                language = lang,
                referralCode = j.optString("referralCode", "SNMP-000001").ifBlank { "SNMP-000001" },
                skippedReferral = j.optBoolean("skippedReferral", false),
                fullName = j.optString("fullName"),
                selectedGender = gender,
                dob = j.optString("dob"),
                email = j.optString("email"),
                otpSent = j.optBoolean("otpSent", false),
                emailVerified = j.optBoolean("emailVerified", false),
                profilePhoto = jsonToAsset(j.optJSONObject("profilePhoto")),
                coverPhoto = jsonToAsset(j.optJSONObject("coverPhoto")),
                bio = j.optString("bio")
            )
        }.getOrNull()
    }

    fun clearSanatanamDraft(context: Context) {
        prefs(context).edit().remove(KEY_SANATANAM).apply()
    }

    fun saveSamitiDraft(context: Context, state: SamitiRegistrationUiState) {
        runCatching {
            val j = JSONObject().apply {
                put("currentStep", state.currentStep)
                put("language", state.language.name)
                put("referralCode", state.referralCode)
                put("referralVerified", state.referralVerified)
                put("referralSkipped", state.referralSkipped)
                put("referrerName", state.referrerName)
                put("selectedSangathanId", state.selectedSangathanId)
                put("selectedSangathanCode", state.selectedSangathanCode)
                put("fullName", state.fullName)
                put("username", state.username)
                put("selectedGender", state.selectedGender?.name.orEmpty())
                put("dob", state.dob)
                put("email", state.email)
                put("otpSent", state.otpSent)
                put("emailVerified", state.emailVerified)
                put("countryCode", state.countryCode)
                put("mobile", state.mobile)
                put("whatsappSameAsMobile", state.whatsappSameAsMobile)
                put("whatsapp", state.whatsapp)
                put("selectedCountryId", state.selectedCountryId)
                put("countryName", state.countryName)
                put("selectedStateId", state.selectedStateId)
                put("stateName", state.stateName)
                put("selectedDistrictId", state.selectedDistrictId)
                put("districtName", state.districtName)
                put("selectedTehsilId", state.selectedTehsilId)
                put("tehsilName", state.tehsilName)
                put("address", state.address)
                put("aadhaarNumber", state.aadhaarNumber)
                put("bio", state.bio)
                put("selectedPlanCode", state.selectedPlanCode)
                put("utr", state.utr)
                assetToJson(state.aadhaarFront)?.let { put("aadhaarFront", it) }
                assetToJson(state.aadhaarBack)?.let { put("aadhaarBack", it) }
                assetToJson(state.profilePhoto)?.let { put("profilePhoto", it) }
                assetToJson(state.coverPhoto)?.let { put("coverPhoto", it) }
            }
            prefs(context).edit().putString(KEY_SAMITI, j.toString()).apply()
        }
    }

    fun loadSamitiDraft(context: Context): SamitiRegistrationUiState? {
        val raw = prefs(context).getString(KEY_SAMITI, null) ?: return null
        return runCatching {
            val j = JSONObject(raw)
            val genderName = j.optString("selectedGender")
            val gender = GenderOption.entries.firstOrNull { it.name == genderName }
            val lang = runCatching { AppLanguage.valueOf(j.optString("language", "HI")) }
                .getOrDefault(AppLanguage.HI)
            val dob = j.optString("dob")
            val age = if (dob.isNotBlank()) RegistrationRepository.calculateAgeFromDob(dob) else 25
            val plans = RegistrationDefaults.plansForAge(age)
            val savedPlan = j.optString("selectedPlanCode")
            val planCode = if (plans.any { it.code == savedPlan }) savedPlan else plans.first().code
            SamitiRegistrationUiState(
                currentStep = j.optInt("currentStep", 1).coerceIn(1, 9),
                language = lang,
                referralCode = j.optString("referralCode", "SNMP-000001").ifBlank { "SNMP-000001" },
                referralVerified = j.optBoolean("referralVerified", false),
                referralSkipped = j.optBoolean("referralSkipped", false),
                referrerName = j.optString("referrerName"),
                selectedSangathanId = j.optString("selectedSangathanId", RegistrationDefaults.fallbackSangathans.first().id),
                selectedSangathanCode = j.optString("selectedSangathanCode", RegistrationDefaults.fallbackSangathans.first().code),
                fullName = j.optString("fullName"),
                username = j.optString("username"),
                selectedGender = gender,
                dob = dob,
                email = j.optString("email"),
                otpSent = j.optBoolean("otpSent", false),
                emailVerified = j.optBoolean("emailVerified", false),
                countryCode = j.optString("countryCode", "+91").ifBlank { "+91" },
                mobile = j.optString("mobile"),
                whatsappSameAsMobile = j.optBoolean("whatsappSameAsMobile", true),
                whatsapp = j.optString("whatsapp"),
                selectedCountryId = j.optString("selectedCountryId", "101").ifBlank { "101" },
                countryName = j.optString("countryName", "India").ifBlank { "India" },
                selectedStateId = j.optString("selectedStateId"),
                stateName = j.optString("stateName"),
                selectedDistrictId = j.optString("selectedDistrictId"),
                districtName = j.optString("districtName"),
                selectedTehsilId = j.optString("selectedTehsilId"),
                tehsilName = j.optString("tehsilName"),
                address = j.optString("address"),
                aadhaarNumber = j.optString("aadhaarNumber"),
                aadhaarFront = jsonToAsset(j.optJSONObject("aadhaarFront")),
                aadhaarBack = jsonToAsset(j.optJSONObject("aadhaarBack")),
                profilePhoto = jsonToAsset(j.optJSONObject("profilePhoto")),
                coverPhoto = jsonToAsset(j.optJSONObject("coverPhoto")),
                bio = j.optString("bio"),
                availablePlans = plans,
                selectedPlanCode = planCode,
                utr = j.optString("utr")
            )
        }.getOrNull()
    }

    fun clearSamitiDraft(context: Context) {
        prefs(context).edit().remove(KEY_SAMITI).apply()
    }
}
