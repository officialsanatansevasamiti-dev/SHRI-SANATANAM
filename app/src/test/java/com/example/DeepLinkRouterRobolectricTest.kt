package com.example

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.GranthalayPinStore
import com.example.data.RegisterDeepLinkForm
import com.example.data.SanatanamDeepLinkRouter
import com.example.data.SanatanamDeepLinkTarget
import com.example.data.SangamCollectionKind
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.ui.sangam.SangamCollectionState
import com.example.ui.sangam.SangamFeedScreen
import com.example.ui.sangam.SangamShrutiPlaceholderScreen
import com.example.ui.sangam.SangamUiState
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DeepLinkRouterRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun parseUrl(url: String): SanatanamDeepLinkTarget? {
        return SanatanamDeepLinkRouter.parseIntent(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    }

    @Test
    fun parsesAllElevenScreenAndEntityDeepLinksInBothCustomSchemeAndHttps() {
        // 1. Home
        assertEquals(SanatanamDeepLinkTarget.Home, parseUrl("sanatanam://app/home"))
        assertEquals(SanatanamDeepLinkTarget.Home, parseUrl("sanatanam://home"))
        assertEquals(SanatanamDeepLinkTarget.Home, parseUrl("https://shrisanatanam.com/"))
        assertEquals(SanatanamDeepLinkTarget.Home, parseUrl("https://shrisanatanam.com/portal"))
        assertEquals(SanatanamDeepLinkTarget.Home, parseUrl("https://shrisanatanam.com/app"))

        // 2. Feed
        assertEquals(SanatanamDeepLinkTarget.Feed, parseUrl("sanatanam://feed"))
        assertEquals(SanatanamDeepLinkTarget.Feed, parseUrl("sanatanam://sangam/feed"))
        assertEquals(SanatanamDeepLinkTarget.Feed, parseUrl("https://shrisanatanam.com/sangam/feed.php"))

        // 3. Granthalay
        val granthalayApp = parseUrl("sanatanam://granthalay/dashboard")
        assertTrue(granthalayApp is SanatanamDeepLinkTarget.Granthalay)
        val granthalayWeb = parseUrl("https://shrisanatanam.com/granthalay/")
        assertTrue(granthalayWeb is SanatanamDeepLinkTarget.Granthalay)
        val libraryWeb = parseUrl("https://shrisanatanam.com/library.php")
        assertTrue(libraryWeb is SanatanamDeepLinkTarget.Granthalay)

        // 4. Sangam
        assertEquals(SanatanamDeepLinkTarget.SangamHome, parseUrl("sanatanam://sangam"))
        assertEquals(SanatanamDeepLinkTarget.SangamHome, parseUrl("sanatanam://sangam/home"))
        assertEquals(SanatanamDeepLinkTarget.SangamHome, parseUrl("https://shrisanatanam.com/sangam/"))

        // 5. Drishyam
        assertEquals(SanatanamDeepLinkTarget.Drishyam, parseUrl("sanatanam://drishyam"))
        assertEquals(SanatanamDeepLinkTarget.Drishyam, parseUrl("sanatanam://sangam/drishyam"))
        assertEquals(SanatanamDeepLinkTarget.Drishyam, parseUrl("https://shrisanatanam.com/drishyam/"))

        // 6. Shruti
        assertEquals(SanatanamDeepLinkTarget.Shruti, parseUrl("sanatanam://shruti"))
        assertEquals(SanatanamDeepLinkTarget.Shruti, parseUrl("sanatanam://sangam/shruti"))
        assertEquals(SanatanamDeepLinkTarget.Shruti, parseUrl("https://shrisanatanam.com/shruti/"))

        // 7. Login
        assertEquals(SanatanamDeepLinkTarget.Login, parseUrl("sanatanam://login"))
        assertEquals(SanatanamDeepLinkTarget.Login, parseUrl("https://shrisanatanam.com/login.php"))

        // 8. Registration (+ referral code support)
        assertEquals(
            SanatanamDeepLinkTarget.Register(RegisterDeepLinkForm.HUB, ""),
            parseUrl("sanatanam://register")
        )
        assertEquals(
            SanatanamDeepLinkTarget.Register(RegisterDeepLinkForm.SANATANAM, "SNMP-123456"),
            parseUrl("sanatanam://register/sanatanam?ref=SNMP-123456")
        )
        assertEquals(
            SanatanamDeepLinkTarget.Register(RegisterDeepLinkForm.HUB, ""),
            parseUrl("https://shrisanatanam.com/register/")
        )
        assertEquals(
            SanatanamDeepLinkTarget.Register(RegisterDeepLinkForm.SAMITI, "SNMP-999"),
            parseUrl("https://shrisanatanam.com/register/samiti_user.php?ref=SNMP-999")
        )

        // 9. Dashboard
        assertEquals(SanatanamDeepLinkTarget.Dashboard, parseUrl("sanatanam://dashboard"))
        assertEquals(SanatanamDeepLinkTarget.Dashboard, parseUrl("https://shrisanatanam.com/portal/dashboard.php"))

        // 10. Specific Person / Post link
        val webPostTarget = parseUrl("https://shrisanatanam.com/sangam/sachchidanand_ji/feed/post=5")
            as SanatanamDeepLinkTarget.SangamPostOrUser
        assertEquals(5L, webPostTarget.postId)
        assertEquals("sachchidanand_ji", webPostTarget.username)

        val appPostTarget = parseUrl("sanatanam://post?id=5&user=sachchidanand_ji")
            as SanatanamDeepLinkTarget.SangamPostOrUser
        assertEquals(5L, appPostTarget.postId)
        assertEquals("sachchidanand_ji", appPostTarget.username)

        val appUserTarget = parseUrl("sanatanam://sangam/user/sachchidanand_ji")
            as SanatanamDeepLinkTarget.SangamPostOrUser
        assertEquals(0L, appUserTarget.postId)
        assertEquals("sachchidanand_ji", appUserTarget.username)

        val webUserTarget = parseUrl("https://shrisanatanam.com/sangam/sachchidanand_ji")
            as SanatanamDeepLinkTarget.SangamPostOrUser
        assertEquals("sachchidanand_ji", webUserTarget.username)

        val webFeedUserTarget = parseUrl("https://shrisanatanam.com/sangam/feed.php?user=ram_bhakt")
            as SanatanamDeepLinkTarget.SangamPostOrUser
        assertEquals("ram_bhakt", webFeedUserTarget.username)

        // 11. Specific Book link
        val appBookSlug = parseUrl("sanatanam://granthalay/book?slug=sundarkand")
            as SanatanamDeepLinkTarget.Granthalay
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand", appBookSlug.bookTarget.url)

        val appBookId = parseUrl("sanatanam://granthalay/book?book_id=25")
            as SanatanamDeepLinkTarget.Granthalay
        assertEquals("https://shrisanatanam.com/granthalay/book.php?id=25", appBookId.bookTarget.url)

        val webBookSlug = parseUrl("https://shrisanatanam.com/granthalay/sundarkand")
            as SanatanamDeepLinkTarget.Granthalay
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand", webBookSlug.bookTarget.url)

        val webBookRead = parseUrl("https://shrisanatanam.com/granthalay/sundarkand/read")
            as SanatanamDeepLinkTarget.Granthalay
        assertEquals("https://shrisanatanam.com/granthalay/sundarkand/read", webBookRead.bookTarget.url)
        assertTrue(webBookRead.bookTarget.openReaderDirectly)

        // Preserve pinned app shortcut action
        val appShortcutIntent = Intent(GranthalayPinStore.ACTION_OPEN_SANATANAM_APP_FROM_PIN)
        assertEquals(SanatanamDeepLinkTarget.Home, SanatanamDeepLinkRouter.parseIntent(appShortcutIntent))
    }

    @Test
    fun focusedDeepLinkPostAndShrutiScreenRenderAndClearCleanly() {
        var cleared = false
        val post = SangamPost(
            id = 5L,
            title = "काशी विश्वनाथ दर्शन",
            caption = "हर हर महादेव",
            owner = SangamPostOwner(id = 2L, username = "sachchidanand_ji", name = "स्वामी सच्चिदानंद जी")
        )
        val state = SangamUiState(
            feedLoadedOnce = true,
            deepLinkedFocusedPost = post,
            feedPosts = listOf(post),
            collections = SangamCollectionKind.entries.associateWith { SangamCollectionState() }
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamFeedScreen(
                    uiState = state,
                    onRefresh = {},
                    onLoadMore = {},
                    onStoryClick = {},
                    onFollowClick = { _, _ -> },
                    onProfileRestrictedClick = {},
                    onMessageClick = {},
                    onLikeClick = {},
                    onNamaskarClick = {},
                    onShareClick = {},
                    onSaveClick = {},
                    onMediaClick = { _, _, _, _ -> },
                    onOpenDrishyamPlaceholder = {},
                    onClearDeepLinkFilter = { cleared = true }
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sangam_deep_linked_post_card").assertIsDisplayed()
        composeRule.onNodeWithText("काशी विश्वनाथ दर्शन").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_clear_deep_link_btn").assertIsDisplayed().performClick()
        assertTrue(cleared)
    }

    @Test
    fun shrutiPlaceholderScreenRendersAndNavigatesToFeed() {
        var openedFeed = false
        composeRule.setContent {
            ShriSanatanamTheme {
                SangamShrutiPlaceholderScreen(onOpenFeed = { openedFeed = true })
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sangam_shruti_placeholder").assertIsDisplayed()
        composeRule.onNodeWithText("संगम फ़ीड देखें").performClick()
        assertTrue(openedFeed)
    }
}
