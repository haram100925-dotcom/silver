package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.LocalPolice
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.FamilyContactEntity
import com.example.ui.components.EmergencyCallConfirmDialog
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.EmergencyCrimson
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.PoliceNavy
import com.example.util.IntentHelpers

@Composable
fun EmergencyScreen(
    contacts: List<FamilyContactEntity>,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val themeConfig = LocalSeniorThemeConfig.current

    var pendingEmergencyTarget by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCallNumber by remember { mutableStateOf<String?>(null) }

    val primaryFamily = remember(contacts) {
        contacts.firstOrNull { it.isPrimaryHelp } ?: contacts.firstOrNull()
    }

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        pendingCallNumber?.let { number ->
            IntentHelpers.dialOrCall(context, number, preferDirectCall = granted)
        }
        pendingCallNumber = null
    }

    fun sendSosSmsWithLocation() {
        val loc = IntentHelpers.getBestLastKnownLocation(context)
        val locationPart = if (loc != null) {
            "\n현재 위치 지도: https://maps.google.com/?q=${loc.latitude},${loc.longitude}"
        } else {
            "\n(위치 정보를 확인 중입니다. 곧바로 전화 부탁드립니다.)"
        }
        val body = "[긴급 도움 요청] 지금 도움이 필요합니다. 확인 후 연락 부탁드립니다.$locationPart"
        val recipient = primaryFamily?.phoneNumber.orEmpty()
        if (recipient.isNotBlank()) {
            IntentHelpers.openSmsComposer(context, recipient, body)
        } else {
            IntentHelpers.shareText(context, body, "긴급 위치 문자 보내기")
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        sendSosSmsWithLocation()
    }

    fun initiateCall(number: String) {
        val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPerm) {
            IntentHelpers.dialOrCall(context, number, preferDirectCall = true)
        } else {
            pendingCallNumber = number
            callPermissionLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    val phishingGuideText = remember {
        "보이스피싱 예방 수칙! 첫째, 검찰·경찰·금융감독원은 절대 돈이나 비밀번호를 요구하지 않습니다. " +
            "둘째, 자녀가 휴대폰이 고장 났다며 새 번호로 상품권이나 이체를 부탁하면 반드시 원래 번호로 먼저 전화해 확인하세요. " +
            "셋째, 출처가 불분명한 인터넷 주소는 절대 누르지 마세요. 의심되면 즉시 112나 1332로 신고하세요."
    }

    // IMPORTANT: Zero ads on Emergency screen per product safety & Play guidelines
    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "긴급전화 · 안전",
                onBack = onBack,
                onReadAloud = { onReadAloud(phishingGuideText) },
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 119 Button
                Button(
                    onClick = { pendingEmergencyTarget = "119 구급·소방" to "119" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("emergency_119_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EmergencyCrimson,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(vertical = 22.dp, horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Emergency,
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("119 구급 · 소방 신고", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "몸이 많이 아프거나 불이 났을 때 누르세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // 112 Button
                Button(
                    onClick = { pendingEmergencyTarget = "112 경찰" to "112" },
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("emergency_112_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PoliceNavy,
                        contentColor = Color.White
                    ),
                    shape = MaterialTheme.shapes.large,
                    contentPadding = PaddingValues(vertical = 20.dp, horizontal = 20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalPolice,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("112 경찰 · 범죄 신고", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "위급한 상황이나 사기 전화가 왔을 때 누르세요.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }

                // Emergency SMS + Location Share
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "가족에게 내 위치와 긴급 문자 보내기",
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Text(
                            text = if (primaryFamily != null) {
                                "지정된 보호자(${primaryFamily.name} · ${primaryFamily.phoneNumber})에게 현재 위치와 도움 요청 문자를 준비합니다."
                            } else {
                                "보내실 분을 선택해 현재 위치가 담긴 긴급 문자를 보냅니다."
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = {
                                val hasCoarse = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasCoarse) {
                                    sendSosSmsWithLocation()
                                } else {
                                    locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("emergency_sos_sms_button"),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("긴급 위치 문자 보내기", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // Voice Phishing Shield & Guide
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor),
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_phishing_shield),
                            contentDescription = "보이스피싱 예방 안전 방패",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(MaterialTheme.shapes.medium),
                            contentScale = ContentScale.Crop
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Security,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "보이스피싱 예방 안내",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }

                            OutlinedButton(
                                onClick = { onReadAloud(phishingGuideText) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("phishing_tts_button")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("소리로 듣기")
                            }
                        }

                        PhishingRuleItem("1. 검찰·경찰·금감원은 절대 현금 이체나 비밀번호를 요구하지 않습니다.")
                        PhishingRuleItem("2. 자녀가 새 번호로 돈이나 상품권을 요구하면 원래 번호로 먼저 통화해 확인하세요.")
                        PhishingRuleItem("3. 문자에 들어 있는 모르는 인터넷 주소(링크)는 절대 누르지 마세요.")
                        PhishingRuleItem("4. 의심스러운 전화를 받으면 즉시 끊고 경찰(112)이나 금융감독원(1332)에 문의하세요.")

                        Button(
                            onClick = { pendingEmergencyTarget = "금융감독원 보이스피싱 신고" to "1332" },
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("emergency_1332_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            ),
                            shape = MaterialTheme.shapes.medium,
                            contentPadding = PaddingValues(vertical = 14.dp)
                        ) {
                            Icon(Icons.Filled.Warning, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("보이스피싱 신고 · 상담 (1332)", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }

    pendingEmergencyTarget?.let { (label, number) ->
        EmergencyCallConfirmDialog(
            targetName = label,
            phoneNumber = number,
            onConfirm = {
                pendingEmergencyTarget = null
                initiateCall(number)
            },
            onDismiss = { pendingEmergencyTarget = null }
        )
    }
}

@Composable
private fun PhishingRuleItem(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.small
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        )
    }
}
