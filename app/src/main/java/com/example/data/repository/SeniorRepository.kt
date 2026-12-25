package com.example.data.repository

import android.content.Context
import android.content.pm.PackageManager
import com.example.data.local.FamilyContactDao
import com.example.data.local.FamilyContactEntity
import com.example.data.local.RemoteSupportLogDao
import com.example.data.local.RemoteSupportLogEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class EssentialAppInfo(
    val id: String,
    val order: Int,
    val name: String,
    val packageName: String,
    val category: String,
    val description: String,
    val installGuideTip: String,
    val iconUrl: String,
    val accentHex: Long,
    val webUrl: String = "",
    val isInstalled: Boolean = false,
    val isDetectedOnDevice: Boolean = false,
    val isCustom: Boolean = false
) {
    val hasWebUrl: Boolean
        get() = webUrl.startsWith("https://") || webUrl.startsWith("http://")

    val isWebOnly: Boolean
        get() = hasWebUrl && !isDetectedOnDevice && (packageName.isBlank() || packageName.startsWith("web:"))
}

data class RemoteAppsFetchResult(
    val rawJson: String,
    val updatedAt: String,
    val apps: List<EssentialAppInfo>,
    val allIdsInPayload: Set<String> = emptySet()
)

class SeniorRepository(
    private val familyContactDao: FamilyContactDao,
    private val remoteSupportLogDao: RemoteSupportLogDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    val familyContacts: Flow<List<FamilyContactEntity>> = familyContactDao.getAllContacts()
    val remoteSupportLogs: Flow<List<RemoteSupportLogEntity>> = remoteSupportLogDao.getRecentLogs()

    suspend fun addOrUpdateContact(contact: FamilyContactEntity) {
        if (contact.id == 0) {
            familyContactDao.insertContact(contact)
        } else {
            familyContactDao.updateContact(contact)
        }
    }

    suspend fun deleteContact(contact: FamilyContactEntity) {
        familyContactDao.deleteContact(contact)
    }

    suspend fun insertSupportLog(log: RemoteSupportLogEntity) {
        remoteSupportLogDao.insertLog(log)
    }

    suspend fun clearSupportLogs() {
        remoteSupportLogDao.clearAllLogs()
    }

    suspend fun fetchRemoteEssentialApps(): RemoteAppsFetchResult? = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(REMOTE_APPS_JSON_URL)
                .cacheControl(CacheControl.FORCE_NETWORK)
                .header("Accept", "application/json")
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null
                val body = response.body?.string()?.trim().orEmpty()
                if (body.isEmpty()) return@withContext null
                val parsed = parseEssentialAppsJson(body)
                if (parsed.isEmpty()) return@withContext null
                val updatedAt = extractUpdatedAt(body)
                val allIds = extractAllIds(body)
                RemoteAppsFetchResult(
                    rawJson = body,
                    updatedAt = updatedAt,
                    apps = parsed,
                    allIdsInPayload = allIds
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun loadFallbackApps(context: Context): List<EssentialAppInfo> {
        val raw = try {
            context.assets.open("apps.json").bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            ""
        }
        return parseEssentialAppsJson(raw)
    }

    fun parseEssentialAppsJson(jsonString: String): List<EssentialAppInfo> {
        if (jsonString.isBlank()) return emptyList()
        return try {
            val trimmed = jsonString.trim()
            val baseIconUrl: String
            val array: JSONArray

            if (trimmed.startsWith("[")) {
                baseIconUrl = REMOTE_BASE_ICON_URL
                array = JSONArray(trimmed)
            } else {
                val root = JSONObject(trimmed)
                baseIconUrl = root.optString("baseIconUrl", REMOTE_BASE_ICON_URL)
                    .ifBlank { REMOTE_BASE_ICON_URL }
                array = root.optJSONArray("apps") ?: return emptyList()
            }

            val list = mutableListOf<EssentialAppInfo>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                if (!obj.optBoolean("enabled", true)) continue
                val name = obj.optString("name").trim()
                val rawPackageName = obj.optString("packageName").trim()
                val rawWebUrl = obj.optString("webUrl").trim()
                val validWebUrl = if (rawWebUrl.startsWith("https://") || rawWebUrl.startsWith("http://")) rawWebUrl else ""
                if (name.isEmpty() || (rawPackageName.isEmpty() && validWebUrl.isEmpty())) continue

                val id = obj.optString("id", rawPackageName.ifBlank { name }).ifBlank { rawPackageName.ifBlank { name } }
                val packageName = rawPackageName.ifBlank { "web:$id" }
                val rawIcon = obj.optString("iconUrl").trim()
                val resolvedIconUrl = resolveIconUrl(rawIcon, baseIconUrl)
                val accentColorStr = obj.optString("accentColor", "#0E6655")
                val accentHex = parseColorHex(accentColorStr)

                list.add(
                    EssentialAppInfo(
                        id = id,
                        order = obj.optInt("order", i + 1),
                        name = name,
                        packageName = packageName,
                        category = obj.optString("category", "생활 필수"),
                        description = obj.optString("description", ""),
                        installGuideTip = obj.optString(
                            "installGuideTip",
                            "스토어에서 '설치' 버튼을 누른 뒤 안내에 따라 시작하세요."
                        ),
                        iconUrl = resolvedIconUrl,
                        accentHex = accentHex,
                        webUrl = validWebUrl
                    )
                )
            }
            list.sortedBy { it.order }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun applyInstallationState(
        context: Context,
        apps: List<EssentialAppInfo>,
        localInstalledPackages: Set<String>
    ): List<EssentialAppInfo> {
        val pm = context.packageManager
        return apps.map { app ->
            val canCheckPackage = app.packageName.isNotBlank() &&
                !app.packageName.startsWith("web:") &&
                !app.packageName.startsWith("search:")
            val detected = if (canCheckPackage) isPackageInstalled(pm, app.packageName) else false
            val markedLocally = canCheckPackage && localInstalledPackages.contains(app.packageName)
            app.copy(
                isInstalled = detected || markedLocally,
                isDetectedOnDevice = detected
            )
        }
    }

    fun parseCustomAppsJson(jsonString: String?): List<EssentialAppInfo> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(jsonString)
            val list = mutableListOf<EssentialAppInfo>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim()
                val name = obj.optString("name").trim()
                val packageName = obj.optString("packageName").trim()
                if (id.isEmpty() || name.isEmpty() || packageName.isEmpty()) continue
                list.add(
                    EssentialAppInfo(
                        id = id,
                        order = obj.optInt("order", 1000 + i),
                        name = name,
                        packageName = packageName,
                        category = obj.optString("category", "내가 추가한 앱").ifBlank { "내가 추가한 앱" },
                        description = obj.optString("description", "사용자가 직접 추가한 앱입니다."),
                        installGuideTip = obj.optString("installGuideTip", "설치되어 있으면 바로 열리고, 없으면 스토어로 이동합니다."),
                        iconUrl = obj.optString("iconUrl", ""),
                        accentHex = obj.optLong("accentHex", 0xFF0F766E),
                        webUrl = obj.optString("webUrl", ""),
                        isCustom = true
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeCustomAppsJson(apps: List<EssentialAppInfo>): String {
        val array = JSONArray()
        apps.forEach { app ->
            val obj = JSONObject().apply {
                put("id", app.id)
                put("order", app.order)
                put("name", app.name)
                put("packageName", app.packageName)
                put("category", app.category)
                put("description", app.description)
                put("installGuideTip", app.installGuideTip)
                put("iconUrl", app.iconUrl)
                put("accentHex", app.accentHex)
                put("webUrl", app.webUrl)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun parseAppOrderJson(jsonString: String?): List<String> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return try {
            val array = JSONArray(jsonString)
            buildList {
                for (i in 0 until array.length()) {
                    val id = array.optString(i).trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun serializeAppOrderJson(orderedIds: List<String>): String {
        val array = JSONArray()
        orderedIds.forEach { array.put(it) }
        return array.toString()
    }

    fun mergeAndOrderApps(
        catalogApps: List<EssentialAppInfo>,
        customApps: List<EssentialAppInfo>,
        orderedIds: List<String>
    ): List<EssentialAppInfo> {
        val combined = LinkedHashMap<String, EssentialAppInfo>()
        catalogApps.forEach { combined[it.id] = it }
        customApps.forEach { custom ->
            val duplicate = combined.values.any { it.packageName == custom.packageName }
            if (!duplicate && !combined.containsKey(custom.id)) {
                combined[custom.id] = custom.copy(isCustom = true)
            }
        }

        if (orderedIds.isEmpty()) {
            return combined.values.toList()
        }

        val orderMap = orderedIds.withIndex().associate { (index, id) -> id to index }
        return combined.values.sortedWith(
            compareBy<EssentialAppInfo>(
                { orderMap[it.id] ?: Int.MAX_VALUE },
                { if (it.isCustom) 1 else 0 },
                { it.order }
            )
        )
    }

    fun recommendedAdditionalApps(): List<EssentialAppInfo> = listOf(
        EssentialAppInfo(
            id = "custom_toss",
            order = 101,
            name = "토스",
            packageName = "viva.republica.toss",
            category = "간편 송금 · 만보기",
            description = "계좌 조회, 쉬운 송금, 매일 만보기 포인트를 사용해요.",
            installGuideTip = "본인 휴대폰 번호로 간단히 인증해 바로 시작할 수 있습니다.",
            iconUrl = "",
            accentHex = 0xFF0064FF,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_daangn",
            order = 102,
            name = "당근",
            packageName = "com.towneers.www",
            category = "동네 소식 · 거래",
            description = "우리 동네 소식과 가까운 이웃 물품을 확인해요.",
            installGuideTip = "동네 인증 후 가까운 거리 물품과 소식을 볼 수 있습니다.",
            iconUrl = "",
            accentHex = 0xFFFF6F0F,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_coupang",
            order = 103,
            name = "쿠팡",
            packageName = "com.coupang.mobile",
            category = "생필품 주문",
            description = "쌀, 생수, 반찬 등 무거운 장보기를 집 앞까지 주문해요.",
            installGuideTip = "주소와 결제 카드를 한 번 등록해 두면 다음부터 편리합니다.",
            iconUrl = "",
            accentHex = 0xFFE11D48,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_navermap",
            order = 104,
            name = "네이버 지도",
            packageName = "com.nhn.android.nmap",
            category = "대중교통 · 길찾기",
            description = "버스·지하철 도착 시간과 도보 경로를 크게 안내해요.",
            installGuideTip = "도착지를 말로 검색하면 대중교통 경로를 바로 알려줍니다.",
            iconUrl = "",
            accentHex = 0xFF16A34A,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_band",
            order = 105,
            name = "네이버 밴드",
            packageName = "com.nhn.android.band",
            category = "동창 · 모임",
            description = "산악회, 동창회, 가족 모임 사진과 공지를 확인해요.",
            installGuideTip = "초대 링크를 누르거나 모임 이름으로 검색해 가입하세요.",
            iconUrl = "",
            accentHex = 0xFF15803D,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_tmap",
            order = 106,
            name = "티맵 (TMAP)",
            packageName = "com.skt.tmap.ku",
            category = "운전 내비게이션",
            description = "큰 글씨 길 안내와 주차장·주유소 정보를 확인해요.",
            installGuideTip = "운전 중 음성으로 목적지를 말씀하시면 바로 안내합니다.",
            iconUrl = "",
            accentHex = 0xFF2563EB,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_kbbank",
            order = 107,
            name = "KB스타뱅킹",
            packageName = "com.kbstar.kbbank",
            category = "은행 · 계좌 확인",
            description = "큰 글씨 모드로 예금 잔액 확인과 이체를 이용해요.",
            installGuideTip = "설정에서 '큰글씨 이체'를 켜면 훨씬 크게 보입니다.",
            iconUrl = "",
            accentHex = 0xFFCA8A04,
            isCustom = true
        ),
        EssentialAppInfo(
            id = "custom_samsung_health",
            order = 108,
            name = "삼성 헬스",
            packageName = "com.sec.android.app.shealth",
            category = "걸음 수 · 건강 관리",
            description = "오늘 걸음 수와 혈압·수면 건강 기록을 확인해요.",
            installGuideTip = "따로 버튼을 누르지 않아도 걸음 수가 자동으로 기록됩니다.",
            iconUrl = "",
            accentHex = 0xFF0D9488,
            isCustom = true
        )
    )

    private fun extractUpdatedAt(jsonString: String): String {
        return try {
            if (jsonString.trim().startsWith("{")) {
                JSONObject(jsonString).optString("updatedAt", "")
            } else {
                ""
            }
        } catch (_: Exception) {
            ""
        }
    }

    fun extractAllIds(jsonString: String): Set<String> {
        return try {
            val trimmed = jsonString.trim()
            val array = if (trimmed.startsWith("[")) {
                JSONArray(trimmed)
            } else {
                JSONObject(trimmed).optJSONArray("apps") ?: return emptySet()
            }
            buildSet {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim()
                    if (id.isNotEmpty()) add(id)
                }
            }
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun resolveIconUrl(rawIcon: String, baseIconUrl: String): String {
        if (rawIcon.isBlank()) return ""
        if (rawIcon.startsWith("http://") || rawIcon.startsWith("https://")) {
            return rawIcon
        }
        val normalizedBase = if (baseIconUrl.endsWith("/")) baseIconUrl else "$baseIconUrl/"
        val normalizedPath = rawIcon.removePrefix("/")
        return normalizedBase + normalizedPath
    }

    private fun parseColorHex(hex: String): Long {
        val clean = hex.trim().removePrefix("#")
        return try {
            when (clean.length) {
                6 -> ("FF$clean").toLong(16)
                8 -> clean.toLong(16)
                else -> 0xFF0E6655
            }
        } catch (_: Exception) {
            0xFF0E6655
        }
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean {
        return try {
            pm.getLaunchIntentForPackage(packageName) != null
        } catch (_: Exception) {
            false
        }
    }

    companion object {
        const val REMOTE_BASE_URL = "https://cronya.pe.kr/silver/"
        const val REMOTE_BASE_ICON_URL = "https://cronya.pe.kr/silver/icons/"
        const val REMOTE_APPS_JSON_URL = "https://cronya.pe.kr/silver/apps.json"
    }
}
