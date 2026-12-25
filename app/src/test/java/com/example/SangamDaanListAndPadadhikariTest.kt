package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.SangamDaanListItem
import com.example.data.SangamDaanListPageData
import com.example.data.SangamDaanListRepository
import com.example.data.SangamDaanListWeekGroup
import com.example.data.SangamOrgProfileData
import com.example.data.SangamOrgRepository
import com.example.ui.sangam.SangamOrgDaanListCard
import com.example.ui.sangam.SangamOrgTeamTabContent
import com.example.ui.theme.ShriSanatanamTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h1400dp-xxhdpi")
class SangamDaanListAndPadadhikariTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun parseDaanListHtmlExtractsWeeklyGroupsReceiptsAndPagination() {
        val html = """
            <!DOCTYPE html>
            <html lang="hi">
            <body>
              <div class="wrap">
                <div class="org-banner">
                  <img src="/uploads/samiti_logo.jpg" alt="समिति" />
                  <div>
                    <div class="org-name">सनातन सेवा समिति</div>
                    <div class="org-sub">दान · सेवा · समर्पण</div>
                  </div>
                </div>

                <section class="week">
                  <div class="week-head">
                    <span class="week-title">इस सप्ताह</span>
                    <span class="week-range">21 दिसंबर – 27 दिसंबर 2026</span>
                    <span class="week-count">2 दान</span>
                  </div>

                  <div class="row">
                    <a class="photo-link" href="https://shrisanatanam.com/sangam/profile/ram_sharma">
                      <img class="donor-photo" src="/uploads/ram.jpg" alt="राम" />
                    </a>
                    <div class="main">
                      <div class="line1">
                        <a class="donor-name" href="https://shrisanatanam.com/sangam/profile/ram_sharma">राम शर्मा</a>
                        <span class="donor-handle">@ram_sharma</span>
                        <span class="when">24-12-2026 · 08:15 PM</span>
                      </div>
                      <a class="receipt" href="https://shrisanatanam.com/portal/donation-recipt/DAAN-IN-991">
                        <span class="tag">💰</span>
                        <span class="vivran">गौ सेवा संकल्प</span>
                        <span class="amount">₹501</span>
                        <span class="arrow">›</span>
                      </a>
                    </div>
                  </div>

                  <div class="row">
                    <span class="photo-link">
                      <img class="donor-photo" src="/portal/uploads/profiles/placeholder.png" alt="" />
                    </span>
                    <div class="main">
                      <div class="line1">
                        <span class="donor-name">श्याम भक्त</span>
                        <span class="when">23-12-2026 · 10:00 AM</span>
                      </div>
                      <div class="receipt receipt-static">
                        <span class="tag">🌾</span>
                        <span class="vivran">अन्न दान — गेहूं</span>
                        <span class="amount">25 KG</span>
                      </div>
                    </div>
                  </div>
                </section>

                <div class="pager">
                  <span class="cur">1 / 3</span>
                  <a href="https://shrisanatanam.com/sangam/profile/daan-list/sanatan_seva_samiti?page=2">अगला ›</a>
                </div>
              </div>
            </body>
            </html>
        """.trimIndent()

        val parsed = SangamDaanListRepository.parseDaanListHtml(html, "sanatan_seva_samiti")
        assertTrue(parsed.isFromServer)
        assertEquals("सनातन सेवा समिति", parsed.orgNameHi)
        assertEquals("https://shrisanatanam.com/uploads/samiti_logo.jpg", parsed.orgPhotoUrl)
        assertEquals(1, parsed.currentPage)
        assertEquals(3, parsed.totalPages)
        assertTrue(parsed.hasNext)
        assertFalse(parsed.hasPrev)
        assertEquals(1, parsed.weeks.size)

        val week = parsed.weeks[0]
        assertEquals("इस सप्ताह", week.weekTitle)
        assertEquals("2 दान", week.countLabel)
        assertEquals(2, week.items.size)

        val first = week.items[0]
        assertEquals("राम शर्मा", first.donorName)
        assertEquals("ram_sharma", first.donorUsername)
        assertEquals("https://shrisanatanam.com/uploads/ram.jpg", first.donorPhotoUrl)
        assertEquals("₹501", first.amountLabel)
        assertEquals("💰", first.typeEmoji)
        assertTrue(first.hasReceipt)
        assertEquals("https://shrisanatanam.com/portal/donation-recipt/DAAN-IN-991", first.receiptUrl)

        val second = week.items[1]
        assertEquals("श्याम भक्त", second.donorName)
        assertEquals("", second.donorPhotoUrl) // placeholder filtered out
        assertEquals("25 KG", second.amountLabel)
        assertFalse(second.hasReceipt)
    }

    @Test
    fun padadhikariParsersHandleExactPhpJsonFields() {
        val searchJson = JSONObject(
            """
            {
              "items": [
                {
                  "username": "acharya_ji",
                  "naam_hindi": "आचार्य देवेंद्र",
                  "full_designation_hi": "राष्ट्रीय महामंत्री",
                  "avatar_url": "https://shrisanatanam.com/uploads/acharya.jpg",
                  "badge_url": "https://shrisanatanam.com/uploads/verified.png",
                  "frame_url": "https://shrisanatanam.com/uploads/gold_frame.png",
                  "state_name": "उत्तर प्रदेश",
                  "district_name": "वाराणसी",
                  "tehsil_name": "सदर",
                  "village_name": "काशीपुर",
                  "level_hi": "राष्ट्रीय"
                }
              ]
            }
            """.trimIndent()
        )
        val members = SangamOrgRepository.parseMembersFromJson(searchJson)
        assertEquals(1, members.size)
        val m = members[0]
        assertEquals("आचार्य देवेंद्र", m.name)
        assertEquals("राष्ट्रीय महामंत्री", m.designation)
        assertEquals("https://shrisanatanam.com/uploads/acharya.jpg", m.photoUrl)
        assertEquals("https://shrisanatanam.com/uploads/verified.png", m.badgeUrl)
        assertEquals("https://shrisanatanam.com/uploads/gold_frame.png", m.frameUrl)
        assertEquals("काशीपुर, सदर, वाराणसी, उत्तर प्रदेश", m.location)
        assertEquals("राष्ट्रीय", m.levelHi)

        val statesJson = JSONObject(
            """{"states":[{"state_id":9,"state_name":"उत्तर प्रदेश","member_count":42}]}"""
        )
        val states = SangamOrgRepository.parseLocationsFromJson(statesJson)
        assertEquals(1, states.size)
        assertEquals(9, states[0].id)
        assertEquals("उत्तर प्रदेश", states[0].name)
        assertEquals(42, states[0].count)

        val villagesJson = JSONObject(
            """{"villages":[{"village_name":"रामपुर","member_count":5}]}"""
        )
        val villages = SangamOrgRepository.parseLocationsFromJson(villagesJson)
        assertEquals(1, villages.size)
        assertEquals("रामपुर", villages[0].name)
        assertEquals(5, villages[0].count)
    }

    @Test
    fun daanListCardRendersWeeksOpensDonorProfileAndShowsPagination() {
        val openedUsers = mutableListOf<String>()
        val org = SangamOrgProfileData(username = "sanatan_seva_samiti", nameHi = "सनातन सेवा समिति")
        val data = SangamDaanListPageData(
            orgUsername = "sanatan_seva_samiti",
            orgNameHi = "सनातन सेवा समिति",
            orgTagline = "दान · सेवा · समर्पण",
            currentPage = 1,
            totalPages = 2,
            isFromServer = true,
            weeks = listOf(
                SangamDaanListWeekGroup(
                    weekTitle = "इस सप्ताह",
                    weekRange = "21 दिसंबर – 27 दिसंबर 2026",
                    countLabel = "1 दान",
                    items = listOf(
                        SangamDaanListItem(
                            donorName = "पंडित रमेश",
                            donorUsername = "ramesh_ji",
                            timestampText = "24-12-2026 · 07:30 PM",
                            typeEmoji = "💰",
                            description = "अन्नक्षेत्र सहयोग",
                            amountLabel = "₹1,100",
                            receiptUrl = "https://shrisanatanam.com/portal/donation-recipt/DAAN-IN-77"
                        )
                    )
                )
            )
        )

        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgDaanListCard(
                    org = org,
                    isHi = true,
                    initialData = data,
                    onOpenUser = { openedUsers.add(it) }
                )
            }
        }

        composeRule.onNodeWithTag("org_daan_list_native").assertIsDisplayed()
        composeRule.onNodeWithText("इस सप्ताह").assertIsDisplayed()
        composeRule.onNodeWithText("₹1,100").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_receipt_link").assertIsDisplayed()
        composeRule.onNodeWithTag("daan_list_pager").assertIsDisplayed()

        composeRule.onNodeWithText("पंडित रमेश").performClick()
        assertEquals(listOf("ramesh_ji"), openedUsers)
    }

    @Test
    fun padadhikariTabRendersExactFiveLevelAccordionsAndSearch() {
        val org = SangamOrgProfileData(username = "sanatan_seva_samiti", nameHi = "सनातन सेवा समिति")
        composeRule.setContent {
            ShriSanatanamTheme {
                SangamOrgTeamTabContent(
                    org = org,
                    isHi = true,
                    onOpenUser = {}
                )
            }
        }

        composeRule.onNodeWithTag("org_team_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("org_team_accordion_rashtriya").assertIsDisplayed()
        composeRule.onNodeWithTag("org_team_accordion_pradesh").assertIsDisplayed()
        composeRule.onNodeWithTag("org_team_accordion_jila").assertIsDisplayed()
        composeRule.onNodeWithTag("org_team_accordion_tehsil").assertIsDisplayed()
        composeRule.onNodeWithTag("org_team_accordion_gram").assertIsDisplayed()
    }
}
