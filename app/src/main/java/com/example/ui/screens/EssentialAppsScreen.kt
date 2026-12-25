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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapVert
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.SubcomposeAsyncImage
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
    recommendedApps: List<EssentialAppInfo>,
    isRefreshing: Boolean,
    syncSourceLabel: String,
    remoteSessionState: RemoteSupportSessionState,
    isSpeaking: Boolean,
    onRefreshApps: () -> Unit,
    onFetchRemoteApps: () -> Unit,
    onSetLocalInstalled: (String, Boolean) -> Unit,
    onAddCustomApp: (name: String, packageName: String, category: String, description: String, accentHex: Long) -> Unit,
    onRemoveCustomApp: (String) -> Unit,
    onMoveApp: (String, Int) -> Unit,
    onReadAloud: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeConfig = LocalSeniorThemeConfig.current

    var showInstallWizard by remember { mutableStateOf(false) }
    var showAddAppDialog by remember { mutableStateOf(false) }
    var isReorderMode by remember { mutableStateOf(false) }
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
                    val detectedNow = if (pending.packageName.startsWith("search:")) {
                        false
                    } else {
                        try {
                            context.packageManager.getLaunchIntentForPackage(pending.packageName) != null
                        } catch (_: Exception) {
                            false
                        }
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

    val uninstalledApps = remember(apps) {
        apps.filter { !it.isInstalled && !it.packageName.startsWith("search:") && !it.hasWebUrl }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "필수 앱 모음",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "어르신 필수 앱 모음입니다. 원하는 앱을 직접 추가하거나 위아래 버튼을 눌러 순서를 바꿀 수 있습니다. 이미 설치된 앱은 바로 열리고, 없는 앱은 스토어 설치 화면으로 연결됩니다."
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
                // Summary, Add App & Reorder Toggle + Remote Sync Card
                item {
                    val installedCount = apps.count { it.isInstalled }
                    val webReadyCount = apps.count { it.hasWebUrl && !it.isDetectedOnDevice }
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
                                    text = if (webReadyCount > 0) {
                                        "필수 앱 ${apps.size}종 · 설치 ${installedCount} · 바로실행 ${webReadyCount}"
                                    } else {
                                        "필수 앱 ${apps.size}종 중 ${installedCount}개 설치됨"
                                    },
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

                            // User App Add & Reorder Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showAddAppDialog = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("add_essential_app_button"),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "앱 추가",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Button(
                                    onClick = { isReorderMode = !isReorderMode },
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("toggle_reorder_mode_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isReorderMode) Color(0xFF15803D)
                                        else MaterialTheme.colorScheme.secondary,
                                        contentColor = Color.White
                                    ),
                                    shape = MaterialTheme.shapes.medium,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isReorderMode) Icons.Filled.Check else Icons.Filled.SwapVert,
                                        contentDescription = null
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (isReorderMode) "순서 저장" else "순서 변경",
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (isReorderMode) {
                                Surface(
                                    color = Color(0xFFFEF3C7),
                                    shape = MaterialTheme.shapes.small,
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "각 앱 아래의 '위로(▲) / 아래로(▼)' 버튼을 눌러 순서를 바꾼 뒤 '순서 저장'을 누르세요.",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = Color(0xFF78350F),
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            } else if (uninstalledApps.isNotEmpty()) {
                                Button(
                                    onClick = {
                                        wizardIndex = 0
                                        showInstallWizard = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .testTag("start_sequential_install_button"),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    ),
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

                itemsIndexed(apps, key = { _, app -> app.id }) { index, app ->
                    EssentialAppCard(
                        app = app,
                        positionNumber = index + 1,
                        canMoveUp = index > 0,
                        canMoveDown = index < apps.lastIndex,
                        isReorderMode = isReorderMode,
                        onActionClick = {
                            when {
                                app.isDetectedOnDevice -> {
                                    IntentHelpers.launchOrInstallApp(context, app.packageName)
                                }
                                app.hasWebUrl -> {
                                    IntentHelpers.openWebUrl(context, app.webUrl)
                                }
                                app.packageName.startsWith("search:") -> {
                                    IntentHelpers.openPlayStore(context, app.packageName)
                                }
                                else -> {
                                    if (!app.isInstalled) {
                                        pendingStoreInstallApp = app
                                    }
                                    IntentHelpers.launchOrInstallApp(context, app.packageName)
                                }
                            }
                        },
                        onToggleLocalInstalled = {
                            onSetLocalInstalled(app.packageName, !app.isInstalled)
                        },
                        onMoveUp = { onMoveApp(app.id, -1) },
                        onMoveDown = { onMoveApp(app.id, 1) },
                        onRemoveCustom = { onRemoveCustomApp(app.id) }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    AdBannerFooter(
                        isEmergencyOrActiveRemote = remoteSessionState.isSharing
                    )
                }
            }
        }
    }

    if (showAddAppDialog) {
        AddEssentialAppDialog(
            existingPackageNames = apps.map { it.packageName }.toSet(),
            recommendedApps = recommendedApps,
            onDismiss = { showAddAppDialog = false },
            onAddApp = onAddCustomApp
        )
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
    positionNumber: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    isReorderMode: Boolean,
    onActionClick: () -> Unit,
    onToggleLocalInstalled: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemoveCustom: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current
    val badgeColor = Color(app.accentHex)
    val isSearchOnly = app.packageName.startsWith("search:")
    val isWebLaunch = app.hasWebUrl && !app.isDetectedOnDevice

    val deviceAppBitmap = remember(app.packageName, app.isDetectedOnDevice) {
        if (app.isDetectedOnDevice && !isSearchOnly && !app.packageName.startsWith("web:")) {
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
                            text = if (isReorderMode) "$positionNumber. ${app.name}" else app.name,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = when {
                                app.isInstalled -> SuccessGreen.copy(alpha = 0.14f)
                                isWebLaunch -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else -> MaterialTheme.colorScheme.surfaceVariant
                            },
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
                                    text = when {
                                        isWebLaunch -> "바로 실행"
                                        isSearchOnly -> "스토어 검색"
                                        app.isInstalled -> "설치됨"
                                        else -> "미설치"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = when {
                                        app.isInstalled -> SuccessGreen
                                        isWebLaunch -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.testTag("essential_app_badge_${app.id}")
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (app.isCustom) "${app.category} · 직접 추가" else app.category,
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

            if (isReorderMode) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onMoveUp,
                        enabled = canMoveUp,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("move_app_up_${app.id}"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("위로", style = MaterialTheme.typography.labelLarge)
                    }
                    OutlinedButton(
                        onClick = onMoveDown,
                        enabled = canMoveDown,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("move_app_down_${app.id}"),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("아래로", style = MaterialTheme.typography.labelLarge)
                    }
                    if (app.isCustom) {
                        OutlinedButton(
                            onClick = onRemoveCustom,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_custom_app_${app.id}"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "삭제")
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("삭제", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            } else {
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
                            containerColor = if (app.isInstalled || isWebLaunch) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        ),
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = when {
                                app.isInstalled -> Icons.Filled.PlayArrow
                                isWebLaunch -> Icons.AutoMirrored.Filled.OpenInNew
                                else -> Icons.Filled.Download
                            },
                            contentDescription = null
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isWebLaunch -> "${app.name} 열기"
                                isSearchOnly -> "스토어에서 '${app.name}' 찾기"
                                app.isInstalled -> "${app.name} 열기"
                                else -> "스토어에서 설치"
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    if (!app.isDetectedOnDevice && !isSearchOnly && !isWebLaunch) {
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

                    if (app.isCustom) {
                        TextButton(
                            onClick = onRemoveCustom,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("delete_custom_app_${app.id}")
                        ) {
                            Text(
                                text = "삭제",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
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
