package com.yazhamit.izmirharita.utils

import android.content.Context
import android.hardware.camera2.CameraManager
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object FlashLightUtil {
    fun flashLightEffect(context: Context, coroutineScope: CoroutineScope) {
        try {
            val hasFlash = context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_FLASH)
            if (!hasFlash) return

            // Güvenli şekilde CameraManager'ı al.
            val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            if (cameraManager == null) return

            var rearCameraId: String? = null

            for (id in cameraManager.cameraIdList) {
                val characteristics = cameraManager.getCameraCharacteristics(id)
                val flashAvailable = characteristics.get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE)
                val lensFacing = characteristics.get(android.hardware.camera2.CameraCharacteristics.LENS_FACING)

                if (flashAvailable == true && lensFacing == android.hardware.camera2.CameraCharacteristics.LENS_FACING_BACK) {
                    rearCameraId = id
                    break
                }
            }

            if (rearCameraId != null) {
                coroutineScope.launch {
                    try {
                        for (i in 1..3) {
                            cameraManager.setTorchMode(rearCameraId, true)
                            delay(150)
                            cameraManager.setTorchMode(rearCameraId, false)
                            delay(150)
                        }
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("Flashlight", "Flaş açılamadı", e)
        }
    }
}
