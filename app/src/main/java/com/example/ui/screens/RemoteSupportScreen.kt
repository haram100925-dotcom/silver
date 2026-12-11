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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.Role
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
import com.example.service.RemoteControlAccessibilityService
import com.example.service.RemoteSupportService
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.ActiveRemoteSupportBanner
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen
import com.example.util.IntentHelpers
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun RemoteSupportScreen(
    generatedCode: String,
    sessionState: RemoteSupportSessionState,
    supportLogs: List<RemoteSupportLogEntity>,
    contacts: List<FamilyContactEntity>,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onRegenerateCode: () -> Unit,
    onRecordCodeShared: () -> Unit,
    onStartScreenSharing: (Int, android.content.Intent) -> Unit,
    onStopScreenSharing: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeConfig = LocalSeniorThemeConfig.current

    var consentChecked by remember { mutableStateOf(false) }
    var showAccessibilityDisclosureDialog by remember { mutableStateOf(false) }
    var showNotificationPermissionDialog by remember { mutableStateOf(false) }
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
        "[노인 필수 앱 원격지원 요청]\n아래 웹 링크를 누르시면 부모님 스마트폰 화면을 바로 보실 수 있습니다.\n$viewerUrl\n(연결 코드: $activeCode)"
    }

    val guideSpeech = remember(activeCode) {
        val spacedDigits = activeCode.toCharArray().joinToString(", ")
        "가족 원격지원 화면입니다. 연결 코드는 $spacedDigits 입니다. 문자 보내기 버튼으로 자녀에게 링크를 전달하신 뒤, 아래 큰 동의 상자를 누르고 화면 공유 바로 시작 버튼을 눌러주세요."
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
                            text = "1) 아래 문자 보내기로 자녀에게 연결 링크를 전달하세요.\n2) 큰 동의 네모를 누르고 화면 공유를 바로 시작하세요.\n3) 자녀가 직접 눌러 주길 원할 때만 아래 원격 터치 제어를 켜 주세요.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Step 1: Simplified Web Viewer Link + SMS Send + New Code + Copy Link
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
                            text = "1단계 · 자녀에게 원격지원 링크 보내기",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Surface(
                            color = Color.White.copy(alpha = 0.88f),
                            shape = MaterialTheme.shapes.small,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = viewerUrl,
                                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .padding(horizontal = 12.dp, vertical = 12.dp)
                                    .testTag("remote_viewer_url_text")
                            )
                        }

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
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("send_code_sms_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 16.dp)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (primaryFamily != null) "${primaryFamily.name}에게 문자 보내기" else "문자 보내기",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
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
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("새 코드", style = MaterialTheme.typography.labelLarge)
                            }

                            OutlinedButton(
                                onClick = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    clipboard.setPrimaryClip(ClipData.newPlainText("노인 필수 앱 원격지원 링크", shareMessage))
                                    Toast.makeText(context, "연결 링크를 복사했습니다.", Toast.LENGTH_SHORT).show()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_viewer_link_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Filled.ContentCopy, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("링크 복사", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }

                // Step 2: Senior-friendly Consent Card + Immediate Start/Stop MediaProjection (placed ABOVE optional remote control)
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "2단계 · 동의 후 바로 화면 공유",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        if (!sessionState.isSharing) {
                            Surface(
                                color = if (consentChecked) {
                                    SuccessGreen.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                                },
                                border = BorderStroke(
                                    width = if (consentChecked) 2.5.dp else 2.dp,
                                    color = if (consentChecked) SuccessGreen else MaterialTheme.colorScheme.primary
                                ),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.large)
                                    .toggleable(
                                        value = consentChecked,
                                        role = Role.Checkbox,
                                        onValueChange = { consentChecked = it }
                                    )
                                    .testTag("remote_consent_checkbox")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(18.dp)
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = MaterialTheme.shapes.small,
                                        color = if (consentChecked) SuccessGreen else Color.White,
                                        border = BorderStroke(
                                            width = 2.5.dp,
                                            color = if (consentChecked) SuccessGreen else MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (consentChecked) {
                                                Icon(
                                                    imageVector = Icons.Filled.Check,
                                                    contentDescription = "동의 선택됨",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(28.dp)
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.width(16.dp))

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (consentChecked) {
                                                "동의 완료! 이제 아래 시작 버튼을 누르세요"
                                            } else {
                                                "여기를 눌러 화면 공유에 동의해 주세요"
                                            },
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = if (consentChecked) {
                                                SuccessGreen
                                            } else {
                                                MaterialTheme.colorScheme.primary
                                            }
                                        )
                                        Text(
                                            text = "자녀에게 내 스마트폰 화면을 실시간으로 보여줍니다.\n• 상단 알림창의 [지원 종료] 또는 빨간 버튼으로 언제든 멈출 수 있습니다.",
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }

                            Button(
                                onClick = { requestScreenSharingWithNotificationCheck() },
                                enabled = consentChecked,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_screen_share_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White,
                                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 18.dp)
                            ) {
                                Icon(Icons.Filled.ScreenShare, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (consentChecked) {
                                        "동의하고 화면 공유 바로 시작"
                                    } else {
                                        "먼저 위 큰 네모를 눌러 동의해 주세요"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold
                                    )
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

                // Optional Remote Touch Control (AccessibilityService opt-in, placed BELOW consent & start card)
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
                                "기본은 '화면 보기 전용'입니다. 자녀가 직접 화면을 눌러 주길 원하시면 아래 버튼을 눌러 접근성 설정에서 [노인 필수 앱]을 켜 주세요."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!isRemoteControlEnabled) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "찾기 쉬운 안내: 접근성 → 서비스 → [노인 필수 앱] 선택",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Image(
                                        painter = painterResource(id = R.drawable.img_accessibility_guide),
                                        contentDescription = "접근성 설정 화면의 서비스 목록에서 노인 필수 앱을 찾아 켜는 위치 안내 이미지",
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(MaterialTheme.shapes.small)
                                            .testTag("accessibility_guide_image"),
                                        contentScale = ContentScale.FillWidth
                                    )
                                }
                            }
                        }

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

                AdBannerFooter(
                    isEmergencyOrActiveRemote = sessionState.isSharing
                )
            }
        }
    }

    if (showAccessibilityDisclosureDialog) {
        AlertDialog(
            onDismissRequest = { showAccessibilityDisclosureDialog = false },
            title = {
                Text("원격 터치 제어(접근성 API) 명시적 공개", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "가족 원격지원 중 자녀가 부모님 대신 버튼을 누르거나 화면을 이동해 드리기 위해 Android AccessibilityService API(접근성 서비스)를 사용하여 원격 터치·스크롤·뒤로가기·홈 동작을 실행합니다.\n\n" +
                            "• 개인·민감 데이터 미수집 선언: AccessibilityService API를 통해 화면 텍스트, 비밀번호, 금융 정보 등 개인 정보나 민감한 사용자 데이터를 수집·저장·공유하지 않습니다.\n" +
                            "• 사용자가 직접 화면 공유를 시작한 동안에만 원격 터치가 동작하며, 설정에서 언제든 중단할 수 있습니다.\n" +
                            "• 동의하시면 다음 화면의 '서비스'(또는 '설치된 앱') 목록에서 아래 그림처럼 [노인 필수 앱]을 찾아 켜 주세요.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Image(
                        painter = painterResource(id = R.drawable.img_accessibility_guide),
                        contentDescription = "접근성 설정에서 노인 필수 앱을 선택하는 화면 안내",
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .testTag("disclosure_accessibility_guide_image"),
                        contentScale = ContentScale.FillWidth
                    )
                }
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
