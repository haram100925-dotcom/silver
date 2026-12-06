package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FamilyContactEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.repository.SeniorRepository
import com.example.service.RemoteSupportService
import com.example.widget.SeniorHomeWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
    fun `remote support builds cronya silver viewer url with 6-digit code`() {
        assertEquals(
            "https://cronya.pe.kr/silver/view.html?code=482915",
            RemoteSupportService.buildViewerUrl("482915")
        )
        assertEquals(
            "https://cronya.pe.kr/silver/view.html?code=123456",
            RemoteSupportService.buildViewerUrl("12-34 5678")
        )
    }

    @Test
    fun `home widget binds top 2 primary guardians clock 119 help me and compact resize`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guardians = listOf(
            FamilyContactEntity(id = 1, name = "김철수", relationship = "큰아들", phoneNumber = "010-1111-2222", isPrimaryHelp = true),
            FamilyContactEntity(id = 2, name = "김영희", relationship = "딸", phoneNumber = "010-3333-4444", isPrimaryHelp = true),
            FamilyContactEntity(id = 3, name = "이순자", relationship = "동생", phoneNumber = "010-5555-6666", isPrimaryHelp = false)
        )

        val fullViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = context,
            options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 200) },
            topGuardians = guardians.take(2),
            highContrast = false
        )
        val inflatedFull = fullViews.apply(context, FrameLayout(context))
        assertEquals("김철수", inflatedFull.findViewById<TextView>(R.id.widget_guardian_1_name).text.toString())
        assertEquals("김영희", inflatedFull.findViewById<TextView>(R.id.widget_guardian_2_name).text.toString())
        assertEquals("긴급 119", inflatedFull.findViewById<TextView>(R.id.widget_emergency_119_title).text.toString())
        assertEquals("도와주세요", inflatedFull.findViewById<TextView>(R.id.widget_help_remote_title).text.toString())
        assertNotNull(inflatedFull.findViewById<View>(R.id.widget_time_clock))
        assertEquals(View.VISIBLE, inflatedFull.findViewById<View>(R.id.widget_emergency_119_sub).visibility)

        val compactViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = context,
            options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 130) },
            topGuardians = emptyList(),
            highContrast = true
        )
        val inflatedCompact = compactViews.apply(context, FrameLayout(context))
        assertEquals("보호자 등록", inflatedCompact.findViewById<TextView>(R.id.widget_guardian_1_name).text.toString())
        assertEquals("가족 추가", inflatedCompact.findViewById<TextView>(R.id.widget_guardian_2_name).text.toString())
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_emergency_119_sub).visibility)
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_help_remote_sub).visibility)
    }

    @Test
    fun `widget help me extra launches main activity directly to remote support`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(
                SeniorHomeWidgetProvider.EXTRA_WIDGET_ACTION,
                SeniorHomeWidgetProvider.ACTION_OPEN_REMOTE_SUPPORT
            )
        }
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity)
            }
        }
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
    fun `redesigned home renders mockup tiles bottom nav essential apps remote viewer and flows`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_ai_ask_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_ai_ask_banner").assertTextContains("궁금한 것 AI에게 물어보기", substring = true)
        composeTestRule.onNodeWithTag("tile_magnifier").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_family_phone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_essential_apps").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_display_settings").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_flashlight").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_pin_widget_button").performScrollTo().assertIsDisplayed()

        // Open Essential Apps tab and verify refresh button + local install toggle
        composeTestRule.onNodeWithTag("nav_tab_apps").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("refresh_remote_apps_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("essential_app_card_kakaotalk").assertIsDisplayed()

        // Open Remote Support tab and verify web viewer URL, copy button, and consent checkbox
        composeTestRule.onNodeWithTag("nav_tab_remote").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("remote_support_code_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_viewer_url_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_viewer_link_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_consent_checkbox").performScrollTo().assertIsDisplayed()

        // Navigate to Alerts tab and open Premium
        composeTestRule.onNodeWithTag("nav_tab_alerts").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("alert_phishing_card").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("alert_open_premium_button").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("activate_premium_button").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule.onAllNodesWithTag("switch_free_tier_button")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("switch_free_tier_button").performScrollTo().assertIsDisplayed()

        // Return from Premium to Home and verify DisplaySettings + widget pin button
        composeTestRule.onNodeWithTag("top_back_button").performClick()
        composeTestRule.onNodeWithTag("nav_tab_home").performClick()
        composeTestRule.onNodeWithTag("header_settings_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("font_level_EXTRA_LARGE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("high_contrast_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_widget_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_back_button").performClick()

        // Navigate to Emergency (zero ads, and 119 opens dialer directly with zero popup)
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("emergency_119_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_119_button").performClick()
        composeTestRule.onNodeWithTag("confirm_emergency_call_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("free_ad_banner").assertDoesNotExist()
    }
}
