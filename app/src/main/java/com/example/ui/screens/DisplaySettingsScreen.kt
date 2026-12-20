package com.example.ui.screens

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
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.FamilyContactEntity
import com.example.data.preferences.UserPreferences
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.SeniorTopBar
import com.example.ui.components.rememberWidgetPinTrigger
import com.example.ui.theme.FontScaleLevel
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.WidgetFontScaleLevel
import com.example.widget.SeniorHomeWidgetProvider

@Composable
fun DisplaySettingsScreen(
    preferences: UserPreferences,
    topGuardians: List<FamilyContactEntity> = emptyList(),
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onSetFontScale: (FontScaleLevel) -> Unit,
    onSetWidgetFontScale: (WidgetFontScaleLevel) -> Unit = {},
    onSetHighContrast: (Boolean) -> Unit,
    onSetSpeechRate: (Float) -> Unit,
    onReadAloud: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current
    val activeWidgetCount by SeniorHomeWidgetProvider.activeWidgetCount.collectAsStateWithLifecycle()
    val triggerWidgetPin = rememberWidgetPinTrigger(
        topGuardians = topGuardians,
        preferences = preferences
    )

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
                        "큰 글씨와 소리 설정 화면입니다. 앱 글자 크기와 바탕화면 위젯 글자 크기를 따로 조절할 수 있습니다. 휴대폰 전체 글자 크기가 커서 위젯 글씨가 잘릴 때는 위젯 글자 크기를 작게로 눌러주세요."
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

                // System Display Settings Launcher Section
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
                            Text("휴대폰 전체 글자 크기 설정", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = "휴대폰 안의 모든 앱과 글씨를 한 번에 크게 만들려면 아래 버튼을 눌러 휴대폰 디스플레이 설정 화면으로 이동하세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Button(
                            onClick = { com.example.util.IntentHelpers.openSystemDisplaySettings(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("open_system_display_settings_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            Icon(Icons.Filled.FormatSize, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "휴대폰 전체 [글자 크기/디스플레이 설정] 열기",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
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

                // Widget Font Size Section (independent from Android system fontScale)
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
                                Icons.Filled.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("바탕화면 위젯 글자 크기", style = MaterialTheme.typography.titleLarge)
                        }

                        Text(
                            text = "휴대폰 전체 글자 크기와 상관없이 위젯 글씨만 따로 조절합니다. 글씨가 너무 커서 잘릴 때는 [작게]를 눌러주세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        // 2x2 large touch target grid so labels never wrap or clip at large app font scales
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WidgetFontScaleLevel.entries.chunked(2).forEach { rowLevels ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowLevels.forEach { level ->
                                        val selected = preferences.widgetFontScaleLevel == level
                                        Button(
                                            onClick = { onSetWidgetFontScale(level) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .minimumInteractiveComponentSize()
                                                .testTag("widget_font_level_${level.name}"),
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
                            }
                        }

                        // Fixed-density live preview matching the actual widget dp sizing
                        val baseDensity = LocalDensity.current
                        val previewMultiplier = preferences.widgetFontScaleLevel.multiplier
                        CompositionLocalProvider(
                            LocalDensity provides Density(density = baseDensity.density, fontScale = 1f)
                        ) {
                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, Color(0xFF93C5FD)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("widget_font_preview_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "위젯 미리보기 (${preferences.widgetFontScaleLevel.label}) · ${preferences.widgetFontScaleLevel.summary}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1E3A8A),
                                        modifier = Modifier.testTag("widget_font_preview_label")
                                    )
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.Bottom,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Text(
                                                    text = "오전 ",
                                                    fontSize = (18f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF1D4ED8),
                                                    maxLines = 1
                                                )
                                                Text(
                                                    text = "10:30",
                                                    fontSize = (34f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF0F2C67),
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = "☀️ 서울 14°",
                                                fontSize = (15f * previewMultiplier).sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0F2C67),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF15803D), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "큰아들 · 전화",
                                                    fontSize = (14f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFDCFCE7),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "김철수",
                                                    fontSize = (23f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .background(Color(0xFF0F766E), RoundedCornerShape(12.dp))
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = "가족 전화",
                                                    fontSize = (23f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "전체 목록 · 119",
                                                    fontSize = (14f * previewMultiplier).sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFCCFBF1),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = if (activeWidgetCount > 0) {
                                "현재 바탕화면에 위젯 ${activeWidgetCount}개가 적용되어 있으며, 버튼을 누르면 바로 크기가 바뀝니다."
                            } else {
                                "큰 시계·오늘 날씨와 주 보호자 2명, 가족 전화 목록, 손전등, 필수 앱, AI 물어보기 6개 버튼을 4×4 초대형으로 바탕화면에 바로 적용할 수 있습니다."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = triggerWidgetPin,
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

                AdBannerFooter(
                    isEmergencyOrActiveRemote = remoteSessionState.isSharing
                )
            }
        }
    }
}
