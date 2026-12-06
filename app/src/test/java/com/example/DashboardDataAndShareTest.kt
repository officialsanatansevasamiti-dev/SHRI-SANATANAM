package com.example

import android.content.Context
import android.graphics.BitmapFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.DashboardProfile
import com.example.data.PortalUrls
import com.example.data.SanatanamRepository
import com.example.util.QrAndCardHelper
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DashboardDataAndShareTest {

    @Test
    fun `portal urls match exact backend routes`() {
        assertEquals("https://shrisanatanam.com/library.php", PortalUrls.GRANTHALAY)
        assertEquals(
            "https://shrisanatanam.com/register/sanatanam_user.php?ref=SNMP-1042",
            PortalUrls.buildReferralLink("snmp-1042")
        )
        assertEquals("https://shrisanatanam.com/app/add.png", PortalUrls.APP_SHARE_IMAGE)
    }

    @Test
    fun `json profile parsing maps relative photo, identity referral, samiti membership and pad`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SanatanamRepository(context)
        val json = JSONObject().apply {
            put("identity", "snmp-9876")
            put("email", "bhakt@shrisanatanam.com")
            put("username", "ram_bhakt")
            put("naam_hindi", "राम भक्त")
            put("profile_photo_1_1", "uploads/users/9876.jpg")
            put("cover_photo_16_9", "/uploads/covers/9876.jpg")
            put("samiti_user", 1)
            put("membership_status", "active")
            put("membership_type", "आजीवन सदस्य")
            put("padTitle", "नगर संयोजक")
            put("orgPhoto", "sanatansevasamiti/sanatansevasamiti.png")
            put("inr_wallet", "501.00")
            put("pts_wallet", "1250")
        }

        val parsed = repo.parseProfileFromJson(json, "bhakt@shrisanatanam.com")
        assertEquals("SNMP-9876", parsed.identity)
        assertEquals("bhakt@shrisanatanam.com", parsed.email)
        assertEquals("https://shrisanatanam.com/uploads/users/9876.jpg", parsed.profilePhoto1x1)
        assertEquals("https://shrisanatanam.com/uploads/covers/9876.jpg", parsed.coverPhoto16x9)
        assertTrue(parsed.isSamitiUser)
        assertEquals("आजीवन सदस्य", parsed.effectiveMembershipLabel)
        assertEquals("नगर संयोजक", parsed.effectivePadTitle)
        assertEquals("SNMP-9876", parsed.referralCodeUpper)
        assertEquals(
            "https://shrisanatanam.com/register/sanatanam_user.php?ref=SNMP-9876",
            parsed.referralLink
        )
    }

    @Test
    fun `html parsing extracts avatarImageEl and default identity referral`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = SanatanamRepository(context)
        val html = """
            <html>
              <body>
                <img id="avatarImageEl" src="uploads/member_55.png" class="ref-card-photo" />
                <script>
                  window.__PROFILE__ = {
                    identity: "SNMP-5555",
                    username: "sanatan_user",
                    samiti_user: true,
                    padTitle: "जिला प्रभारी"
                  };
                </script>
              </body>
            </html>
        """.trimIndent()

        val base = repo.defaultSeedProfile("sanatan_user")
        val parsed = repo.parseProfileFromHtml(html, base)

        assertEquals("https://shrisanatanam.com/uploads/member_55.png", parsed.profilePhoto1x1)
        assertEquals("SNMP-5555", parsed.referralCodeUpper)
        assertEquals(
            "https://shrisanatanam.com/register/sanatanam_user.php?ref=SNMP-5555",
            parsed.referralLink
        )
        assertEquals("जिला प्रभारी", parsed.effectivePadTitle)
        assertEquals("सनातन सदस्य", parsed.effectiveMembershipLabel)
    }

    @Test
    fun `qr bitmap and share message contain exact referral link and branding`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val profile = DashboardProfile(
            identity = "SNMP-4201",
            referralCodeUpper = "SNMP-4201",
            referralLink = PortalUrls.buildReferralLink("SNMP-4201")
        )
        val logo = BitmapFactory.decodeResource(context.resources, R.drawable.shri_sanatanam_logo)
        val qr = QrAndCardHelper.generateQrBitmap(profile.referralLink, 320, logo)
        assertEquals(320, qr.width)
        assertEquals(320, qr.height)

        val message = QrAndCardHelper.buildReferralShareMessage(profile)
        assertTrue(message.contains("🙏 जय सनातनम् 🙏"))
        assertTrue(message.contains("SNMP-4201"))
        assertTrue(message.contains("https://shrisanatanam.com/register/sanatanam_user.php?ref=SNMP-4201"))
        assertTrue(message.contains(PortalUrls.APP_DOWNLOAD))
    }
}
