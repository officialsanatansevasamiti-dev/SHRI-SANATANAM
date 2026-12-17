package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.data.SangamCollectionKind
import com.example.data.SangamDestination
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.data.SangamStorySlide
import com.example.data.SangamStoryUser
import com.example.data.SangamSuggestion
import com.example.ui.sangam.SangamCollectionState
import com.example.ui.sangam.SangamFeedScreen
import com.example.ui.sangam.SangamHomePlaceholderScreen
import com.example.ui.sangam.SangamSearchPlaceholderScreen
import com.example.ui.sangam.SangamDrishyamPlaceholderScreen
import com.example.ui.sangam.SangamShell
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
class SangamUiRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sangamFooterHasTrishoolSearchSanatanamLogoFeedDrishyamAndHeaderSearchNavigates() {
        var currentDest = SangamDestination.FEED
        var returnedHome = false
        var openedLogin = false

        val sampleState = SangamUiState(
            backStack = listOf(SangamDestination.FEED),
            feedLoadedOnce = true
        )

        composeRule.setContent {
            var destState = androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(SangamDestination.FEED)
            }
            ShriSanatanamTheme {
                SangamShell(
                    uiState = sampleState.copy(backStack = listOf(destState.value)),
                    isLoggedIn = false,
                    onSelectDestination = { d ->
                        currentDest = d
                        destState.value = d
                    },
                    onOpenSanatanamHome = { returnedHome = true },
                    onOpenDashboard = {},
                    onOpenLogin = { openedLogin = true },
                    onShowComingSoon = {},
                    onDismissComingSoon = {},
                    onClearToast = {}
                ) {
                    when (destState.value) {
                        SangamDestination.HOME -> SangamHomePlaceholderScreen(onOpenFeed = {})
                        SangamDestination.SEARCH -> SangamSearchPlaceholderScreen(onOpenFeed = {})
                        SangamDestination.DRISHYAM -> SangamDrishyamPlaceholderScreen(onOpenFeed = {})
                        else -> Unit
                    }
                }
            }
        }

        // Verify all 5 footer elements exist
        composeRule.onNodeWithTag("sangam_footer_home").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_footer_search").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_footer_sanatanam_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_footer_feed").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_footer_drishyam").assertIsDisplayed()

        // Tap header Search button -> opens Search placeholder page
        composeRule.onNodeWithTag("sangam_header_search_btn").performClick()
        composeRule.waitForIdle()
        assertEquals(SangamDestination.SEARCH, currentDest)
        composeRule.onNodeWithTag("sangam_search_placeholder").assertIsDisplayed()

        // Tap footer Sangam (Trishool) -> opens Sangam Home placeholder
        composeRule.onNodeWithTag("sangam_footer_home").performClick()
        composeRule.waitForIdle()
        assertEquals(SangamDestination.HOME, currentDest)
        composeRule.onNodeWithTag("sangam_home_placeholder").assertIsDisplayed()

        // Tap footer Drishyam -> opens Drishyam placeholder
        composeRule.onNodeWithTag("sangam_footer_drishyam").performClick()
        composeRule.waitForIdle()
        assertEquals(SangamDestination.DRISHYAM, currentDest)
        composeRule.onNodeWithTag("sangam_drishyam_placeholder").assertIsDisplayed()

        // Tap center Shri Sanatanam logo -> returns to main App Home page
        composeRule.onNodeWithTag("sangam_footer_sanatanam_logo").performClick()
        assertTrue(returnedHome)

        // Open Hamburger Navigation Drawer and verify ALL feed.php drawer entries exist
        composeRule.onNodeWithTag("sangam_menu_btn").performClick()
        composeRule.mainClock.advanceTimeBy(600)
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("drawer_item_feed").assertExists()
        composeRule.onNodeWithTag("drawer_item_drishyam").assertExists()
        composeRule.onNodeWithTag("drawer_item_shruti").assertExists()
        composeRule.onNodeWithTag("drawer_item_samvad").assertExists()
        composeRule.onNodeWithTag("drawer_item_search").assertExists()
        composeRule.onNodeWithTag("drawer_item_saved").assertExists()
        composeRule.onNodeWithTag("drawer_item_liked").assertExists()
        composeRule.onNodeWithTag("drawer_item_namaskar").assertExists()
        composeRule.onNodeWithTag("drawer_item_login").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(openedLogin)
    }

    @Test
    fun sangamFeedRendersStoriesSuggestionsPostsAndProfileTapTriggersNoticeOnly() {
        var profileRestrictedTriggered = false
        var followedUsername = ""
        var likedPostId = 0L

        var namaskarPostId = 0L
        var sharedPostId = 0L
        var savedPostId = 0L

        val samplePost = SangamPost(
            id = 42L,
            title = "प्रातः आरती दर्शन",
            caption = "जय सनातनम्",
            media = listOf(SangamMediaItem(type = "image", url = "https://shrisanatanam.com/shri-sanatanam-logo.png")),
            likes = 5,
            namaskars = 3,
            shares = 2,
            owner = SangamPostOwner(
                id = 7L,
                username = "sanatan_dharma",
                name = "सनातन धर्म आश्रम",
                badgeLabel = "🏛️ संगठन"
            )
        )
        val state = SangamUiState(
            feedLoadedOnce = true,
            stories = listOf(
                SangamStoryUser(
                    accountId = 1L,
                    username = "samiti",
                    name = "सनातन सेवा समिति",
                    slides = listOf(SangamStorySlide(id = 1L, type = "image", src = "https://shrisanatanam.com/shri-sanatanam-logo.png", caption = "जय श्री राम"))
                )
            ),
            suggestions = listOf(
                SangamSuggestion(name = "स्वामी जी", username = "swami_ji", accountId = 9L)
            ),
            feedPosts = listOf(samplePost),
            collections = SangamCollectionKind.entries.associateWith { SangamCollectionState() }
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamFeedScreen(
                    uiState = state,
                    onRefresh = {},
                    onLoadMore = {},
                    onStoryClick = {},
                    onFollowClick = { u, _ -> followedUsername = u },
                    onProfileRestrictedClick = { profileRestrictedTriggered = true },
                    onMessageClick = {},
                    onLikeClick = { id -> likedPostId = id },
                    onNamaskarClick = { id -> namaskarPostId = id },
                    onShareClick = { p -> sharedPostId = p.id },
                    onSaveClick = { id -> savedPostId = id },
                    onMediaClick = { _, _, _, _ -> },
                    onOpenDrishyamPlaceholder = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("story_card_0").assertIsDisplayed()
        composeRule.onNodeWithTag("suggestion_card_swami_ji").assertIsDisplayed()
        composeRule.onNodeWithTag("sangam_post_card_42").assertIsDisplayed()

        // Tap author header -> triggers notice callback ONLY (no Sangam profile screen opened)
        composeRule.onNodeWithTag("post_author_header_42").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(profileRestrictedTriggered)

        // Tap Follow on post header
        composeRule.onNodeWithTag("post_follow_btn_42").performScrollTo().performClick()
        assertEquals("sanatan_dharma", followedUsername)

        // Tap all 4 SVG reaction buttons
        composeRule.onNodeWithTag("post_like_btn_42").performScrollTo().performClick()
        assertEquals(42L, likedPostId)
        composeRule.onNodeWithTag("post_namaskar_btn_42").performScrollTo().performClick()
        assertEquals(42L, namaskarPostId)
        composeRule.onNodeWithTag("post_share_btn_42").performScrollTo().performClick()
        assertEquals(42L, sharedPostId)
        composeRule.onNodeWithTag("post_save_btn_42").performScrollTo().performClick()
        assertEquals(42L, savedPostId)
    }

    @Test
    fun sangamPostCardDisplaysAllFourPreActiveOrangeButtonsCleanly() {
        val activePost = SangamPost(
            id = 99L,
            title = "सक्रिय स्थिति परीक्षण",
            caption = "लाइक, नमस्कार, शेयर और सेव सक्रिय",
            likes = 12,
            namaskars = 8,
            shares = 4,
            viewerLiked = true,
            viewerNamaskar = true,
            viewerSaved = true,
            owner = SangamPostOwner(id = 11L, username = "vedas", name = "वेद संस्थान")
        )
        val state = SangamUiState(
            feedLoadedOnce = true,
            feedPosts = listOf(activePost),
            sharedPostIds = setOf(99L),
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
                    onOpenDrishyamPlaceholder = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("post_like_btn_99").assertIsDisplayed()
        composeRule.onNodeWithTag("post_namaskar_btn_99").assertIsDisplayed()
        composeRule.onNodeWithTag("post_share_btn_99").assertIsDisplayed()
        composeRule.onNodeWithTag("post_save_btn_99").assertIsDisplayed()
        composeRule.onNodeWithText("सेव्ड").assertIsDisplayed()
    }

    @Test
    fun sangamFeedDisplaysRefreshButtonAndTriggersOnRefreshInPopulatedAndEmptyStates() {
        var refreshCount = 0
        val samplePost = SangamPost(
            id = 55L,
            title = "सुप्रभात वंदन",
            caption = "जय श्री राम",
            owner = SangamPostOwner(id = 3L, username = "mandir", name = "श्री मंदिर")
        )
        val populatedState = SangamUiState(
            feedLoadedOnce = true,
            feedPosts = listOf(samplePost),
            collections = SangamCollectionKind.entries.associateWith { SangamCollectionState() }
        )

        composeRule.setContent {
            val emptyMode = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
            ShriSanatanamTheme {
                SangamFeedScreen(
                    uiState = if (emptyMode.value) populatedState.copy(feedPosts = emptyList()) else populatedState,
                    onRefresh = {
                        refreshCount++
                        emptyMode.value = true
                    },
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
                    onOpenDrishyamPlaceholder = {}
                )
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithTag("sangam_feed_refresh_btn").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(1, refreshCount)

        // Now in empty state, verify empty-state refresh button also works
        composeRule.onNodeWithTag("sangam_feed_empty_refresh_btn").performScrollTo().assertIsDisplayed().performClick()
        composeRule.waitForIdle()
        assertEquals(2, refreshCount)
    }
}
