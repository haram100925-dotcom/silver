package com.example.ui.viewmodel

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.FamilyContactEntity
import com.example.data.local.RemoteSupportLogEntity
import com.example.data.local.SeniorAppDatabase
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.EssentialAppInfo
import com.example.data.repository.SeniorRepository
import com.example.service.FlashlightHelper
import com.example.service.RemoteSupportService
import com.example.service.RemoteSupportSessionState
import com.example.service.VoiceAssistantHelper
import com.example.ui.theme.FontScaleLevel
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

    private val _isTorchOn = MutableStateFlow(false)
    val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()

    private val _generatedCode = MutableStateFlow(generateSixDigitCode())
    val generatedCode: StateFlow<String> = _generatedCode.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    private var baseCatalogApps: List<EssentialAppInfo> = emptyList()

    init {
        loadInitialAndRemoteApps()
    }

    private fun loadInitialAndRemoteApps() {
        viewModelScope.launch {
            val prefs = prefsRepository.preferencesFlow.first()
            val cachedList = prefs.cachedAppsJson?.let { repository.parseEssentialAppsJson(it) }.orEmpty()
            if (cachedList.isNotEmpty()) {
                baseCatalogApps = cachedList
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

            if (result != null) {
                baseCatalogApps = result.apps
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
            val appName = baseCatalogApps.firstOrNull { it.packageName == packageName }?.name ?: "앱"
            _statusBannerMessage.value = if (installed) {
                "${appName} 설치 완료로 저장했습니다."
            } else {
                "${appName}을 미설치 상태로 변경했습니다."
            }
        }
    }

    private suspend fun applyInstallStateAndSync(localInstalledPackages: Set<String>) {
        val updated = repository.applyInstallationState(
            context = getApplication(),
            apps = baseCatalogApps,
            localInstalledPackages = localInstalledPackages
        )
        _essentialApps.value = updated
        val detectedOnDevice = updated.filter { it.isDetectedOnDevice }.map { it.packageName }.toSet()
        if (detectedOnDevice.isNotEmpty()) {
            prefsRepository.mergeInstalledPackages(detectedOnDevice)
        }
    }

    fun toggleTorch() {
        val target = !_isTorchOn.value
        val success = flashlightHelper.setTorch(target)
        if (success) {
            _isTorchOn.value = target
            _statusBannerMessage.value = if (target) "손전등을 켰습니다." else "손전등을 껐습니다."
        } else {
            _isTorchOn.value = false
            _statusBannerMessage.value = "이 기기에서는 손전등을 사용할 수 없습니다."
        }
    }

    fun syncTorchOff() {
        if (_isTorchOn.value) {
            flashlightHelper.setTorch(false)
            _isTorchOn.value = false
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

    fun setPremium(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setPremium(enabled)
            _statusBannerMessage.value = if (enabled) {
                "프리미엄 혜택이 활성화되었습니다. 광고 없이 이용하세요."
            } else {
                "무료 버전으로 전환되었습니다."
            }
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
