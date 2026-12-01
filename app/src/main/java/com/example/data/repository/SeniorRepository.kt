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
    val isInstalled: Boolean = false,
    val isDetectedOnDevice: Boolean = false
)

data class RemoteAppsFetchResult(
    val rawJson: String,
    val updatedAt: String,
    val apps: List<EssentialAppInfo>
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
                RemoteAppsFetchResult(rawJson = body, updatedAt = updatedAt, apps = parsed)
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
                val packageName = obj.optString("packageName").trim()
                if (name.isEmpty() || packageName.isEmpty()) continue

                val rawIcon = obj.optString("iconUrl").trim()
                val resolvedIconUrl = resolveIconUrl(rawIcon, baseIconUrl)
                val accentColorStr = obj.optString("accentColor", "#0E6655")
                val accentHex = parseColorHex(accentColorStr)

                list.add(
                    EssentialAppInfo(
                        id = obj.optString("id", packageName).ifBlank { packageName },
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
                        accentHex = accentHex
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
            val detected = isPackageInstalled(pm, app.packageName)
            val markedLocally = localInstalledPackages.contains(app.packageName)
            app.copy(
                isInstalled = detected || markedLocally,
                isDetectedOnDevice = detected
            )
        }
    }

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
