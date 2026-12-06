package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FamilyContactEntity
import com.example.data.preferences.UserPreferences
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.FontScaleLevel
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.widget.SeniorHomeWidgetProvider

@Composable
fun DisplaySettingsScreen(
    preferences: UserPreferences,
    topGuardians: List<FamilyContactEntity> = emptyList(),
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onSetFontScale: (FontScaleLevel) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onReadAloud: (String) -> Unit,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current
    var showWidgetGuideDialog by remember { mutableStateOf(false) }
    val activeWidgetCount by SeniorHomeWidgetProvider.activeWidgetCount.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "큰 글씨 · 소리 설정",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "큰 글씨와 소리 설정 화면입니다. 글자 크기를 보통, 크게, 아주 크게 중에서 고르실 수 있고, 검은 테두리가 선명한 고대비 화면과 음성 읽기 속도도 조절할 수 있습니다."
                    )
                },
                isSpeaking = isSpeaking
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Font Size Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.FormatSize,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("앱 글자 크기 선택", style = MaterialTheme.typography.titleLarge)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FontScaleLevel.entries.forEach { level ->
                                val selected = preferences.fontScaleLevel == level
                                Button(
                                    onClick = { onSetFontScale(level) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("font_level_${level.name}"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (selected) Color.White
                                        else MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(vertical = 14.dp)
                                ) {
                                    Text(level.label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "글씨 크기 미리보기 (${preferences.fontScaleLevel.label})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "안녕하세요! 지금 보고 계신 글자 크기가 앱 전체에 바로 적용됩니다.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }

                // High Contrast Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                Icons.Filled.Contrast,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("고대비 화면 모드", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    text = "글씨와 테두리를 진하고 뚜렷하게 표시합니다.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = preferences.highContrastMode,
                            onCheckedChange = onSetHighContrast,
                            modifier = Modifier.testTag("high_contrast_switch")
                        )
                    }
                }

                // TTS Voice Rate Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("음성 안내 말하기 속도", style = MaterialTheme.typography.titleLarge)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "천천히" to 0.76f,
                                "보통" to 0.88f,
                                "빠르게" to 1.05f
                            ).forEach { (label, rate) ->
                                val selected = kotlin.math.abs(preferences.ttsSpeechRate - rate) < 0.05f
                                FilledTonalButton(
                                    onClick = { onSetSpeechRate(rate) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("tts_rate_$label"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (selected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (selected) Color.White
                                        else MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        Button(
                            onClick = {
                                onReadAloud("안녕하세요. 노인 필수 앱 음성 안내 목소리입니다. 지금 속도가 듣기 편하신가요?")
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("test_tts_voice_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("목소리 미리 듣기", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Home Screen Widget Pin Section
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("바탕화면 4×4 초대형 위젯", style = MaterialTheme.typography.titleLarge)
                        }
                        Text(
                            text = if (activeWidgetCount > 0) {
                                "현재 바탕화면에 위젯 ${activeWidgetCount}개가 적용되어 있습니다. 위젯을 길게 누르면 화면 전체 크기로도 더 키울 수 있습니다."
                            } else {
                                "큰 시계·오늘 날씨와 주 보호자 2명, 긴급 119, 손전등, 필수 앱, AI 물어보기 6개 버튼을 4×4 초대형으로 바탕화면에 바로 적용할 수 있습니다."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val pinned = SeniorHomeWidgetProvider.requestPinWidget(
                                    context = context,
                                    topGuardians = topGuardians,
                                    highContrast = preferences.highContrastMode,
                                    weatherEmoji = preferences.widgetWeatherEmoji,
                                    weatherSummary = preferences.widgetWeatherSummary,
                                    weatherShort = preferences.widgetWeatherShort
                                )
                                if (pinned) {
                                    Toast.makeText(
                                        context,
                                        "팝업에서 '추가'를 누르면 바탕화면에 바로 적용됩니다.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } else {
                                    showWidgetGuideDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("pin_widget_settings_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.AddToHomeScreen, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (activeWidgetCount > 0) "바탕화면에 위젯 하나 더 추가" else "바탕화면에 위젯 바로 적용하기",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Premium Card Link
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = HelpCtaGold,
                    border = if (themeConfig.isHighContrast) BorderStroke(2.5.dp, Color.Black) else null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (preferences.isPremium) "프리미엄 구독 이용 중" else "자녀 효도 선물 · 월 5,000원",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = HelpCtaDarkText
                            )
                            Text(
                                text = "광고 제거 + 원격지원 대기 없이 바로 연결",
                                style = MaterialTheme.typography.bodyMedium,
                                color = HelpCtaDarkText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onOpenPremium,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("settings_open_premium_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF141A18),
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("자세히")
                        }
                    }
                }

                AdBannerFooter(
                    isPremium = preferences.isPremium,
                    isEmergencyOrActiveRemote = remoteSessionState.isSharing,
                    onUpgradeClick = onOpenPremium
                )
            }
        }
    }

    if (showWidgetGuideDialog) {
        val guideMessage = if (SeniorHomeWidgetProvider.isLgDevice()) {
            "LG 스마트폰 기본 홈 화면에서는 보안/런처 정책상 앱 안에서 위젯 자동 추가가 지원되지 않습니다.\n\n" +
                "1. 아래 '홈 화면으로 이동'을 누르세요.\n" +
                "2. 바탕화면 빈 곳을 2초간 길게 누르세요.\n" +
                "3. 아래 '위젯' → '노인 필수 앱(4×4)'을 찾아 바탕화면으로 끌어다 놓아주세요.\n" +
                "(참고: '이지홈' 모드에서는 일반 홈으로 전환해야 위젯이 보입니다.)"
        } else {
            "이 스마트폰 런처에서는 앱 안에서 자동 고정이 제한되어 있습니다.\n\n" +
                "1. 아래 '홈 화면으로 이동'을 누르세요.\n" +
                "2. 바탕화면 빈 곳을 길게 누르고 '위젯' → '노인 필수 앱'을 선택해 놓아주세요."
        }
        AlertDialog(
            onDismissRequest = { showWidgetGuideDialog = false },
            title = {
                Text("바탕화면에 위젯 적용하기", style = MaterialTheme.typography.titleLarge)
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
                        SeniorHomeWidgetProvider.openDeviceHomeScreen(context)
                    },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("홈 화면으로 이동")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showWidgetGuideDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("닫기")
                }
            }
        )
    }
}
