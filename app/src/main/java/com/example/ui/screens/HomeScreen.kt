package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.data.preferences.UserPreferences
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.ActiveRemoteSupportBanner
import com.example.ui.components.AdBannerFooter
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGoldEnd
import com.example.ui.theme.HelpCtaGoldStart
import com.example.ui.theme.HeroAccentBlue
import com.example.ui.theme.HeroSkyBottom
import com.example.ui.theme.HeroTitleNavy
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.StatusGreenEnd
import com.example.ui.theme.StatusGreenStart
import com.example.ui.theme.StatusHighlightYellow
import com.example.ui.theme.TileAppsAccent
import com.example.ui.theme.TileAppsBg
import com.example.ui.theme.TileAppsBorder
import com.example.ui.theme.TileDisplayAccent
import com.example.ui.theme.TileDisplayBg
import com.example.ui.theme.TileDisplayBorder
import com.example.ui.theme.TileEmergencyAccent
import com.example.ui.theme.TileEmergencyBg
import com.example.ui.theme.TileEmergencyBorder
import com.example.ui.theme.TileFamilyAccent
import com.example.ui.theme.TileFamilyBg
import com.example.ui.theme.TileFamilyBorder
import com.example.ui.theme.TileFlashlightAccent
import com.example.ui.theme.TileFlashlightBg
import com.example.ui.theme.TileFlashlightBorder
import com.example.ui.theme.TileMagnifierAccent
import com.example.ui.theme.TileMagnifierBg
import com.example.ui.theme.TileMagnifierBorder
import com.example.util.IntentHelpers
import com.example.widget.SeniorHomeWidgetProvider

private data class MockupTileItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector?,
    val badgeText: String? = null,
    val cardBg: Color,
    val borderColor: Color,
    val iconTopColor: Color,
    val iconBottomColor: Color,
    val chevronColor: Color,
    val testTag: String,
    val isHighlighted: Boolean = false,
    val onClick: () -> Unit
)

@Composable
fun HomeScreen(
    preferences: UserPreferences,
    topGuardians: List<FamilyContactEntity> = emptyList(),
    remoteSessionState: RemoteSupportSessionState,
    isTorchOn: Boolean,
    statusBannerMessage: String?,
    onClearStatusBanner: () -> Unit,
    onToggleTorch: () -> Unit,
    onStopRemoteSupport: () -> Unit,
    onOpenMagnifier: () -> Unit,
    onOpenFamilyPhone: () -> Unit,
    onOpenEssentialApps: () -> Unit,
    onOpenRemoteSupport: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenPremium: () -> Unit
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val themeConfig = LocalSeniorThemeConfig.current
    var showWidgetGuideDialog by remember { mutableStateOf(false) }
    val activeWidgetCount by SeniorHomeWidgetProvider.activeWidgetCount.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
    }

    LaunchedEffect(statusBannerMessage) {
        if (!statusBannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBannerMessage)
            onClearStatusBanner()
        }
    }

    val tiles = remember(preferences.highContrastMode, isTorchOn) {
        listOf(
            MockupTileItem(
                title = "돋보기",
                subtitle = "작은 글씨도 크게",
                icon = Icons.Filled.Search,
                cardBg = if (preferences.highContrastMode) Color.White else TileMagnifierBg,
                borderColor = if (preferences.highContrastMode) Color.Black else TileMagnifierBorder,
                iconTopColor = Color(0xFF4BA3FF),
                iconBottomColor = TileMagnifierAccent,
                chevronColor = TileMagnifierAccent,
                testTag = "tile_magnifier",
                onClick = onOpenMagnifier
            ),
            MockupTileItem(
                title = "가족 전화",
                subtitle = "자녀·가족과 통화",
                icon = Icons.Filled.Call,
                cardBg = if (preferences.highContrastMode) Color.White else TileFamilyBg,
                borderColor = if (preferences.highContrastMode) Color.Black else TileFamilyBorder,
                iconTopColor = Color(0xFF5CE65C),
                iconBottomColor = TileFamilyAccent,
                chevronColor = Color(0xFF15803D),
                testTag = "tile_family_phone",
                onClick = onOpenFamilyPhone
            ),
            MockupTileItem(
                title = "필수 앱",
                subtitle = "카톡·네이버·유튜브",
                icon = Icons.Filled.CalendarMonth,
                cardBg = if (preferences.highContrastMode) Color.White else TileAppsBg,
                borderColor = if (preferences.highContrastMode) Color.Black else TileAppsBorder,
                iconTopColor = Color(0xFF4ADE80),
                iconBottomColor = TileAppsAccent,
                chevronColor = Color(0xFF047857),
                testTag = "tile_essential_apps",
                onClick = onOpenEssentialApps
            ),
            MockupTileItem(
                title = "큰 글씨·소리",
                subtitle = "더 크게·더 자세히",
                icon = null,
                badgeText = "Aa",
                cardBg = if (preferences.highContrastMode) Color.White else TileDisplayBg,
                borderColor = if (preferences.highContrastMode) Color.Black else TileDisplayBorder,
                iconTopColor = Color(0xFFA855F7),
                iconBottomColor = TileDisplayAccent,
                chevronColor = TileDisplayAccent,
                testTag = "tile_display_settings",
                onClick = onOpenDisplaySettings
            ),
            MockupTileItem(
                title = "긴급전화 119",
                subtitle = "119·112·피싱신고",
                icon = Icons.Filled.NotificationsActive,
                cardBg = if (preferences.highContrastMode) Color.White else TileEmergencyBg,
                borderColor = if (preferences.highContrastMode) Color.Black else TileEmergencyBorder,
                iconTopColor = Color(0xFFFF6B6B),
                iconBottomColor = TileEmergencyAccent,
                chevronColor = TileEmergencyAccent,
                testTag = "tile_emergency",
                onClick = onOpenEmergency
            ),
            MockupTileItem(
                title = "손전등",
                subtitle = if (isTorchOn) "켜짐 · 누르면 꺼짐" else "어두울 때 밝게",
                icon = Icons.Filled.FlashlightOn,
                cardBg = when {
                    preferences.highContrastMode -> Color.White
                    isTorchOn -> Color(0xFFFEF08A)
                    else -> TileFlashlightBg
                },
                borderColor = when {
                    preferences.highContrastMode -> Color.Black
                    isTorchOn -> Color(0xFFEA580C)
                    else -> TileFlashlightBorder
                },
                iconTopColor = Color(0xFFFFBE2E),
                iconBottomColor = TileFlashlightAccent,
                chevronColor = Color(0xFFB45309),
                testTag = "tile_flashlight",
                isHighlighted = isTorchOn,
                onClick = onToggleTorch
            )
        )
    }

    val backgroundBrush = if (themeConfig.isHighContrast) {
        Brush.verticalGradient(listOf(Color.White, Color.White))
    } else {
        Brush.verticalGradient(listOf(HeroSkyBottom, Color.White))
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(backgroundBrush)
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Full-bleed Top Background Hero Banner (like mockup)
                FullBleedHeroHeader(
                    isHighContrast = themeConfig.isHighContrast,
                    onOpenSettings = onOpenDisplaySettings
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-18).dp)
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Green AI Ask Pill Banner OR Active Remote Support Stop Banner
                    if (remoteSessionState.isSharing) {
                        ActiveRemoteSupportBanner(
                            sessionState = remoteSessionState,
                            onStopClick = onStopRemoteSupport
                        )
                    } else {
                        GreenAiAskBanner(
                            isHighContrast = themeConfig.isHighContrast,
                            onClick = { IntentHelpers.openBuiltInGoogleAi(context) }
                        )
                    }

                    // 2x3 Glossy Pastel Tile Grid (3 columns on tablets/foldables)
                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val columns = if (maxWidth >= 600.dp) 3 else 2
                        val rows = tiles.chunked(columns)
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            rows.forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { item ->
                                        MockupActionCard(
                                            item = item,
                                            isHighContrast = themeConfig.isHighContrast,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    if (rowItems.size < columns) {
                                        repeat(columns - rowItems.size) {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Golden-Yellow "도와주세요" Counselor CTA Banner
                    HelpRequestGoldenBanner(
                        isHighContrast = themeConfig.isHighContrast,
                        onClick = onOpenRemoteSupport
                    )

                    // Subtle One-Tap Home Screen Widget Pin Strip
                    HomeWidgetPinCard(
                        isHighContrast = themeConfig.isHighContrast,
                        activeWidgetCount = activeWidgetCount,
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
                        }
                    )

                    // Free-tier non-intrusive ad footer (hidden if Premium or sharing)
                    AdBannerFooter(
                        isPremium = preferences.isPremium,
                        isEmergencyOrActiveRemote = remoteSessionState.isSharing,
                        onUpgradeClick = onOpenPremium
                    )
                }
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

@Composable
private fun HomeWidgetPinCard(
    isHighContrast: Boolean,
    activeWidgetCount: Int,
    onClick: () -> Unit
) {
    val isActive = activeWidgetCount > 0
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("home_pin_widget_button"),
        shape = RoundedCornerShape(18.dp),
        color = when {
            isHighContrast -> Color.White
            isActive -> Color(0xFFECFDF5)
            else -> Color(0xFFEFF6FF)
        },
        border = BorderStroke(
            width = if (isHighContrast) 2.dp else 1.dp,
            color = when {
                isHighContrast -> Color.Black
                isActive -> Color(0xFF86EFAC)
                else -> Color(0xFF93C5FD)
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isActive) Icons.Filled.CheckCircle else Icons.Filled.AddToHomeScreen,
                contentDescription = "바탕화면 위젯 추가",
                tint = when {
                    isHighContrast -> Color.Black
                    isActive -> Color(0xFF15803D)
                    else -> HeroAccentBlue
                },
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isActive) {
                        "바탕화면 위젯 적용됨 (${activeWidgetCount}개)"
                    } else {
                        "바탕화면에 4×4 초대형 위젯 바로 적용하기"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = when {
                        isHighContrast -> Color.Black
                        isActive -> Color(0xFF14532D)
                        else -> HeroTitleNavy
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isActive) {
                        "길게 눌러 크기 조절 · 날씨·6개 버튼 작동 중"
                    } else {
                        "시계·날씨 · 보호자2 · 119 · 손전등 · 필수앱 · AI"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = if (isHighContrast) Color.Black else HeroAccentBlue,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun FullBleedHeroHeader(
    isHighContrast: Boolean,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 196.dp)
    ) {
        // Full-bleed background illustration matching mockup
        Image(
            painter = painterResource(id = R.drawable.img_family_support_hero),
            contentDescription = "어르신이 스마트폰을 편하게 사용하는 배경 일러스트",
            modifier = Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
            alignment = Alignment.CenterStart
        )

        // Horizontal sky-white scrim so the right-side title & subtitle are crystal clear
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0x18FFFFFF),
                        0.32f to Color(0x78E6F4FF),
                        0.58f to Color(0xDCECF7FF),
                        1.0f to Color(0xF2F4FAFF)
                    )
                )
        )

        // Bottom vertical fade smoothly blending into the screen background
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x40CBEAFE),
                        0.68f to Color.Transparent,
                        1.0f to if (isHighContrast) Color.White else HeroSkyBottom
                    )
                )
        )

        // Foreground text & settings button positioned cleanly on the right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 30.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Keep left ~38% open so the background characters remain visible
            Spacer(modifier = Modifier.weight(0.38f))

            Column(
                modifier = Modifier.weight(0.62f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "효도폰",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 30.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (isHighContrast) Color.Black else HeroTitleNavy,
                        maxLines = 1
                    )

                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.95f),
                        shadowElevation = 3.dp,
                        border = BorderStroke(
                            width = if (isHighContrast) 2.dp else 1.dp,
                            color = if (isHighContrast) Color.Black else Color(0xFFBFDBFE)
                        )
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("header_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "화면 및 소리 설정",
                                tint = if (isHighContrast) Color.Black else HeroTitleNavy,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                }

                Text(
                    text = buildAnnotatedString {
                        append("어르신의 ")
                        withStyle(
                            SpanStyle(
                                color = if (isHighContrast) Color.Black else HeroAccentBlue,
                                fontWeight = FontWeight.Bold
                            )
                        ) {
                            append("스마트한 생활")
                        }
                        append("을 함께합니다!")
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Bold
                    ),
                    color = if (isHighContrast) Color.Black else Color(0xFF1E293B),
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun GreenAiAskBanner(
    isHighContrast: Boolean,
    onClick: () -> Unit
) {
    val pillBrush = if (isHighContrast) {
        Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF065F46)))
    } else {
        Brush.horizontalGradient(listOf(StatusGreenStart, StatusGreenEnd))
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .clickable(onClick = onClick)
            .testTag("home_ai_ask_banner"),
        shape = RoundedCornerShape(28.dp),
        shadowElevation = 4.dp,
        border = if (isHighContrast) BorderStroke(2.dp, Color.Black) else BorderStroke(1.dp, Color(0xFF86EFAC))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(pillBrush)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "구글 기본 AI 열기",
                tint = StatusHighlightYellow,
                modifier = Modifier.size(28.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = buildAnnotatedString {
                        append("궁금한 것 ")
                        withStyle(
                            SpanStyle(
                                color = StatusHighlightYellow,
                                fontWeight = FontWeight.ExtraBold
                            )
                        ) {
                            append("AI")
                        }
                        append("에게 물어보기")
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "구글 제미나이 · 어시스턴트 바로 열기",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "AI 답변 받기",
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun MockupActionCard(
    item: MockupTileItem,
    isHighContrast: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = item.onClick)
            .testTag(item.testTag),
        shape = RoundedCornerShape(22.dp),
        color = item.cardBg,
        border = BorderStroke(
            width = if (isHighContrast || item.isHighlighted) 2.5.dp else 1.5.dp,
            color = item.borderColor
        ),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Glossy Squircle Icon Badge
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(item.iconTopColor, item.iconBottomColor)
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(15.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (item.icon != null) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.title,
                        tint = Color.White,
                        modifier = Modifier.size(30.dp)
                    )
                } else if (item.badgeText != null) {
                    Text(
                        text = item.badgeText,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 24.sp
                        ),
                        color = Color.White
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(item.chevronColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = item.chevronColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HelpRequestGoldenBanner(
    isHighContrast: Boolean,
    onClick: () -> Unit
) {
    val goldBrush = Brush.horizontalGradient(
        colors = listOf(HelpCtaGoldStart, HelpCtaGoldEnd)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick)
            .testTag("cta_help_me_button"),
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(
            width = if (isHighContrast) 2.5.dp else 1.5.dp,
            color = if (isHighContrast) Color.Black else Color(0xFFF59E0B)
        ),
        shadowElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(goldBrush)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CounselorAvatarIllustration(
                modifier = Modifier.size(58.dp)
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "도와주세요",
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = HelpCtaDarkText,
                    maxLines = 1
                )
                Text(
                    text = "원격지원 요청을 보냅니다",
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = HelpCtaDarkText.copy(alpha = 0.9f),
                    maxLines = 2
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.92f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "원격지원 요청하기",
                    tint = Color(0xFFB45309),
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun CounselorAvatarIllustration(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f

        drawCircle(color = Color(0xFFFFFBEB), radius = w * 0.48f, center = Offset(cx, cy))
        drawCircle(
            color = Color.White,
            radius = w * 0.48f,
            center = Offset(cx, cy),
            style = Stroke(width = w * 0.05f)
        )

        drawArc(
            color = Color(0xFFEA580C),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(cx - w * 0.28f, cy + h * 0.16f),
            size = Size(w * 0.56f, h * 0.42f)
        )

        drawCircle(
            color = Color(0xFF4B2C20),
            radius = w * 0.24f,
            center = Offset(cx, cy - h * 0.04f)
        )

        drawCircle(
            color = Color(0xFFFED7AA),
            radius = w * 0.19f,
            center = Offset(cx, cy - h * 0.01f)
        )

        drawCircle(color = Color(0xFF1F2937), radius = w * 0.022f, center = Offset(cx - w * 0.06f, cy - h * 0.02f))
        drawCircle(color = Color(0xFF1F2937), radius = w * 0.022f, center = Offset(cx + w * 0.06f, cy - h * 0.02f))
        drawArc(
            color = Color(0xFF9A3412),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.06f, cy + h * 0.01f),
            size = Size(w * 0.12f, h * 0.08f),
            style = Stroke(width = w * 0.025f, cap = StrokeCap.Round)
        )

        drawArc(
            color = Color(0xFF1E293B),
            startAngle = 190f,
            sweepAngle = 160f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.23f, cy - h * 0.24f),
            size = Size(w * 0.46f, h * 0.38f),
            style = Stroke(width = w * 0.04f, cap = StrokeCap.Round)
        )
        drawCircle(color = Color(0xFF1E293B), radius = w * 0.045f, center = Offset(cx - w * 0.22f, cy - h * 0.01f))
        drawCircle(color = Color(0xFF1E293B), radius = w * 0.045f, center = Offset(cx + w * 0.22f, cy - h * 0.01f))
        drawLine(
            color = Color(0xFF1E293B),
            start = Offset(cx - w * 0.22f, cy + h * 0.02f),
            end = Offset(cx - w * 0.07f, cy + h * 0.08f),
            strokeWidth = w * 0.025f,
            cap = StrokeCap.Round
        )
    }
}
