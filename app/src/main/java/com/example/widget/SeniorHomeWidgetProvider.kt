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
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.preferences.UserPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class SeniorHomeWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = SeniorAppDatabase.getInstance(context.applicationContext)
                val topGuardians = db.familyContactDao().getAllContactsOnce().take(2)
                val highContrast = runCatching {
                    UserPreferencesRepository(context.applicationContext)
                        .preferencesFlow
                        .first()
                        .highContrastMode
                }.getOrDefault(false)

                for (appWidgetId in appWidgetIds) {
                    val options = appWidgetManager.getAppWidgetOptions(appWidgetId)
                    val views = buildRemoteViews(
                        context = context,
                        options = options,
                        topGuardians = topGuardians,
                        highContrast = highContrast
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
                val db = SeniorAppDatabase.getInstance(context.applicationContext)
                val topGuardians = db.familyContactDao().getAllContactsOnce().take(2)
                val highContrast = runCatching {
                    UserPreferencesRepository(context.applicationContext)
                        .preferencesFlow
                        .first()
                        .highContrastMode
                }.getOrDefault(false)

                val views = buildRemoteViews(
                    context = context,
                    options = newOptions,
                    topGuardians = topGuardians,
                    highContrast = highContrast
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
        const val ACTION_OPEN_REMOTE_SUPPORT = "widget_open_remote_support"

        private const val REQUEST_CODE_OPEN_HOME = 1001
        private const val REQUEST_CODE_GUARDIAN_1 = 2001
        private const val REQUEST_CODE_GUARDIAN_2 = 2002
        private const val REQUEST_CODE_ADD_FAMILY_1 = 2101
        private const val REQUEST_CODE_ADD_FAMILY_2 = 2102
        private const val REQUEST_CODE_EMERGENCY_119 = 3001
        private const val REQUEST_CODE_HELP_REMOTE = 4001

        fun buildRemoteViews(
            context: Context,
            options: Bundle? = null,
            topGuardians: List<FamilyContactEntity>,
            highContrast: Boolean
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_senior_home)
            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180) ?: 180
            val isCompactHeight = minHeightDp in 1..155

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
            views.setTextColor(
                R.id.widget_time_clock,
                if (highContrast) 0xFF000000.toInt() else 0xFF0F2C67.toInt()
            )
            views.setTextColor(
                R.id.widget_date_clock,
                if (highContrast) 0xFF000000.toInt() else 0xFF1D4ED8.toInt()
            )

            // 1. Top clock card -> open Home
            views.setOnClickPendingIntent(
                R.id.widget_clock_card,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_OPEN_HOME,
                    widgetAction = ACTION_OPEN_HOME
                )
            )

            // 2. Top 2 primary guardians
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

            // 3. Bottom Left: Emergency 119 -> direct dialer screen without popup
            val dial119Intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:119")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val dial119PendingIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_EMERGENCY_119,
                dial119Intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_emergency_119_card, dial119PendingIntent)
            views.setViewVisibility(
                R.id.widget_emergency_119_sub,
                if (isCompactHeight) View.GONE else View.VISIBLE
            )

            // 4. Bottom Right: Help Me -> launch app and proceed directly to Remote Support
            views.setOnClickPendingIntent(
                R.id.widget_help_remote_card,
                createMainActivityPendingIntent(
                    context = context,
                    requestCode = REQUEST_CODE_HELP_REMOTE,
                    widgetAction = ACTION_OPEN_REMOTE_SUPPORT
                )
            )
            views.setViewVisibility(
                R.id.widget_help_remote_sub,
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
                views.setTextViewText(subId, "눌러서 연락처 등록")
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

        fun updateAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val component = ComponentName(appContext, SeniorHomeWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return

            val updateIntent = Intent(appContext, SeniorHomeWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            appContext.sendBroadcast(updateIntent)
        }

        fun isPinSupported(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            return manager.isRequestPinAppWidgetSupported
        }

        fun requestPinWidget(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
            val manager = AppWidgetManager.getInstance(context)
            if (!manager.isRequestPinAppWidgetSupported) return false
            val component = ComponentName(context, SeniorHomeWidgetProvider::class.java)
            return manager.requestPinAppWidget(component, null, null)
        }
    }
}
