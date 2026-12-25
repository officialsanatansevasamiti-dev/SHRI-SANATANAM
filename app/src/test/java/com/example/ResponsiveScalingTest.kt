package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateStatus
import com.example.data.DashboardProfile
import com.example.ui.components.ForceUpdateBlockingScreen
import com.example.ui.components.ImperialDharmaShell
import com.example.ui.components.ImperialNavTab
import com.example.ui.onboarding.AppLanguage
import com.example.ui.theme.ShriSanatanamTheme
import com.example.ui.theme.computeAdaptiveDisplayScale
import com.example.ui.theme.computeSafeFontScale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w320dp-h580dp-xhdpi")
class ResponsiveScalingTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun adaptiveScaleZoomsOutOnSmallPhonesAndStaysBalancedOnLargePhones() {
        val tiny = computeAdaptiveDisplayScale(
            screenWidthDp = 320,
            screenHeightDp = 580,
            smallestScreenWidthDp = 320,
            isLandscape = false
        )
        assertTrue("Expected compact zoom-out on 320dp phone, got $tiny", tiny in 0.76f..0.80f)

        val budget360 = computeAdaptiveDisplayScale(
            screenWidthDp = 360,
            screenHeightDp = 740,
            smallestScreenWidthDp = 360,
            isLandscape = false
        )
        assertTrue("Expected zoom-out on 360dp phone, got $budget360", budget360 in 0.86f..0.89f)

        val standard411 = computeAdaptiveDisplayScale(
            screenWidthDp = 411,
            screenHeightDp = 890,
            smallestScreenWidthDp = 411,
            isLandscape = false
        )
        assertEquals(1.0f, standard411, 0.01f)

        val large480 = computeAdaptiveDisplayScale(
            screenWidthDp = 480,
            screenHeightDp = 960,
            smallestScreenWidthDp = 480,
            isLandscape = false
        )
        assertEquals(1.0f, large480, 0.01f)

        val landscape = computeAdaptiveDisplayScale(
            screenWidthDp = 800,
            screenHeightDp = 360,
            smallestScreenWidthDp = 360,
            isLandscape = true
        )
        assertTrue("Landscape should respect smallestWidth, got $landscape", landscape in 0.86f..0.89f)

        assertEquals(1.02f, computeSafeFontScale(1.45f, 360), 0.001f)
        assertEquals(1.12f, computeSafeFontScale(1.45f, 411), 0.001f)
        assertEquals(0.85f, computeSafeFontScale(0.65f, 411), 0.001f)
    }

    @Test
    fun imperialShellBottomNavButtonsStayFullyVisibleOnTiny320dpPhone() {
        composeRule.setContent {
            ShriSanatanamTheme {
                ImperialDharmaShell(
                    profile = DashboardProfile(naamHindi = "राम भक्त शर्मा"),
                    language = AppLanguage.HI,
                    activeTab = ImperialNavTab.HOME,
                    onHomeClick = {},
                    onProfileClick = {}
                ) {
                    // Empty inner body to test chrome on 320x580dp
                }
            }
        }

        composeRule.onNodeWithTag("imperial_profile_pill").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_notification_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_nav_home").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_nav_sangam").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_nav_samiti_slot").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_nav_samvad").assertIsDisplayed()
        composeRule.onNodeWithTag("imperial_nav_menu").assertIsDisplayed()
    }

    @Test
    fun forceUpdateCtaRemainsReachableOnShort320x580dpPhone() {
        val status = AppUpdateStatus.ForceUpdateRequired(
            config = AppUpdateConfig(
                latestVersionCode = 29,
                latestVersionName = "29.0",
                minVersionCode = 29,
                forceUpdate = true,
                updateUrl = "https://shrisanatanam.com/app",
                titleHi = "नया अपडेट उपलब्ध है",
                messageHi = "कृपया नया वर्जन इंस्टॉल करें ताकि सभी फ़ीचर सही चलें।"
            ),
            currentVersionCode = 28,
            currentVersionName = "28.0"
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                ForceUpdateBlockingScreen(
                    status = status,
                    isHi = true,
                    isChecking = false,
                    onUpdateClick = {},
                    onRecheckClick = {}
                )
            }
        }

        composeRule.onNodeWithTag("force_update_cta_btn").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("force_update_recheck_btn").performScrollTo().assertIsDisplayed()
    }
}
