package com.example

import android.content.Context
import android.view.LayoutInflater
import android.widget.Button
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdConfig
import com.example.ads.AdController
import com.example.ads.AdMobManager
import com.example.ads.AdPlacement
import com.example.ads.NativeAdCache
import com.example.ads.NativeAdSlotState
import com.example.ads.NativeAdStyle
import com.example.ads.SanatanamNativeAd
import com.example.ui.theme.ShriSanatanamTheme
import com.google.android.gms.ads.nativead.MediaView
import com.google.android.gms.ads.nativead.NativeAdView
import org.junit.After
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NativeAdsIntegrationRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Before
    fun setUp() {
        AdController.resetForTest(AdConfig(useTestMode = true))
    }

    @After
    fun tearDown() {
        AdController.resetForTest()
    }

    @Test
    fun nativeAdIdsMatchOfficialTestAndProductionConstants() {
        assertEquals("ca-app-pub-5402925418465544~9818309832", AdMobManager.ADMOB_APP_ID)
        assertEquals("ca-app-pub-3940256099942544/2247696110", AdMobManager.TEST_NATIVE_AD_UNIT_ID)
        assertEquals("ca-app-pub-5402925418465544/3587585586", AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID)

        AdController.setTestMode(true)
        assertEquals(
            AdMobManager.TEST_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.SANGAM_FEED)
        )
        assertEquals(
            AdMobManager.TEST_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.JYOTISH_ASTROLOGY)
        )

        AdController.setTestMode(false)
        assertEquals(
            AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.SANGAM_FEED)
        )
        assertEquals(
            AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.GRANTHALAY_BOOK_DETAIL)
        )
        assertEquals(
            AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.USER_PROFILE)
        )
        assertEquals(
            AdMobManager.PRODUCTION_NATIVE_AD_UNIT_ID,
            AdController.resolveNativeAdUnitId(AdPlacement.REGISTRATION_SUCCESS)
        )
    }

    @Test
    fun readingPlaybackAndEmptyPlacementsAreAlwaysStrictlyExcluded() {
        val excludedPlacements = listOf(
            AdPlacement.GRANTHALAY_READER,
            AdPlacement.AUDIO_PLAYER,
            AdPlacement.VIDEO_PLAYER,
            AdPlacement.STORY_VIEWER,
            AdPlacement.DASHBOARD,
            AdPlacement.EMPTY_OR_PLACEHOLDER,
            AdPlacement.ERROR_OR_LOADING,
            AdPlacement.AUTH_OR_SPLASH
        )

        excludedPlacements.forEach { placement ->
            // Attempting to force-enable must remain blocked
            AdController.setPlacementEnabled(placement, true)
            assertFalse(
                "Expected $placement to remain excluded",
                AdController.isPlacementAllowed(placement, hasContent = true, isLoading = false, isError = false)
            )
            assertNull(AdController.resolveNativeAdUnitId(placement))
            assertFalse(
                AdController.shouldShowNativeAdAfterItem(placement, itemIndexZeroBased = 6, totalItems = 30)
            )
        }

        // Route-level exclusion checks
        assertTrue(AdController.isRouteExcluded("https://shrisanatanam.com/granthalay/read.php?book=1"))
        assertTrue(AdController.isRouteExcluded("/granthalay/read/gita"))
        assertTrue(AdController.isRouteExcluded("sanatanam://shruti"))
        assertTrue(AdController.isRouteExcluded("sanatanam://drishyam"))
        assertTrue(AdController.isRouteExcluded("abooks"))
        assertTrue(AdController.isRouteExcluded("vbooks"))
        assertTrue(AdController.isRouteExcluded("coming_soon_home"))
        assertFalse(AdController.isRouteExcluded("https://shrisanatanam.com/granthalay/books.php"))
        assertFalse(AdController.isRouteExcluded("https://shrisanatanam.com/sangam/feed.php"))
    }

    @Test
    fun sangamFeedAndGranthalayFrequenciesAndCapsWorkProperly() {
        // Default Sangam Feed frequency = 7
        assertEquals(7, AdController.frequencyFor(AdPlacement.SANGAM_FEED))

        // Too few posts -> zero ads
        for (i in 0 until 5) {
            assertFalse(AdController.shouldShowNativeAdAfterItem(AdPlacement.SANGAM_FEED, i, totalItems = 5))
        }
        // Exactly 7 posts -> avoid trailing ad on short list
        assertFalse(AdController.shouldShowNativeAdAfterItem(AdPlacement.SANGAM_FEED, 6, totalItems = 7))

        // 22 organic posts -> ads strictly after indices 6, 13, 20
        val feedAdIndices = (0 until 22).filter {
            AdController.shouldShowNativeAdAfterItem(AdPlacement.SANGAM_FEED, it, totalItems = 22)
        }
        assertEquals(listOf(6, 13, 20), feedAdIndices)

        // Default Granthalay listing frequency = 6
        assertEquals(6, AdController.frequencyFor(AdPlacement.GRANTHALAY_ALL_BOOKS))
        val bookAdIndices = (0 until 18).filter {
            AdController.shouldShowNativeAdAfterItem(AdPlacement.GRANTHALAY_ALL_BOOKS, it, totalItems = 18)
        }
        assertEquals(listOf(5, 11, 17), bookAdIndices)

        // Smart placements caps
        assertEquals(1, AdController.maxNativeAdsFor(AdPlacement.GRANTHALAY_BOOK_DETAIL))
        assertEquals(2, AdController.maxNativeAdsFor(AdPlacement.JYOTISH_ASTROLOGY))
        assertEquals(2, AdController.maxNativeAdsFor(AdPlacement.USER_PROFILE))
        assertEquals(1, AdController.maxNativeAdsFor(AdPlacement.REGISTRATION_SUCCESS))

        // Home max native ads is strictly capped at 1
        AdController.updateConfig { it.copy(homeMaxNativeAds = 5, granthalayHomeMaxNativeAds = 3) }
        assertEquals(1, AdController.maxNativeAdsFor(AdPlacement.HOME_MAIN))
        assertEquals(1, AdController.maxNativeAdsFor(AdPlacement.GRANTHALAY_HOME))

        // Loading / error / empty states never show ads
        assertFalse(AdController.isPlacementAllowed(AdPlacement.SANGAM_FEED, hasContent = false))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.SANGAM_FEED, hasContent = true, isLoading = true))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.SANGAM_FEED, hasContent = true, isError = true))

        // Consent gate blocks all placements cleanly
        AdController.setConsentAllowed(false)
        assertFalse(AdController.isPlacementAllowed(AdPlacement.SANGAM_FEED))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.JYOTISH_ASTROLOGY))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.USER_PROFILE))
        AdController.setConsentAllowed(true)

        // Remote Admin Config toggles & per-section unit override
        AdController.setTestMode(false)
        AdController.applyRemoteConfig(
            com.example.ads.RemoteAdConfigSnapshot(
                jyotishAdsEnabled = false,
                profileAdsEnabled = true,
                registrationAdsEnabled = false,
                jyotishAdFrequency = 8,
                placementUnitOverrides = mapOf(
                    AdPlacement.USER_PROFILE to "ca-app-pub-5402925418465544/9999999999",
                    AdPlacement.GRANTHALAY_READER to "ca-app-pub-should-ignore"
                )
            )
        )
        assertFalse(AdController.isPlacementAllowed(AdPlacement.JYOTISH_ASTROLOGY))
        assertTrue(AdController.isPlacementAllowed(AdPlacement.USER_PROFILE))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.REGISTRATION_SUCCESS))
        assertEquals(8, AdController.frequencyFor(AdPlacement.JYOTISH_ASTROLOGY))
        assertEquals("ca-app-pub-5402925418465544/9999999999", AdController.resolveNativeAdUnitId(AdPlacement.USER_PROFILE))
        assertNull(AdController.resolveNativeAdUnitId(AdPlacement.GRANTHALAY_READER))

        // Global disable turns off all placements
        AdController.setAdsEnabled(false)
        assertFalse(AdController.isPlacementAllowed(AdPlacement.SANGAM_FEED))
        assertFalse(AdController.isPlacementAllowed(AdPlacement.GRANTHALAY_HOME))
    }

    @Test
    fun deterministicSlotKeysAndCacheDeduplicationPreventDuplicateLoads() {
        val k1 = AdController.slotKey(AdPlacement.SANGAM_FEED, 6, "global")
        val k2 = AdController.slotKey(AdPlacement.SANGAM_FEED, 6, "global")
        val k3 = AdController.slotKey(AdPlacement.SANGAM_FEED, 13, "global")
        assertEquals(k1, k2)
        assertTrue(k1 != k3)

        val context = ApplicationProvider.getApplicationContext<Context>()

        // Excluded placement never enters Loading state
        NativeAdCache.loadIfNeeded(
            context = context,
            placement = AdPlacement.GRANTHALAY_READER,
            slotKey = "reader_never_load",
            adUnitId = AdMobManager.TEST_NATIVE_AD_UNIT_ID
        )
        assertEquals(NativeAdSlotState.Idle, NativeAdCache.stateFor("reader_never_load"))

        // Allowed placement enters Loading once and deduplicates subsequent scroll calls
        NativeAdCache.loadIfNeeded(
            context = context,
            placement = AdPlacement.SANGAM_FEED,
            slotKey = k1,
            adUnitId = AdMobManager.TEST_NATIVE_AD_UNIT_ID
        )
        assertEquals(NativeAdSlotState.Loading, NativeAdCache.stateFor(k1))

        NativeAdCache.loadIfNeeded(
            context = context,
            placement = AdPlacement.SANGAM_FEED,
            slotKey = k1,
            adUnitId = AdMobManager.TEST_NATIVE_AD_UNIT_ID
        )
        assertEquals(NativeAdSlotState.Loading, NativeAdCache.stateFor(k1))

        AdController.releasePlacement(AdPlacement.SANGAM_FEED)
        assertEquals(NativeAdSlotState.Idle, NativeAdCache.stateFor(k1))
    }

    @Test
    fun nativeAdXmlLayoutsInflateWithAllOfficialAssetViews() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        val mediumView = LayoutInflater.from(context)
            .inflate(R.layout.layout_native_ad_sanatanam, null, false) as NativeAdView
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_badge))
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_headline))
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_body))
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_advertiser))
        assertNotNull(mediumView.findViewById<ImageView>(R.id.native_ad_icon))
        assertNotNull(mediumView.findViewById<MediaView>(R.id.native_ad_media))
        assertNotNull(mediumView.findViewById<RatingBar>(R.id.native_ad_stars))
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_store))
        assertNotNull(mediumView.findViewById<TextView>(R.id.native_ad_price))
        assertNotNull(mediumView.findViewById<Button>(R.id.native_ad_cta))

        val compactView = LayoutInflater.from(context)
            .inflate(R.layout.layout_native_ad_sanatanam_compact, null, false) as NativeAdView
        assertNotNull(compactView.findViewById<TextView>(R.id.native_ad_badge))
        assertNotNull(compactView.findViewById<TextView>(R.id.native_ad_headline))
        assertNotNull(compactView.findViewById<TextView>(R.id.native_ad_body))
        assertNotNull(compactView.findViewById<TextView>(R.id.native_ad_advertiser))
        assertNotNull(compactView.findViewById<ImageView>(R.id.native_ad_icon))
        assertNotNull(compactView.findViewById<Button>(R.id.native_ad_cta))
    }

    @Test
    fun sanatanamNativeAdComposableHonorsExclusionsAndDarkLightModes() {
        composeRule.setContent {
            ShriSanatanamTheme {
                // Excluded reading placement must not compose any ad node
                SanatanamNativeAd(
                    placement = AdPlacement.GRANTHALAY_READER,
                    slotKey = "reader_slot",
                    style = NativeAdStyle.LISTING_COMPACT,
                    darkTheme = true,
                    testTag = "excluded_reader_ad"
                )
                // Eligible placement in light mode composes safely without crashing
                SanatanamNativeAd(
                    placement = AdPlacement.GRANTHALAY_HOME,
                    slotKey = "gl_home_light_test",
                    style = NativeAdStyle.LISTING_COMPACT,
                    darkTheme = false,
                    testTag = "eligible_home_ad_light"
                )
                // Eligible placement in dark mode composes safely without crashing
                SanatanamNativeAd(
                    placement = AdPlacement.SANGAM_FEED,
                    slotKey = "sangam_feed_dark_test",
                    style = NativeAdStyle.FEED_MEDIUM,
                    darkTheme = true,
                    testTag = "eligible_feed_ad_dark"
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("excluded_reader_ad").assertDoesNotExist()
    }
}
