package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.components.SeniorTopBar
import com.example.ui.theme.HelpCtaDarkText
import com.example.ui.theme.HelpCtaGold
import com.example.ui.theme.LocalSeniorThemeConfig

@Composable
fun MagnifierScreen(
    isSpeaking: Boolean,
    onReadAloud: (String) -> Unit,
    onSyncTorchOff: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val themeConfig = LocalSeniorThemeConfig.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var previewViewRef by remember { mutableStateOf<PreviewView?>(null) }
    var zoomLinear by remember { mutableFloatStateOf(0.25f) }
    var isTorchOn by remember { mutableStateOf(false) }
    var frozenBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var useHighContrastFilter by remember { mutableStateOf(false) }
    var cameraError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        onSyncTorchOff()
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(zoomLinear, camera) {
        camera?.cameraControl?.setLinearZoom(zoomLinear.coerceIn(0f, 1f))
    }

    LaunchedEffect(isTorchOn, camera) {
        camera?.cameraControl?.enableTorch(isTorchOn)
    }

    DisposableEffect(Unit) {
        onDispose {
            camera?.cameraControl?.enableTorch(false)
        }
    }

    val invertMatrix = remember {
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            SeniorTopBar(
                title = "돋보기",
                onBack = onBack,
                onReadAloud = {
                    onReadAloud(
                        "카메라 돋보기 화면입니다. 약봉투나 작은 글씨에 카메라를 대고 아래 확대 막대나 배율 버튼을 눌러 글씨를 크게 보세요. 화면 정지 버튼을 누르면 글씨가 흔들리지 않게 멈춰서 볼 수 있습니다."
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
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Camera Preview or Frozen Snapshot Workspace
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = MaterialTheme.shapes.large,
                    color = Color.Black,
                    border = BorderStroke(themeConfig.cardBorderWidth.coerceAtLeast(1.5.dp), themeConfig.cardBorderColor)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        when {
                            !hasCameraPermission -> {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CameraAlt,
                                        contentDescription = "카메라 권한 필요",
                                        tint = Color.White,
                                        modifier = Modifier.size(56.dp)
                                    )
                                    Text(
                                        text = "약봉투나 작은 글씨를 크게 보려면\n카메라 권한을 허용해 주세요.",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("magnifier_grant_camera_button")
                                    ) {
                                        Text("카메라 켜기", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                            frozenBitmap != null -> {
                                Image(
                                    bitmap = frozenBitmap!!.asImageBitmap(),
                                    contentDescription = "정지된 확대 화면",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop,
                                    colorFilter = if (useHighContrastFilter) {
                                        ColorFilter.colorMatrix(invertMatrix)
                                    } else null
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .padding(12.dp),
                                    color = HelpCtaGold,
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(
                                        text = "화면 정지됨 · 흔들림 없이 편하게 보세요",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = HelpCtaDarkText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                            cameraError != null -> {
                                Text(
                                    text = cameraError ?: "카메라를 시작할 수 없습니다.",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                            else -> {
                                AndroidView(
                                    factory = { ctx ->
                                        PreviewView(ctx).apply {
                                            scaleType = PreviewView.ScaleType.FILL_CENTER
                                            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
                                            previewViewRef = this
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                    update = { previewView ->
                                        previewViewRef = previewView
                                        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
                                        cameraProviderFuture.addListener({
                                            try {
                                                val provider = cameraProviderFuture.get()
                                                val preview = Preview.Builder().build().also {
                                                    it.surfaceProvider = previewView.surfaceProvider
                                                }
                                                provider.unbindAll()
                                                camera = provider.bindToLifecycle(
                                                    lifecycleOwner,
                                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                                    preview
                                                )
                                                camera?.cameraControl?.setLinearZoom(zoomLinear)
                                                camera?.cameraControl?.enableTorch(isTorchOn)
                                            } catch (e: Exception) {
                                                cameraError = "이 기기에서 후면 카메라를 열 수 없습니다."
                                            }
                                        }, ContextCompat.getMainExecutor(context))
                                    }
                                )

                                // Center Focus button overlay
                                FilledTonalButton(
                                    onClick = {
                                        val view = previewViewRef ?: return@FilledTonalButton
                                        val factory = view.meteringPointFactory
                                        val point = factory.createPoint(view.width / 2f, view.height / 2f)
                                        val action = FocusMeteringAction.Builder(point).build()
                                        camera?.cameraControl?.startFocusAndMetering(action)
                                    },
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(12.dp)
                                        .minimumInteractiveComponentSize()
                                        .testTag("magnifier_focus_button")
                                ) {
                                    Icon(Icons.Filled.CenterFocusStrong, contentDescription = "초점 맞추기")
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("초점 맞추기", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                }

                // Controls Panel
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
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val zoomPercent = (100 + (zoomLinear * 500).toInt())
                        Text(
                            text = "확대 배율: ${String.format("%.1f", zoomPercent / 100f)}배",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Slider(
                            value = zoomLinear,
                            onValueChange = { zoomLinear = it },
                            enabled = frozenBitmap == null && hasCameraPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("magnifier_zoom_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                "1배" to 0f,
                                "2배" to 0.35f,
                                "4배" to 0.7f,
                                "최대" to 1.0f
                            ).forEach { (label, targetZoom) ->
                                val isSelected = kotlin.math.abs(zoomLinear - targetZoom) < 0.12f
                                FilledTonalButton(
                                    onClick = { zoomLinear = targetZoom },
                                    enabled = frozenBitmap == null && hasCameraPermission,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("magnifier_preset_$label"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant,
                                        contentColor = if (isSelected) Color.White
                                        else MaterialTheme.colorScheme.onSurface
                                    ),
                                    shape = MaterialTheme.shapes.small
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            // Flashlight / Torch toggle
                            Button(
                                onClick = { isTorchOn = !isTorchOn },
                                enabled = hasCameraPermission && frozenBitmap == null,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("magnifier_torch_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isTorchOn) HelpCtaGold else MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = if (isTorchOn) HelpCtaDarkText else MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = if (isTorchOn) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                    contentDescription = "조명 켜기 또는 끄기"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTorchOn) "조명 끄기" else "조명 켜기",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }

                            // Freeze / Unfreeze button
                            Button(
                                onClick = {
                                    if (frozenBitmap != null) {
                                        frozenBitmap = null
                                        useHighContrastFilter = false
                                    } else {
                                        val bmp = previewViewRef?.bitmap
                                        if (bmp != null) {
                                            frozenBitmap = bmp
                                        }
                                    }
                                },
                                enabled = hasCameraPermission,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("magnifier_freeze_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = Color.White
                                ),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(
                                    imageVector = if (frozenBitmap != null) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                                    contentDescription = if (frozenBitmap != null) "다시 움직이게 보기" else "화면 멈추기"
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (frozenBitmap != null) "다시 보기" else "화면 정지",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        if (frozenBitmap != null) {
                            FilledTonalButton(
                                onClick = { useHighContrastFilter = !useHighContrastFilter },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("magnifier_invert_button"),
                                shape = MaterialTheme.shapes.small
                            ) {
                                Icon(Icons.Filled.Contrast, contentDescription = "글씨 흑백 반전")
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (useHighContrastFilter) "원래 색으로 보기" else "글씨 선명하게 반전",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
