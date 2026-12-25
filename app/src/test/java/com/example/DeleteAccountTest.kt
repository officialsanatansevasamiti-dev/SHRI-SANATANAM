package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.AccountDeletionParser
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.ui.dashboard.DeleteAccountScreen
import com.example.ui.dashboard.ShriSanatanamDrawerSheet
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
class DeleteAccountTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun deleteAccountUrlPointsToProductionEndpoint() {
        assertEquals("https://shrisanatanam.com/delete.php", PortalUrls.DELETE_ACCOUNT)
    }

    @Test
    fun validateInputsEnforcesAllThreeDeleteRequirements() {
        val allMissing = AccountDeletionParser.validateInputs("", "", false)
        assertEquals(3, allMissing.size)

        val wrongText = AccountDeletionParser.validateInputs("secret123", "DEL", true)
        assertEquals(1, wrongText.size)
        assertTrue(wrongText.first().contains("DELETE"))

        val validLower = AccountDeletionParser.validateInputs("secret123", "  delete  ", true)
        assertTrue(validLower.isEmpty())

        val validUpper = AccountDeletionParser.validateInputs("secret123", "DELETE", true)
        assertTrue(validUpper.isEmpty())
    }

    @Test
    fun parserExtractsCsrfTokenErrorsAndUserSummaryFromDeletePhpHtml() {
        val formHtml = """
            <form method="post">
              <input value="abc123tokenXYZ" name='csrf_token' type="hidden">
              <div class="user-card">
                <div class="name">राम शर्मा</div>
                <div class="meta">@ram_sharma • ID: SNMP-10025</div>
              </div>
              <div class="err-box"><ul>
                <li>आपका वर्तमान पासवर्ड गलत है।</li>
                <li>सत्र सुरक्षा टोकन &amp; (CSRF) अमान्य है।</li>
              </ul></div>
              <input type="text" name="confirm_text">
              <input type="checkbox" name="ack_permanent" value="1">
            </form>
        """.trimIndent()

        assertEquals("abc123tokenXYZ", AccountDeletionParser.extractCsrfToken(formHtml))

        val errors = AccountDeletionParser.extractErrors(formHtml)
        assertEquals(2, errors.size)
        assertEquals("आपका वर्तमान पासवर्ड गलत है।", errors[0])
        assertEquals("सत्र सुरक्षा टोकन & (CSRF) अमान्य है।", errors[1])

        val (name, username, identity) = AccountDeletionParser.extractUserCardInfo(formHtml)
        assertEquals("राम शर्मा", name)
        assertEquals("ram_sharma", username)
        assertEquals("SNMP-10025", identity)

        assertFalse(AccountDeletionParser.isDeleteSuccessPage(formHtml))
        assertFalse(AccountDeletionParser.isLoginRedirect("/delete.php", formHtml))
    }

    @Test
    fun parserDetectsSuccessAndLoginRedirect() {
        val successHtml = """
            <div class="card">
              <h2>अकाउंट सफलतापूर्वक डिलीट हो गया</h2>
              <p>आपका सदस्य अकाउंट (<strong>राम शर्मा</strong> (@ram_sharma)) स्थायी रूप से हटा दिया गया है।</p>
            </div>
        """.trimIndent()

        assertTrue(AccountDeletionParser.isDeleteSuccessPage(successHtml))
        assertEquals("राम शर्मा" to "ram_sharma", AccountDeletionParser.extractDeletedUserSummary(successHtml))
        assertFalse(AccountDeletionParser.isLoginRedirect("/delete.php", successHtml))

        assertTrue(AccountDeletionParser.isLoginRedirect("/login.php", "<html>Login</html>"))
        assertTrue(AccountDeletionParser.isLoginRedirect("/delete.php", "<form>ajax=login</form>"))
    }

    @Test
    fun deleteAccountScreenDisplaysWarningFormAndShowsErrorsOnBlankSubmit() {
        val profile = DashboardProfile(
            identity = "SNMP-9001",
            naamHindi = "अर्जुन वर्मा",
            username = "arjun_verma"
        )

        composeTestRule.setContent {
            ShriSanatanamTheme {
                DeleteAccountScreen(
                    profile = profile,
                    onBackClick = {},
                    onAccountDeleted = {},
                    autoLoadPage = false
                )
            }
        }

        composeTestRule.onNodeWithTag("delete_account_screen_root").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_user_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_warning_box").assertIsDisplayed()
        composeTestRule.onNodeWithText("अर्जुन वर्मा").assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_password_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_confirm_field").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_ack_row").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_cancel_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_account_submit_button").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("delete_account_submit_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("delete_account_error_box").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun dashboardDrawerHidesDeleteAccountAndShowsSwitchAccount() {
        var switchClicked = false
        val profile = DashboardProfile(
            identity = "SNMP-9001",
            naamHindi = "अर्जुन वर्मा",
            username = "arjun_verma"
        )

        composeTestRule.setContent {
            ShriSanatanamTheme {
                ShriSanatanamDrawerSheet(
                    profile = profile,
                    onHomeClick = {},
                    onWalletClick = {},
                    onGranthalayClick = {},
                    onSangamClick = {},
                    onDrishyamClick = {},
                    onViewProfileClick = {},
                    onShareProfileClick = {},
                    onIdCardClick = {},
                    onDaanHistoryClick = {},
                    onLogoutClick = {},
                    onAdCenterClick = {},
                    savedAccountsCount = 2,
                    onSwitchAccountClick = { switchClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("drawer_item_delete_account").assertDoesNotExist()
        composeTestRule.onNodeWithTag("drawer_item_switch_account").assertIsDisplayed()
        composeTestRule.onNodeWithTag("drawer_item_switch_account").performClick()
        composeTestRule.waitForIdle()
        assertTrue(switchClicked)
    }

    @Test
    fun dashboardMoreMenuExposesDeleteAccountQuietlyAndTriggersCallback() {
        var deleteClicked = false
        val profile = DashboardProfile(
            identity = "SNMP-9001",
            naamHindi = "अर्जुन वर्मा",
            username = "arjun_verma"
        )

        composeTestRule.setContent {
            ShriSanatanamTheme {
                com.example.ui.dashboard.DashboardScreen(
                    seedProfile = profile,
                    onLoggedOut = {},
                    onOpenDeleteAccount = { deleteClicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("dashboard_more_menu_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_more_menu_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_menu_delete_account").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_menu_delete_account").performClick()
        composeTestRule.waitForIdle()
        assertTrue(deleteClicked)
    }
}
