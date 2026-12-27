package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.data.model.HomeGreeting
import com.example.data.model.HomeGreetingCatalog
import com.example.data.preferences.UserPreferences
import com.example.service.RemoteSupportSessionState
import com.example.service.SeniorWeatherService
import com.example.ui.components.ActiveRemoteSupportBanner
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.rememberWidgetPinTrigger
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.util.IntentHelpers
import com.example.widget.SeniorHomeWidgetProvider
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private const val CLOCK_TICK_INTERVAL_MS = 30_000L

/**
 * A안(2026-12-27 확정 시안) 홈 화면.
 *
 * - 상단: 앱 아이콘 + "노인필수" + 설정(⚙), 큰 시계·날짜·날씨, (있으면) 인사말 한 줄
 * - 메인: 큰 아이콘 2×2 타일 (가족 전화 / 필수 앱 / 돋보기 / 손전등) — 설명 문장 없음
 * - 긴급 119 가로 바 (EmergencyScreen)
 * - 보조 4개 원형 아이콘: AI 질문 / 큰글씨 / 원격지원 / 위젯
 * - 하단 고정 AdMob 배너 (AdBannerFooter 그대로)
 *
 * 테마([LocalSeniorThemeConfig])의 fontScaleLevel이 sp를 곱해 확대하므로(기본 EXTRA_LARGE = ×1.42),
 * 시안(390dp 폭 기준)의 최종 글자 크기가 되도록 기본 sp 값을 시안의 약 1/1.42로 잡았습니다.
 */
@Composable
fun HomeScreen(
    preferences: UserPreferences,
    topGuardians: List<FamilyContactEntity> = emptyList(),
    greeting: HomeGreeting = HomeGreetingCatalog.allGreetings.first(),
    onNextGreeting: () -> Unit = {},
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
    onOpenDisplaySettings: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollState = rememberScrollState()
    val themeConfig = LocalSeniorThemeConfig.current
    val isHighContrast = themeConfig.isHighContrast
    val activeWidgetCount by SeniorHomeWidgetProvider.activeWidgetCount.collectAsStateWithLifecycle()
    val triggerWidgetPin = rememberWidgetPinTrigger(
        topGuardians = topGuardians,
        preferences = preferences
    )

    // 실시간 시계 (30초마다 갱신)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(CLOCK_TICK_INTERVAL_MS)
            nowMillis = System.currentTimeMillis()
        }
    }

    LaunchedEffect(Unit) {
        SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
    }

    // 위젯 날씨 캐시가 없거나 오래됐으면 기존 위젯 날씨 서비스로 새로 받아 옵니다 (하드코딩 없음).
    LaunchedEffect(Unit) {
        val updatedAt = preferences.widgetWeatherUpdatedAt
        val isStale = updatedAt == 0L ||
            (System.currentTimeMillis() - updatedAt) > SeniorWeatherService.STALE_THRESHOLD_MS
        if (isStale) {
            runCatching { SeniorWeatherService.fetchAndCacheWeather(context) }
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                SeniorHomeWidgetProvider.refreshActiveWidgetCount(context)
                nowMillis = System.currentTimeMillis()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(statusBannerMessage) {
        if (!statusBannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBannerMessage)
            onClearStatusBanner()
        }
    }

    val calendar = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val hour24 = calendar.get(Calendar.HOUR_OF_DAY)
    val hour12 = ((hour24 + 11) % 12) + 1
    val minute = calendar.get(Calendar.MINUTE)
    val clockText = "${if (hour24 < 12) "오전" else "오후"} $hour12:${minute.toString().padStart(2, '0')}"
    val dateText = remember(nowMillis) {
        SimpleDateFormat("M월 d일 EEEE", Locale.KOREAN).format(calendar.time)
    }

    val hasWeather = preferences.widgetWeatherUpdatedAt > 0L &&
        preferences.widgetWeatherShort.isNotBlank()

    val backgroundBrush = if (isHighContrast) {
        Brush.verticalGradient(listOf(Color.White, Color.White))
    } else {
        Brush.verticalGradient(
            0.0f to Color(0xFFE3F1FF),
            0.30f to Color(0xFFF2F9FF),
            0.62f to Color(0xFFFFFFFF),
            1.0f to Color(0xFFFBFDFF)
        )
    }

    val inkNavy = if (isHighContrast) Color.Black else Color(0xFF0B2A5B)
    val inkSubtle = if (isHighContrast) Color.Black else Color(0xFF51688B)
    val inkWeather = if (isHighContrast) Color.Black else Color(0xFF3B5275)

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
                    .widthIn(max = 520.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 20.dp)
                        .padding(top = 8.dp, bottom = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // ===== 상단 헤더: 브랜드 + 설정(/원격지원 종료 배너) =====
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_launcher_art),
                                    contentDescription = "노인필수 앱 아이콘",
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                )
                                Text(
                                    text = "노인필수",
                                    fontSize = 15.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.03).em,
                                    color = inkNavy,
                                    maxLines = 1
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                shadowElevation = 3.dp,
                                border = BorderStroke(
                                    width = if (isHighContrast) 2.dp else 1.dp,
                                    color = if (isHighContrast) Color.Black else Color(0xFFC7DDFB)
                                )
                            ) {
                                IconButton(
                                    onClick = onOpenDisplaySettings,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .testTag("header_settings_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Settings,
                                        contentDescription = "화면 및 소리 설정",
                                        tint = inkNavy,
                                        modifier = Modifier.size(25.dp)
                                    )
                                }
                            }
                        }

                        // 원격지원 화면 공유 중일 때만 보이는 "원격지원 종료" 안전 배너
                        ActiveRemoteSupportBanner(
                            sessionState = remoteSessionState,
                            onStopClick = onStopRemoteSupport
                        )

                        // ===== 큰 시계 + 날짜 + 날씨 =====
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = clockText,
                                    fontSize = 32.sp,
                                    lineHeight = 34.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.04).em,
                                    color = inkNavy,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = dateText,
                                    fontSize = 11.sp,
                                    lineHeight = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = inkSubtle,
                                    textAlign = TextAlign.End,
                                    maxLines = 2,
                                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                                )
                            }

                            if (hasWeather) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("home_weather_row")
                                ) {
                                    Text(
                                        text = preferences.widgetWeatherEmoji,
                                        fontSize = 13.sp,
                                        lineHeight = 16.sp
                                    )
                                    Text(
                                        text = preferences.widgetWeatherShort,
                                        fontSize = 12.sp,
                                        lineHeight = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = inkWeather,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // ===== 시간대별 인사말 (탭하면 다른 인사말로 바뀜) =====
                        HomeGreetingBanner(
                            greeting = greeting,
                            isHighContrast = isHighContrast,
                            onNextGreeting = onNextGreeting
                        )
                    }

                    // ===== 2×2 큰 아이콘 타일 그리드 =====
                    Column(verticalArrangement = Arrangement.spacedBy(13.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            HomeMainTile(
                                title = "가족 전화",
                                icon = Icons.Filled.Call,
                                cardBg = Color(0xFFE9F9EE),
                                borderColor = Color(0xFFA9E4BC),
                                iconTopColor = Color(0xFF5CE65C),
                                iconBottomColor = Color(0xFF16A34A),
                                textColor = Color(0xFF14532D),
                                isHighContrast = isHighContrast,
                                testTag = "tile_family_phone",
                                onClick = onOpenFamilyPhone,
                                modifier = Modifier.weight(1f)
                            )
                            HomeMainTile(
                                title = "필수 앱",
                                icon = Icons.Filled.GridView,
                                cardBg = Color(0xFFE4F8F5),
                                borderColor = Color(0xFF99DFD5),
                                iconTopColor = Color(0xFF3DDCB4),
                                iconBottomColor = Color(0xFF0D9488),
                                textColor = Color(0xFF0F4C46),
                                isHighContrast = isHighContrast,
                                testTag = "tile_essential_apps",
                                onClick = onOpenEssentialApps,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            HomeMainTile(
                                title = "돋보기",
                                icon = Icons.Filled.Search,
                                cardBg = Color(0xFFE8F2FF),
                                borderColor = Color(0xFFA9CDFB),
                                iconTopColor = Color(0xFF60A5FA),
                                iconBottomColor = Color(0xFF2563EB),
                                textColor = Color(0xFF1E3A8A),
                                isHighContrast = isHighContrast,
                                testTag = "tile_magnifier",
                                onClick = onOpenMagnifier,
                                modifier = Modifier.weight(1f)
                            )
                            HomeMainTile(
                                title = "손전등",
                                icon = Icons.Filled.FlashlightOn,
                                cardBg = if (isTorchOn) Color(0xFFFDE68A) else Color(0xFFFFF5DC),
                                borderColor = if (isTorchOn) Color(0xFFEA580C) else Color(0xFFFBD38D),
                                iconTopColor = Color(0xFFFCD34D),
                                iconBottomColor = Color(0xFFF97316),
                                textColor = Color(0xFF92400E),
                                isHighContrast = isHighContrast,
                                highlighted = isTorchOn,
                                testTag = "tile_flashlight",
                                onClick = onToggleTorch,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // ===== 긴급 119 가로 바 =====
                    EmergencySosBar(
                        isHighContrast = isHighContrast,
                        onClick = onOpenEmergency
                    )

                    // ===== 하단 보조 4개 원형 아이콘 =====
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        HomeMiniAction(
                            label = "AI 질문",
                            icon = Icons.Filled.AutoAwesome,
                            circleTop = Color(0xFF34D399),
                            circleBottom = Color(0xFF059669),
                            isHighContrast = isHighContrast,
                            testTag = "home_ai_ask_banner",
                            onClick = { IntentHelpers.openBuiltInGoogleAi(context) },
                            modifier = Modifier.weight(1f)
                        )
                        HomeMiniAction(
                            label = "큰글씨",
                            badgeText = "Aa",
                            circleTop = Color(0xFFC084FC),
                            circleBottom = Color(0xFF7C3AED),
                            isHighContrast = isHighContrast,
                            testTag = "tile_display_settings",
                            onClick = onOpenDisplaySettings,
                            modifier = Modifier.weight(1f)
                        )
                        HomeMiniAction(
                            label = "원격지원",
                            icon = Icons.Filled.HeadsetMic,
                            circleTop = Color(0xFFFBBF24),
                            circleBottom = Color(0xFFF59E0B),
                            isHighContrast = isHighContrast,
                            testTag = "cta_help_me_button",
                            onClick = onOpenRemoteSupport,
                            modifier = Modifier.weight(1f)
                        )
                        HomeMiniAction(
                            label = "위젯",
                            icon = Icons.Filled.Widgets,
                            circleTop = Color(0xFF60A5FA),
                            circleBottom = Color(0xFF2563EB),
                            isHighContrast = isHighContrast,
                            testTag = "home_pin_widget_button",
                            showInstalledBadge = activeWidgetCount > 0,
                            onClick = triggerWidgetPin,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // ===== 하단 고정 AdMob 배너 (원격지원 중에는 AdBannerFooter 내부에서 숨김) =====
                AdBannerFooter(
                    isEmergencyOrActiveRemote = remoteSessionState.isSharing
                )
            }
        }
    }
}

@Composable
private fun HomeGreetingBanner(
    greeting: HomeGreeting,
    isHighContrast: Boolean,
    onNextGreeting: () -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val titleColor = if (isHighContrast) Color.Black else Color(0xFF0B2A5B)
    val subtitleColor = if (isHighContrast) Color.Black else Color(0xFF3B5275)
    val highlightColor = if (isHighContrast) Color.Black else Color(0xFF1D4ED8)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClickLabel = "다른 인사말 보기", onClick = onNextGreeting)
            .padding(vertical = 2.dp)
            .testTag("hero_greeting_button"),
        verticalArrangement = Arrangement.spacedBy(1.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = greeting.title,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.02).em,
                color = titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .testTag("hero_greeting_title_text")
            )
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "다른 인사말 보기",
                tint = highlightColor,
                modifier = Modifier.size(18.dp)
            )
        }
        Text(
            text = buildAnnotatedString {
                append(greeting.prefix)
                withStyle(
                    SpanStyle(
                        color = highlightColor,
                        fontWeight = FontWeight.Bold
                    )
                ) {
                    append(greeting.highlight)
                }
                append(greeting.suffix)
            },
            fontSize = 10.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Medium,
            color = subtitleColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag("hero_greeting_subtitle_text")
        )
    }
}

@Composable
private fun HomeMainTile(
    title: String,
    icon: ImageVector,
    cardBg: Color,
    borderColor: Color,
    iconTopColor: Color,
    iconBottomColor: Color,
    textColor: Color,
    isHighContrast: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val shape = RoundedCornerShape(28.dp)
    val iconShape = RoundedCornerShape(26.dp)
    val resolvedBg = if (isHighContrast) Color.White else cardBg
    val resolvedBorder = if (isHighContrast) Color.Black else borderColor
    val resolvedText = if (isHighContrast) Color.Black else textColor
    val borderWidth = when {
        isHighContrast -> 2.5.dp
        highlighted -> 3.dp
        else -> 2.dp
    }

    Surface(
        modifier = modifier
            .height(176.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = shape,
        color = resolvedBg,
        border = BorderStroke(borderWidth, resolvedBorder),
        shadowElevation = if (highlighted) 6.dp else 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(82.dp)
                    .clip(iconShape)
                    .background(Brush.verticalGradient(colors = listOf(iconTopColor, iconBottomColor)))
                    .border(
                        width = if (isHighContrast) 2.dp else 1.dp,
                        color = if (isHighContrast) Color.Black else Color.White.copy(alpha = 0.55f),
                        shape = iconShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(42.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.03).em,
                color = resolvedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmergencySosBar(
    isHighContrast: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(25.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(74.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("tile_emergency"),
        shape = shape,
        color = Color(0xFFDC2626),
        border = if (isHighContrast) BorderStroke(2.5.dp, Color.Black) else null,
        shadowElevation = 6.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0xFFF04848), Color(0xFFDC2626), Color(0xFFC81E1E))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "긴급 119",
                    fontSize = 20.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.02).em,
                    color = Color.White,
                    maxLines = 1
                )
            }

            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 14.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun HomeMiniAction(
    label: String,
    circleTop: Color,
    circleBottom: Color,
    isHighContrast: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    badgeText: String? = null,
    showInstalledBadge: Boolean = false
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Brush.verticalGradient(colors = listOf(circleTop, circleBottom)))
                    .then(
                        if (isHighContrast) {
                            Modifier.border(2.dp, Color.Black, CircleShape)
                        } else {
                            Modifier
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                } else if (badgeText != null) {
                    Text(
                        text = badgeText,
                        fontSize = 12.sp,
                        lineHeight = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }

            if (showInstalledBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .padding(1.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "바탕화면 위젯 적용됨",
                        tint = Color(0xFF16A34A),
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        Text(
            text = label,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.02).em,
            color = if (isHighContrast) Color.Black else Color(0xFF33475F),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

