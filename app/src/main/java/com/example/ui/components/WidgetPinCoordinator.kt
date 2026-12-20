package com.example.ui.components

import android.widget.Toast
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.local.FamilyContactEntity
import com.example.data.preferences.UserPreferences
import com.example.widget.SeniorHomeWidgetProvider
import kotlinx.coroutines.delay

@Composable
fun rememberWidgetPinTrigger(
    topGuardians: List<FamilyContactEntity>,
    preferences: UserPreferences
): () -> Unit {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showWidgetGuideDialog by remember { mutableStateOf(false) }
    var awaitingPinPopup by remember { mutableStateOf(false) }
    var pinBaselineCount by remember { mutableIntStateOf(0) }
    var pinPopupObserved by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    if (awaitingPinPopup) {
                        pinPopupObserved = true
                    }
                }
                Lifecycle.Event.ON_RESUME -> {
                    val currentCount = SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
                    if (awaitingPinPopup) {
                        if (currentCount > pinBaselineCount) {
                            awaitingPinPopup = false
                            SeniorHomeWidgetProvider.updateAllWidgets(context)
                            Toast.makeText(
                                context,
                                "바탕화면에 노인 필수 앱 위젯이 바로 적용되었습니다!",
                                Toast.LENGTH_LONG
                            ).show()
                            SeniorHomeWidgetProvider.openDeviceHomeScreen(context)
                        } else if (pinPopupObserved) {
                            awaitingPinPopup = false
                        }
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(awaitingPinPopup) {
        if (!awaitingPinPopup) return@LaunchedEffect
        delay(750L)
        if (!awaitingPinPopup) return@LaunchedEffect

        val currentCount = SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
        when {
            currentCount > pinBaselineCount -> {
                awaitingPinPopup = false
                SeniorHomeWidgetProvider.updateAllWidgets(context)
                Toast.makeText(
                    context,
                    "바탕화면에 노인 필수 앱 위젯이 바로 적용되었습니다!",
                    Toast.LENGTH_LONG
                ).show()
                SeniorHomeWidgetProvider.openDeviceHomeScreen(context)
            }
            !pinPopupObserved -> {
                // OEM launcher accepted requestPinAppWidget() but never displayed a confirmation dialog
                awaitingPinPopup = false
                showWidgetGuideDialog = true
            }
            else -> {
                Toast.makeText(
                    context,
                    "팝업에서 '추가'를 누르면 바탕화면에 바로 적용됩니다.",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    if (showWidgetGuideDialog) {
        val isLg = SeniorHomeWidgetProvider.isLgStockLauncher(context) ||
            SeniorHomeWidgetProvider.isLgDevice()
        val guideTitle = if (isLg) "LG 바탕화면 위젯 적용 안내" else "바탕화면에 위젯 적용하기"
        val guideMessage = if (isLg) {
            "LG 휴대폰 기본 홈 화면에서는 휴대폰 자체 정책상 앱 안에서 자동 추가 창이 열리지 않습니다.\n\n" +
                "1. 아래 [바탕화면으로 바로 가기] 버튼을 누르세요.\n" +
                "2. 바탕화면 빈 곳을 2초간 손가락으로 꾹 누르세요.\n" +
                "3. 아래쪽 [위젯] → [노인 필수 앱]을 찾아 바탕화면으로 끌어다 놓아주세요.\n\n" +
                "(※ '이지홈' 모드에서는 위젯이 보이지 않을 수 있으니 일반 홈 화면에서 추가해 주세요.)"
        } else {
            "이 스마트폰 런처에서는 앱 안에서 위젯 자동 고정이 제한되어 있습니다.\n\n" +
                "1. 아래 [바탕화면으로 바로 가기] 버튼을 누르세요.\n" +
                "2. 바탕화면 빈 곳을 2초간 꾹 누른 뒤 [위젯] → [노인 필수 앱]을 선택해 놓아주세요."
        }

        AlertDialog(
            onDismissRequest = { showWidgetGuideDialog = false },
            title = {
                Text(
                    text = guideTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.testTag("widget_guide_dialog_title")
                )
            },
            text = {
                Text(
                    text = guideMessage,
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWidgetGuideDialog = false
                        Toast.makeText(
                            context,
                            "빈 바탕화면을 2초간 꾹 눌러 '위젯 → 노인 필수 앱'을 추가하세요!",
                            Toast.LENGTH_LONG
                        ).show()
                        SeniorHomeWidgetProvider.openDeviceHomeScreen(context)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("widget_guide_go_home_button")
                ) {
                    Text("바탕화면으로 바로 가기")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showWidgetGuideDialog = false },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("widget_guide_close_button")
                ) {
                    Text("닫기")
                }
            }
        )
    }

    return remember(context, topGuardians, preferences) {
        {
            if (SeniorHomeWidgetProvider.isLgStockLauncher(context)) {
                showWidgetGuideDialog = true
            } else {
                pinBaselineCount = SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
                pinPopupObserved = false
                val requested = SeniorHomeWidgetProvider.requestPinWidget(
                    context = context,
                    topGuardians = topGuardians,
                    highContrast = preferences.highContrastMode,
                    weatherEmoji = preferences.widgetWeatherEmoji,
                    weatherSummary = preferences.widgetWeatherSummary,
                    weatherShort = preferences.widgetWeatherShort,
                    widgetFontScale = preferences.widgetFontScaleLevel
                )
                if (requested) {
                    awaitingPinPopup = true
                } else {
                    showWidgetGuideDialog = true
                }
            }
        }
    }
}
