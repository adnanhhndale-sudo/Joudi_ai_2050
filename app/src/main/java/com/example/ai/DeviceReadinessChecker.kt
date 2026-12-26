package com.example.ai

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.StatFs
import com.example.data.DeviceReadinessInfo
import com.example.data.LocalModelRef
import java.io.File

class DeviceReadinessChecker(private val context: Context) {
    fun inspect(localModelRef: LocalModelRef?): DeviceReadinessInfo {
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memoryInfo = ActivityManager.MemoryInfo()
        activityManager.getMemoryInfo(memoryInfo)

        val totalRamGb = memoryInfo.totalMem.toDouble() / BYTES_PER_GB
        val availableRamGb = memoryInfo.availMem.toDouble() / BYTES_PER_GB

        val statFs = StatFs(context.filesDir.absolutePath)
        val freeStorageGb = (statFs.availableBlocksLong * statFs.blockSizeLong).toDouble() / BYTES_PER_GB

        val modelsDir = File(context.filesDir, "models")
        val bundledCount = if (modelsDir.exists() && modelsDir.isDirectory) {
            modelsDir.listFiles { file ->
                file.isFile && (file.extension.equals("task", true) || file.extension.equals("gguf", true))
            }?.size ?: 0
        } else {
            0
        }

        val primaryAbi = Build.SUPPORTED_ABIS.firstOrNull().orEmpty().ifBlank { "unknown" }
        val isRecommended = totalRamGb >= 5.5 && freeStorageGb >= 3.0 && primaryAbi.contains("64")

        return DeviceReadinessInfo(
            totalRamGb = totalRamGb,
            availableRamGb = availableRamGb,
            freeStorageGb = freeStorageGb,
            primaryAbi = primaryAbi,
            androidSdk = Build.VERSION.SDK_INT,
            isRecommendedForLocalLlm = isRecommended,
            bundledModelsCount = bundledCount,
            localModelRef = localModelRef
        )
    }

    companion object {
        private const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
    }
}
