package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ScreenShare
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.service.RemoteSupportSessionState
import com.example.ui.navigation.NavRoutes
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.HeroAccentBlue
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen

private data class BottomNavTab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val testTag: String
)

@Composable
fun SeniorBottomNavigationBar(
    currentRoute: String?,
    alertBadgeCount: Int,
    onNavigate: (String) -> Unit
) {
    val themeConfig = LocalSeniorThemeConfig.current
    val tabs = listOf(
        BottomNavTab(NavRoutes.HOME, "홈", Icons.Filled.Home, "nav_tab_home"),
        BottomNavTab(NavRoutes.ESSENTIAL_APPS, "앱관리", Icons.Filled.GridView, "nav_tab_apps"),
        BottomNavTab(NavRoutes.REMOTE_SUPPORT, "원격지원", Icons.Filled.HeadsetMic, "nav_tab_remote"),
        BottomNavTab(NavRoutes.ALERTS, "알림", Icons.Filled.Notifications, "nav_tab_alerts")
    )

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(
            width = if (themeConfig.isHighContrast) 2.dp else 1.dp,
            color = themeConfig.cardBorderColor
        )
    ) {
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            tabs.forEach { tab ->
                val selected = currentRoute == tab.route
                NavigationBarItem(
                    selected = selected,
                    onClick = { onNavigate(tab.route) },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(tab.testTag),
                    icon = {
                        if (tab.route == NavRoutes.ALERTS && alertBadgeCount > 0) {
                            BadgedBox(
                                badge = {
                                    Badge(
                                        containerColor = EmergencyCrimson,
                                        contentColor = Color.White
                                    ) {
                                        Text(
                                            text = alertBadgeCount.coerceAtMost(9).toString(),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = tab.icon,
                                    contentDescription = tab.label,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        } else {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    },
                    label = {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
                            ),
                            maxLines = 1
                        )
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = HeroAccentBlue,
                        selectedTextColor = HeroAccentBlue,
                        indicatorColor = HeroAccentBlue.copy(alpha = 0.12f),
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                )
            }
        }
    }
}

@Composable
fun SeniorTopBar(
    title: String,
    onBack: () -> Unit,
    onReadAloud: (() -> Unit)? = null,
    isSpeaking: Boolean = false
) {
    val themeConfig = LocalSeniorThemeConfig.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        shadowElevation = 2.dp,
        border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            FilledTonalButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("top_back_button"),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "뒤로 가기",
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "뒤로",
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp)
            )

            if (onReadAloud != null) {
                FilledTonalButton(
                    onClick = onReadAloud,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("top_tts_button"),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (isSpeaking) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = if (isSpeaking) Icons.Filled.Stop else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isSpeaking) "음성 읽기 멈춤" else "화면 소리로 듣기",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (isSpeaking) "멈춤" else "듣기",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}

@Composable
fun ActiveRemoteSupportBanner(
    sessionState: RemoteSupportSessionState,
    onStopClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(visible = sessionState.isSharing) {
        val minutes = sessionState.elapsedSeconds / 60
        val seconds = sessionState.elapsedSeconds % 60
        val timeText = String.format("%02d:%02d", minutes, seconds)

        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("active_remote_support_banner"),
            color = SuccessGreen,
            shape = MaterialTheme.shapes.medium,
            shadowElevation = 4.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ScreenShare,
                        contentDescription = "화면 공유 진행 중",
                        tint = Color.White,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "원격지원 화면 공유 중 ($timeText)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            text = "연결 코드: ${sessionState.connectionCode}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Button(
                    onClick = onStopClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("banner_stop_remote_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyCrimson,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("지원 종료", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
fun AdBannerFooter(
    isPremium: Boolean,
    isEmergencyOrActiveRemote: Boolean,
    onUpgradeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (isPremium || isEmergencyOrActiveRemote) return
    val themeConfig = LocalSeniorThemeConfig.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("free_ad_banner"),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "광고 · 무료 버전 이용 중",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "월 5,000원으로 광고 없이 바로 연결",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = onUpgradeClick,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("banner_upgrade_premium_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = HelpCtaGold,
                    contentColor = Color(0xFF1F1600)
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                shape = MaterialTheme.shapes.small
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text("광고 제거", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
fun EmergencyCallConfirmDialog(
    targetName: String,
    phoneNumber: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "$targetName 연결 확인",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Text(
                text = "$phoneNumber 번호로 전화를 연결할까요?\n필요하실 때만 '전화 걸기'를 눌러주세요.",
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("confirm_emergency_call_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmergencyCrimson,
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Filled.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("전화 걸기", style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("cancel_emergency_call_button")
            ) {
                Text("취소", style = MaterialTheme.typography.labelLarge)
            }
        }
    )
}
