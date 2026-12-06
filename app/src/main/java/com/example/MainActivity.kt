package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.navigation.NavRoutes
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.DisplaySettingsScreen
import com.example.ui.screens.EmergencyScreen
import com.example.ui.screens.EssentialAppsScreen
import com.example.ui.screens.FamilyPhoneScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MagnifierScreen
import com.example.ui.screens.PremiumScreen
import com.example.ui.screens.RemoteSupportScreen
import androidx.compose.ui.platform.LocalContext
import com.example.ui.theme.SeniorHelperTheme
import com.example.ui.viewmodel.SeniorViewModel
import com.example.util.IntentHelpers
import com.example.widget.SeniorHomeWidgetProvider

class MainActivity : ComponentActivity() {

    private var pendingWidgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingWidgetAction = intent?.getStringExtra(SeniorHomeWidgetProvider.EXTRA_WIDGET_ACTION)
        setContent {
            SeniorHelperApp(
                widgetAction = pendingWidgetAction,
                onConsumeWidgetAction = { pendingWidgetAction = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingWidgetAction = intent.getStringExtra(SeniorHomeWidgetProvider.EXTRA_WIDGET_ACTION)
    }

    override fun onResume() {
        super.onResume()
        SeniorHomeWidgetProvider.updateAllWidgets(this)
    }
}

@Composable
fun SeniorHelperApp(
    viewModel: SeniorViewModel = viewModel(),
    widgetAction: String? = null,
    onConsumeWidgetAction: () -> Unit = {}
) {
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val contacts by viewModel.familyContacts.collectAsStateWithLifecycle()
    val essentialApps by viewModel.essentialApps.collectAsStateWithLifecycle()
    val isRefreshingApps by viewModel.isRefreshingApps.collectAsStateWithLifecycle()
    val appsSyncSource by viewModel.appsSyncSource.collectAsStateWithLifecycle()
    val supportLogs by viewModel.remoteSupportLogs.collectAsStateWithLifecycle()
    val remoteSessionState by viewModel.remoteSessionState.collectAsStateWithLifecycle()
    val generatedCode by viewModel.generatedCode.collectAsStateWithLifecycle()
    val isTorchOn by viewModel.isTorchOn.collectAsStateWithLifecycle()
    val isSpeaking by viewModel.isSpeaking.collectAsStateWithLifecycle()
    val statusBannerMessage by viewModel.statusBannerMessage.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val navController = rememberNavController()

    fun navigateTopTab(route: String) {
        if (route == NavRoutes.ESSENTIAL_APPS) {
            viewModel.refreshEssentialApps()
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(widgetAction) {
        when (widgetAction) {
            SeniorHomeWidgetProvider.ACTION_OPEN_ESSENTIAL_APPS -> {
                navigateTopTab(NavRoutes.ESSENTIAL_APPS)
                onConsumeWidgetAction()
            }
            SeniorHomeWidgetProvider.ACTION_OPEN_AI_ASK -> {
                IntentHelpers.openBuiltInGoogleAi(context)
                onConsumeWidgetAction()
            }
            SeniorHomeWidgetProvider.ACTION_OPEN_FAMILY_PHONE -> {
                navController.navigate(NavRoutes.FAMILY_PHONE) {
                    launchSingleTop = true
                }
                onConsumeWidgetAction()
            }
            SeniorHomeWidgetProvider.ACTION_OPEN_HOME -> {
                navigateTopTab(NavRoutes.HOME)
                onConsumeWidgetAction()
            }
        }
    }

    SeniorHelperTheme(
        fontScaleLevel = preferences.fontScaleLevel,
        highContrastMode = preferences.highContrastMode
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            NavHost(
                    navController = navController,
                    startDestination = NavRoutes.HOME
                ) {
                    composable(NavRoutes.HOME) {
                        HomeScreen(
                            preferences = preferences,
                            topGuardians = contacts.take(2),
                            remoteSessionState = remoteSessionState,
                            isTorchOn = isTorchOn,
                            statusBannerMessage = statusBannerMessage,
                            onClearStatusBanner = viewModel::clearStatusBanner,
                            onToggleTorch = viewModel::toggleTorch,
                            onStopRemoteSupport = viewModel::stopRemoteSupportSession,
                            onOpenMagnifier = { navController.navigate(NavRoutes.MAGNIFIER) },
                            onOpenFamilyPhone = { navController.navigate(NavRoutes.FAMILY_PHONE) },
                            onOpenEssentialApps = { navigateTopTab(NavRoutes.ESSENTIAL_APPS) },
                            onOpenRemoteSupport = { navigateTopTab(NavRoutes.REMOTE_SUPPORT) },
                            onOpenEmergency = { navController.navigate(NavRoutes.EMERGENCY) },
                            onOpenDisplaySettings = { navController.navigate(NavRoutes.DISPLAY_SETTINGS) },
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) }
                        )
                    }

                    composable(NavRoutes.MAGNIFIER) {
                        MagnifierScreen(
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onSyncTorchOff = viewModel::syncTorchOff,
                            onBack = {
                                viewModel.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(NavRoutes.FAMILY_PHONE) {
                        FamilyPhoneScreen(
                            contacts = contacts,
                            preferences = preferences,
                            remoteSessionState = remoteSessionState,
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onSaveContact = viewModel::saveFamilyContact,
                            onDeleteContact = viewModel::deleteFamilyContact,
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) },
                            onBack = {
                                viewModel.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(NavRoutes.ESSENTIAL_APPS) {
                        EssentialAppsScreen(
                            apps = essentialApps,
                            recommendedApps = viewModel.getRecommendedAdditionalApps(),
                            isRefreshing = isRefreshingApps,
                            syncSourceLabel = appsSyncSource,
                            preferences = preferences,
                            remoteSessionState = remoteSessionState,
                            isSpeaking = isSpeaking,
                            onRefreshApps = viewModel::refreshEssentialApps,
                            onFetchRemoteApps = { viewModel.fetchRemoteEssentialApps(silent = false) },
                            onSetLocalInstalled = viewModel::setAppInstalledLocally,
                            onAddCustomApp = viewModel::addCustomEssentialApp,
                            onRemoveCustomApp = viewModel::removeCustomEssentialApp,
                            onMoveApp = viewModel::moveEssentialApp,
                            onReadAloud = viewModel::speak,
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) },
                            onBack = {
                                viewModel.stopSpeaking()
                                navigateTopTab(NavRoutes.HOME)
                            }
                        )
                    }

                    composable(NavRoutes.REMOTE_SUPPORT) {
                        RemoteSupportScreen(
                            generatedCode = generatedCode,
                            sessionState = remoteSessionState,
                            supportLogs = supportLogs,
                            contacts = contacts,
                            preferences = preferences,
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onRegenerateCode = viewModel::regenerateSupportCode,
                            onRecordCodeShared = viewModel::recordCodeShared,
                            onStartScreenSharing = viewModel::startRemoteSupportSession,
                            onStopScreenSharing = viewModel::stopRemoteSupportSession,
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) },
                            onBack = {
                                viewModel.stopSpeaking()
                                navigateTopTab(NavRoutes.HOME)
                            }
                        )
                    }

                    composable(NavRoutes.ALERTS) {
                        AlertsScreen(
                            essentialApps = essentialApps,
                            supportLogs = supportLogs,
                            preferences = preferences,
                            remoteSessionState = remoteSessionState,
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onOpenEssentialApps = { navigateTopTab(NavRoutes.ESSENTIAL_APPS) },
                            onOpenEmergency = { navController.navigate(NavRoutes.EMERGENCY) },
                            onOpenRemoteSupport = { navigateTopTab(NavRoutes.REMOTE_SUPPORT) },
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) },
                            onBack = {
                                viewModel.stopSpeaking()
                                navigateTopTab(NavRoutes.HOME)
                            }
                        )
                    }

                    composable(NavRoutes.EMERGENCY) {
                        EmergencyScreen(
                            contacts = contacts,
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onBack = {
                                viewModel.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(NavRoutes.DISPLAY_SETTINGS) {
                        DisplaySettingsScreen(
                            preferences = preferences,
                            topGuardians = contacts.take(2),
                            remoteSessionState = remoteSessionState,
                            isSpeaking = isSpeaking,
                            onSetFontScale = viewModel::setFontScaleLevel,
                            onSetHighContrast = viewModel::setHighContrast,
                            onSetSpeechRate = viewModel::setTtsSpeechRate,
                            onReadAloud = viewModel::speak,
                            onOpenPremium = { navController.navigate(NavRoutes.PREMIUM) },
                            onBack = {
                                viewModel.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(NavRoutes.PREMIUM) {
                        PremiumScreen(
                            preferences = preferences,
                            isSpeaking = isSpeaking,
                            onReadAloud = viewModel::speak,
                            onSetPremium = viewModel::setPremium,
                            onBack = {
                                viewModel.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }
                }
        }
    }
}
