package com.example

import com.example.data.GenderOption
import com.example.data.PortalUrls
import com.example.data.RegistrationDefaults
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.RegistrationType
import com.example.data.WebpUploadAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RegistrationTest {

    @Test
    fun registrationPortalUrlsMatchLiveEndpoints() {
        assertEquals("https://shrisanatanam.com/register/", PortalUrls.REGISTER_HUB)
        assertEquals("https://shrisanatanam.com/register/samiti_user.php", PortalUrls.SAMITI_REGISTER)
        assertEquals("https://shrisanatanam.com/register/sanatanam_user.php", PortalUrls.SANATANAM_REGISTER)
        assertEquals("https://shrisanatanam.com/sangam/profile/sanatan_seva_samiti", PortalUrls.SAMITI_PROFILE)
        assertEquals("https://shrisanatanam.com/sangam/profile/shri_sanatanam", PortalUrls.SANATANAM_PROFILE)
        assertEquals("https://shrisanatanam.com/admin/assets/qr.png", PortalUrls.SAMITI_UPI_QR)
        assertEquals("https://shrisanatanam.com/portal/user-registration-receipt.php", PortalUrls.RECEIPT_PAGE)
        assertEquals("https://shrisanatanam.com/portal", PortalUrls.PORTAL_HOME)
    }

    @Test
    fun usernameSanitizationAndValidationRulesWork() {
        assertEquals("sanatan_bhakt01", RegistrationRepository.sanitizeUsername("  Sanatan_Bhakt-01! "))
        assertTrue(RegistrationRepository.isValidUsernameFormat("arjun_verma"))
        assertTrue(RegistrationRepository.isValidUsernameFormat("sanatan_99"))
        assertFalse(RegistrationRepository.isValidUsernameFormat("ab"))
        assertFalse(RegistrationRepository.isValidUsernameFormat("bad user!"))
    }

    @Test
    fun ageCalculationSelectsStudentVsAdultPlans() {
        val studentAge = RegistrationRepository.calculateAgeFromDob("2008-05-15")
        assertTrue(studentAge in 5..24)
        val studentPlans = RegistrationDefaults.plansForAge(studentAge)
        assertTrue(studentPlans.any { it.isStudentPlan && it.amountInr == 101 })

        val adultAge = RegistrationRepository.calculateAgeFromDob("1990-02-10")
        assertTrue(adultAge > 24)
        val adultPlans = RegistrationDefaults.plansForAge(adultAge)
        assertFalse(adultPlans.first().isStudentPlan)
        assertEquals(251, adultPlans.first().amountInr)
    }

    @Test
    fun registrationDefaultsAndReceiptModelContainExpectedData() {
        assertEquals("male", GenderOption.MALE.apiValue)
        assertEquals("female", GenderOption.FEMALE.apiValue)
        assertEquals("other", GenderOption.OTHER.apiValue)
        assertTrue(RegistrationDefaults.fallbackSangathans.isNotEmpty())
        assertTrue(RegistrationDefaults.bioTemplatesHi.size >= 4)
        assertTrue(RegistrationDefaults.bioTemplatesEn.size >= 4)

        val asset = WebpUploadAsset(filePath = "/tmp/avatar.webp", sizeBytes = 18432, label = "profile")
        assertEquals("18.0 KB", asset.sizeKbText)

        val receipt = RegistrationReceiptData(
            fullName = "Arjun Verma",
            username = "arjun_custom_99",
            email = "arjun@example.com",
            password = "Secret@123",
            mobile = "9876543210",
            registeredBy = "SHRI SANATANAM",
            dateText = "06 Dec 2026",
            registrationType = RegistrationType.SANATANAM
        )
        assertEquals("arjun_custom_99", receipt.username)
        assertEquals(RegistrationType.SANATANAM, receipt.registrationType)
    }
}
