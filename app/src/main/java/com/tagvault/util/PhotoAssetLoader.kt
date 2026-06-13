package com.tagvault.util

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 将 APK 内置的女优照片复制到应用存储。
 * 仅首次安装时执行，之后跳过。
 */
object PhotoAssetLoader {

    private const val ASSET_DIR = "seed_photos"
    private const val PREFS_NAME = "tagvault_assets"
    private const val KEY_COPIED = "assets_copied_v1"

    /**
     * 将 assets/seed_photos/ 中的照片复制到 filesDir/seed_photos/
     * 仅首次执行。返回复制的文件数。
     */
    suspend fun copyBundledPhotos(context: Context): Int = withContext(Dispatchers.IO) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_COPIED, false)) return@withContext 0

        val targetDir = File(context.filesDir, ASSET_DIR)
        if (!targetDir.exists()) targetDir.mkdirs()

        var count = 0
        try {
            val assets = context.assets.list(ASSET_DIR) ?: emptyArray()
            for (filename in assets) {
                val dest = File(targetDir, filename)
                if (dest.exists() && dest.length() > 1000) {
                    count++
                    continue
                }
                try {
                    context.assets.open("$ASSET_DIR/$filename").use { input ->
                        dest.outputStream().use { output ->
                            input.copyTo(output)
                        }
                    }
                    if (dest.length() > 1000) count++
                } catch (_: Exception) {
                    // skip corrupted files
                }
            }
        } catch (_: Exception) { }

        prefs.edit().putBoolean(KEY_COPIED, true).apply()
        count
    }

    /** 检查内置照片是否已复制完成 */
    fun isReady(context: Context): Boolean {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_COPIED, false)
    }
}
