package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.data.local.RemoteSupportLogEntity
import com.example.data.preferences.UserPreferences
import com.example.service.RemoteControlAccessibilityService
import com.example.service.RemoteSupportService
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.ActiveRemoteSupportBanner
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen
import com.example.util.IntentHelpers
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemoteSupportScreen(
    generatedCode: String,
    sessionState: RemoteSupportSessionState,
    supportLogs: List<RemoteSupportLogEntity>,
    contacts: List<FamilyContactEntity>,
    preferences: UserPreferences,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onRegenerateCode: () -> Unit,
    onRecordCodeShared: () -> Unit,
    onStartScreenSharing: (Int, android.content.Intent) -> Unit,
    onStopScreenSharing: () -> Unit,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeConfig = LocalSeniorThemeConfig.current

    var consentChecked by remember { mutableStateOf(false) }
    var adRewardCompleted by remember { mutableStateOf(preferences.isPremium) }
    var showRewardedAdDialog by remember { mutableStateOf(false) }
    var showAccessibilityDisclosureDialog by remember { mutableStateOf(false) }
    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
    var adSecondsLeft by remember { mutableIntStateOf(3) }
    var isRemoteControlEnabled by remember {
        mutableStateOf(RemoteControlAccessibilityService.isServiceEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isRemoteControlEnabled = RemoteControlAccessibilityService.isServiceEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(preferences.isPremium) {
        if (preferences.isPremium) {
            adRewardCompleted = true
        }
    }

    LaunchedEffect(showRewardedAdDialog) {
        if (showRewardedAdDialog) {
            adSecondsLeft = 3
            while (adSecondsLeft > 0) {
                delay(1000L)
                adSecondsLeft -= 1
            }
            adRewardCompleted = true
        }
    }

    val projectionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            onStartScreenSharing(result.resultCode, result.data!!)
        }
    }

    fun launchSystemScreenCapture() {
        val mgr = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(mgr.createScreenCaptureIntent())
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            launchSystemScreenCapture()
        } else {
            showNotificationPermissionDialog = true
        }
    }

    fun requestScreenSharingWithNotificationCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        launchSystemScreenCapture()
    }

    val primaryFamily = remember(contacts) {
        contacts.firstOrNull { it.isPrimaryHelp } ?: contacts.firstOrNull()
    }

    val activeCode = if (sessionState.isSharing && sessionState.connectionCode.isNotBlank()) {
        sessionState.connectionCode
    } else {
        generatedCode
    }

    val viewerUrl = remember(activeCode) {
        RemoteSupportService.buildViewerUrl(activeCode)
    }

    val shareMessage = remember(activeCode, viewerUrl) {
        "[효도폰 원격지원 요청]\n아래 웹 링크를 누르시면 부모님 스마트폰 화면을 바로 보실 수 있습니다.\n$viewerUrl\n(연결 코드: $activeCode)"
    }

    val formattedCode = remember(activeCode) {
        if (activeCode.length == 6) {
            "${activeCode.substring(0, 3)} ${activeCode.substring(3, 6)}"
        } else {
            activeCode
        }
    }

    val guideSpeech = remember(activeCode) {
        val spacedDigits = activeCode.toCharArray().joinToString(", ")
        "가족 원격지원 화면입니다. 연결 코드는 $spacedDigits 입니다. 자녀에게 연결 링크 보내기를 누르시고, 아래 동의란에 체크한 뒤 화면 공유 시작을 눌러주세요. 자녀분은 앱을 깔지 않아도 인터넷 화면으로 부모님 화면을 볼 수 있습니다."
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "가족 원격지원",
                onBack = onBack,
                onReadAloud = { onReadAloud(guideSpeech) },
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
                ActiveRemoteSupportBanner(
                    sessionState = sessionState,
                    onStopClick = onStopScreenSharing
                )

                // Live transmission status card while sharing
                if (sessionState.isSharing) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remote_live_status_card"),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, if (sessionState.serverConnected) SuccessGreen else HelpCtaGold),
                        tonalElevation = 2.dp
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "전송 상태: ${sessionState.lastStatusText}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (sessionState.serverConnected) SuccessGreen else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "전송된 화면: ${sessionState.framesSentCount}장 · 경과 ${sessionState.elapsedSeconds}초",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = if (sessionState.remoteControlActive) {
                                    "원격 터치 제어: 켜짐 (실행된 원격 조작 ${sessionState.commandsExecutedCount}회)"
                                } else {
                                    "원격 터치 제어: 꺼짐 (자녀가 화면 보기만 가능)"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (sessionState.remoteControlActive) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "자녀 접속 주소: $viewerUrl",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // Hero Card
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_family_support_hero),
                            contentDescription = "가족과 함께 스마트폰 화면을 보며 도움받는 모습",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Crop
                        )

                        Text(
                            text = "자녀가 별도 앱 설치 없이 웹으로 화면을 보고 조작합니다",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "1) 아래 연결 링크를 자녀에게 보내세요.\n2) '원격 터치 제어'를 켜면 자녀가 웹에서 직접 화면을 눌러 도와드릴 수 있습니다.\n3) 원하지 않으면 끄고 화면 보기 전용으로도 쓸 수 있습니다.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Step 1: Connection Code & Web Viewer Link Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1단계 · 원격지원 연결 코드 & 웹 링크",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = formattedCode,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontSize = 38.sp,
                                letterSpacing = 4.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.testTag("remote_support_code_text")
                        )

                        Surface(
                            color = Color.White.copy(alpha = 0.78f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = viewerUrl,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 10.dp, vertical = 8.dp)
                                    .testTag("remote_viewer_url_text")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRegenerateCode,
                                enabled = !sessionState.isSharing,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("regenerate_code_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("새 코드", style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = {
                                    val digits = activeCode.toCharArray().joinToString(", ")
                                    onReadAloud("원격지원 연결 코드는 $digits 입니다.")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("speak_code_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("코드 듣기", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    onRecordCodeShared()
                                    if (primaryFamily != null) {
                                        IntentHelpers.openSmsComposer(context, primaryFamily.phoneNumber, shareMessage)
                                    } else {
                                        IntentHelpers.shareText(context, shareMessage, "자녀에게 연결 링크 보내기")
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("send_code_sms_button"),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (primaryFamily != null) "${primaryFamily.name} 문자" else "문자 보내기",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    onRecordCodeShared()
                                    IntentHelpers.shareText(context, shareMessage, "카톡·문자로 링크 공유")
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("share_code_button"),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Icon(Icons.Filled.Share, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("카톡·공유", style = MaterialTheme.typography.labelLarge)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("효도폰 원격지원 링크", shareMessage))
                                Toast.makeText(context, "연결 링크와 코드를 복사했습니다.", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("copy_viewer_link_button"),
                            shape = MaterialTheme.shapes.small
                        ) {
                            Icon(Icons.Filled.ContentCopy, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("연결 링크 복사하기", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Optional Remote Touch Control (AccessibilityService opt-in)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        themeConfig.cardBorderWidth,
                        if (isRemoteControlEnabled) SuccessGreen else themeConfig.cardBorderColor
                    ),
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
                                imageVector = if (isRemoteControlEnabled) Icons.Filled.CheckCircle else Icons.Filled.TouchApp,
                                contentDescription = null,
                                tint = if (isRemoteControlEnabled) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRemoteControlEnabled) {
                                    "원격 터치 제어 · 켜짐"
                                } else {
                                    "원격 터치 제어 (선택 기능)"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = if (isRemoteControlEnabled) SuccessGreen else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = if (isRemoteControlEnabled) {
                                "현재 자녀가 웹 화면을 클릭해 부모님 스마트폰을 직접 터치·스크롤·뒤로가기 조작할 수 있습니다."
                            } else {
                                "기본은 '화면 보기 전용'입니다. 자녀가 직접 화면을 눌러 주길 원하시면 아래 버튼을 눌러 [효도폰 원격 터치 보조]를 켜 주세요."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isRemoteControlEnabled) {
                            OutlinedButton(
                                onClick = {
                                    RemoteControlAccessibilityService.openAccessibilitySettings(context)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("remote_control_settings_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("접근성 설정에서 확인·끄기", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            Button(
                                onClick = { showAccessibilityDisclosureDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("remote_control_settings_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.secondary,
                                    contentColor = Color.White
                                ),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                Icon(Icons.Filled.TouchApp, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("원격 터치 제어 켜기", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Step 2: Free Ad Gate vs Premium + Parent Explicit Consent + Start/Stop MediaProjection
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
                        Text(
                            text = "2단계 · 동의 후 화면 공유",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (!preferences.isPremium && !sessionState.isSharing) {
                            Surface(
                                color = if (adRewardCompleted) SuccessGreen.copy(alpha = 0.12f)
                                else MaterialTheme.colorScheme.secondaryContainer,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (adRewardCompleted) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = SuccessGreen
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = "안내 확인 완료! 이제 화면 공유를 시작할 수 있습니다.",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                                color = SuccessGreen
                                            )
                                        }
                                    } else {
                                        Text(
                                            text = "무료 버전은 짧은 안내 광고(3초) 후 연결됩니다.",
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Button(
                                                onClick = { showRewardedAdDialog = true },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("watch_rewarded_ad_button"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = HelpCtaGold,
                                                    contentColor = HelpCtaDarkText
                                                ),
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Icon(Icons.Filled.PlayCircle, contentDescription = null)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("광고 보고 연결", style = MaterialTheme.typography.labelLarge)
                                            }

                                            OutlinedButton(
                                                onClick = onOpenPremium,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .minimumInteractiveComponentSize()
                                                    .testTag("remote_go_premium_button"),
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Icon(Icons.Filled.Star, contentDescription = null)
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("광고 없이 연결", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (!sessionState.isSharing) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(12.dp)
                                ) {
                                    Checkbox(
                                        checked = consentChecked,
                                        onCheckedChange = { consentChecked = it },
                                        modifier = Modifier.testTag("remote_consent_checkbox")
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "내 스마트폰 화면을 자녀에게 실시간으로 공유하는 것에 동의합니다.\n• 공유 중에는 상단 알림창에 '원격지원 화면 공유 중' 알림이 즉시 고정 표시되며, 알림의 [지원 종료] 또는 아래 빨간 버튼으로 언제든 중단할 수 있습니다.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }

                            Button(
                                onClick = { requestScreenSharingWithNotificationCheck() },
                                enabled = consentChecked && (preferences.isPremium || adRewardCompleted),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_screen_share_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 16.dp)
                            ) {
                                Icon(Icons.Filled.ScreenShare, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "동의하고 화면 공유 시작",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        } else {
                            Button(
                                onClick = onStopScreenSharing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("stop_screen_share_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmergencyCrimson,
                                    contentColor = Color.White
                                ),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 18.dp)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "원격지원 종료하기",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }

                // Support History Card (Room)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "최근 원격지원 이력",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }

                        if (supportLogs.isEmpty()) {
                            Text(
                                text = "아직 원격지원 기록이 없습니다. 도움이 필요할 때 언제든 링크를 보내 보세요.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val dateFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }
                            supportLogs.take(5).forEach { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = "${log.status} (코드 ${log.connectionCode})",
                                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                                            )
                                            if (log.durationSeconds > 0) {
                                                Text(
                                                    text = "공유 시간: ${log.durationSeconds}초",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Text(
                                            text = dateFmt.format(Date(log.timestamp)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRewardedAdDialog) {
        AlertDialog(
            onDismissRequest = { if (adSecondsLeft == 0) showRewardedAdDialog = false },
            title = {
                Text("무료 원격지원 안내 광고", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (adSecondsLeft > 0) {
                        CircularProgressIndicator()
                        Text(
                            text = "${adSecondsLeft}초 후 원격지원 연결이 열립니다.\n월 5,000원 프리미엄 구독 시 광고 없이 바로 연결됩니다.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = SuccessGreen,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "시청이 완료되었습니다! '확인'을 누르고 화면 공유를 시작하세요.",
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { showRewardedAdDialog = false },
                    enabled = adSecondsLeft == 0,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("rewarded_ad_confirm_button")
                ) {
                    Text(if (adSecondsLeft == 0) "확인" else "${adSecondsLeft}초 대기")
                }
            }
        )
    }

    if (showAccessibilityDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosureDialog = false },
            title = {
                Text("원격 터치 제어(접근성 API) 명시적 공개", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "가족 원격지원 중 자녀가 부모님 대신 버튼을 누르거나 화면을 이동해 드리기 위해 Android AccessibilityService API(접근성 서비스)를 사용하여 원격 터치·스크롤·뒤로가기·홈 동작을 실행합니다.\n\n" +
                        "• 개인·민감 데이터 미수집 선언: AccessibilityService API를 통해 화면 텍스트, 비밀번호, 금융 정보 등 개인 정보나 민감한 사용자 데이터를 수집·저장·공유하지 않습니다.\n" +
                        "• 사용자가 직접 화면 공유를 시작한 동안에만 원격 터치가 동작하며, 설정에서 언제든 중단할 수 있습니다.\n" +
                        "• 동의하시면 다음 화면의 '설치된 앱'에서 [효도폰 원격 터치 보조]를 켜 주세요.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showAccessibilityDisclosureDialog = false
                        RemoteControlAccessibilityService.openAccessibilitySettings(context)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_open_accessibility_settings")
                ) {
                    Text("동의하고 설정으로 이동")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showAccessibilityDisclosureDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("동의 안 함")
                }
            }
        )
    }

    if (showNotificationPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationPermissionDialog = false },
            title = {
                Text("화면 공유 상단 알림 허용 필요", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "원격지원으로 화면을 공유하는 동안 부모님이 진행 상태를 바로 확인하고 언제든 종료할 수 있도록 상단 알림을 반드시 표시해야 합니다.\n\n'알림 설정 열기'를 눌러 알림을 허용한 뒤 화면 공유를 다시 시작해 주세요.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showNotificationPermissionDialog = false
                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching {
                            context.startActivity(intent)
                        }.onFailure {
                            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                data = Uri.fromParts("package", context.packageName, null)
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(fallback) }
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("open_notification_settings_button")
                ) {
                    Text("알림 설정 열기")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showNotificationPermissionDialog = false },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("닫기")
                }
            }
        )
    }
}
