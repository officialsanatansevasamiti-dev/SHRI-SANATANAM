package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.example.data.DashboardProfile
import com.example.data.EditProfileParser
import com.example.data.EditProfileSavePayload
import com.example.data.PortalUrls
import com.example.data.sanitizeUsername
import com.example.ui.dashboard.EditProfileScreen
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditProfileTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun portalUrlsExposeEditAndUpgradeEndpoints() {
        assertEquals("https://shrisanatanam.com/portal/edit.php", PortalUrls.EDIT_PROFILE)
        assertEquals("https://shrisanatanam.com/portal/upgrade_samiti.php", PortalUrls.UPGRADE_SAMITI)
    }

    @Test
    fun sanitizeUsernameStripsInvalidCharsAndLowercases() {
        assertEquals("ramsharma_01", sanitizeUsername("  Ram Sharma_01!@# "))
    }

    @Test
    fun parserHydratesAllFieldsFromEditPhpHtml() {
        val html = """
            <p class="text-xs">@ram_sharma • SNMP-5501</p>
            <a href="https://shrisanatanam.com/portal/upgrade_samiti.php"><span>₹3100</span></a>
            <div class="text-xs">Verified Membership Available</div>
            <div class="text-sm font-bold">Sanatanam Membership — ₹3100</div>
            <div class="text-xs">Code: <strong>sanatanam</strong></div>
            <img id="coverPreview" src="media/covers/ram.webp">
            <img id="profilePreview" src="media/dp/ram.webp">
            <form id="profileForm">
              <input id="full_name" value="राम शर्मा">
              <input id="username" value="ram_sharma">
              <input id="contact_number" value="9876543210">
              <input id="mobile_number" value="9876543211">
              <input id="whatsapp_number" value="9876543212">
              <textarea id="bio">जय श्री सनातनम्</textarea>
              <span id="emailStateLabel">✓ Verified</span>
              <input id="email" value="ram@example.com">
              <select id="gender">
                <option value="">चुनें</option>
                <option value="male" selected>Male</option>
                <option value="female">Female</option>
              </select>
              <input id="date_of_birth" value="1995-08-15">
              <input id="district_search" value="Lucknow">
              <strong id="lblDistrict">Lucknow</strong>
              <strong id="lblState">Uttar Pradesh</strong>
              <strong id="lblCountry">India</strong>
              <textarea id="full_address">Gomti Nagar, Lucknow</textarea>
              <input id="aadhaar_number" value="123456789012">
              <img id="aadFrontPreview" src="media/aadhaar/front.webp">
              <img id="aadBackPreview" src="media/aadhaar/back.webp">
            </form>
            <script>
              const initialEmail = "ram@example.com";
              const locState = { district: "Lucknow", state: "Uttar Pradesh", country: "India" };
            </script>
        """.trimIndent()

        val data = EditProfileParser.parseEditPageHtml(html, DashboardProfile())
        assertEquals("राम शर्मा", data.fullName)
        assertEquals("ram_sharma", data.username)
        assertEquals("SNMP-5501", data.identity)
        assertEquals("9876543210", data.contactNumber)
        assertEquals("9876543211", data.mobileNumber)
        assertEquals("9876543212", data.whatsappNumber)
        assertEquals("जय श्री सनातनम्", data.bio)
        assertEquals("ram@example.com", data.email)
        assertTrue(data.emailVerified)
        assertEquals("male", data.gender)
        assertEquals("1995-08-15", data.dateOfBirth)
        assertEquals("Lucknow", data.district)
        assertEquals("Uttar Pradesh", data.state)
        assertEquals("India", data.country)
        assertEquals("Gomti Nagar, Lucknow", data.fullAddress)
        assertEquals("123456789012", data.aadhaarNumber)
        assertEquals("https://shrisanatanam.com/media/dp/ram.webp", data.profileUrl)
        assertEquals("https://shrisanatanam.com/media/covers/ram.webp", data.coverUrl)
        assertEquals("https://shrisanatanam.com/media/aadhaar/front.webp", data.aadhaarFrontUrl)
        assertEquals("https://shrisanatanam.com/media/aadhaar/back.webp", data.aadhaarBackUrl)
        assertFalse(data.isMember)
        assertEquals("3100", data.planPrice)
        assertEquals("sanatanam", data.planCode)
        assertEquals("Sanatanam Membership", data.planTitle)
    }

    @Test
    fun payloadSerializesExpectedJsonKeysAndParsesAjaxResponses() {
        val json = EditProfileSavePayload(
            fullName = "Arjun",
            username = "Arjun_99",
            contactNumber = "9000000001",
            mobileNumber = "9000000002",
            whatsappNumber = "9000000003",
            bio = "Om Namah Shivaya",
            email = "Arjun@Example.com",
            gender = "male",
            dateOfBirth = "1990-01-01",
            districtName = "Varanasi",
            stateName = "Uttar Pradesh",
            countryName = "India",
            fullAddress = "Kashi",
            aadhaarNumber = "1234-5678-9012-99"
        ).toJsonObject()

        assertEquals("arjun_99", json.getString("username"))
        assertEquals("arjun@example.com", json.getString("email"))
        assertEquals("123456789012", json.getString("aadhaar_number"))
        assertEquals("Varanasi", json.getString("district_name"))

        val districts = EditProfileParser.parseDistrictList(
            """{"ok":true,"list":[{"district_id":1,"district_en":"Varanasi","state_en":"Uttar Pradesh","country_en":"India"}]}"""
        )
        assertEquals(1, districts.size)
        assertEquals("Varanasi", districts.first().districtEn)
        assertEquals("Uttar Pradesh", districts.first().stateEn)

        val userCheck = EditProfileParser.parseUsernameCheck(
            """{"ok":true,"username":"arjun_99","msg":"Available"}""",
            "arjun_99"
        )
        assertTrue(userCheck.ok)

        val passErr = EditProfileParser.parseApiResult(
            """{"ok":false,"forgot":true,"forgot_url":"https://shrisanatanam.com/login.php","msg":"पिछला पासवर्ड गलत है"}""",
            "Error"
        )
        assertFalse(passErr.ok)
        assertTrue(passErr.forgot)
    }

    @Test
    fun editProfileScreenRendersVipSectionsAndShowsOtpButtonOnEmailChange() {
        val profile = DashboardProfile(
            identity = "SNMP-777",
            naamHindi = "सीता देवी",
            username = "sita_devi",
            email = "sita@example.com",
            isSamitiUser = false
        )

        composeTestRule.setContent {
            ShriSanatanamTheme {
                EditProfileScreen(
                    profile = profile,
                    onBackClick = {},
                    onProfileSaved = {},
                    onForgotPasswordClick = {},
                    onSessionExpired = {},
                    autoLoadPage = false
                )
            }
        }

        composeTestRule.onNodeWithTag("edit_profile_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_upgrade_cta").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_cover_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_name_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_username_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_email_field").performScrollTo()
            .performTextReplacement("new_sita@example.com")
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("edit_profile_send_otp_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_district_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_aadhaar_front_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_aadhaar_back_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_save_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("edit_profile_update_pass_button").performScrollTo().assertIsDisplayed()
    }
}
