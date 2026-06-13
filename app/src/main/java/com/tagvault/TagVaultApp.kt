package com.tagvault

import android.app.Application
import com.tagvault.data.db.AppDatabase
import com.tagvault.data.repository.ActressRepository
import com.tagvault.util.GfriendsPhotoLoader
import com.tagvault.util.PhotoAssetLoader
import com.tagvault.util.SeedDataLoader
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class TagVaultApp : Application() {

    lateinit var database: AppDatabase
        private set

    lateinit var repository: ActressRepository
        private set

    override fun onCreate() {
        super.onCreate()
        setInstance(this)
        try {
            database = AppDatabase.getInstance(this)
            repository = ActressRepository(
                database.actressDao(),
                database.tagDao(),
                database.codeDao(),
                database.profileDao(),
                database.achievementDao()
            )
            // 后台并行：初始化数据库 + 预加载照片索引
            CoroutineScope(Dispatchers.IO).launch {
                // 1. 复制内置照片（首次安装）
                PhotoAssetLoader.copyBundledPhotos(this@TagVaultApp)
                // 2. 并行：初始化 DB + 预加载照片索引
                val profileJob = launch { database.profileDao().initializeDefault() }
                val indexJob = launch { GfriendsPhotoLoader.preloadIndex(this@TagVaultApp) }
                profileJob.join()
                indexJob.join()
                // 3. 导入种子数据（使用内置照片 + CDN 补充）
                SeedDataLoader.loadIfNeeded(this@TagVaultApp, repository)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    companion object {
        @Volatile
        private var _instance: TagVaultApp? = null

        val instance: TagVaultApp
            get() = _instance ?: throw IllegalStateException("TagVaultApp not initialized")

        @Synchronized
        fun setInstance(app: TagVaultApp) {
            if (_instance == null) _instance = app
        }
    }
}
