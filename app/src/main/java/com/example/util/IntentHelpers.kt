package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.provider.ContactsContract
import android.widget.Toast
import androidx.core.content.ContextCompat

object IntentHelpers {

    fun dialOrCall(context: Context, phoneNumber: String, preferDirectCall: Boolean = true) {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' || it == '*' || it == '#' }
        if (sanitized.isEmpty()) {
            Toast.makeText(context, "전화번호가 올바르지 않습니다.", Toast.LENGTH_SHORT).show()
            return
        }
        val hasCallPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val action = if (preferDirectCall && hasCallPermission) {
            Intent.ACTION_CALL
        } else {
            Intent.ACTION_DIAL
        }
        val intent = Intent(action, Uri.parse("tel:$sanitized")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "전화 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openSmsComposer(context: Context, phoneNumber: String, message: String) {
        val sanitized = phoneNumber.filter { it.isDigit() || it == '+' }
        val uri = Uri.parse("smsto:$sanitized")
        val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            shareText(context, message, "문자 보내기")
        }
    }

    fun shareText(context: Context, text: String, chooserTitle: String = "공유하기") {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(chooser)
        } catch (_: Exception) {
            Toast.makeText(context, "공유할 수 있는 앱이 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchOrInstallApp(context: Context, packageName: String) {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
        if (launchIntent != null) {
            launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(launchIntent)
                return
            } catch (_: Exception) {
                // Fall through to Play Store
            }
        }
        openPlayStore(context, packageName)
    }

    fun openWebUrl(context: Context, url: String) {
        val trimmed = url.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            Toast.makeText(context, "열 수 없는 주소입니다.", Toast.LENGTH_SHORT).show()
            return
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "인터넷 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openPlayStore(context: Context, packageName: String) {
        if (packageName.startsWith("search:")) {
            val query = Uri.encode(packageName.removePrefix("search:").trim())
            val marketSearch = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=$query&c=apps")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(marketSearch)
                return
            } catch (_: Exception) {
                val webSearch = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/search?q=$query&c=apps")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                try {
                    context.startActivity(webSearch)
                } catch (_: Exception) {
                    Toast.makeText(context, "스토어를 열 수 없습니다.", Toast.LENGTH_SHORT).show()
                }
                return
            }
        }

        val marketIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("market://details?id=$packageName")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(marketIntent)
        } catch (_: Exception) {
            val webIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(webIntent)
            } catch (_: Exception) {
                Toast.makeText(context, "스토어를 열 수 없습니다.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    data class DeviceLaunchableApp(
        val name: String,
        val packageName: String
    )

    fun loadLaunchableDeviceApps(
        context: Context,
        excludePackages: Set<String> = emptySet()
    ): List<DeviceLaunchableApp> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return try {
            val resolveList = pm.queryIntentActivities(mainIntent, 0)
            val seen = HashSet<String>()
            resolveList.mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName || excludePackages.contains(pkg) || !seen.add(pkg)) {
                    return@mapNotNull null
                }
                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifBlank { pkg }
                DeviceLaunchableApp(name = label, packageName = pkg)
            }.sortedBy { it.name.lowercase() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private const val GEMINI_LIVE_URL = "https://gemini.google.com/app?target=live"
    private const val GEMINI_APP_PACKAGE = "com.google.android.apps.bard"
    private const val GOOGLE_APP_PACKAGE = "com.google.android.googlequicksearchbox"

    /**
     * "이야기하기" 버튼: 제미나이 라이브(실시간 음성 대화)를 바로 연다.
     * 제미나이 앱이 있으면 앱으로, 없으면 브라우저로 열린다.
     */
    fun openGeminiLive(context: Context): Boolean {
        val pm = context.packageManager
        val liveUri = Uri.parse(GEMINI_LIVE_URL)
        val geminiLaunchIntent = pm.getLaunchIntentForPackage(GEMINI_APP_PACKAGE)

        val candidates = buildList<Intent> {
            // 1) 제미나이 앱이 설치돼 있으면 라이브 주소를 앱으로 바로 보낸다.
            if (geminiLaunchIntent != null) {
                add(Intent(Intent.ACTION_VIEW, liveUri).setPackage(GEMINI_APP_PACKAGE))
            }
            // 2) 구글 앱도 같은 라이브 주소를 받아 Gemini Live를 연다.
            add(Intent(Intent.ACTION_VIEW, liveUri).setPackage(GOOGLE_APP_PACKAGE))
            // 3) 기본 처리 앱: 제미나이 앱(앱 링크) 또는 브라우저.
            add(Intent(Intent.ACTION_VIEW, liveUri))
            // 4) 앱이 주소를 받지 못하는 버전이면 제미나이 앱 첫 화면으로 연다.
            if (geminiLaunchIntent != null) {
                add(geminiLaunchIntent)
            }
            // 5) 마지막으로 브라우저에서 제미나이 주소를 연다.
            add(Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com/")))
        }

        for (candidate in candidates) {
            val prepared = Intent(candidate).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (prepared.resolveActivity(pm) != null) {
                try {
                    context.startActivity(prepared)
                    TalkSessionManager.onTalkLaunched(context)
                    return true
                } catch (_: Exception) {
                    // Try next fallback candidate
                }
            }
        }

        Toast.makeText(context, "제미나이 또는 인터넷 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
        return false
    }

    @SuppressLint("MissingPermission")
    fun getBestLastKnownLocation(context: Context): Location? {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasCoarse) return null

        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = lm.getProviders(true)
        var bestLocation: Location? = null
        for (provider in providers) {
            val loc = try {
                lm.getLastKnownLocation(provider)
            } catch (_: SecurityException) {
                null
            } ?: continue
            if (bestLocation == null || loc.accuracy < bestLocation.accuracy) {
                bestLocation = loc
            }
        }
        return bestLocation
    }

    fun readPickedPhoneContact(context: Context, contactUri: Uri): Pair<String, String>? {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        return try {
            context.contentResolver.query(contactUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                    val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val number = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (number.isNotBlank()) name to number else null
                } else {
                    null
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun openSystemDisplaySettings(context: Context) {
        val intents = listOf(
            Intent("android.settings.DISPLAY_SETTINGS"),
            Intent("android.settings.SETTINGS")
        )
        for (intent in intents) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Try next
            }
        }
        Toast.makeText(context, "휴대폰 설정 화면을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
    }
}
