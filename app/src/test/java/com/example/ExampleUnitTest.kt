package com.example

import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.ui.components.resolveImperialMemberCaption
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for Shri Sanatanam shared URL/header helpers.
 */
class ExampleUnitTest {
    @Test
    fun addition_isCorrect() {
        assertEquals(4, 2 + 2)
    }

    @Test
    fun resolveAssetUrl_handlesRelativeAndFullPaths() {
        assertEquals(
            "https://shrisanatanam.com/media/dp/user.webp",
            PortalUrls.resolveAssetUrl("media/dp/user.webp")
        )
        assertEquals(
            "https://shrisanatanam.com/media/dp/user.webp",
            PortalUrls.resolveAssetUrl("/media/dp/user.webp")
        )
        assertEquals(
            "https://cdn.example.com/pic.png",
            PortalUrls.resolveAssetUrl("https://cdn.example.com/pic.png")
        )
        assertEquals(
            PortalUrls.FALLBACK_LOGO,
            PortalUrls.resolveAssetUrl("")
        )
    }

    @Test
    fun imperialMemberCaption_matchesMembershipAndLanguage() {
        val samiti = DashboardProfile(isSamitiUser = true)
        assertEquals("समिति सदस्य", resolveImperialMemberCaption(samiti, isHindi = true))
        assertEquals("SAMITI MEMBER", resolveImperialMemberCaption(samiti, isHindi = false))

        val active = DashboardProfile(isSamitiUser = false, membershipStatus = "active")
        assertEquals("विशिष्ट सदस्य", resolveImperialMemberCaption(active, isHindi = true))
        assertEquals("ROYAL MEMBER", resolveImperialMemberCaption(active, isHindi = false))
    }

    @Test
    fun officialBrandLogo_isUnifiedAcrossApp() {
        val expected = "https://shrisanatanam.com/shri-sanatanam-logo.png"
        assertEquals(expected, PortalUrls.OFFICIAL_LOGO)
        assertEquals(expected, PortalUrls.HEADER_LOGO)
        assertEquals(expected, PortalUrls.FALLBACK_LOGO)
        assertEquals(expected, com.example.ui.onboarding.OnboardingAssets.CIRCULAR_LOGO_URL)
        assertEquals(expected, com.example.ui.onboarding.OnboardingAssets.SQUARE_LOGO_URL)
    }
}
