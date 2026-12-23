package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import com.example.data.SangamMediaItem
import com.example.data.SangamPost
import com.example.data.SangamPostOwner
import com.example.ui.sangam.SangamLightboxTarget
import com.example.ui.sangam.SangamMediaLightboxModal
import com.example.ui.sangam.clampPanOffset
import com.example.ui.sangam.clampZoomScale
import com.example.ui.sangam.formatMediaCounter
import com.example.ui.theme.ShriSanatanamTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeedMediaViewerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun mediaCounterFormatsAndClampsAccurately() {
        assertEquals("1/10", formatMediaCounter(0, 10))
        assertEquals("3/10", formatMediaCounter(2, 10))
        assertEquals("10/10", formatMediaCounter(9, 10))
        assertEquals("10/10", formatMediaCounter(25, 10))
        assertEquals("1/10", formatMediaCounter(-3, 10))
        assertEquals("0/0", formatMediaCounter(0, 0))
    }

    @Test
    fun zoomScaleAndPanOffsetClampWithinBounds() {
        assertEquals(1f, clampZoomScale(0.2f), 0.001f)
        assertEquals(2.5f, clampZoomScale(2.5f), 0.001f)
        assertEquals(4f, clampZoomScale(9f), 0.001f)

        // At 1x scale, no pan offset allowed
        assertEquals(0f, clampPanOffset(250f, 1000f, 1f), 0.001f)
        // At 2x scale on 1000px container, maxPan is (1000 * 1) / 2 = 500px
        assertEquals(500f, clampPanOffset(800f, 1000f, 2f), 0.001f)
        assertEquals(-500f, clampPanOffset(-800f, 1000f, 2f), 0.001f)
        assertEquals(120f, clampPanOffset(120f, 1000f, 2f), 0.001f)
    }

    @Test
    fun lightboxOpensDirectlyAtClickedSlideIndexWithCounter() {
        val tenPhotos = (1..10).map { idx ->
            SangamMediaItem(
                type = "image",
                url = "https://shrisanatanam.com/media/sample_$idx.jpg"
            )
        }
        val post = SangamPost(
            id = 101L,
            owner = SangamPostOwner(name = "श्री सनातनम"),
            title = "दिव्य दर्शन",
            media = tenPhotos
        )
        val target = SangamLightboxTarget(
            post = post,
            media = tenPhotos[2],
            slideIndex = 2,
            totalSlides = 10
        )

        composeTestRule.setContent {
            ShriSanatanamTheme {
                SangamMediaLightboxModal(
                    target = target,
                    onClose = {},
                    onLike = {},
                    onNamaskar = {},
                    onShare = {},
                    onSave = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("sangam_media_lightbox").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lightbox_media_pager").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lightbox_media_counter").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lightbox_close_btn").assertIsDisplayed()
        composeTestRule.onNodeWithTag("lightbox_image_page_2").assertIsDisplayed()
    }
}
