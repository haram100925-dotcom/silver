package com.example

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.semantics.getOrNull
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.FamilyContactEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.model.GreetingTimeSlot
import com.example.data.model.HomeGreetingCatalog
import com.example.data.repository.SeniorRepository
import com.example.service.RemoteControlAccessibilityService
import com.example.service.RemoteSupportService
import com.example.service.SeniorWeatherService
import com.example.widget.SeniorHomeWidgetProvider
import kotlin.random.Random
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
    fun `app name and accessibility label match 노인 필수 앱`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("노인 필수 앱", context.getString(R.string.app_name))
        assertEquals("노인 필수 앱", context.getString(R.string.accessibility_remote_control_label))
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
    fun `home widget binds top 2 primary guardians clock weather family list flashlight essential apps ai ask`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guardians = listOf(
            FamilyContactEntity(id = 1, name = "김철수", relationship = "큰아들", phoneNumber = "010-1111-2222", isPrimaryHelp = true),
            FamilyContactEntity(id = 2, name = "김영희", relationship = "딸", phoneNumber = "010-3333-4444", isPrimaryHelp = true),
            FamilyContactEntity(id = 3, name = "이순자", relationship = "동생", phoneNumber = "010-5555-6666", isPrimaryHelp = false)
        )

        val fullViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = context,
            options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 300) },
            topGuardians = guardians.take(2),
            highContrast = false,
            isTorchOn = true,
            weatherEmoji = "☀️",
            weatherSummary = "서울 14° · 맑음 (최고 17° / 최저 6°)",
            weatherShort = "서울 14° · 맑음"
        )
        val inflatedFull = fullViews.apply(context, FrameLayout(context))
        assertEquals("김철수", inflatedFull.findViewById<TextView>(R.id.widget_guardian_1_name).text.toString())
        assertEquals("김영희", inflatedFull.findViewById<TextView>(R.id.widget_guardian_2_name).text.toString())
        assertEquals("가족 전화", inflatedFull.findViewById<TextView>(R.id.widget_family_list_title).text.toString())
        assertEquals("전체 목록 · 119", inflatedFull.findViewById<TextView>(R.id.widget_family_list_sub).text.toString())
        assertEquals("손전등 켜짐", inflatedFull.findViewById<TextView>(R.id.widget_flashlight_title).text.toString())
        assertEquals("필수 앱", inflatedFull.findViewById<TextView>(R.id.widget_essential_apps_title).text.toString())
        assertEquals("AI 물어보기", inflatedFull.findViewById<TextView>(R.id.widget_ai_ask_title).text.toString())
        assertEquals("☀️", inflatedFull.findViewById<TextView>(R.id.widget_weather_emoji).text.toString())
        assertEquals("서울 14° · 맑음 (최고 17° / 최저 6°)", inflatedFull.findViewById<TextView>(R.id.widget_weather_summary).text.toString())
        val ampmClock = inflatedFull.findViewById<android.widget.TextClock>(R.id.widget_ampm_clock)
        val timeClock = inflatedFull.findViewById<android.widget.TextClock>(R.id.widget_time_clock)
        assertNotNull(ampmClock)
        assertNotNull(timeClock)
        assertEquals("h:mm", timeClock.format12Hour.toString())
        assertEquals("HH:mm", timeClock.format24Hour.toString())
        assertEquals(1, timeClock.maxLines)
        assertEquals(View.VISIBLE, inflatedFull.findViewById<View>(R.id.widget_family_list_sub).visibility)

        val compactViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = context,
            options = Bundle().apply { putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) },
            topGuardians = emptyList(),
            highContrast = true,
            isTorchOn = false,
            weatherEmoji = "🌧️",
            weatherSummary = "부산 11° · 비 (최고 13° / 최저 8°)",
            weatherShort = "부산 11° · 비"
        )
        val inflatedCompact = compactViews.apply(context, FrameLayout(context))
        assertEquals("보호자 등록", inflatedCompact.findViewById<TextView>(R.id.widget_guardian_1_name).text.toString())
        assertEquals("가족 추가", inflatedCompact.findViewById<TextView>(R.id.widget_guardian_2_name).text.toString())
        assertEquals("가족 전화", inflatedCompact.findViewById<TextView>(R.id.widget_family_list_title).text.toString())
        assertEquals("손전등", inflatedCompact.findViewById<TextView>(R.id.widget_flashlight_title).text.toString())
        assertEquals("🌧️", inflatedCompact.findViewById<TextView>(R.id.widget_weather_emoji).text.toString())
        assertEquals("부산 11° · 비", inflatedCompact.findViewById<TextView>(R.id.widget_weather_summary).text.toString())
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_family_list_sub).visibility)
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_flashlight_sub).visibility)
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_essential_apps_sub).visibility)
        assertEquals(View.GONE, inflatedCompact.findViewById<View>(R.id.widget_ai_ask_sub).visibility)
    }

    @Test
    fun `open meteo weather parser extracts temperature condition emoji and daily high low`() {
        val sampleJson = """
            {
              "current": {
                "temperature_2m": 11.6,
                "weather_code": 61
              },
              "daily": {
                "temperature_2m_max": [15.4],
                "temperature_2m_min": [4.2]
              }
            }
        """.trimIndent()

        val parsed = SeniorWeatherService.parseOpenMeteoWeather(sampleJson, "서울", nowMillis = 1000L)
        assertNotNull(parsed)
        assertEquals("서울", parsed!!.locationName)
        assertEquals(12, parsed.temperatureC)
        assertEquals(15, parsed.highTempC)
        assertEquals(4, parsed.lowTempC)
        assertEquals("비", parsed.conditionText)
        assertEquals("🌧️", parsed.emoji)
        assertEquals("서울 12° · 비 (최고 15° / 최저 4°)", parsed.toFullDisplayText())
        assertEquals("서울 12° · 비", parsed.toShortDisplayText())
    }

    @Test
    fun `widget essential apps extra launches main activity cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(
                SeniorHomeWidgetProvider.EXTRA_WIDGET_ACTION,
                SeniorHomeWidgetProvider.ACTION_OPEN_ESSENTIAL_APPS
            )
        }
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity)
            }
        }
    }

    @Test
    fun `widget family phone extra navigates to family list screen with quick 119 and 112 buttons`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val intent = Intent(context, MainActivity::class.java).apply {
            putExtra(
                SeniorHomeWidgetProvider.EXTRA_WIDGET_ACTION,
                SeniorHomeWidgetProvider.ACTION_OPEN_FAMILY_PHONE
            )
        }
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            scenario.onActivity { activity ->
                assertNotNull(activity)
            }
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("family_quick_119_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("family_quick_112_button").assertIsDisplayed()
            composeTestRule.onNodeWithTag("pick_from_contacts_button").assertIsDisplayed()
        }
    }

    @Test
    fun `widget pin request and pinned callback broadcast execute cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val guardians = listOf(
            FamilyContactEntity(id = 1, name = "김철수", relationship = "큰아들", phoneNumber = "010-1111-2222", isPrimaryHelp = true),
            FamilyContactEntity(id = 2, name = "김영희", relationship = "딸", phoneNumber = "010-3333-4444", isPrimaryHelp = true)
        )

        // Verify requestPinWidget safely builds preview RemoteViews and invokes AppWidgetManager
        val result = SeniorHomeWidgetProvider.requestPinWidget(
            context = context,
            topGuardians = guardians,
            highContrast = false
        )
        assertNotNull(result)

        // Verify ACTION_WIDGET_PINNED broadcast refreshes active widget count without crashing
        val provider = SeniorHomeWidgetProvider()
        provider.onReceive(
            context,
            Intent(context, SeniorHomeWidgetProvider::class.java).apply {
                action = SeniorHomeWidgetProvider.ACTION_WIDGET_PINNED
            }
        )
        assertEquals(
            SeniorHomeWidgetProvider.refreshActiveWidgetCount(context),
            SeniorHomeWidgetProvider.activeWidgetCount.value
        )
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
        composeTestRule.onNodeWithTag("home_ai_ask_banner").assertTextContains("AI 질문", substring = true)
        composeTestRule.onNodeWithTag("tile_magnifier").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_family_phone").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_essential_apps").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_display_settings").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("tile_flashlight").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_pin_widget_button").performScrollTo().assertIsDisplayed()

        // Verify bottom navigation bar is removed
        composeTestRule.onNodeWithTag("nav_tab_home").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_tab_apps").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_tab_remote").assertDoesNotExist()
        composeTestRule.onNodeWithTag("nav_tab_alerts").assertDoesNotExist()

        // Open Essential Apps via Home tile, test adding a custom app & reordering, then return
        composeTestRule.onNodeWithTag("tile_essential_apps").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("refresh_remote_apps_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("essential_app_card_dementia").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToKey("kakaotalk")
        composeTestRule.onNodeWithTag("essential_app_card_kakaotalk").assertIsDisplayed()
        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(0)
        composeTestRule.onNodeWithTag("add_essential_app_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("toggle_reorder_mode_button").performScrollTo().assertIsDisplayed()

        // Test Add Custom App dialog -> Manual tab
        composeTestRule.onNodeWithTag("add_essential_app_button").performClick()
        composeTestRule.onNodeWithTag("add_app_tab_2").performClick()
        composeTestRule.onNodeWithTag("custom_app_name_input").performTextInput("농협 콕뱅크")
        composeTestRule.onNodeWithTag("confirm_add_custom_app_button").performClick()
        composeTestRule.waitForIdle()

        // Test Reorder mode toggle and moving KakaoTalk down
        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(0)
        composeTestRule.onNodeWithTag("toggle_reorder_mode_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollAction()).performScrollToKey("kakaotalk")
        composeTestRule.onNodeWithTag("move_app_down_kakaotalk").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("move_app_down_kakaotalk").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNode(hasScrollAction()).performScrollToIndex(0)
        composeTestRule.onNodeWithTag("toggle_reorder_mode_button").performScrollTo().performClick()

        composeTestRule.onNodeWithTag("top_back_button").performClick()
        composeTestRule.waitForIdle()
        // Dismiss/expire snackbar from adding custom app so it does not cover bottom CTA on 320x470 viewport
        composeTestRule.mainClock.advanceTimeBy(4500L)
        composeTestRule.waitForIdle()

        // Open Remote Support via Help Me CTA and verify simplified web viewer link, SMS send, refresh code, copy button, and consent card
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("remote_support_code_text").assertDoesNotExist()
        composeTestRule.onNodeWithTag("share_code_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("remote_viewer_url_text").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("send_code_sms_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("regenerate_code_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("copy_viewer_link_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_control_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_consent_checkbox").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("top_back_button").performClick()

        // Open DisplaySettings from Home header and verify both in-app font scaling and system display settings launcher exist
        composeTestRule.onNodeWithTag("header_settings_button").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("font_level_EXTRA_LARGE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("open_system_display_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("high_contrast_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pin_widget_settings_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_open_premium_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("banner_upgrade_premium_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("free_ad_banner").performScrollTo().assertIsDisplayed()

        // Return from DisplaySettings -> Home
        composeTestRule.onNodeWithTag("top_back_button").performClick()

        // Navigate to Emergency (zero ads, and 119 opens dialer directly with zero popup)
        composeTestRule.onNodeWithTag("tile_emergency").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("emergency_119_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("emergency_119_button").performClick()
        composeTestRule.onNodeWithTag("confirm_emergency_call_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("free_ad_banner").assertDoesNotExist()
    }

    @Test
    fun `repository serializes custom essential apps and merges user-defined ordering`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = SeniorAppDatabase.getInstance(context)
        val repo = SeniorRepository(db.familyContactDao(), db.remoteSupportLogDao())

        val catalog = repo.loadFallbackApps(context)
        val custom = listOf(
            com.example.data.repository.EssentialAppInfo(
                id = "custom_toss_test",
                order = 1001,
                name = "토스",
                packageName = "viva.republica.toss",
                category = "간편 송금",
                description = "송금 앱",
                installGuideTip = "인증",
                iconUrl = "",
                accentHex = 0xFF0064FF,
                isCustom = true
            )
        )
        val serializedCustom = repo.serializeCustomAppsJson(custom)
        val parsedCustom = repo.parseCustomAppsJson(serializedCustom)
        assertEquals(1, parsedCustom.size)
        assertEquals("토스", parsedCustom[0].name)

        val desiredOrder = listOf("custom_toss_test", "youtube", "kakaotalk")
        val parsedOrder = repo.parseAppOrderJson(repo.serializeAppOrderJson(desiredOrder))
        val merged = repo.mergeAndOrderApps(catalog, parsedCustom, parsedOrder)
        assertEquals("custom_toss_test", merged[0].id)
        assertEquals("youtube", merged[1].id)
        assertEquals("kakaotalk", merged[2].id)
    }

    @Test
    fun `remote control accessibility service handles unbound state and command json safely`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(RemoteControlAccessibilityService.isConnected())
        assertFalse(RemoteControlAccessibilityService.isServiceEnabled(context))
        assertFalse(
            RemoteControlAccessibilityService.executeRemoteCommand(
                JSONObject("""{"type":"tap","x":0.5,"y":0.5}""")
            )
        )
        assertFalse(
            RemoteControlAccessibilityService.executeRemoteCommand(
                JSONObject("""{"type":"swipe","x1":0.5,"y1":0.7,"x2":0.5,"y2":0.2}""")
            )
        )
        assertFalse(
            RemoteControlAccessibilityService.executeRemoteCommand(
                JSONObject("""{"type":"back"}""")
            )
        )
    }

    @Test
    fun `remote support screen opens accessibility disclosure dialog with guide image when tapping remote control opt-in`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("accessibility_guide_image").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("remote_control_settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("disclosure_accessibility_guide_image").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_open_accessibility_settings").assertIsDisplayed()
    }

    @Test
    fun `remote support foreground notification enforces immediate behavior ongoing flags and stop action`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        RemoteSupportService.createNotificationChannel(context)
        val notification = RemoteSupportService.buildRemoteSupportNotification(context, "482915")

        assertEquals(
            android.app.Notification.CATEGORY_SERVICE,
            notification.category
        )
        assertEquals(
            android.app.Notification.VISIBILITY_PUBLIC,
            notification.visibility
        )
        assertEquals(
            RemoteSupportService.CHANNEL_ID,
            notification.channelId
        )
        assertEquals(
            true,
            notification.extras.getBoolean(android.app.Notification.EXTRA_SHOW_CHRONOMETER)
        )
        assertFalse((notification.flags and android.app.Notification.FLAG_ONLY_ALERT_ONCE) == 0)
        assertEquals(
            R.drawable.ic_stat_remote_support,
            notification.smallIcon.resId
        )
        assertFalse((notification.flags and android.app.Notification.FLAG_ONGOING_EVENT) == 0)
        assertEquals(
            "원격지원 화면 공유 중",
            notification.extras.getString(android.app.Notification.EXTRA_TITLE)
        )
        assertEquals(1, notification.actions.size)
        assertEquals("지원 종료", notification.actions[0].title.toString())
    }

    @Test
    fun `remote support enables screen share immediately upon senior consent without ad gate`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("cta_help_me_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Ad gate / premium upsell buttons should not exist
        composeTestRule.onNodeWithTag("watch_rewarded_ad_button").assertDoesNotExist()
        composeTestRule.onNodeWithTag("remote_go_premium_button").assertDoesNotExist()

        composeTestRule.onNodeWithTag("start_screen_share_button").performScrollTo().assertIsNotEnabled()
        composeTestRule.onNodeWithTag("remote_consent_checkbox").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_screen_share_button").performScrollTo().assertIsEnabled()
        composeTestRule.onNodeWithTag("start_screen_share_button").assertTextContains("동의하고 화면 공유 바로 시작", substring = true)
    }

    @Test
    fun `lg stock launcher is excluded from programmatic widget pinning on android 13`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val originalManufacturer = android.os.Build.MANUFACTURER
        val originalBrand = android.os.Build.BRAND
        try {
            org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build::class.java, "MANUFACTURER", "LGE")
            org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build::class.java, "BRAND", "lge")
            assertFalse(SeniorHomeWidgetProvider.isPinSupported(context))
            assertEquals(true, SeniorHomeWidgetProvider.isLgStockLauncher(context))
        } finally {
            org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build::class.java, "MANUFACTURER", originalManufacturer)
            org.robolectric.util.ReflectionHelpers.setStaticField(android.os.Build::class.java, "BRAND", originalBrand)
        }
    }

    @Test
    fun `tapping home widget button opens guide dialog with go home button when auto pin is unavailable`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("home_pin_widget_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("widget_guide_dialog_title").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_guide_go_home_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_guide_close_button").performClick()
    }

    @Test
    @Config(sdk = [35], qualifiers = "w412dp-h915dp")
    fun `home screen shows A design two by two tiles emergency 119 bar and mini actions`() {
        composeTestRule.waitForIdle()

        // 2x2 큰 아이콘 타일 — 설명 문장 없이 이름만
        composeTestRule.onNodeWithTag("tile_family_phone").assertTextContains("가족 전화", substring = true)
        composeTestRule.onNodeWithTag("tile_essential_apps").assertTextContains("필수 앱", substring = true)
        composeTestRule.onNodeWithTag("tile_magnifier").assertTextContains("돋보기", substring = true)
        composeTestRule.onNodeWithTag("tile_flashlight").assertTextContains("손전등", substring = true)

        // 긴급 119 가로 바 + 하단 보조 원형 아이콘 4개
        composeTestRule.onNodeWithTag("tile_emergency").assertTextContains("긴급 119", substring = true)
        composeTestRule.onNodeWithTag("home_ai_ask_banner").assertTextContains("AI 질문", substring = true)
        composeTestRule.onNodeWithTag("tile_display_settings").assertTextContains("큰글씨", substring = true)
        composeTestRule.onNodeWithTag("cta_help_me_button").assertTextContains("원격지원", substring = true)
        composeTestRule.onNodeWithTag("home_pin_widget_button").assertTextContains("위젯", substring = true)

        // Read all boundsInRoot at the same scroll offset so viewport scroll never skews Y comparisons
        val familyBounds = composeTestRule.onNodeWithTag("tile_family_phone").fetchSemanticsNode().boundsInRoot
        val appsBounds = composeTestRule.onNodeWithTag("tile_essential_apps").fetchSemanticsNode().boundsInRoot
        val magnifierBounds = composeTestRule.onNodeWithTag("tile_magnifier").fetchSemanticsNode().boundsInRoot
        val flashlightBounds = composeTestRule.onNodeWithTag("tile_flashlight").fetchSemanticsNode().boundsInRoot
        val emergencyBounds = composeTestRule.onNodeWithTag("tile_emergency").fetchSemanticsNode().boundsInRoot
        val aiBounds = composeTestRule.onNodeWithTag("home_ai_ask_banner").fetchSemanticsNode().boundsInRoot
        val widgetBounds = composeTestRule.onNodeWithTag("home_pin_widget_button").fetchSemanticsNode().boundsInRoot

        // Row 1: 가족 전화 | 필수 앱
        assert(kotlin.math.abs(familyBounds.top - appsBounds.top) < 5f) { "family=$familyBounds, apps=$appsBounds" }
        assert(appsBounds.left > familyBounds.left) { "family=$familyBounds, apps=$appsBounds" }
        // Row 2: 돋보기 | 손전등
        assert(kotlin.math.abs(magnifierBounds.top - flashlightBounds.top) < 5f) { "magnifier=$magnifierBounds, flashlight=$flashlightBounds" }
        assert(magnifierBounds.top > familyBounds.bottom - 1f) { "family=$familyBounds, magnifier=$magnifierBounds" }
        // 긴급 119 bar spans the full width below the 2x2 grid
        assert(emergencyBounds.top > magnifierBounds.bottom - 1f) { "magnifier=$magnifierBounds, emergency=$emergencyBounds" }
        assert(emergencyBounds.width > familyBounds.width * 1.5f) { "family=$familyBounds, emergency=$emergencyBounds" }
        // Mini row below the 119 bar: AI 질문 … 위젯
        assert(aiBounds.top > emergencyBounds.bottom - 1f) { "emergency=$emergencyBounds, ai=$aiBounds" }
        assert(kotlin.math.abs(aiBounds.top - widgetBounds.top) < 5f) { "ai=$aiBounds, widget=$widgetBounds" }
        assert(widgetBounds.left > aiBounds.left) { "ai=$aiBounds, widget=$widgetBounds" }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w412dp-h915dp")
    fun `family phone screen highlights address book import and routes fab to phone contacts`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tile_family_phone").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pick_from_contacts_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pick_from_contacts_button").assertTextContains("휴대폰 주소록에서 가족 불러오기", substring = true)
        composeTestRule.onNodeWithTag("add_family_contact_fab").assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_add_contact_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("empty_add_contact_button").assertTextContains("가족 연락처 직접 입력하기", substring = true)
    }

    @Test
    fun `widget font scale applies fixed dp sizes independent of large system font scale`() {
        val baseContext = ApplicationProvider.getApplicationContext<Context>()
        val largeFontConfig = android.content.res.Configuration(baseContext.resources.configuration).apply {
            fontScale = 2.0f
        }
        val largeFontContext = baseContext.createConfigurationContext(largeFontConfig)
        val density = largeFontContext.resources.displayMetrics.density

        val smallViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = largeFontContext,
            topGuardians = emptyList(),
            highContrast = false,
            widgetFontScale = com.example.ui.theme.WidgetFontScaleLevel.SMALL
        )
        val normalViews = SeniorHomeWidgetProvider.buildRemoteViews(
            context = largeFontContext,
            topGuardians = emptyList(),
            highContrast = false,
            widgetFontScale = com.example.ui.theme.WidgetFontScaleLevel.NORMAL
        )
        val inflatedSmall = smallViews.apply(largeFontContext, FrameLayout(largeFontContext))
        val inflatedNormal = normalViews.apply(largeFontContext, FrameLayout(largeFontContext))

        val smallTitlePx = inflatedSmall.findViewById<TextView>(R.id.widget_family_list_title).textSize
        val normalTitlePx = inflatedNormal.findViewById<TextView>(R.id.widget_family_list_title).textSize
        val smallClockPx = inflatedSmall.findViewById<TextView>(R.id.widget_time_clock).textSize
        val normalClockPx = inflatedNormal.findViewById<TextView>(R.id.widget_time_clock).textSize

        // Fixed dp scaling: normal title stays 23dp regardless of system fontScale = 2.0f
        assertEquals(23f * density, normalTitlePx, 0.5f)
        assertEquals(34f * density, normalClockPx, 0.5f)
        assertEquals(23f * 0.78f * density, smallTitlePx, 0.5f)
        assert(smallTitlePx < normalTitlePx) { "small=$smallTitlePx, normal=$normalTitlePx" }
        assert(smallClockPx < normalClockPx) { "smallClock=$smallClockPx, normalClock=$normalClockPx" }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w412dp-h915dp")
    fun `display settings exposes separate widget font size controls and updates live preview`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("header_settings_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("widget_font_level_SMALL").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_font_level_NORMAL").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_font_level_LARGE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_font_level_EXTRA_LARGE").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("widget_font_preview_card").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("widget_font_level_SMALL").performScrollTo().performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000L) {
            composeTestRule
                .onAllNodesWithTag("widget_font_preview_label")
                .fetchSemanticsNodes()
                .any { node ->
                    node.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                        ?.any { it.text.contains("작게") } == true
                }
        }
        composeTestRule.onNodeWithTag("widget_font_preview_label").assertTextContains("위젯 미리보기 (작게)", substring = true)
    }

    @Test
    fun `admob ids always resolve to production ids and never google test ids`() {
        assertEquals(
            "ca-app-pub-2281115817010682/2591752040",
            com.example.ui.components.resolveBannerAdUnitId("")
        )
        assertEquals(
            "ca-app-pub-2281115817010682/2591752040",
            com.example.ui.components.resolveBannerAdUnitId("ca-app-pub-3940256099942544/6300978111")
        )
        assertFalse(BuildConfig.ADMOB_APP_ID.startsWith("ca-app-pub-3940256099942544"))
        assertFalse(BuildConfig.ADMOB_BANNER_AD_UNIT_ID.startsWith("ca-app-pub-3940256099942544"))
        assertEquals("ca-app-pub-2281115817010682~8630867584", BuildConfig.ADMOB_APP_ID)
        assertEquals("ca-app-pub-2281115817010682/2591752040", BuildConfig.ADMOB_BANNER_AD_UNIT_ID)
    }

    @Test
    fun `web json parser supports webUrl-only apps and fallback lists dementia app first`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = SeniorAppDatabase.getInstance(context)
        val repo = SeniorRepository(db.familyContactDao(), db.remoteSupportLogDao())

        val fallback = repo.loadFallbackApps(context)
        assertEquals("dementia", fallback[0].id)
        assertEquals("치매 예방 앱", fallback[0].name)
        assertEquals("https://cronya.pe.kr/dementia/", fallback[0].webUrl)
        assertEquals(true, fallback[0].hasWebUrl)
        assertEquals(true, fallback[0].isWebOnly)
        assertEquals("presbyopia", fallback[1].id)
        assertEquals("노안 방지 앱", fallback[1].name)
        assertEquals("kr.pe.cronya.twa", fallback[1].packageName)

        val remoteJson = """
            {
              "version": 2,
              "apps": [
                { "id": "dementia_web", "order": 1, "name": "치매 예방", "webUrl": "https://cronya.pe.kr/dementia/" },
                { "id": "eye_care", "order": 2, "name": "노안 방지", "packageName": "kr.pe.cronya.eye", "webUrl": "https://cronya.pe.kr/eye/" }
              ]
            }
        """.trimIndent()
        val parsed = repo.parseEssentialAppsJson(remoteJson)
        assertEquals(2, parsed.size)
        assertEquals("web:dementia_web", parsed[0].packageName)
        assertEquals(true, parsed[0].isWebOnly)
        assertEquals("kr.pe.cronya.eye", parsed[1].packageName)
        assertEquals("https://cronya.pe.kr/eye/", parsed[1].webUrl)
        assertEquals(true, parsed[1].hasWebUrl)
    }

    @Test
    @Config(sdk = [35], qualifiers = "w412dp-h915dp")
    fun `essential apps screen shows dementia web app at the top with direct launch button`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("tile_essential_apps").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("essential_app_card_dementia").assertIsDisplayed()
        composeTestRule.onNodeWithTag("essential_app_badge_dementia").assertTextContains("바로 실행", substring = true)
        composeTestRule.onNodeWithTag("essential_app_action_dementia").assertTextContains("치매 예방 앱 열기", substring = true)
        composeTestRule.onNodeWithTag("toggle_local_install_dementia").assertDoesNotExist()
        composeTestRule.onNodeWithTag("essential_app_card_presbyopia").assertIsDisplayed()
        val dementiaBounds = composeTestRule.onNodeWithTag("essential_app_card_dementia").fetchSemanticsNode().boundsInRoot
        val presbyopiaBounds = composeTestRule.onNodeWithTag("essential_app_card_presbyopia").fetchSemanticsNode().boundsInRoot
        val kakaoBounds = composeTestRule.onNodeWithTag("essential_app_card_kakaotalk").fetchSemanticsNode().boundsInRoot
        assert(dementiaBounds.top < presbyopiaBounds.top) { "dementia=$dementiaBounds, presbyopia=$presbyopiaBounds" }
        assert(presbyopiaBounds.top < kakaoBounds.top) { "presbyopia=$presbyopiaBounds, kakao=$kakaoBounds" }
    }

    @Test
    fun `home greeting catalog filters by time slot and avoids immediate repeats`() {
        assertEquals(GreetingTimeSlot.MORNING, HomeGreetingCatalog.slotForHour(7))
        assertEquals(GreetingTimeSlot.AFTERNOON, HomeGreetingCatalog.slotForHour(13))
        assertEquals(GreetingTimeSlot.EVENING, HomeGreetingCatalog.slotForHour(21))
        assertEquals(GreetingTimeSlot.EVENING, HomeGreetingCatalog.slotForHour(2))

        val morningCandidates = HomeGreetingCatalog.candidatesForHour(8)
        assertTrue(morningCandidates.any { it.timeSlot == GreetingTimeSlot.MORNING })
        assertTrue(morningCandidates.none { it.timeSlot == GreetingTimeSlot.AFTERNOON })
        assertTrue(morningCandidates.none { it.timeSlot == GreetingTimeSlot.EVENING })

        val rng = Random(42)
        var previous = HomeGreetingCatalog.nextRandomGreeting(hourOfDay = 9, random = rng)
        repeat(20) {
            val next = HomeGreetingCatalog.nextRandomGreeting(
                hourOfDay = 9,
                previousId = previous.id,
                random = rng
            )
            assertNotEquals(previous.id, next.id)
            previous = next
        }
    }

    @Test
    @Config(sdk = [35], qualifiers = "w412dp-h915dp")
    fun `home screen replaces hyodophone title with rotating greetings and updates widget text`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertFalse(context.getString(R.string.widget_senior_title).contains("효도폰"))
        assertTrue(context.getString(R.string.widget_senior_title).contains("노인 필수 앱"))

        composeTestRule.waitForIdle()
        val initialTitleNode = composeTestRule
            .onNodeWithTag("hero_greeting_title_text", useUnmergedTree = true)
            .fetchSemanticsNode()
        val initialTitle = initialTitleNode.config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
            ?.joinToString("") ?: ""
        val validTitles = HomeGreetingCatalog.allGreetings.map { it.title }.toSet()
        assertTrue("Unexpected initial title: $initialTitle", initialTitle in validTitles)
        assertFalse(initialTitle.contains("효도폰"))

        composeTestRule.onNodeWithTag("hero_greeting_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 3000L) {
            val nodes = composeTestRule
                .onAllNodesWithTag("hero_greeting_title_text", useUnmergedTree = true)
                .fetchSemanticsNodes()
            if (nodes.size != 1) return@waitUntil false
            val current = nodes.first().config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
                ?.joinToString("") ?: ""
            current.isNotBlank() && current != initialTitle
        }

        val updatedTitle = composeTestRule
            .onNodeWithTag("hero_greeting_title_text", useUnmergedTree = true)
            .fetchSemanticsNode()
            .config.getOrNull(androidx.compose.ui.semantics.SemanticsProperties.Text)
            ?.joinToString("") ?: ""
        assertNotEquals(initialTitle, updatedTitle)
        assertTrue("Unexpected updated title: $updatedTitle", updatedTitle in validTitles)
    }
}
