package com.example.service

import android.content.Context
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FlashlightHelper(context: Context) {
    private val appContext = context.applicationContext
    private val cameraManager = appContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    private val backFlashCameraId: String? by lazy {
        try {
            cameraManager?.cameraIdList?.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facing = chars.get(CameraCharacteristics.LENS_FACING)
                hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isAvailable(): Boolean = backFlashCameraId != null

    fun setTorch(enabled: Boolean): Boolean {
        val id = backFlashCameraId ?: return false
        return try {
            cameraManager?.setTorchMode(id, enabled)
            _isTorchOn.value = enabled
            true
        } catch (_: Exception) {
            false
        }
    }

    fun toggle(): Boolean? {
        val next = !_isTorchOn.value
        return if (setTorch(next)) next else null
    }

    companion object {
        private val _isTorchOn = MutableStateFlow(false)
        val isTorchOn: StateFlow<Boolean> = _isTorchOn.asStateFlow()
    }
}
