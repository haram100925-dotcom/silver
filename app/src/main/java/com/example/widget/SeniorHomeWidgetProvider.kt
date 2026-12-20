package com.example.widget

import android.Manifest
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.service.FlashlightHelper
import com.example.service.SeniorWeatherService
import com.example.ui.theme.WidgetFontScaleLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SeniorHomeWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_WIDGET_PINNED -> {
                refreshActiveWidgetCount(context)
                updateAllWidgets(context)
                Toast.makeText(
                    context,
                    "바탕화면에 노인 필수 앱 위젯이 바로 적용되었습니다!",
                    Toast.LENGTH_LONG
                ).show()
                openDeviceHomeScreen(context)
            }
            ACTION_TOGGLE_TORCH -> {
                val toggledState = FlashlightHelper(context).toggle()
                if (toggledState != null) {
                    val pendingResult = goAsync()
                    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                        try {
                            renderAllExistingWidgets(context)
                        } finally {
                            pendingResult.finish()
                        }
                    }
                    Toast.makeText(
                        context,
                        if (toggledState) "손전등을 켰습니다." else "손전등을 껐습니다.",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        "이 기기에서는 손전등을 사용할 수 없습니다.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            ACTION_REFRESH_WEATHER -> {
                Toast.makeText(
                    context,
                    "오늘 날씨를 새로 불러오고 있습니다...",
                    Toast.LENGTH_SHORT
                ).show()
                val pendingResult = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        val fetched = SeniorWeatherService.fetchAndCacheWeather(context)
                        renderAllExistingWidgets(context)
                        withContext(Dispatchers.Main) {
                            val msg = if (fetched != null) {
                                "${fetched.emoji} ${fetched.toFullDisplayText()}"
                            } else {
                                "인터넷 연결이 원활하지 않아 저장된 날씨를 표시합니다."
                            }
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        refreshActiveWidgetCount(context)
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        super.onDeleted(context, appWidgetIds)
        refreshActiveWidgetCount(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        refreshActiveWidgetCount(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refreshActiveWidgetCount(context)
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val prefsRepo = UserPreferencesRepository(appContext)
                var prefs = runCatching { prefsRepo.preferencesFlow.first() }.getOrDefault(UserPreferences())
                val isWeatherStale = prefs.widgetWeatherUpdatedAt == 0L ||
                    (System.currentTimeMillis() - prefs.widgetWeatherUpdatedAt) > SeniorWeatherService.STALE_THRESHOLD_MS
                if (isWeatherStale) {
                    val refreshed = SeniorWeatherService.fetchAndCacheWeather(appContext)
                    if (refreshed != null) {
                        prefs = prefs.copy(
                            widgetWeatherEmoji = refreshed.emoji,
                            widgetWeatherSummary = refreshed.toFullDisplayText(),
                            widgetWeatherShort = refreshed.toShortDisplayText(),
                            widgetWeatherUpdatedAt = refreshed.updatedAtMillis
                        )
                    }
                }

                val db = SeniorAppDatabase.getInstance(appContext)
                val topGuardians = db.familyContactDao().getAllContactsOnce().take(2)
                val isTorchOn = FlashlightHelper.isTorchOn.value

                for (appWidgetId in appWidgetIds) {
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val views = buildRemoteViews(
                        context = context,
                        options = options,
                        topGuardians = topGuardians,
                        highContrast = prefs.highContrastMode,
                        isTorchOn = isTorchOn,
                        weatherEmoji = prefs.widgetWeatherEmoji,
                        weatherSummary = prefs.widgetWeatherSummary,
                        weatherShort = prefs.widgetWeatherShort,
                        widgetFontScale = prefs.widgetFontScaleLevel
                    )
                    appWidgetManager.updateAppWidget(appWidgetId, views)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val appContext = context.applicationContext
                val db = SeniorAppDatabase.getInstance(appContext)
                val topGuardians = db.familyContactDao().getAllContactsOnce().take(2)
                val prefs = runCatching {
                    UserPreferencesRepository(appContext).preferencesFlow.first()
                }.getOrDefault(UserPreferences())

                val views = buildRemoteViews(
                    context = context,
                    options = newOptions,
                    topGuardians = topGuardians,
                    highContrast = prefs.highContrastMode,
                    isTorchOn = FlashlightHelper.isTorchOn.value,
                    weatherEmoji = prefs.widgetWeatherEmoji,
                    weatherSummary = prefs.widgetWeatherSummary,
                    weatherShort = prefs.widgetWeatherShort,
                    widgetFontScale = prefs.widgetFontScaleLevel
                )
                appWidgetManager.updateAppWidget(appWidgetId, views)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_WIDGET_ACTION = "extra_widget_action"
        const val ACTION_OPEN_HOME = "widget_open_home"
        const val ACTION_OPEN_FAMILY_PHONE = "widget_open_family_phone"
        const val ACTION_OPEN_ESSENTIAL_APPS = "widget_open_essential_apps"
        const val ACTION_OPEN_AI_ASK = "widget_open_ai_ask"
        const val ACTION_WIDGET_PINNED = "com.example.widget.ACTION_WIDGET_PINNED"
        const val ACTION_REFRESH_WEATHER = "com.example.widget.ACTION_REFRESH_WEATHER"
        const val ACTION_TOGGLE_TORCH = "com.example.widget.ACTION_TOGGLE_TORCH"

        private const val REQUEST_CODE_OPEN_HOME = 1001
        private const val REQUEST_CODE_REFRESH_WEATHER = 1002
        private const val REQUEST_CODE_GUARDIAN_1 = 2001
        private const val REQUEST_CODE_GUARDIAN_2 = 2002
        private const val REQUEST_CODE_ADD_FAMILY_1 = 2101
        private const val REQUEST_CODE_ADD_FAMILY_2 = 2102
        private const val REQUEST_CODE_FAMILY_LIST = 3001
        private const val REQUEST_CODE_TOGGLE_TORCH = 3002
        private const val REQUEST_CODE_ESSENTIAL_APPS = 4001
        private const val REQUEST_CODE_AI_ASK = 4002
        private const val REQUEST_CODE_WIDGET_PINNED = 5001

        private val _activeWidgetCount = MutableStateFlow(0)
        val activeWidgetCount: StateFlow<Int> = _activeWidgetCount.asStateFlow()

        private suspend fun renderAllExistingWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, SeniorHomeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            _activeWidgetCount.value = ids.size
            if (ids.isEmpty()) return

            val prefs = runCatching {
                UserPreferencesRepository(appContext).preferencesFlow.first()
            }.getOrDefault(UserPreferences())
            val topGuardians = SeniorAppDatabase.getInstance(appContext).familyContactDao().getAllContactsOnce().take(2)
            val isTorchOn = FlashlightHelper.isTorchOn.value

            for (appWidgetId in ids) {
                val options = manager.getAppWidgetOptions(appWidgetId)
                val views = buildRemoteViews(
                    context = appContext,
                    options = options,
                    topGuardians = topGuardians,
                    highContrast = prefs.highContrastMode,
                    isTorchOn = isTorchOn,
                    weatherEmoji = prefs.widgetWeatherEmoji,
                    weatherSummary = prefs.widgetWeatherSummary,
                    weatherShort = prefs.widgetWeatherShort,
                    widgetFontScale = prefs.widgetFontScaleLevel
                )
                manager.updateAppWidget(appWidgetId, views)
            }
        }

        private fun applyWidgetFontScale(views: RemoteViews, fontScale: WidgetFontScaleLevel) {
            val m = fontScale.multiplier
            fun setDp(viewId: Int, baseDp: Float) {
                views.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_DIP, baseDp * m)
            }
            // Clock & weather header
            setDp(R.id.widget_ampm_clock, 18f)
            setDp(R.id.widget_time_clock, 34f)
            setDp(R.id.widget_date_clock, 15f)
            setDp(R.id.widget_open_home_badge, 13f)
            setDp(R.id.widget_weather_emoji, 24f)
            setDp(R.id.widget_weather_summary, 19f)
            setDp(R.id.widget_weather_refresh_hint, 19f)
            // Primary guardians
            setDp(R.id.widget_guardian_1_badge, 14f)
            setDp(R.id.widget_guardian_1_name, 23f)
            setDp(R.id.widget_guardian_1_sub, 14f)
            setDp(R.id.widget_guardian_2_badge, 14f)
            setDp(R.id.widget_guardian_2_name, 23f)
            setDp(R.id.widget_guardian_2_sub, 14f)
            // Action buttons
            setDp(R.id.widget_family_list_title, 23f)
            setDp(R.id.widget_family_list_sub, 14f)
            setDp(R.id.widget_flashlight_title, 23f)
            setDp(R.id.widget_flashlight_sub, 14f)
            setDp(R.id.widget_essential_apps_title, 23f)
            setDp(R.id.widget_essential_apps_sub, 14f)
            setDp(R.id.widget_ai_ask_title, 21f)
            setDp(R.id.widget_ai_ask_sub, 14f)
        }

        fun buildRemoteViews(
            context: Context,
            options: Bundle? = null,
            topGuardians: List<FamilyContactEntity>,
            highContrast: Boolean,
            isTorchOn: Boolean = FlashlightHelper.isTorchOn.value,
            weatherEmoji: String = "🌤️",
            weatherSummary: String = "오늘 날씨 확인 · 눌러서 새로고침",
            weatherShort: String = "날씨 확인 ↻",
            widgetFontScale: WidgetFontScaleLevel = WidgetFontScaleLevel.NORMAL
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_senior_home)
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 290) ?: 290
            val isCompactHeight = minHeightDp in 1..295
            applyWidgetFontScale(views, widgetFontScale)

            // Theme styling (Normal vs High Contrast)
            views.setInt(
                R.id.widget_root,
                "setBackgroundResource",
                if (highContrast) R.drawable.bg_widget_container_hc else R.drawable.bg_widget_container
            )
            views.setInt(
                R.id.widget_clock_card,
                "setBackgroundResource",
                if (highContrast) R.drawable.bg_widget_clock_card_hc else R.drawable.bg_widget_clock_card
            )
            views.setInt(
                R.id.widget_weather_row,
                "setBackgroundResource",
                if (highContrast) R.drawable.bg_widget_weather_chip_hc else R.drawable.bg_widget_weather_chip
            )
            views.setTextColor(
                R.id.widget_ampm_clock,
                if (highContrast) 0xFF000000.toInt() else 0xFF1D4ED8.toInt()
            )
            views.setTextColor(
                R.id.widget_time_clock,
                if (highContrast) 0xFF000000.toInt() else 0xFF0F2C67.toInt()
            )
            views.setTextColor(
                R.id.widget_date_clock,
                if (highContrast) 0xFF000000.toInt() else 0xFF1D4ED8.toInt()
            )
            views.setTextColor(
                R.id.widget_weather_summary,
                if (highContrast) 0xFF000000.toInt() else 0xFF0F2C67.toInt()
            )
            views.setTextColor(
                R.id.widget_weather_refresh_hint,
                if (highContrast) 0xFF000000.toInt() else 0xFF1D4ED8.toInt()
            )

            // 1a. Top clock header -> open Home
            views.setOnClickPendingIntent(
                R.id.widget_clock_header,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_OPEN_HOME,
                    widgetAction = ACTION_OPEN_HOME
                )
            )

            // 1b. Weather row directly under clock -> large text & tap to refresh weather
            views.setTextViewText(R.id.widget_weather_emoji, weatherEmoji)
            views.setTextViewText(
                R.id.widget_weather_summary,
                if (isCompactHeight) weatherShort else weatherSummary
            )
            val refreshWeatherIntent = Intent(context, SeniorHomeWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WEATHER
            }
            val refreshWeatherPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_REFRESH_WEATHER,
                refreshWeatherIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_weather_row, refreshWeatherPendingIntent)

            // Button 1 & 2: Top 2 primary guardians
            bindGuardianSlot(
                context = context,
                views = views,
                slotIndex = 0,
                contact = topGuardians.getOrNull(0),
                isCompactHeight = isCompactHeight,
                cardId = R.id.widget_guardian_1_card,
                iconId = R.id.widget_guardian_1_icon,
                badgeId = R.id.widget_guardian_1_badge,
                nameId = R.id.widget_guardian_1_name,
                subId = R.id.widget_guardian_1_sub,
                callRequestCode = REQUEST_CODE_GUARDIAN_1,
                addRequestCode = REQUEST_CODE_ADD_FAMILY_1
            )

            bindGuardianSlot(
                context = context,
                views = views,
                slotIndex = 1,
                contact = topGuardians.getOrNull(1),
                isCompactHeight = isCompactHeight,
                cardId = R.id.widget_guardian_2_card,
                iconId = R.id.widget_guardian_2_icon,
                badgeId = R.id.widget_guardian_2_badge,
                nameId = R.id.widget_guardian_2_name,
                subId = R.id.widget_guardian_2_sub,
                callRequestCode = REQUEST_CODE_GUARDIAN_2,
                addRequestCode = REQUEST_CODE_ADD_FAMILY_2
            )

            // Button 3: Family Phone List -> open FamilyPhoneScreen (shows all contacts + quick 119/112)
            views.setOnClickPendingIntent(
                R.id.widget_family_list_card,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_FAMILY_LIST,
                    widgetAction = ACTION_OPEN_FAMILY_PHONE
                )
            )
            views.setViewVisibility(
                R.id.widget_family_list_sub,
                if (isCompactHeight) View.GONE else View.VISIBLE
            )

            // Button 4: Flashlight toggle directly on device
            views.setInt(
                R.id.widget_flashlight_card,
                "setBackgroundResource",
                if (isTorchOn) R.drawable.bg_widget_flashlight_on else R.drawable.bg_widget_flashlight_off
            )
            views.setImageViewResource(
                R.id.widget_flashlight_icon,
                if (isTorchOn) R.drawable.ic_widget_flashlight_on else R.drawable.ic_widget_flashlight
            )
            views.setTextViewText(
                R.id.widget_flashlight_title,
                if (isTorchOn) "손전등 켜짐" else "손전등"
            )
            views.setTextColor(
                R.id.widget_flashlight_title,
                if (isTorchOn) 0xFF1F1600.toInt() else 0xFFFFFFFF.toInt()
            )
            views.setTextViewText(
                R.id.widget_flashlight_sub,
                if (isTorchOn) "누르면 꺼집니다" else "눌러서 켜기"
            )
            views.setTextColor(
                R.id.widget_flashlight_sub,
                if (isTorchOn) 0xFF451A03.toInt() else 0xFFFEF3C7.toInt()
            )
            views.setViewVisibility(
                R.id.widget_flashlight_sub,
                if (isCompactHeight) View.GONE else View.VISIBLE
            )
            val torchIntent = Intent(context, SeniorHomeWidgetProvider::class.java).apply {
                action = ACTION_TOGGLE_TORCH
            }
            val torchPendingIntent = PendingIntent.getBroadcast(
                context,
                REQUEST_CODE_TOGGLE_TORCH,
                torchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_flashlight_card, torchPendingIntent)

            // Button 5: Essential Apps -> open app directly to EssentialAppsScreen
            views.setOnClickPendingIntent(
                R.id.widget_essential_apps_card,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_ESSENTIAL_APPS,
                    widgetAction = ACTION_OPEN_ESSENTIAL_APPS
                )
            )
            views.setViewVisibility(
                R.id.widget_essential_apps_sub,
                if (isCompactHeight) View.GONE else View.VISIBLE
            )

            // Button 6: AI Ask -> open Google Gemini / Assistant
            views.setOnClickPendingIntent(
                R.id.widget_ai_ask_card,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_AI_ASK,
                    widgetAction = ACTION_OPEN_AI_ASK
                )
            )
            views.setViewVisibility(
                R.id.widget_ai_ask_sub,
                if (isCompactHeight) View.GONE else View.VISIBLE
            )

            return views
        }

        private fun bindGuardianSlot(
            context: Context,
            views: RemoteViews,
            slotIndex: Int,
            contact: FamilyContactEntity?,
            isCompactHeight: Boolean,
            cardId: Int,
            iconId: Int,
            badgeId: Int,
            nameId: Int,
            subId: Int,
            callRequestCode: Int,
            addRequestCode: Int
        ) {
            if (contact != null) {
                views.setInt(cardId, "setBackgroundResource", R.drawable.bg_widget_guardian_active)
                views.setImageViewResource(iconId, R.drawable.ic_widget_phone)
                views.setTextViewText(badgeId, "${contact.relationship} · 전화")
                views.setTextColor(badgeId, 0xFFDCFCE7.toInt())
                views.setTextViewText(nameId, contact.name)
                views.setTextColor(nameId, 0xFFFFFFFF.toInt())
                views.setTextViewText(subId, contact.phoneNumber)
                views.setTextColor(subId, 0xFFECFDF5.toInt())
                views.setViewVisibility(subId, if (isCompactHeight) View.GONE else View.VISIBLE)

                val sanitized = contact.phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
                val hasCallPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CALL_PHONE
                ) == PackageManager.PERMISSION_GRANTED
                val action = if (hasCallPermission && sanitized.isNotEmpty()) {
                    Intent.ACTION_CALL
                } else {
                    Intent.ACTION_DIAL
                }
                val callIntent = Intent(action, Uri.parse("tel:$sanitized")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                val pendingIntent = PendingIntent.getActivity(
                    context,
                    callRequestCode,
                    callIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(cardId, pendingIntent)
            } else {
                views.setInt(cardId, "setBackgroundResource", R.drawable.bg_widget_guardian_empty)
                views.setImageViewResource(iconId, R.drawable.ic_widget_person_add)
                views.setTextViewText(badgeId, "주 보호자 ${slotIndex + 1}")
                views.setTextColor(badgeId, 0xFF065F46.toInt())
                views.setTextViewText(nameId, if (slotIndex == 0) "보호자 등록" else "가족 추가")
                views.setTextColor(nameId, 0xFF064E3B.toInt())
                views.setTextViewText(subId, "눌러서 등록")
                views.setTextColor(subId, 0xFF047857.toInt())
                views.setViewVisibility(subId, if (isCompactHeight) View.GONE else View.VISIBLE)

                val addIntent = createMainActivityPendingIntent(
                    context = context,
                    requestCode = addRequestCode,
                    widgetAction = ACTION_OPEN_FAMILY_PHONE
                )
                views.setOnClickPendingIntent(cardId, addIntent)
            }
        }

        private fun createMainActivityPendingIntent(
            context: Context,
            requestCode: Int,
            widgetAction: String
        ): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                action = "com.example.widget.ACTION_$widgetAction"
                putExtra(EXTRA_WIDGET_ACTION, widgetAction)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        fun refreshActiveWidgetCount(context: Context): Int {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, SeniorHomeWidgetProvider::class.java)
            val count = runCatching { manager.getAppWidgetIds(component).size }.getOrDefault(0)
            _activeWidgetCount.value = count
            return count
        }

        suspend fun refreshAllWidgetsNow(context: Context) {
            withContext(Dispatchers.IO) {
                renderAllExistingWidgets(context)
            }
        }

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, SeniorHomeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            _activeWidgetCount.value = ids.size
            if (ids.isEmpty()) return

            val updateIntent = Intent(appContext, SeniorHomeWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appContext.sendBroadcast(updateIntent)
        }

        fun isLgDevice(): Boolean =
            Build.MANUFACTURER.equals("LGE", ignoreCase = true) ||
                Build.BRAND.equals("lge", ignoreCase = true)

        fun getDefaultLauncherPackage(context: Context): String? {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }
            val resolveInfo = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    context.packageManager.resolveActivity(
                        homeIntent,
                        PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
                    )
                } else {
                    @Suppress("DEPRECATION")
                    context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
                }
            }.getOrNull()
            return resolveInfo?.activityInfo?.packageName
        }

        fun isLgStockLauncher(context: Context): Boolean {
            val launcherPkg = getDefaultLauncherPackage(context)
            if (!launcherPkg.isNullOrBlank() && launcherPkg != "android") {
                return launcherPkg.startsWith("com.lge.", ignoreCase = true)
            }
            return isLgDevice()
        }

        fun isPinSupported(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            // LG stock launcher (com.lge.launcher3 / AddItemActivity) silently fails or throws ClassCastException across Android 8-13
            if (isLgStockLauncher(context)) return false
            val manager = AppWidgetManager.getInstance(context)
            return runCatching { manager.isRequestPinAppWidgetSupported }.getOrDefault(false)
        }

        fun requestPinWidget(
            context: Context,
            topGuardians: List<FamilyContactEntity> = emptyList(),
            highContrast: Boolean = false,
            weatherEmoji: String = "🌤️",
            weatherSummary: String = "오늘 날씨 확인 · 눌러서 새로고침",
            weatherShort: String = "날씨 확인 ↻",
            widgetFontScale: WidgetFontScaleLevel = WidgetFontScaleLevel.NORMAL
        ): Boolean {
            if (!isPinSupported(context)) return false
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(context)

            val component = ComponentName(appContext, SeniorHomeWidgetProvider::class.java)
            val pinnedIntent = Intent(appContext, SeniorHomeWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_PINNED
            }
            val successCallback = PendingIntent.getBroadcast(
                appContext,
                REQUEST_CODE_WIDGET_PINNED,
                pinnedIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            // 1) Preferred path: null extras uses android:previewLayout / previewImage cleanly
            val primaryPinned = runCatching {
                manager.requestPinAppWidget(component, null, successCallback)
            }.getOrDefault(false)
            if (primaryPinned) return true

            // 2) Fallback for Android 8-11 launchers that require EXTRA_APPWIDGET_PREVIEW (without PendingIntents!)
            val staticPreview = RemoteViews(appContext.packageName, R.layout.widget_senior_home).apply {
                applyWidgetFontScale(this, widgetFontScale)
                setTextViewText(R.id.widget_weather_emoji, weatherEmoji)
                setTextViewText(R.id.widget_weather_summary, weatherShort)
                topGuardians.getOrNull(0)?.let { setTextViewText(R.id.widget_guardian_1_name, it.name) }
                topGuardians.getOrNull(1)?.let { setTextViewText(R.id.widget_guardian_2_name, it.name) }
            }
            val previewExtras = Bundle().apply {
                putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, staticPreview)
            }
            val extrasPinned = runCatching {
                manager.requestPinAppWidget(component, previewExtras, successCallback)
            }.getOrDefault(false)
            if (extrasPinned) return true

            // 3) Final fallback without callback PendingIntent
            return runCatching {
                manager.requestPinAppWidget(component, null, null)
            }.getOrDefault(false)
        }

        fun openDeviceHomeScreen(context: Context) {
            val homeIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(homeIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "홈 버튼을 눌러 바탕화면으로 이동해 주세요.", Toast.LENGTH_SHORT).show()
            }
        }
    }
}
