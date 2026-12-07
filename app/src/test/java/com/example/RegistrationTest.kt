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
    fun defaultReferralSponsorMatchesPhpTemplate() {
        val defaultRef = RegistrationRepository.defaultSponsorReferral()
        assertTrue(defaultRef.valid)
        assertEquals("SNMP-000001", defaultRef.code)
        assertEquals("SNMP-000001", defaultRef.identity)
        assertEquals("@SNMP-000001", defaultRef.username)
        assertEquals("Default Sponsor", defaultRef.referrerName)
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
    fun receiptHtmlParserExtractsServerGeneratedUsernameAndPassword() {
        val sampleHtml = """
            <table>
              <tr><td>NAME</td><td>Arjun Verma</td></tr>
              <tr><td>USERNAME</td><td>@arjun-verma2</td></tr>
              <tr><td>EMAIL</td><td>arjun@example.com</td></tr>
              <tr><td>PASSWORD</td><td>Sanatan@4821</td></tr>
              <tr><td>REGISTERED BY</td><td>SNMP-000001</td></tr>
              <tr><td>DATE</td><td>06-12-2026 21:30</td></tr>
            </table>
        """.trimIndent()
        val parsed = RegistrationRepository.parseReceiptHtml(
            html = sampleHtml,
            receiptUrl = PortalUrls.RECEIPT_PAGE,
            fallbackFullName = "Arjun",
            fallbackUsername = "arjun",
            fallbackEmail = "fallback@example.com",
            fallbackPassword = "",
            fallbackRegisteredBy = "SNMP-000001",
            fallbackDate = "06-12-2026",
            fallbackPhotoPath = "",
            type = RegistrationType.SANATANAM
        )
        assertEquals("Arjun Verma", parsed.fullName)
        assertEquals("arjun-verma2", parsed.username)
        assertEquals("arjun@example.com", parsed.email)
        assertEquals("Sanatan@4821", parsed.password)
        assertEquals("SNMP-000001", parsed.registeredBy)
        assertEquals("06-12-2026 21:30", parsed.dateText)
    }

    @Test
    fun registrationDefaultsAndSixBioSuggestionsPresent() {
        assertEquals("male", GenderOption.MALE.apiValue)
        assertEquals("female", GenderOption.FEMALE.apiValue)
        assertEquals("other", GenderOption.OTHER.apiValue)
        assertEquals(6, RegistrationDefaults.sanatanamBioSuggestions.size)
        assertTrue(RegistrationDefaults.fallbackSangathans.isNotEmpty())

        val asset = WebpUploadAsset(
            filePath = "/tmp/avatar.webp",
            sizeBytes = 18432,
            label = "profile",
            sourceUri = "content://media/1"
        )
        assertEquals("18.0 KB", asset.sizeKbText)

        val receipt = RegistrationReceiptData(
            fullName = "Arjun Verma",
            username = "arjun-verma",
            email = "arjun@example.com",
            password = "Sanatan@1234",
            registeredBy = "SNMP-000001",
            dateText = "06-12-2026 21:30",
            registrationType = RegistrationType.SANATANAM
        )
        assertEquals("arjun-verma", receipt.username)
        assertEquals("Sanatan@1234", receipt.password)
    }
}
