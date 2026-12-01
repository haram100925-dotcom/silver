package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.SubcomposeAsyncImage
import com.example.data.preferences.UserPreferences
import com.example.data.repository.EssentialAppInfo
import com.example.service.RemoteSupportSessionState
import com.example.ui.components.AdBannerFooter
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen
import com.example.util.IntentHelpers

@Composable
fun EssentialAppsScreen(
    apps: List<EssentialAppInfo>,
    isRefreshing: Boolean,
    syncSourceLabel: String,
    preferences: UserPreferences,
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onRefreshApps: () -> Unit,
    onFetchRemoteApps: () -> Unit,
    onSetLocalInstalled: (String, Boolean) -> Unit,
    onReadAloud: (String) -> Unit,
    onOpenPremium: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeConfig = LocalSeniorThemeConfig.current

    var showInstallWizard by remember { mutableStateOf(false) }
    var wizardIndex by remember { mutableIntStateOf(0) }
    var pendingStoreInstallApp by remember { mutableStateOf<EssentialAppInfo?>(null) }
    var confirmInstalledApp by remember { mutableStateOf<EssentialAppInfo?>(null) }

    // Refresh installed status whenever returning from Play Store
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                onRefreshApps()
                val pending = pendingStoreInstallApp
                if (pending != null) {
                    pendingStoreInstallApp = null
                    val detectedNow = try {
                        context.packageManager.getLaunchIntentForPackage(pending.packageName) != null
                    } catch (_: Exception) {
                        false
                    }
                    if (!detectedNow && !pending.isInstalled) {
                        confirmInstalledApp = pending
                    }
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val uninstalledApps = remember(apps) { apps.filter { !it.isInstalled } }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "필수 앱 모음",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "어르신 필수 앱 모음입니다. 웹에서 받아온 순서와 아이콘으로 앱이 정리되어 있습니다. 이미 설치된 앱은 바로 열리고, 없는 앱은 스토어 설치 화면으로 연결됩니다."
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Summary & Remote Sync + Sequential Guided Installer Card
                item {
                    val installedCount = apps.count { it.isInstalled }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "필수 앱 ${apps.size}종 중 ${installedCount}개 설치됨",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = onFetchRemoteApps,
                                    enabled = !isRefreshing,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("refresh_remote_apps_button"),
                                    shape = MaterialTheme.shapes.small,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    if (isRefreshing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            Icons.Filled.Refresh,
                                            contentDescription = "웹 목록 새로고침",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("새로고침", style = MaterialTheme.typography.labelMedium)
                                }
                            }

                            Text(
                                text = "목록 기준: $syncSourceLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )

                            Text(
                                text = if (uninstalledApps.isEmpty()) {
                                    "모든 필수 앱이 설치되어 있어 바로 실행할 수 있습니다."
                                } else {
                                    "보안을 위해 각 앱은 스토어에서 직접 '설치'를 눌러 승인하며, 설치 상태는 기기에 저장됩니다."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )

                            if (uninstalledApps.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        wizardIndex = 0
                                        showInstallWizard = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("start_sequential_install_button"),
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Filled.Download, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "미설치 앱(${uninstalledApps.size}개) 순서대로 설치 안내",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }

                items(apps, key = { it.id }) { app ->
                    EssentialAppCard(
                        app = app,
                        onActionClick = {
                            if (!app.isInstalled) {
                                pendingStoreInstallApp = app
                            }
                            IntentHelpers.launchOrInstallApp(context, app.packageName)
                        },
                        onToggleLocalInstalled = {
                            onSetLocalInstalled(app.packageName, !app.isInstalled)
                        }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    AdBannerFooter(
                        isPremium = preferences.isPremium,
                        isEmergencyOrActiveRemote = remoteSessionState.isSharing,
                        onUpgradeClick = onOpenPremium
                    )
                }
            }
        }
    }

    // Prompt on return from Play Store to save installed status into local storage
    confirmInstalledApp?.let { app ->
        AlertDialog(
            onDismissRequest = { confirmInstalledApp = null },
            title = {
                Text("${app.name} 설치를 마치셨나요?", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Text(
                    text = "설치를 완료하셨다면 '네, 설치했어요'를 눌러 주세요. 다음부터 바로 실행으로 표시됩니다.",
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSetLocalInstalled(app.packageName, true)
                        confirmInstalledApp = null
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("confirm_local_installed_button")
                ) {
                    Text("네, 설치했어요")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { confirmInstalledApp = null },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text("나중에")
                }
            }
        )
    }

    if (showInstallWizard && uninstalledApps.isNotEmpty()) {
        val safeIdx = wizardIndex.coerceIn(0, uninstalledApps.lastIndex)
        val currentApp = uninstalledApps[safeIdx]
        val progress = (safeIdx + 1).toFloat() / uninstalledApps.size.toFloat()

        AlertDialog(
            onDismissRequest = { showInstallWizard = false },
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "순차 설치 안내 (${safeIdx + 1} / ${uninstalledApps.size})",
                        style = MaterialTheme.typography.titleLarge
                    )
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${currentApp.name} (${currentApp.category})",
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        text = currentApp.description,
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "설치 팁: ${currentApp.installGuideTip}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStoreInstallApp = currentApp
                        IntentHelpers.openPlayStore(context, currentApp.packageName)
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("wizard_open_store_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("스토어에서 설치", style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { showInstallWizard = false },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("닫기")
                    }
                    if (safeIdx < uninstalledApps.lastIndex) {
                        Button(
                            onClick = { wizardIndex = safeIdx + 1 },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("wizard_next_app_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text("다음 앱")
                        }
                    }
                }
            }
        )
    }
}

@Composable
private fun EssentialAppCard(
    app: EssentialAppInfo,
    onActionClick: () -> Unit,
    onToggleLocalInstalled: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current
    val badgeColor = Color(app.accentHex)

    val deviceAppBitmap = remember(app.packageName, app.isDetectedOnDevice) {
        if (app.isDetectedOnDevice) {
            try {
                context.packageManager.getApplicationIcon(app.packageName).toBitmap().asImageBitmap()
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("essential_app_card_${app.id}"),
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Remote Icon via Coil with fallback to device app icon or colored badge
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(badgeColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    if (app.iconUrl.isNotBlank()) {
                        SubcomposeAsyncImage(
                            model = app.iconUrl,
                            contentDescription = "${app.name} 아이콘",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            loading = {
                                FallbackAppIconBadge(
                                    appName = app.name,
                                    badgeColor = badgeColor,
                                    deviceBitmap = deviceAppBitmap
                                )
                            },
                            error = {
                                FallbackAppIconBadge(
                                    appName = app.name,
                                    badgeColor = badgeColor,
                                    deviceBitmap = deviceAppBitmap
                                )
                            }
                        )
                    } else {
                        FallbackAppIconBadge(
                            appName = app.name,
                            badgeColor = badgeColor,
                            deviceBitmap = deviceAppBitmap
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = app.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = if (app.isInstalled) SuccessGreen.copy(alpha = 0.14f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            shape = MaterialTheme.shapes.small
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                if (app.isInstalled) {
                                    Icon(
                                        Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessGreen,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                }
                                Text(
                                    text = if (app.isInstalled) "설치됨" else "미설치",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (app.isInstalled) SuccessGreen else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = app.category,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = app.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onActionClick,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("essential_app_action_${app.id}"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (app.isInstalled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.medium,
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        imageVector = if (app.isInstalled) Icons.Filled.PlayArrow else Icons.Filled.Download,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (app.isInstalled) "${app.name} 열기" else "스토어에서 설치",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                if (!app.isDetectedOnDevice) {
                    TextButton(
                        onClick = onToggleLocalInstalled,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("toggle_local_install_${app.id}")
                    ) {
                        Text(
                            text = if (app.isInstalled) "미설치로" else "설치완료",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FallbackAppIconBadge(
    appName: String,
    badgeColor: Color,
    deviceBitmap: androidx.compose.ui.graphics.ImageBitmap?
) {
    if (deviceBitmap != null) {
        Image(
            bitmap = deviceBitmap,
            contentDescription = "$appName 아이콘",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    } else {
        val textColor = if (badgeColor == Color(0xFFFEE500)) Color(0xFF1E1E1E) else Color.White
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Apps,
                contentDescription = appName,
                tint = textColor,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}
