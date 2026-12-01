package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.preferences.UserPreferences
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig
import com.example.ui.theme.SuccessGreen

@Composable
fun PremiumScreen(
    preferences: UserPreferences,
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onSetPremium: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val themeConfig = LocalSeniorThemeConfig.current

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "프리미엄 구독",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "노인 필수 앱 프리미엄 구독 안내입니다. 월 5천 원으로 배너 광고와 전면 광고 없이 쾌적하게 이용하시고, 자녀 원격지원도 광고 대기 없이 즉시 연결할 수 있습니다. 돋보기, 큰 글씨, 가족 전화, 필수 앱 모음은 무료로도 모두 이용 가능합니다."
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Hero Pricing Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    shadowElevation = 4.dp,
                    border = if (themeConfig.isHighContrast) BorderStroke(2.5.dp, Color.Black) else null
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0E6655), Color(0xFF0B4F42))
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = HelpCtaGold,
                                shape = MaterialTheme.shapes.small
                            ) {
                                Text(
                                    text = if (preferences.isPremium) "현재 프리미엄 이용 중" else "자녀 효도 플랜 추천",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = HelpCtaDarkText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Text(
                                text = "월 5,000원",
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White
                            )
                            Text(
                                text = "부가세 포함 · 언제든 해지 가능",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "부모님 스마트폰에 자녀분이 설치하고 구독해 드리면, 어르신은 광고 없이 가장 편하게 쓰실 수 있습니다.",
                                style = MaterialTheme.typography.bodyLarge,
                                color = Color.White
                            )
                        }
                    }
                }

                // Benefits Card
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
                        Text("프리미엄 혜택", style = MaterialTheme.typography.titleLarge)
                        BenefitRow("광고 없는 쾌적한 화면 (배너·전면 광고 제거)")
                        BenefitRow("원격지원 요청 시 광고 대기 없이 즉시 연결")
                        BenefitRow("가족 원격지원 이력 및 화면 안내 우선 지원")
                        BenefitRow("큰 글씨·고대비 맞춤형 화면 설정 그대로 유지")
                    }
                }

                // Comparison Table
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("무료 vs 프리미엄 비교", style = MaterialTheme.typography.titleLarge)
                        ComparisonHeader()
                        HorizontalDivider()
                        ComparisonRow("돋보기 · 큰 글씨", "가능", "가능")
                        ComparisonRow("가족 전화 · 필수 앱", "가능", "가능")
                        ComparisonRow("배너 · 전면 광고", "있음", "없음")
                        ComparisonRow("원격지원 연결", "광고 후 연결", "즉시 연결")
                        ComparisonRow("긴급전화 119·112", "광고 없음", "광고 없음")
                    }
                }

                // Action Buttons (Play Billing policy compliant)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(themeConfig.cardBorderWidth, themeConfig.cardBorderColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "구독 결제는 구글 플레이(Google Play) 정기결제를 통해 안전하게 처리됩니다.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (!preferences.isPremium) {
                            Button(
                                onClick = { onSetPremium(true) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("activate_premium_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HelpCtaGold,
                                    contentColor = HelpCtaDarkText
                                ),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 16.dp)
                            ) {
                                Icon(Icons.Filled.Star, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("월 5,000원 프리미엄 체험 활성화", style = MaterialTheme.typography.titleMedium)
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onSetPremium(false) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("switch_free_tier_button"),
                                shape = MaterialTheme.shapes.medium,
                                contentPadding = PaddingValues(vertical = 14.dp)
                            ) {
                                Text("무료 버전 상태로 되돌리기", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BenefitRow(text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = SuccessGreen
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(text = text, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ComparisonHeader() {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "기능",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1.3f)
        )
        Text(
            text = "무료",
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = "프리미엄",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(0.9f)
        )
    }
}

@Composable
private fun ComparisonRow(feature: String, freeVal: String, premiumVal: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = feature,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            modifier = Modifier.weight(1.3f)
        )
        Text(
            text = freeVal,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.9f)
        )
        Text(
            text = premiumVal,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(0.9f)
        )
    }
}
