package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppUpdateConfig
import com.example.data.AppUpdateRepository
import com.example.data.AppUpdateStatus
import com.example.data.PortalUrls
import com.example.ui.components.ForceUpdateBlockingScreen
import com.example.ui.components.OptionalUpdateDialog
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h915dp-xxhdpi")
class AppUpdateSystemTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseUpdateJsonReadsSnakeAndCamelCaseAndDefaultsToAppUrl() {
        val json = """
            {
              "latest_version_code": 30,
              "latest_version_name": "30.0",
              "min_version_code": 28,
              "force_update": true,
              "title_hi": "ज़रूरी अपडेट",
              "message_hi": "कृपया नया वर्जन इंस्टॉल करें।"
            }
        """.trimIndent()

        val cfg = AppUpdateRepository.parseUpdateConfig(json)
        assertNotNull(cfg)
        assertEquals(30, cfg!!.latestVersionCode)
        assertEquals("30.0", cfg.latestVersionName)
        assertEquals(28, cfg.minVersionCode)
        assertTrue(cfg.forceUpdate)
        assertEquals(PortalUrls.APP_DOWNLOAD, cfg.updateUrl)
        assertEquals("ज़रूरी अपडेट", cfg.resolvedTitle(isHi = true))
        assertEquals("कृपया नया वर्जन इंस्टॉल करें।", cfg.resolvedMessage(isHi = true))
    }

    @Test
    fun parseUpdateConfigSupportsHtmlMetaTagsFallback() {
        val html = """
            <!DOCTYPE html>
            <html>
              <head>
                <meta name="sanatanam-latest-version" content="29" />
                <meta name="sanatanam-latest-version-name" content="29.0" />
                <meta name="sanatanam-min-version" content="27" />
                <meta name="sanatanam-force-update" content="true" />
                <meta name="sanatanam-update-url" content="https://shrisanatanam.com/app" />
                <meta name="sanatanam-update-message-hi" content="नया वर्जन उपलब्ध है।" />
              </head>
            </html>
        """.trimIndent()

        val cfg = AppUpdateRepository.parseUpdateConfig(html)
        assertNotNull(cfg)
        assertEquals(29, cfg!!.latestVersionCode)
        assertEquals(27, cfg.minVersionCode)
        assertTrue(cfg.forceUpdate)
        assertEquals("https://shrisanatanam.com/app", cfg.updateUrl)
        assertEquals("नया वर्जन उपलब्ध है।", cfg.messageHi)
    }

    @Test
    fun sanitizeUpdateUrlBlocksUnsafeSchemesAndFallsBackToAppPage() {
        assertEquals(PortalUrls.APP_DOWNLOAD, AppUpdateRepository.sanitizeUpdateUrl("javascript:alert(1)"))
        assertEquals(PortalUrls.APP_DOWNLOAD, AppUpdateRepository.sanitizeUpdateUrl(""))
        assertEquals("https://shrisanatanam.com/app", AppUpdateRepository.sanitizeUpdateUrl("https://shrisanatanam.com/app"))
    }

    @Test
    fun evaluateUpdateStatusClassifiesForceOptionalAndUpToDate() {
        val cfgBelowMin = AppUpdateConfig(latestVersionCode = 28, minVersionCode = 27, forceUpdate = false)
        assertTrue(
            AppUpdateRepository.evaluateUpdateStatus(cfgBelowMin, 26, "26.0") is AppUpdateStatus.ForceUpdateRequired
        )

        val cfgForceFlag = AppUpdateConfig(latestVersionCode = 27, minVersionCode = 0, forceUpdate = true)
        assertTrue(
            AppUpdateRepository.evaluateUpdateStatus(cfgForceFlag, 26, "26.0") is AppUpdateStatus.ForceUpdateRequired
        )

        val cfgOptional = AppUpdateConfig(latestVersionCode = 28, minVersionCode = 25, forceUpdate = false)
        assertTrue(
            AppUpdateRepository.evaluateUpdateStatus(cfgOptional, 26, "26.0") is AppUpdateStatus.OptionalUpdate
        )

        assertTrue(
            AppUpdateRepository.evaluateUpdateStatus(cfgOptional, 28, "28.0") is AppUpdateStatus.UpToDate
        )
    }

    @Test
    fun cachedConfigPersistsForceUpdateAndOptionalDismissal() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val cfg = AppUpdateConfig(
            latestVersionCode = 30,
            latestVersionName = "30.0",
            minVersionCode = 28,
            forceUpdate = true,
            updateUrl = "https://shrisanatanam.com/app",
            titleHi = "अनिवार्य अपडेट",
            messageHi = "अपडेट करें।"
        )
        AppUpdateRepository.saveCachedConfig(context, cfg)
        val loaded = AppUpdateRepository.loadCachedConfig(context)
        assertNotNull(loaded)
        assertEquals(30, loaded!!.latestVersionCode)
        assertEquals(28, loaded.minVersionCode)
        assertTrue(loaded.forceUpdate)

        AppUpdateRepository.dismissOptionalUpdateForVersion(context, 30)
        assertTrue(AppUpdateRepository.isOptionalUpdateDismissed(context, 30))
    }

    @Test
    fun forceUpdateBlockingScreenDisplaysVersionsAndTriggersCallbacks() {
        var updateClicked = false
        var recheckClicked = false
        val status = AppUpdateStatus.ForceUpdateRequired(
            config = AppUpdateConfig(
                latestVersionCode = 28,
                latestVersionName = "28.0",
                minVersionCode = 27,
                forceUpdate = true,
                updateUrl = "https://shrisanatanam.com/app",
                titleHi = "नया अपडेट ज़रूरी है",
                messageHi = "जारी रखने के लिए ऐप अपडेट करें।"
            ),
            currentVersionCode = 26,
            currentVersionName = "26.0"
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                ForceUpdateBlockingScreen(
                    status = status,
                    isHi = true,
                    isChecking = false,
                    onUpdateClick = { updateClicked = true },
                    onRecheckClick = { recheckClicked = true }
                )
            }
        }

        composeRule.onNodeWithTag("force_update_blocking_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("force_update_title").assertIsDisplayed()
        composeRule.onNodeWithText("26.0 (26)").assertIsDisplayed()
        composeRule.onNodeWithText("28.0 (28)").assertIsDisplayed()
        composeRule.onNodeWithText("shrisanatanam.com/app").assertIsDisplayed()

        composeRule.onNodeWithTag("force_update_cta_btn").performClick()
        assertTrue(updateClicked)

        composeRule.onNodeWithTag("force_update_recheck_btn").performClick()
        assertTrue(recheckClicked)
    }

    @Test
    fun optionalUpdateDialogTriggersUpdateAndDismissCallbacks() {
        var updateClicked = false
        var dismissed = false
        val status = AppUpdateStatus.OptionalUpdate(
            config = AppUpdateConfig(
                latestVersionCode = 27,
                latestVersionName = "27.0",
                minVersionCode = 26,
                forceUpdate = false,
                updateUrl = "https://shrisanatanam.com/app"
            ),
            currentVersionCode = 26,
            currentVersionName = "26.0"
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                OptionalUpdateDialog(
                    status = status,
                    isHi = true,
                    onUpdateClick = { updateClicked = true },
                    onDismissClick = { dismissed = true }
                )
            }
        }

        composeRule.onNodeWithTag("optional_update_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("optional_update_now_btn").performClick()
        assertTrue(updateClicked)
        composeRule.onNodeWithTag("optional_update_later_btn").performClick()
        assertTrue(dismissed)
    }
}
