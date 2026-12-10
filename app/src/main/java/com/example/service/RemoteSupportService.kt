package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

data class RemoteSupportSessionState(
    val isSharing: Boolean = false,
    val connectionCode: String = "",
    val viewerUrl: String = "",
    val elapsedSeconds: Int = 0,
    val framesSentCount: Int = 0,
    val serverConnected: Boolean = false,
    val remoteControlActive: Boolean = false,
    val commandsExecutedCount: Int = 0,
    val lastStatusText: String = "연결 준비 중"
)

class RemoteSupportService : Service() {

    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null
    private var captureThread: HandlerThread? = null
    private var captureHandler: Handler? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var timerJob: Job? = null
    private var commandPollJob: Job? = null
    private var activeCode: String = ""

    private val isUploading = AtomicBoolean(false)
    private var lastCaptureAttemptMs: Long = 0L

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.SECONDS)
        .writeTimeout(5, TimeUnit.SECONDS)
        .readTimeout(5, TimeUnit.SECONDS)
        .build()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopSharingAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                val rawCode = intent.getStringExtra(EXTRA_CODE) ?: "000000"
                val code = rawCode.filter { it.isDigit() }.take(6).padStart(6, '0')
                activeCode = code

                val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
                @Suppress("DEPRECATION")
                val data: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA, Intent::class.java)
                } else {
                    intent.getParcelableExtra(EXTRA_RESULT_DATA)
                }

                createNotificationChannel()
                val notification = buildNotification(code)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                _sessionState.value = RemoteSupportSessionState(
                    isSharing = true,
                    connectionCode = code,
                    viewerUrl = buildViewerUrl(code),
                    elapsedSeconds = 0,
                    framesSentCount = 0,
                    serverConnected = false,
                    remoteControlActive = RemoteControlAccessibilityService.isConnected(),
                    commandsExecutedCount = 0,
                    lastStatusText = "화면 캡처 시작 중..."
                )

                if (resultCode == Activity.RESULT_OK && data != null) {
                    val projectionManager =
                        getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
                    mediaProjection = projectionManager.getMediaProjection(resultCode, data)
                    mediaProjection?.registerCallback(object : MediaProjection.Callback() {
                        override fun onStop() {
                            stopSharingAndSelf()
                        }
                    }, null)
                    setupVirtualDisplay(code)
                }

                startElapsedTimer(code)
                startCommandPolling(code)
            }
        }
        return START_NOT_STICKY
    }

    private fun setupVirtualDisplay(code: String) {
        val metrics = resources.displayMetrics
        val captureWidth = (metrics.widthPixels / 2).coerceIn(360, 720)
        val aspectRatio = metrics.heightPixels.toFloat() / metrics.widthPixels.coerceAtLeast(1).toFloat()
        val captureHeight = (captureWidth * aspectRatio).toInt().coerceIn(540, 1280)
        val density = metrics.densityDpi

        captureThread?.quitSafely()
        captureThread = HandlerThread("RemoteScreenCapture").apply { start() }
        captureHandler = Handler(captureThread!!.looper)

        imageReader = ImageReader.newInstance(captureWidth, captureHeight, PixelFormat.RGBA_8888, 2)
        imageReader?.setOnImageAvailableListener({ reader ->
            processAvailableFrame(reader, code, captureWidth, captureHeight)
        }, captureHandler)

        virtualDisplay = mediaProjection?.createVirtualDisplay(
            "SeniorRemoteSupportDisplay",
            captureWidth,
            captureHeight,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            imageReader?.surface,
            null,
            captureHandler
        )
    }

    private fun processAvailableFrame(
        reader: ImageReader,
        code: String,
        targetWidth: Int,
        targetHeight: Int
    ) {
        var image: Image? = null
        try {
            image = reader.acquireLatestImage() ?: return
            val now = System.currentTimeMillis()
            if (now - lastCaptureAttemptMs < FRAME_INTERVAL_MS || isUploading.get()) {
                return
            }

            val planes = image.planes
            if (planes.isEmpty()) return
            val buffer = planes[0].buffer
            val pixelStride = planes[0].pixelStride
            val rowStride = planes[0].rowStride
            val rowPadding = rowStride - pixelStride * targetWidth

            val rawBitmapWidth = targetWidth + rowPadding / pixelStride
            val rawBitmap = Bitmap.createBitmap(rawBitmapWidth, targetHeight, Bitmap.Config.ARGB_8888)
            rawBitmap.copyPixelsFromBuffer(buffer)

            val croppedBitmap = if (rawBitmapWidth != targetWidth) {
                Bitmap.createBitmap(rawBitmap, 0, 0, targetWidth, targetHeight).also {
                    rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val scaledWidth = 540.coerceAtMost(croppedBitmap.width)
            val scaledHeight = (croppedBitmap.height * (scaledWidth.toFloat() / croppedBitmap.width.toFloat())).toInt()
                .coerceAtLeast(1)

            val uploadBitmap = if (croppedBitmap.width > scaledWidth) {
                Bitmap.createScaledBitmap(croppedBitmap, scaledWidth, scaledHeight, true).also {
                    croppedBitmap.recycle()
                }
            } else {
                croppedBitmap
            }

            val baos = ByteArrayOutputStream()
            uploadBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, baos)
            uploadBitmap.recycle()

            val jpegBytes = baos.toByteArray()
            lastCaptureAttemptMs = now

            if (isUploading.compareAndSet(false, true)) {
                serviceScope.launch(Dispatchers.IO) {
                    try {
                        uploadFrameToServer(code, jpegBytes)
                    } finally {
                        isUploading.set(false)
                    }
                }
            }
        } catch (_: Exception) {
            // Ignore transient frame acquire errors
        } finally {
            image?.close()
        }
    }

    private fun uploadFrameToServer(code: String, jpegBytes: ByteArray) {
        val ctrlFlag = if (RemoteControlAccessibilityService.isConnected()) 1 else 0
        val url = "$REMOTE_API_URL?action=upload&code=$code&ctrl=$ctrlFlag"
        val body = jpegBytes.toRequestBody("image/jpeg".toMediaType())
        val request = Request.Builder()
            .url(url)
            .post(body)
            .build()

        try {
            httpClient.newCall(request).execute().use { response ->
                val current = _sessionState.value
                if (!current.isSharing) return
                if (response.isSuccessful) {
                    _sessionState.value = current.copy(
                        framesSentCount = current.framesSentCount + 1,
                        serverConnected = true,
                        remoteControlActive = ctrlFlag == 1,
                        lastStatusText = if (ctrlFlag == 1) {
                            "웹 뷰어 화면 공유 + 원격 터치 제어 연결됨"
                        } else {
                            "웹 뷰어로 실시간 화면 전송 중 (보기 전용)"
                        }
                    )
                } else {
                    _sessionState.value = current.copy(
                        serverConnected = false,
                        lastStatusText = "서버 응답 대기 중 (코드 ${response.code})"
                    )
                }
            }
        } catch (_: Exception) {
            val current = _sessionState.value
            if (current.isSharing) {
                _sessionState.value = current.copy(
                    serverConnected = false,
                    lastStatusText = "서버 연결 대기 중 (cronya.pe.kr/silver/remote_api.php 확인)"
                )
            }
        }
    }

    private fun notifyServerStop(code: String) {
        if (code.length != 6) return
        val url = "$REMOTE_API_URL?action=stop&code=$code"
        val request = Request.Builder()
            .url(url)
            .post(ByteArray(0).toRequestBody("text/plain".toMediaType()))
            .build()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                httpClient.newCall(request).execute().close()
            } catch (_: Exception) {
                // Best-effort cleanup notification
            }
        }
    }

    private fun startElapsedTimer(code: String) {
        timerJob?.cancel()
        timerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val current = _sessionState.value
                if (!current.isSharing) break
                _sessionState.value = current.copy(
                    connectionCode = code,
                    viewerUrl = buildViewerUrl(code),
                    elapsedSeconds = current.elapsedSeconds + 1,
                    remoteControlActive = RemoteControlAccessibilityService.isConnected()
                )
            }
        }
    }

    private fun startCommandPolling(code: String) {
        commandPollJob?.cancel()
        commandPollJob = serviceScope.launch(Dispatchers.IO) {
            while (isActive && _sessionState.value.isSharing) {
                if (RemoteControlAccessibilityService.isConnected()) {
                    val url = "$REMOTE_API_URL?action=poll_commands&code=$code"
                    val request = Request.Builder().url(url).get().build()
                    runCatching {
                        httpClient.newCall(request).execute().use { response ->
                            if (response.isSuccessful) {
                                val raw = response.body?.string().orEmpty()
                                val root = JSONObject(raw)
                                val arr = root.optJSONArray("commands")
                                if (arr != null && arr.length() > 0) {
                                    var executed = 0
                                    for (i in 0 until arr.length()) {
                                        val cmd = arr.optJSONObject(i) ?: continue
                                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                                            if (RemoteControlAccessibilityService.executeRemoteCommand(cmd)) {
                                                executed++
                                            }
                                        }
                                    }
                                    if (executed > 0) {
                                        val cur = _sessionState.value
                                        _sessionState.value = cur.copy(
                                            commandsExecutedCount = cur.commandsExecutedCount + executed
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                delay(400L)
            }
        }
    }

    private fun stopSharingAndSelf() {
        val codeToStop = activeCode
        timerJob?.cancel()
        commandPollJob?.cancel()
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        imageReader = null
        captureThread?.quitSafely()
        captureThread = null
        captureHandler = null
        mediaProjection?.stop()
        mediaProjection = null

        notifyServerStop(codeToStop)
        activeCode = ""

        _sessionState.value = RemoteSupportSessionState()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        val codeToStop = activeCode
        timerJob?.cancel()
        commandPollJob?.cancel()
        virtualDisplay?.release()
        imageReader?.setOnImageAvailableListener(null, null)
        imageReader?.close()
        captureThread?.quitSafely()
        mediaProjection?.stop()
        if (codeToStop.isNotEmpty()) {
            notifyServerStop(codeToStop)
        }
        _sessionState.value = RemoteSupportSessionState()
        super.onDestroy()
    }

    private fun createNotificationChannel() {
        createNotificationChannel(this)
    }

    private fun buildNotification(code: String): Notification {
        return buildRemoteSupportNotification(this, code)
    }

    companion object {
        const val ACTION_START = "com.example.action.START_REMOTE_SUPPORT"
        const val ACTION_STOP = "com.example.action.STOP_REMOTE_SUPPORT"
        const val EXTRA_CODE = "extra_code"
        const val EXTRA_RESULT_CODE = "extra_result_code"
        const val EXTRA_RESULT_DATA = "extra_result_data"
        const val REMOTE_VIEWER_BASE_URL = "https://cronya.pe.kr/silver/view.html"
        const val REMOTE_API_URL = "https://cronya.pe.kr/silver/remote_api.php"
        internal const val CHANNEL_ID = "remote_support_channel"
        private const val NOTIFICATION_ID = 4102
        private const val FRAME_INTERVAL_MS = 650L
        private const val JPEG_QUALITY = 55

        private val _sessionState = MutableStateFlow(RemoteSupportSessionState())
        val sessionState: StateFlow<RemoteSupportSessionState> = _sessionState.asStateFlow()

        fun buildViewerUrl(code: String): String {
            val clean = code.filter { it.isDigit() }.take(6)
            return "$REMOTE_VIEWER_BASE_URL?code=$clean"
        }

        internal fun createNotificationChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.remote_support_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = context.getString(R.string.remote_support_channel_desc)
                    lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(channel)
            }
        }

        internal fun buildRemoteSupportNotification(context: Context, code: String): Notification {
            val openAppIntent = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val stopIntent = PendingIntent.getService(
                context,
                1,
                Intent(context, RemoteSupportService::class.java).apply {
                    action = ACTION_STOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_remote_support)
                .setContentTitle(context.getString(R.string.remote_support_notif_title))
                .setContentText("연결 코드: $code · ${context.getString(R.string.remote_support_notif_text)}")
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(openAppIntent)
                .addAction(
                    R.drawable.ic_stat_remote_support,
                    context.getString(R.string.remote_support_stop),
                    stopIntent
                )
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        }

        fun startService(context: Context, code: String, resultCode: Int, data: Intent) {
            val intent = Intent(context, RemoteSupportService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_CODE, code)
                putExtra(EXTRA_RESULT_CODE, resultCode)
                putExtra(EXTRA_RESULT_DATA, data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, RemoteSupportService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}
