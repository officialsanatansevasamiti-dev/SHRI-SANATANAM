package com.example

import com.example.data.GenderOption
import com.example.data.LocationOption
import com.example.data.MembershipPlan
import com.example.data.PortalUrls
import com.example.data.RegistrationDefaults
import com.example.data.RegistrationReceiptData
import com.example.data.RegistrationRepository
import com.example.data.RegistrationType
import com.example.data.SangathanOption
import com.example.data.WebpUploadAsset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
    fun ageCalculationAndRealSamitiPlanFilteringMatchesPhpLogic() {
        val studentAge = RegistrationRepository.calculateAgeFromDob("2008-05-15")
        assertTrue(studentAge in 5..24)
        val studentPlans = RegistrationDefaults.plansForAge(studentAge)
        assertTrue(studentPlans.any { it.isStudentPlan && it.amountInr == 101 })

        val adultAge = RegistrationRepository.calculateAgeFromDob("1990-02-10")
        assertTrue(adultAge > 24)
        val adultPlans = RegistrationDefaults.plansForAge(adultAge)
        assertFalse(adultPlans.first().isStudentPlan)
        assertEquals(251, adultPlans.first().amountInr)

        val dbPlans = listOf(
            MembershipPlan(
                id = 1,
                code = "STUDENT_101",
                titleHi = "विद्यार्थी सदस्यता",
                titleEn = "Student Membership",
                subtitleHi = "Student • 1 Year",
                subtitleEn = "Student • 1 Year",
                amountInr = 101,
                isStudentPlan = true,
                ageLimitMax = 24
            ),
            MembershipPlan(
                id = 2,
                code = "SAMITI_251",
                titleHi = "सामान्य सदस्यता",
                titleEn = "Regular Membership",
                subtitleHi = "Regular • 1 Year",
                subtitleEn = "Regular • 1 Year",
                amountInr = 251,
                isStudentPlan = false,
                ageLimitMax = null
            )
        )
        assertEquals(listOf("STUDENT_101"), RegistrationRepository.filterSamitiPlansByAge(dbPlans, 16).map { it.code })
        assertEquals(listOf("STUDENT_101", "SAMITI_251"), RegistrationRepository.filterSamitiPlansByAge(dbPlans, 21).map { it.code })
        assertEquals(listOf("SAMITI_251"), RegistrationRepository.filterSamitiPlansByAge(dbPlans, 30).map { it.code })
    }

    @Test
    fun extractPlansJsonArrayFromSamitiHtmlFindsBalancedArray() {
        val sampleHtml = """
            <script>
            const state = {
                lang: 'hi',
                plans: [{"id":1,"plan_code":"STUDENT_101","title":"Plan [A]","price":101}],
                extra: [1, 2, 3]
            };
            </script>
        """.trimIndent()
        val extracted = RegistrationRepository.extractPlansJsonArrayFromHtml(sampleHtml)
        assertNotNull(extracted)
        assertTrue(extracted!!.startsWith("[{\"id\":1"))
        assertTrue(extracted.endsWith("}]"))
    }

    @Test
    fun receiptHtmlParserExtractsServerGeneratedUsernamePasswordAndCodes() {
        val sampleHtml = """
            <table>
              <tr><td>APPLICATION CODE</td><td>APP-2026-991</td></tr>
              <tr><td>IDENTITY</td><td>SNMP-000512</td></tr>
              <tr><td>NAME</td><td>Arjun Verma</td></tr>
              <tr><td>USERNAME</td><td>@arjun-verma2</td></tr>
              <tr><td>EMAIL</td><td>arjun@example.com</td></tr>
              <tr><td>PASSWORD</td><td>Sanatan@4821</td></tr>
              <tr><td>MOBILE</td><td>9876543210</td></tr>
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
            type = RegistrationType.SAMITI
        )
        assertEquals("APP-2026-991", parsed.applicationCode)
        assertEquals("SNMP-000512", parsed.identity)
        assertEquals("Arjun Verma", parsed.fullName)
        assertEquals("arjun-verma2", parsed.username)
        assertEquals("arjun@example.com", parsed.email)
        assertEquals("Sanatan@4821", parsed.password)
        assertEquals("9876543210", parsed.mobile)
        assertEquals("SNMP-000001", parsed.registeredBy)
        assertEquals("06-12-2026 21:30", parsed.dateText)
    }

    @Test
    fun registrationModelsAndLocationMetadataPreserveDbFields() {
        assertEquals("male", GenderOption.MALE.apiValue)
        assertEquals("female", GenderOption.FEMALE.apiValue)
        assertEquals("other", GenderOption.OTHER.apiValue)
        assertEquals(6, RegistrationDefaults.sanatanamBioSuggestions.size)
        assertTrue(RegistrationDefaults.fallbackSangathans.isNotEmpty())

        val loc = LocationOption(
            id = "142",
            name = "Jaipur",
            subLabel = "Rajasthan • India",
            stateName = "Rajasthan",
            stateId = "29",
            countryId = "101",
            countryName = "India",
            phoneCode = "91"
        )
        assertEquals("142", loc.id)
        assertEquals("29", loc.stateId)
        assertEquals("101", loc.countryId)
        assertEquals("91", loc.phoneCode)

        val sangathan = SangathanOption(
            id = "5",
            nameHi = "सनातन सेवा समिति",
            nameEn = "Sanatan Seva Samiti",
            code = "SSS-01"
        )
        assertEquals("SSS-01", sangathan.code)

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
