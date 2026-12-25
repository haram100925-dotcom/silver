package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FamilyContactEntity
import com.example.data.local.RemoteSupportLogEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.model.HomeGreeting
import com.example.data.model.HomeGreetingCatalog
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.EssentialAppInfo
import com.example.data.repository.SeniorRepository
import com.example.service.FlashlightHelper
import com.example.service.RemoteSupportService
import com.example.service.RemoteSupportSessionState
import com.example.service.SeniorWeatherService
import com.example.service.VoiceAssistantHelper
import com.example.ui.theme.FontScaleLevel
import com.example.ui.theme.WidgetFontScaleLevel
import com.example.widget.SeniorHomeWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

class SeniorViewModel(application: Application) : AndroidViewModel(application) {

    private val database = SeniorAppDatabase.getInstance(application)
    private val repository = SeniorRepository(
        familyContactDao = database.familyContactDao(),
        remoteSupportLogDao = database.remoteSupportLogDao()
    )
    private val prefsRepository = UserPreferencesRepository(application)
    private val voiceAssistant = VoiceAssistantHelper(application)
    private val flashlightHelper = FlashlightHelper(application)

    val preferences: StateFlow<UserPreferences> = prefsRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

    val familyContacts: StateFlow<List<FamilyContactEntity>> = repository.familyContacts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val remoteSupportLogs: StateFlow<List<RemoteSupportLogEntity>> = repository.remoteSupportLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val remoteSessionState: StateFlow<RemoteSupportSessionState> = RemoteSupportService.sessionState

    val isSpeaking: StateFlow<Boolean> = voiceAssistant.isSpeaking

    private val _essentialApps = MutableStateFlow<List<EssentialAppInfo>>(emptyList())
    val essentialApps: StateFlow<List<EssentialAppInfo>> = _essentialApps.asStateFlow()

    private val _isRefreshingApps = MutableStateFlow(false)
    val isRefreshingApps: StateFlow<Boolean> = _isRefreshingApps.asStateFlow()

    private val _appsSyncSource = MutableStateFlow("기본 목록")
    val appsSyncSource: StateFlow<String> = _appsSyncSource.asStateFlow()

    val isTorchOn: StateFlow<Boolean> = FlashlightHelper.isTorchOn

    private val _generatedCode = MutableStateFlow(generateSixDigitCode())
    val generatedCode: StateFlow<String> = _generatedCode.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private val _currentGreeting = MutableStateFlow(
        HomeGreetingCatalog.nextRandomGreeting()
    )
    val currentGreeting: StateFlow<HomeGreeting> = _currentGreeting.asStateFlow()

    fun refreshHomeGreeting(hourOfDay: Int = HomeGreetingCatalog.currentHourOfDay()) {
        _currentGreeting.value = HomeGreetingCatalog.nextRandomGreeting(
            hourOfDay = hourOfDay,
            previousId = _currentGreeting.value.id
        )
    }

    private var baseCatalogApps: List<EssentialAppInfo> = emptyList()
    private var customCatalogApps: List<EssentialAppInfo> = emptyList()
    private var orderedAppIds: List<String> = emptyList()

    init {
        loadInitialAndRemoteApps()
        refreshWidgetWeatherIfNeeded()
    }

    private fun refreshWidgetWeatherIfNeeded() {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val isStale = prefs.widgetWeatherUpdatedAt == 0L ||
                (System.currentTimeMillis() - prefs.widgetWeatherUpdatedAt) > SeniorWeatherService.STALE_THRESHOLD_MS
            if (isStale) {
                val updated = SeniorWeatherService.fetchAndCacheWeather(getApplication())
                if (updated != null) {
                    SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
                }
            }
        }
    }

    private fun mergeBuiltInWebAppsIfMissing(
        catalogApps: List<EssentialAppInfo>,
        rawCatalogJson: String?
    ): List<EssentialAppInfo> {
        val declaredIds = if (rawCatalogJson.isNullOrBlank()) {
            catalogApps.map { it.id }.toSet()
        } else {
            repository.extractAllIds(rawCatalogJson)
        }
        val declaredPackages = catalogApps.map { it.packageName }.toSet()
        val pinnedIds = setOf("dementia", "presbyopia")
        val missingFeatured = repository.loadFallbackApps(getApplication())
            .filter {
                (it.hasWebUrl || it.id in pinnedIds) &&
                    it.id !in declaredIds &&
                    (it.packageName.startsWith("web:") || it.packageName !in declaredPackages)
            }
        if (missingFeatured.isEmpty()) return catalogApps
        val shifted = catalogApps.map { app ->
            app.copy(order = app.order + missingFeatured.size)
        }
        return (missingFeatured + shifted).sortedBy { it.order }
    }

    private fun loadInitialAndRemoteApps() {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            customCatalogApps = repository.parseCustomAppsJson(prefs.customAppsJson)
            orderedAppIds = repository.parseAppOrderJson(prefs.essentialAppsOrderJson)

            val cachedList = prefs.cachedAppsJson?.let { repository.parseEssentialAppsJson(it) }.orEmpty()
            if (cachedList.isNotEmpty()) {
                baseCatalogApps = mergeBuiltInWebAppsIfMissing(cachedList, prefs.cachedAppsJson)
                _appsSyncSource.value = "저장된 웹 목록"
            } else {
                baseCatalogApps = repository.loadFallbackApps(getApplication())
                _appsSyncSource.value = "기본 내장 목록"
            }
            applyInstallStateAndSync(prefs.installedAppPackages)
            fetchRemoteEssentialApps(silent = true)
        }
    }

    fun refreshEssentialApps() {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            customCatalogApps = repository.parseCustomAppsJson(prefs.customAppsJson)
            orderedAppIds = repository.parseAppOrderJson(prefs.essentialAppsOrderJson)
            if (baseCatalogApps.isEmpty()) {
                baseCatalogApps = repository.loadFallbackApps(getApplication())
            }
            applyInstallStateAndSync(prefs.installedAppPackages)
        }
    }

    fun fetchRemoteEssentialApps(silent: Boolean = false) {
        viewModelScope.launch {
            _isRefreshingApps.value = true
            val result = repository.fetchRemoteEssentialApps()
            val prefs = prefsRepository.preferencesFlow.first()
            customCatalogApps = repository.parseCustomAppsJson(prefs.customAppsJson)
            orderedAppIds = repository.parseAppOrderJson(prefs.essentialAppsOrderJson)

            if (result != null) {
                baseCatalogApps = mergeBuiltInWebAppsIfMissing(result.apps, result.rawJson)
                prefsRepository.saveCachedAppsJson(result.rawJson, result.updatedAt)
                _appsSyncSource.value = if (result.updatedAt.isNotBlank()) {
                    "웹 최신 목록 (${result.updatedAt})"
                } else {
                    "웹 최신 목록 (cronya.pe.kr)"
                }
                if (!silent) {
                    _statusBannerMessage.value = "웹에서 필수 앱 목록을 새로 불러왔습니다."
                }
            } else {
                if (!silent) {
                    _statusBannerMessage.value = "서버 목록에 연결되지 않아 저장된 목록을 표시합니다."
                }
            }

            applyInstallStateAndSync(prefs.installedAppPackages)
            _isRefreshingApps.value = false
        }
    }

    fun setAppInstalledLocally(packageName: String, installed: Boolean) {
        viewModelScope.launch {
            prefsRepository.setAppInstalled(packageName, installed)
            val updatedSet = prefsRepository.preferencesFlow.first().installedAppPackages
            applyInstallStateAndSync(updatedSet)
            val appName = _essentialApps.value.firstOrNull { it.packageName == packageName }?.name ?: "앱"
            _statusBannerMessage.value = if (installed) {
                "${appName} 설치 완료로 저장했습니다."
            } else {
                "${appName}을 미설치 상태로 변경했습니다."
            }
        }
    }

    fun getRecommendedAdditionalApps(): List<EssentialAppInfo> {
        val existingPackages = _essentialApps.value.map { it.packageName }.toSet()
        return repository.recommendedAdditionalApps().filter { it.packageName !in existingPackages }
    }

    fun addCustomEssentialApp(
        name: String,
        packageName: String,
        category: String = "내가 추가한 앱",
        description: String = "",
        accentHex: Long = 0xFF0F766E
    ) {
        val trimmedName = name.trim()
        if (trimmedName.isEmpty()) return
        val resolvedPackage = packageName.trim().ifEmpty { "search:$trimmedName" }

        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            if (baseCatalogApps.isEmpty()) {
                baseCatalogApps = repository.loadFallbackApps(getApplication())
            }
            customCatalogApps = repository.parseCustomAppsJson(prefs.customAppsJson)
            orderedAppIds = repository.parseAppOrderJson(prefs.essentialAppsOrderJson)

            val alreadyExists = (baseCatalogApps + customCatalogApps).any {
                it.packageName.equals(resolvedPackage, ignoreCase = true)
            }
            if (alreadyExists) {
                _statusBannerMessage.value = "${trimmedName} 앱은 이미 목록에 있습니다."
                return@launch
            }

            val sanitizedId = "custom_${System.currentTimeMillis()}_${trimmedName.hashCode().toUInt()}"
            val newApp = EssentialAppInfo(
                id = sanitizedId,
                order = 1000 + customCatalogApps.size,
                name = trimmedName,
                packageName = resolvedPackage,
                category = category.trim().ifEmpty { "내가 추가한 앱" },
                description = description.trim().ifEmpty { "어르신이 바로 실행할 수 있도록 추가한 앱입니다." },
                installGuideTip = "설치되어 있으면 바로 열리고, 없으면 스토어 화면으로 연결됩니다.",
                iconUrl = "",
                accentHex = accentHex,
                isCustom = true
            )
            customCatalogApps = customCatalogApps + newApp
            prefsRepository.saveCustomAppsJson(repository.serializeCustomAppsJson(customCatalogApps))

            val currentOrdered = (_essentialApps.value.map { it.id } + newApp.id).distinct()
            orderedAppIds = currentOrdered
            prefsRepository.saveEssentialAppsOrderJson(repository.serializeAppOrderJson(orderedAppIds))

            applyInstallStateAndSync(prefs.installedAppPackages)
            _statusBannerMessage.value = "'$trimmedName' 앱을 필수 앱 목록에 추가했습니다."
        }
    }

    fun removeCustomEssentialApp(appId: String) {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            customCatalogApps = repository.parseCustomAppsJson(prefs.customAppsJson)
                .filterNot { it.id == appId }
            prefsRepository.saveCustomAppsJson(repository.serializeCustomAppsJson(customCatalogApps))

            orderedAppIds = repository.parseAppOrderJson(prefs.essentialAppsOrderJson)
                .filterNot { it == appId }
            prefsRepository.saveEssentialAppsOrderJson(repository.serializeAppOrderJson(orderedAppIds))

            applyInstallStateAndSync(prefs.installedAppPackages)
            _statusBannerMessage.value = "추가한 앱을 목록에서 삭제했습니다."
        }
    }

    fun moveEssentialApp(appId: String, direction: Int) {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val currentList = _essentialApps.value.toMutableList()
            val index = currentList.indexOfFirst { it.id == appId }
            if (index == -1) return@launch
            val targetIndex = index + direction
            if (targetIndex !in currentList.indices) return@launch

            val moved = currentList.removeAt(index)
            currentList.add(targetIndex, moved)
            orderedAppIds = currentList.map { it.id }
            prefsRepository.saveEssentialAppsOrderJson(repository.serializeAppOrderJson(orderedAppIds))

            applyInstallStateAndSync(prefs.installedAppPackages)
        }
    }

    private suspend fun applyInstallStateAndSync(localInstalledPackages: Set<String>) {
        val merged = repository.mergeAndOrderApps(
            catalogApps = baseCatalogApps,
            customApps = customCatalogApps,
            orderedIds = orderedAppIds
        )
        val updated = repository.applyInstallationState(
            context = getApplication(),
            apps = merged,
            localInstalledPackages = localInstalledPackages
        )
        _essentialApps.value = updated
        val detectedOnDevice = updated.filter { it.isDetectedOnDevice }.map { it.packageName }.toSet()
        if (detectedOnDevice.isNotEmpty()) {
            prefsRepository.mergeInstalledPackages(detectedOnDevice)
        }
    }

    fun toggleTorch() {
        val target = !isTorchOn.value
        val success = flashlightHelper.setTorch(target)
        if (success) {
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
            _statusBannerMessage.value = if (target) "손전등을 켰습니다." else "손전등을 껐습니다."
        } else {
            _statusBannerMessage.value = "이 기기에서는 손전등을 사용할 수 없습니다."
        }
    }

    fun syncTorchOff() {
        if (isTorchOn.value) {
            flashlightHelper.setTorch(false)
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun setFontScaleLevel(level: FontScaleLevel) {
        viewModelScope.launch {
            prefsRepository.setFontScaleLevel(level)
        }
    }

    fun setWidgetFontScaleLevel(level: WidgetFontScaleLevel) {
        viewModelScope.launch {
            prefsRepository.setWidgetFontScaleLevel(level)
            SeniorHomeWidgetProvider.refreshAllWidgetsNow(getApplication())
        }
    }

    fun cycleFontScaleLevel() {
        val current = preferences.value.fontScaleLevel
        val next = when (current) {
            FontScaleLevel.NORMAL -> FontScaleLevel.LARGE
            FontScaleLevel.LARGE -> FontScaleLevel.EXTRA_LARGE
            FontScaleLevel.EXTRA_LARGE -> FontScaleLevel.NORMAL
        }
        setFontScaleLevel(next)
        _statusBannerMessage.value = "글자 크기를 '${next.label}'로 변경했습니다."
    }

    fun toggleHighContrast() {
        viewModelScope.launch {
            val next = !preferences.value.highContrastMode
            prefsRepository.setHighContrastMode(next)
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
            _statusBannerMessage.value = if (next) "고대비 모드를 켰습니다." else "기본 따뜻한 화면으로 돌아왔습니다."
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setHighContrastMode(enabled)
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
        }
    }

    fun setTtsSpeechRate(rate: Float) {
        viewModelScope.launch {
            prefsRepository.setTtsSpeechRate(rate)
        }
    }

    fun speak(text: String) {
        if (voiceAssistant.isSpeaking.value) {
            voiceAssistant.stop()
        } else {
            voiceAssistant.speak(text, preferences.value.ttsSpeechRate)
        }
    }

    fun stopSpeaking() {
        voiceAssistant.stop()
    }

    fun saveFamilyContact(
        existingId: Int = 0,
        name: String,
        relationship: String,
        phoneNumber: String,
        isPrimaryHelp: Boolean
    ) {
        viewModelScope.launch {
            repository.addOrUpdateContact(
                FamilyContactEntity(
                    id = existingId,
                    name = name.trim(),
                    relationship = relationship.trim().ifEmpty { "가족" },
                    phoneNumber = phoneNumber.trim(),
                    isPrimaryHelp = isPrimaryHelp
                )
            )
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
            _statusBannerMessage.value = "${name.trim()}님 연락처를 저장했습니다."
        }
    }

    fun deleteFamilyContact(contact: FamilyContactEntity) {
        viewModelScope.launch {
            repository.deleteContact(contact)
            SeniorHomeWidgetProvider.updateAllWidgets(getApplication())
            _statusBannerMessage.value = "${contact.name}님 연락처를 삭제했습니다."
        }
    }

    fun regenerateSupportCode() {
        _generatedCode.value = generateSixDigitCode()
    }

    fun startRemoteSupportSession(resultCode: Int, data: Intent) {
        val code = _generatedCode.value
        RemoteSupportService.startService(
            context = getApplication(),
            code = code,
            resultCode = resultCode,
            data = data
        )
        viewModelScope.launch {
            repository.insertSupportLog(
                RemoteSupportLogEntity(
                    connectionCode = code,
                    status = "화면 공유 시작",
                    durationSeconds = 0
                )
            )
        }
    }

    fun stopRemoteSupportSession() {
        val current = remoteSessionState.value
        val code = current.connectionCode.ifEmpty { _generatedCode.value }
        val duration = current.elapsedSeconds
        RemoteSupportService.stopService(getApplication())
        viewModelScope.launch {
            repository.insertSupportLog(
                RemoteSupportLogEntity(
                    connectionCode = code,
                    status = "지원 정상 종료",
                    durationSeconds = duration
                )
            )
        }
        _statusBannerMessage.value = "원격지원을 안전하게 종료했습니다."
    }

    fun recordCodeShared() {
        val code = _generatedCode.value
        viewModelScope.launch {
            repository.insertSupportLog(
                RemoteSupportLogEntity(
                    connectionCode = code,
                    status = "자녀에게 코드 전달",
                    durationSeconds = 0
                )
            )
        }
    }

    private fun generateSixDigitCode(): String {
        val num = Random.nextInt(100000, 999999)
        return num.toString()
    }

    override fun onCleared() {
        voiceAssistant.shutdown()
        super.onCleared()
    }
}
