package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SeniorAppDatabase
import com.example.data.repository.SeniorRepository
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app name matches senior helper title`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("노인 필수 앱", appName)
    }

    @Test
    fun `web json parser sorts by order resolves icon urls and filters disabled`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = SeniorAppDatabase.getInstance(context)
        val repo = SeniorRepository(db.familyContactDao(), db.remoteSupportLogDao())

        val json = """
            {
              "version": 2,
              "baseIconUrl": "https://cronya.pe.kr/silver/icons/",
              "apps": [
                { "id": "b", "order": 2, "name": "네이버", "packageName": "com.nhn.android.search", "iconUrl": "naver.png" },
                { "id": "c", "order": 3, "name": "숨김앱", "packageName": "com.hidden.app", "enabled": false },
                { "id": "a", "order": 1, "name": "카카오톡", "packageName": "com.kakao.talk", "iconUrl": "https://cronya.pe.kr/silver/icons/kakao.png" }
              ]
            }
        """.trimIndent()

        val parsed = repo.parseEssentialAppsJson(json)
        assertEquals(2, parsed.size)
        assertEquals("카카오톡", parsed[0].name)
        assertEquals("네이버", parsed[1].name)
        assertEquals("https://cronya.pe.kr/silver/icons/kakao.png", parsed[0].iconUrl)
        assertEquals("https://cronya.pe.kr/silver/icons/naver.png", parsed[1].iconUrl)
    }

    @Test
    fun `redesigned home renders mockup tiles bottom nav essential apps and flows`() {
        composeTestRule.onNodeWithTag("tile_magnifier").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_family_phone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_essential_apps").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_display_settings").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_flashlight").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().assertIsDisplayed()

        // Open Essential Apps tab and verify refresh button + local install toggle
        composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
        composeTestRule.onNodeWithTag("refresh_remote_apps_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("essential_app_card_kakaotalk").assertIsDisplayed()

        // Navigate to Alerts tab and open Premium
        composeTestRule.onNodeWithTag("nav_tab_alerts").performClick()
        composeTestRule.onNodeWithTag("alert_phishing_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("alert_open_premium_button").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("activate_premium_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("switch_free_tier_button")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("switch_free_tier_button").performScrollTo().assertIsDisplayed()

        // Return from Premium to Home and verify DisplaySettings
        composeTestRule.onNodeWithTag("top_back_button").performClick()
        composeTestRule.onNodeWithTag("nav_tab_home").performClick()
        composeTestRule.onNodeWithTag("header_settings_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("font_level_EXTRA_LARGE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("high_contrast_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_back_button").performClick()

        // Navigate to Emergency (zero ads)
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("emergency_119_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("free_ad_banner").assertDoesNotExist()
    }
}
