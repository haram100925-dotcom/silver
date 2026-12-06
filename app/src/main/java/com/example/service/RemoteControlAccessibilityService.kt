package com.example.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.accessibilityservice.GestureDescription
import android.content.Context
import android.content.Intent
import android.graphics.Path
import android.os.Build
import android.provider.Settings
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject

class RemoteControlAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        activeService = this
        _isConnectedState.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No passive event harvesting; gestures are only dispatched on explicit remote support commands
    }

    override fun onInterrupt() {
        // Required override
    }

    override fun onUnbind(intent: Intent?): Boolean {
        activeService = null
        _isConnectedState.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        activeService = null
        _isConnectedState.value = false
        super.onDestroy()
    }

    private fun getScreenDimensionsPx(): Pair<Int, Int> {
        val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && wm != null) {
            val bounds = wm.currentWindowMetrics.bounds
            if (bounds.width() > 0 && bounds.height() > 0) {
                return bounds.width() to bounds.height()
            }
        }
        val metrics = resources.displayMetrics
        return metrics.widthPixels.coerceAtLeast(1) to metrics.heightPixels.coerceAtLeast(1)
    }

    fun dispatchTapRatio(xRatio: Float, yRatio: Float): Boolean {
        val (w, h) = getScreenDimensionsPx()
        val px = (xRatio.coerceIn(0.01f, 0.99f) * w)
        val py = (yRatio.coerceIn(0.01f, 0.99f) * h)
        val path = Path().apply { moveTo(px, py) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 65L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    fun dispatchSwipeRatio(
        x1Ratio: Float,
        y1Ratio: Float,
        x2Ratio: Float,
        y2Ratio: Float,
        durationMs: Long = 320L
    ): Boolean {
        val (w, h) = getScreenDimensionsPx()
        val x1 = (x1Ratio.coerceIn(0.01f, 0.99f) * w)
        val y1 = (y1Ratio.coerceIn(0.01f, 0.99f) * h)
        val x2 = (x2Ratio.coerceIn(0.01f, 0.99f) * w)
        val y2 = (y2Ratio.coerceIn(0.01f, 0.99f) * h)
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs.coerceIn(100L, 1000L))
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        return dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile
        private var activeService: RemoteControlAccessibilityService? = null

        private val _isConnectedState = MutableStateFlow(false)
        val isConnectedState: StateFlow<Boolean> = _isConnectedState.asStateFlow()

        fun isConnected(): Boolean = activeService != null

        fun isServiceEnabled(context: Context): Boolean {
            if (activeService != null) {
                _isConnectedState.value = true
                return true
            }
            val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            val enabledList = am?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).orEmpty()
            val expectedName = "${context.packageName}/${RemoteControlAccessibilityService::class.java.name}"
            val shortName = "${context.packageName}/.service.RemoteControlAccessibilityService"
            val enabledByManager = enabledList.any {
                it.id == expectedName || it.id == shortName || it.resolveInfo?.serviceInfo?.name == RemoteControlAccessibilityService::class.java.name
            }
            if (enabledByManager) {
                _isConnectedState.value = true
                return true
            }
            val settingValue = runCatching {
                Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            }.getOrNull().orEmpty()
            val enabled = settingValue.contains(RemoteControlAccessibilityService::class.java.name)
            _isConnectedState.value = enabled
            return enabled
        }

        fun openAccessibilitySettings(context: Context) {
            val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }

        fun executeRemoteCommand(cmd: JSONObject): Boolean {
            val service = activeService ?: return false
            return when (cmd.optString("type")) {
                "tap" -> {
                    val x = cmd.optDouble("x", -1.0).toFloat()
                    val y = cmd.optDouble("y", -1.0).toFloat()
                    if (x in 0f..1f && y in 0f..1f) service.dispatchTapRatio(x, y) else false
                }
                "swipe" -> {
                    val x1 = cmd.optDouble("x1", -1.0).toFloat()
                    val y1 = cmd.optDouble("y1", -1.0).toFloat()
                    val x2 = cmd.optDouble("x2", -1.0).toFloat()
                    val y2 = cmd.optDouble("y2", -1.0).toFloat()
                    if (x1 in 0f..1f && y1 in 0f..1f && x2 in 0f..1f && y2 in 0f..1f) {
                        service.dispatchSwipeRatio(x1, y1, x2, y2)
                    } else {
                        false
                    }
                }
                "back" -> service.performGlobalAction(GLOBAL_ACTION_BACK)
                "home" -> service.performGlobalAction(GLOBAL_ACTION_HOME)
                "recents" -> service.performGlobalAction(GLOBAL_ACTION_RECENTS)
                else -> false
            }
        }
    }
}
