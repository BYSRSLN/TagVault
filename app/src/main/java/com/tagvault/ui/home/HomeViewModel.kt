package com.tagvault.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tagvault.TagVaultApp
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.dao.CodeWithActresses
import com.tagvault.data.entity.ActressEntity
import com.tagvault.data.entity.ProfileEntity
import com.tagvault.util.ActressIndex
import com.tagvault.util.GfriendsPhotoLoader
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

enum class HomeFilter { ALL, PENDING, FAVORITES }

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val repository by lazy {
        try { TagVaultApp.instance.repository } catch (e: Exception) { null }
    }

    // ========== 基础状态 ==========
    private val _filter = MutableStateFlow(HomeFilter.ALL)
    val filter: StateFlow<HomeFilter> = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // ========== 本地数据 ==========
    private val allWithTags: StateFlow<List<ActressWithTags>> = repository?.allActressesWithTags
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val actressesWithTags: StateFlow<List<ActressWithTags>> = combine(allWithTags, _filter, _searchQuery) { list, filter, query ->
        var result = when (filter) {
            HomeFilter.ALL -> list
            HomeFilter.PENDING -> list.filter { it.actress.hitCount == 0 }
            HomeFilter.FAVORITES -> list.filter { it.actress.rating >= 4 }
        }
        if (query.isNotBlank()) {
            result = result.filter { it.actress.name.contains(query, ignoreCase = true) }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Daily code
    private val _dailyCodeIndex = MutableStateFlow(0)
    private val allCodes: StateFlow<List<CodeWithActresses>> = repository?.allCodesWithActresses
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    // Daily code — combine with index so refresh works reactively
    @OptIn(ExperimentalCoroutinesApi::class)
    val dailyCode: StateFlow<CodeWithActresses?> = combine(allCodes, _dailyCodeIndex) { list, index ->
        if (list.isEmpty()) null
        else {
            val unhit = list.filter { it.code.hitCount == 0 }
            val pool = unhit.ifEmpty { list }
            pool.getOrNull(index % pool.size)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // ========== 推荐引擎（基于 gfriends GitHub） ==========
    private val _networkEnabled = MutableStateFlow(true)
    val networkEnabled: StateFlow<Boolean> = _networkEnabled.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    val allTags = repository?.allTags
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    private val _popularActresses = MutableStateFlow<List<ActressIndex.ActressInfo>>(emptyList())
    val popularActresses: StateFlow<List<ActressIndex.ActressInfo>> = _popularActresses.asStateFlow()

    private val _discoverActresses = MutableStateFlow<List<ActressIndex.ActressInfo>>(emptyList())
    val discoverActresses: StateFlow<List<ActressIndex.ActressInfo>> = _discoverActresses.asStateFlow()

    private val _indexLastUpdate = MutableStateFlow<String?>(null)
    val indexLastUpdate: StateFlow<String?> = _indexLastUpdate.asStateFlow()

    init {
        // 启动时加载推荐索引
        refreshRecommendations(forceRefresh = false)
    }

    fun refreshRecommendations(forceRefresh: Boolean = true) {
        if (!_networkEnabled.value && !forceRefresh) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                val context = getApplication<Application>()
                val snapshot = ActressIndex.getOrBuildIndex(context, forceRefresh)

                // 热门 Top 15
                _popularActresses.value = ActressIndex.getPopular(snapshot, 15)

                // 发现新人：gfriends 中有但本地没有的
                val knownNames = allWithTags.value.map { it.actress.name }.toSet()
                _discoverActresses.value = ActressIndex.getDiscoveries(snapshot, knownNames, 15)

                // ===== 预下载热门女优真人照片 =====
                val photoDir = File(context.filesDir, "seed_photos")
                if (!photoDir.exists()) photoDir.mkdirs()
                val toPreload = (_popularActresses.value.take(10) + _discoverActresses.value.take(5))
                    .distinctBy { it.name }
                for (info in toPreload) {
                    try {
                        GfriendsPhotoLoader.getPhoto(info.name, photoDir)
                    } catch (_: Exception) { }
                }

                // 更新时间
                val fmt = java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                _indexLastUpdate.value = fmt.format(java.util.Date(snapshot.timestamp))
            } catch (_: Exception) {
                // 静默失败，使用缓存数据
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun toggleNetworkEnabled(enabled: Boolean) {
        _networkEnabled.value = enabled
        if (enabled) refreshRecommendations(forceRefresh = true)
    }

    /** 从推荐列表快速添加女优（含头像下载） */
    fun addFromDiscovery(name: String) {
        viewModelScope.launch {
            val repo = repository ?: return@launch
            try {
                val actressId = repo.addActress(name.trim())
                // 下载头像
                val context = getApplication<Application>()
                val dir = File(context.filesDir, "seed_photos")
                if (!dir.exists()) dir.mkdirs()
                val path = GfriendsPhotoLoader.getPhoto(name, dir)
                if (path.isNotBlank()) {
                    repo.updateActressPhotoPath(actressId, path)
                }
                // 刷新发现列表
                refreshRecommendations(forceRefresh = false)
            } catch (_: Exception) { }
        }
    }

    // ========== 基础操作 ==========
    fun setFilter(f: HomeFilter) { _filter.value = f }
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun refreshDailyCode() {
        val pool = allCodes.value.ifEmpty { return }
        _dailyCodeIndex.value = (_dailyCodeIndex.value + 1) % pool.size
    }

    fun hitActress(actressId: Long) {
        viewModelScope.launch {
            repository?.hitActress(actressId)
            repository?.checkAndUnlockAchievements()
        }
    }

    fun hitCode(codeId: Long) {
        viewModelScope.launch { repository?.hitCode(codeId) }
    }

    fun deleteActress(actress: ActressEntity) {
        viewModelScope.launch { repository?.deleteActress(actress) }
    }

    fun unlinkTag(actressId: Long, tagId: Long) {
        viewModelScope.launch { repository?.unlinkTag(actressId, tagId) }
    }

    fun updateRating(actressId: Long, rating: Int) {
        viewModelScope.launch { repository?.updateActressRating(actressId, rating) }
    }

    fun quickAdd(name: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            val repo = repository
            if (repo != null) { repo.addActress(name.trim()); callback(true) }
            else callback(false)
        }
    }

    fun batchAdd(names: List<String>) {
        viewModelScope.launch { repository?.addActressesBatch(names) }
    }

    suspend fun switchProfile(profileId: Long) { repository?.switchProfile(profileId) }

    fun getCodeCount(actressId: Long): Flow<Int> {
        return repository?.let { repo ->
            flow { emit(repo.getCodeCountByActressId(actressId)) }
        } ?: flow { emit(0) }
    }

    // Profiles
    val allProfiles: StateFlow<List<ProfileEntity>> = repository?.allProfiles
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeProfile: StateFlow<ProfileEntity?> = repository?.let { repo ->
        repo.activeProfileId.flatMapLatest { profileId ->
            repo.allProfiles.map { profiles -> profiles.find { it.id == profileId } }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)
    } ?: MutableStateFlow(null)

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T = HomeViewModel(app) as T
    }
}
