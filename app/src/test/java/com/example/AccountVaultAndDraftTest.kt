package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountVault
import com.example.data.DashboardProfile
import com.example.data.GenderOption
import com.example.data.InrWalletData
import com.example.data.RegistrationDraftStore
import com.example.data.SanatanamNetworkClient
import com.example.data.WalletTransaction
import com.example.data.WalletTxKind
import com.example.data.WalletTxStatus
import com.example.data.WebpUploadAsset
import com.example.ui.components.AccountSwitchOverlay
import com.example.ui.components.AccountSwitchUiPayload
import com.example.ui.components.AccountSwitcherDialog
import com.example.ui.onboarding.AppLanguage
import com.example.ui.registration.SanatanamRegistrationUiState
import com.example.ui.theme.ShriSanatanamTheme
import com.example.util.NetworkBandwidthHelper
import okhttp3.Cookie
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
class AccountVaultAndDraftTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        SanatanamNetworkClient.clearSessionCache(context)
        SanatanamNetworkClient.prefs(context).edit().clear().commit()
        SanatanamNetworkClient.cookieJar(context).clear()
        RegistrationDraftStore.clearSanatanamDraft(context)
        RegistrationDraftStore.clearSamitiDraft(context)
    }

    private fun makeCookie(value: String): Cookie =
        Cookie.Builder()
            .name("PHPSESSID")
            .value(value)
            .domain("shrisanatanam.com")
            .path("/")
            .build()

    private fun makeProfile(idx: Int): DashboardProfile = DashboardProfile(
        identity = "SNMP-100$idx",
        email = "user$idx@shrisanatanam.com",
        naamHindi = "सदस्य $idx",
        nameEnglish = "Member $idx",
        username = "member_$idx"
    )

    @Test
    fun accountVaultSupportsTenAccountsAndRejectsEleventh() {
        for (i in 1..10) {
            val res = AccountVault.upsertAndActivate(
                context = context,
                profile = makeProfile(i),
                authIdentifier = "member_$i",
                authPassword = "pw_$i",
                cookies = listOf(makeCookie("sess_$i"))
            )
            assertTrue("Account $i should be saved", res.saved)
            assertFalse(res.limitReached)
            assertEquals(i, res.totalCount)
        }
        assertEquals(10, AccountVault.count(context))

        val eleventh = AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(11),
            authIdentifier = "member_11",
            authPassword = "pw_11",
            cookies = listOf(makeCookie("sess_11"))
        )
        assertFalse(eleventh.saved)
        assertTrue(eleventh.limitReached)
        assertEquals(10, AccountVault.count(context))
    }

    @Test
    fun switchAccountSwapsCookiesAndActiveProfileCleanly() {
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(1),
            authIdentifier = "member_1",
            authPassword = "pw_1",
            cookies = listOf(makeCookie("sess_alpha"))
        )
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(2),
            authIdentifier = "member_2",
            authPassword = "pw_2",
            cookies = listOf(makeCookie("sess_beta"))
        )

        assertEquals("member_2", AccountVault.getActiveAccountKey(context))
        assertTrue(SanatanamNetworkClient.cookieJar(context).exportCookiesJson().contains("sess_beta"))

        val switched = AccountVault.switchToAccount(context, "member_1")
        assertNotNull(switched)
        assertEquals("member_1", switched?.username)
        assertEquals("member_1", AccountVault.getActiveAccountKey(context))
        assertEquals("member_1", SanatanamNetworkClient.loadCachedProfile(context)?.username)
        assertTrue(SanatanamNetworkClient.cookieJar(context).exportCookiesJson().contains("sess_alpha"))
    }

    @Test
    fun logoutActiveAccountRemovesOnlyActiveAndActivatesRemaining() {
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(1),
            authIdentifier = "member_1",
            authPassword = "pw_1",
            cookies = listOf(makeCookie("sess_1"))
        )
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(2),
            authIdentifier = "member_2",
            authPassword = "pw_2",
            cookies = listOf(makeCookie("sess_2"))
        )

        val next = AccountVault.removeActiveAccountOnLogout(context)
        assertNotNull(next)
        assertEquals("member_1", next?.username)
        assertEquals(1, AccountVault.count(context))
        assertEquals("member_1", AccountVault.getActiveAccountKey(context))

        val finalLogout = AccountVault.removeActiveAccountOnLogout(context)
        assertNull(finalLogout)
        assertEquals(0, AccountVault.count(context))
        assertFalse(SanatanamNetworkClient.isLoggedIn(context))
    }

    @Test
    fun registrationDraftStorePersistsFieldsAndPhotoPath() {
        val draftDir = File(context.filesDir, "registration_draft_media").apply { mkdirs() }
        val photoFile = File(draftDir, "test_profile.webp").apply {
            writeBytes(byteArrayOf(1, 2, 3, 4, 5))
        }
        val state = SanatanamRegistrationUiState(
            currentStep = 4,
            language = AppLanguage.HI,
            referralCode = "SNMP-999999",
            fullName = "राम प्रकाश",
            selectedGender = GenderOption.MALE,
            dob = "1995-08-15",
            email = "ram@example.com",
            otpSent = true,
            emailVerified = true,
            bio = "सनातन सेवा",
            profilePhoto = WebpUploadAsset(
                filePath = photoFile.absolutePath,
                sizeBytes = 5,
                label = "प्रोफ़ाइल फ़ोटो",
                sourceUri = photoFile.toURI().toString()
            )
        )

        RegistrationDraftStore.saveSanatanamDraft(context, state)
        val restored = RegistrationDraftStore.loadSanatanamDraft(context)
        assertNotNull(restored)
        assertEquals(4, restored?.currentStep)
        assertEquals("राम प्रकाश", restored?.fullName)
        assertEquals(GenderOption.MALE, restored?.selectedGender)
        assertEquals("ram@example.com", restored?.email)
        assertTrue(restored?.emailVerified == true)
        assertEquals(photoFile.absolutePath, restored?.profilePhoto?.filePath)

        RegistrationDraftStore.clearSanatanamDraft(context)
        assertNull(RegistrationDraftStore.loadSanatanamDraft(context))
        photoFile.delete()
    }

    @Test
    fun accountSwitcherDialogDisplaysSavedAccountsAndTriggersActions() {
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(1),
            authIdentifier = "member_1",
            authPassword = "pw_1",
            cookies = listOf(makeCookie("sess_1"))
        )
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(2),
            authIdentifier = "member_2",
            authPassword = "pw_2",
            cookies = listOf(makeCookie("sess_2"))
        )

        val accounts = AccountVault.getSavedAccounts(context)
        var addLoginClicked = false
        var addRegisterClicked = false
        var selectedKey = ""

        composeTestRule.setContent {
            ShriSanatanamTheme {
                AccountSwitcherDialog(
                    accounts = accounts,
                    activeAccountKey = "member_2",
                    isHindi = true,
                    onDismiss = {},
                    onSelectAccount = { selectedKey = it.accountKey },
                    onLogoutAccount = {},
                    onAddAccountLogin = { addLoginClicked = true },
                    onAddAccountRegister = { addRegisterClicked = true }
                )
            }
        }

        assertEquals("Expected 2 saved accounts", 2, accounts.size)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("account_switcher_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_switcher_count_badge").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 / 10", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("सक्रिय", useUnmergedTree = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_switcher_add_login_btn").assertIsEnabled().performClick()
        composeTestRule.onNodeWithTag("account_switcher_add_register_btn").assertIsEnabled().performClick()
        composeTestRule.onNodeWithTag("account_row_member_1").performClick()

        assertTrue(addLoginClicked)
        assertTrue(addRegisterClicked)
        assertEquals("member_1", selectedKey)
    }

    @Test
    fun accountSwitcherDialogDisablesAddButtonsAtTenAccounts() {
        for (i in 1..10) {
            AccountVault.upsertAndActivate(
                context = context,
                profile = makeProfile(i),
                authIdentifier = "member_$i",
                authPassword = "pw_$i",
                cookies = listOf(makeCookie("sess_$i"))
            )
        }
        val accounts = AccountVault.getSavedAccounts(context)

        composeTestRule.setContent {
            ShriSanatanamTheme {
                AccountSwitcherDialog(
                    accounts = accounts,
                    activeAccountKey = "member_10",
                    isHindi = true,
                    onDismiss = {},
                    onSelectAccount = {},
                    onLogoutAccount = {},
                    onAddAccountLogin = {},
                    onAddAccountRegister = {}
                )
            }
        }

        composeTestRule.onNodeWithText("10 / 10").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_switcher_limit_notice").assertIsDisplayed()
        composeTestRule.onNodeWithTag("account_switcher_add_login_btn").assertIsNotEnabled()
        composeTestRule.onNodeWithTag("account_switcher_add_register_btn").assertIsNotEnabled()
    }

    @Test
    fun switchAccountIsolatesWalletBalanceTransactionsAndBumpsEpoch() {
        val epochBefore = SanatanamNetworkClient.activeSessionEpoch.get()
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(1).copy(inrWallet = "9997.00"),
            authIdentifier = "member_1",
            authPassword = "pw_1",
            cookies = listOf(makeCookie("sess_alpha"))
        )
        val walletOne = InrWalletData(
            balanceAmount = 9997.0,
            balanceFormatted = "9997.00",
            isLive = true,
            transactions = listOf(
                WalletTransaction(
                    txId = "TX-ALPHA-1",
                    isCredit = true,
                    amountFormatted = "9997.00",
                    kind = WalletTxKind.ADD_MONEY,
                    timestamp = "2026-12-25",
                    status = WalletTxStatus.APPROVED
                )
            )
        )
        SanatanamNetworkClient.saveCachedWallet(context, walletOne)
        AccountVault.snapshotActiveSession(context)

        val epochAfterOne = SanatanamNetworkClient.activeSessionEpoch.get()
        assertTrue("Epoch must bump on activation", epochAfterOne > epochBefore)

        // Activate Account 2 with a completely different wallet balance
        AccountVault.upsertAndActivate(
            context = context,
            profile = makeProfile(2).copy(inrWallet = "125.50"),
            authIdentifier = "member_2",
            authPassword = "pw_2",
            cookies = listOf(makeCookie("sess_beta"))
        )
        // Must NOT leak Account 1's ₹ 9997.00 wallet!
        assertNull("Account 2 must not inherit Account 1 cached wallet", SanatanamNetworkClient.loadCachedWallet(context))
        assertEquals("125.50", SanatanamNetworkClient.loadCachedProfile(context)?.inrWallet)

        val walletTwo = InrWalletData(
            balanceAmount = 125.5,
            balanceFormatted = "125.50",
            isLive = true,
            transactions = listOf(
                WalletTransaction(
                    txId = "TX-BETA-9",
                    isCredit = false,
                    amountFormatted = "50.00",
                    kind = WalletTxKind.WITHDRAW_UPI,
                    timestamp = "2026-12-25",
                    status = WalletTxStatus.PENDING
                )
            )
        )
        SanatanamNetworkClient.saveCachedWallet(context, walletTwo)
        AccountVault.snapshotActiveSession(context)

        // Switch back to Account 1 -> restores strictly ₹ 9997.00 & TX-ALPHA-1
        val epochBeforeSwitchBack = SanatanamNetworkClient.activeSessionEpoch.get()
        val backToOne = AccountVault.switchToAccount(context, "member_1")
        assertNotNull(backToOne)
        assertTrue("Epoch must bump on switch", SanatanamNetworkClient.activeSessionEpoch.get() > epochBeforeSwitchBack)
        assertEquals("9997.00", backToOne?.inrWallet)
        assertEquals("9997.00", SanatanamNetworkClient.loadCachedWallet(context)?.balanceFormatted)
        assertEquals("TX-ALPHA-1", SanatanamNetworkClient.loadCachedWallet(context)?.transactions?.firstOrNull()?.txId)

        // Switch back to Account 2 -> restores strictly ₹ 125.50 & TX-BETA-9
        val backToTwo = AccountVault.switchToAccount(context, "member_2")
        assertEquals("125.50", backToTwo?.inrWallet)
        assertEquals("125.50", SanatanamNetworkClient.loadCachedWallet(context)?.balanceFormatted)
        assertEquals("TX-BETA-9", SanatanamNetworkClient.loadCachedWallet(context)?.transactions?.firstOrNull()?.txId)
    }

    @Test
    fun accountSwitchOverlayDisplaysSourceAndTargetProfiles() {
        composeTestRule.setContent {
            ShriSanatanamTheme {
                AccountSwitchOverlay(
                    payload = AccountSwitchUiPayload(
                        fromName = "Swami Ji",
                        fromHandle = "swami_ji",
                        fromPhotoUrl = "",
                        toName = "Dharmveer Shastri",
                        toHandle = "dharmveer",
                        toPhotoUrl = ""
                    ),
                    isHindi = true
                )
            }
        }
        composeTestRule.onNodeWithTag("account_switch_overlay").assertIsDisplayed()
        composeTestRule.onNodeWithText("खाता बदला जा रहा है...").assertIsDisplayed()
        composeTestRule.onNodeWithText("Swami Ji").assertIsDisplayed()
        composeTestRule.onNodeWithText("Dharmveer Shastri").assertIsDisplayed()
        composeTestRule.onNodeWithText("@swami_ji").assertIsDisplayed()
        composeTestRule.onNodeWithText("@dharmveer").assertIsDisplayed()
    }

    @Test
    fun networkBandwidthHelperUsesConservative4GCaps() {
        assertTrue(NetworkBandwidthHelper.UPDATE_CHECK_COOLDOWN_MS >= 15L * 60_000L)
        assertTrue(NetworkBandwidthHelper.dashboardRefreshCooldownMs(context) >= 30_000L)
        assertTrue(NetworkBandwidthHelper.maxAdRetryAttempts(context) <= 2)
    }
}
