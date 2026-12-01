package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.RemoteSupportLogEntity
import com.example.data.preferences.UserPreferences
import com.example.data.repository.EssentialAppInfo
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun AlertsScreen(
    essentialApps: List<EssentialAppInfo>,
    supportLogs: List<RemoteSupportLogEntity>,
    preferences: UserPreferences,
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onOpenEssentialApps: () -> Unit,
    onOpenEmergency: () -> Unit,
    onOpenRemoteSupport: () -> Unit,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    val themeConfig = LocalSeniorThemeConfig.current
    val uninstalledCount = remember(essentialApps) { essentialApps.count { !it.isInstalled } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "알림 · 안심 안내",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "알림 및 안심 안내 화면입니다. 보이스피싱 주의 안내와 필수 앱 설치 상태, 최근 가족 원격지원 기록을 확인할 수 있습니다."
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
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Voice Phishing Daily Alert Card
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alert_phishing_card"),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "오늘의 보이스피싱 안심 수칙",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = "자녀가 휴대폰 고장을 이유로 상품권이나 계좌이체를 부탁하는 문자는 사기일 가능성이 높습니다. 반드시 원래 번호로 통화해 확인하세요.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenEmergency,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("alert_open_emergency_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("긴급전화 및 예방 수칙 자세히 보기", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Essential App Status Alert
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = if (uninstalledCount == 0) Icons.Filled.CheckCircle else Icons.Filled.Apps,
                                contentDescription = null,
                                tint = if (uninstalledCount == 0) SuccessGreen else MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uninstalledCount == 0) "모든 필수 앱이 설치되어 있습니다"
                                else "미설치 필수 앱 ${uninstalledCount}개 안내",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = if (uninstalledCount == 0) {
                                "카카오톡, 네이버, 유튜브 등 어르신 필수 앱이 정상 작동 준비 상태입니다."
                            } else {
                                "아직 설치되지 않은 필수 앱이 ${uninstalledCount}개 있습니다. 앱관리에서 순서대로 쉽게 설치할 수 있습니다."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onOpenEssentialApps,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("alert_open_apps_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("필수 앱 관리 열기", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Recent Remote Support History
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("최근 원격지원 알림", style = MaterialTheme.typography.titleLarge)
                        }
                        if (supportLogs.isEmpty()) {
                            Text(
                                text = "아직 진행한 원격지원 기록이 없습니다. 스마트폰 사용이 어려울 때 '도와주세요'를 눌러보세요.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            val dateFmt = remember { SimpleDateFormat("MM/dd HH:mm", Locale.KOREA) }
                            supportLogs.take(3).forEach { log ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${log.status} (${log.connectionCode})",
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                        )
                                        Text(
                                            text = dateFmt.format(Date(log.timestamp)),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = onOpenRemoteSupport,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("alert_open_remote_button"),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("원격지원 화면으로 이동", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Premium Card
                if (!preferences.isPremium) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.large,
                        color = HelpCtaGold,
                        border = if (themeConfig.isHighContrast) BorderStroke(2.5.dp, Color.Black) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "광고 없는 효도폰 프리미엄",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = HelpCtaDarkText
                                )
                                Text(
                                    text = "월 5,000원 · 원격지원 즉시 연결",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = HelpCtaDarkText
                                )
                            }
                            Button(
                                onClick = onOpenPremium,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("alert_open_premium_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF111827),
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("보기")
                            }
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
}
