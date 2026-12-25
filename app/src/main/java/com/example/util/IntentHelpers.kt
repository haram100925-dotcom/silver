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

    fun openBuiltInGoogleAi(context: Context): Boolean {
        val pm = context.packageManager
        val candidates = buildList<Intent> {
            pm.getLaunchIntentForPackage("com.google.android.apps.bard")?.let { add(it) }
            add(Intent(Intent.ACTION_ASSIST))
            add(Intent(Intent.ACTION_VOICE_COMMAND))
            pm.getLaunchIntentForPackage("com.google.android.googlequicksearchbox")?.let { add(it) }
            add(Intent(Intent.ACTION_VIEW, Uri.parse("https://gemini.google.com/")))
        }

        for (candidate in candidates) {
            val prepared = Intent(candidate).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (prepared.resolveActivity(pm) != null) {
                try {
                    context.startActivity(prepared)
                    return true
                } catch (_: Exception) {
                    // Try next fallback candidate
                }
            }
        }

        Toast.makeText(context, "구글 AI 또는 인터넷 앱을 열 수 없습니다.", Toast.LENGTH_SHORT).show()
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
