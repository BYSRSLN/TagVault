package com.tagvault.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tagvault.TagVaultApp
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.entity.CodeEntity
import com.tagvault.data.entity.TagEntity
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class DetailState(
    val actressWithTags: ActressWithTags? = null,
    val allTags: List<TagEntity> = emptyList(),
    val codes: List<CodeEntity> = emptyList(),
    val allCodes: List<CodeEntity> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val saveMessage: String? = null,
    val error: String? = null
)

class DetailViewModel : ViewModel() {

    private val repository by lazy {
        try { TagVaultApp.instance.repository } catch (e: Exception) { null }
    }

    private val _state = MutableStateFlow(DetailState())
    val state: StateFlow<DetailState> = _state.asStateFlow()

    private var actressId: Long = 0
    private var clearMessageJob: Job? = null

    private fun showMessage(msg: String) {
        clearMessageJob?.cancel()
        _state.value = _state.value.copy(saveMessage = msg)
        clearMessageJob = viewModelScope.launch {
            delay(3000)
            _state.value = _state.value.copy(saveMessage = null)
        }
    }

    fun loadActress(id: Long) {
        actressId = id
        viewModelScope.launch {
            try {
                val repo = repository
                if (repo == null) {
                    _state.value = DetailState(loading = false, error = "应用初始化未完成，请重启应用")
                    return@launch
                }
                _state.value = _state.value.copy(loading = true, error = null)
                val awt = repo.getActressWithTags(id)
                val tags = repo.allTags.first()
                val codes = repo.getCodesByActressId(id).first()
                val allCodes = repo.allCodes.first()
                if (awt == null) {
                    _state.value = DetailState(loading = false, error = "未找到ID为 $id 的老师信息")
                } else {
                    _state.value = DetailState(
                        actressWithTags = awt,
                        allTags = tags,
                        codes = codes,
                        allCodes = allCodes,
                        loading = false
                    )
                }
            } catch (e: Exception) {
                _state.value = DetailState(loading = false, error = "加载老师详情失败: ${e.message}")
            }
        }
    }

    fun toggleTag(tagId: Long) {
        val awt = _state.value.actressWithTags ?: return
        val isLinked = awt.tags.any { it.id == tagId }
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                if (isLinked) repo.unlinkTag(actressId, tagId)
                else repo.linkTag(actressId, tagId)
                reloadActress()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "操作标签失败: ${e.message}")
            }
        }
    }

    fun updateNote(note: String) {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                _state.value = _state.value.copy(saving = true, error = null)
                repo.updateActressNote(actressId, note)
                reloadActress()
                _state.value = _state.value.copy(saving = false)
                showMessage("备注已保存")
            } catch (e: Exception) {
                _state.value = _state.value.copy(saving = false, error = "保存备注失败: ${e.message}")
            }
        }
    }

    fun updateName(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                val awt = _state.value.actressWithTags ?: return@launch
                repo.updateActress(awt.actress.copy(name = name.trim()))
                reloadActress()
                showMessage("名称已更新")
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "更新名称失败: ${e.message}")
            }
        }
    }

    fun hitActress() {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.hitActress(actressId)
                reloadActress()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "操作失败: ${e.message}")
            }
        }
    }

    fun linkCode(codeId: Long) {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.linkCodeToActress(actressId, codeId)
                reloadActress()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "关联番号失败: ${e.message}")
            }
        }
    }

    fun unlinkCode(codeId: Long) {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.unlinkCodeFromActress(actressId, codeId)
                reloadActress()
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "解除番号失败: ${e.message}")
            }
        }
    }

    fun hitCode(codeId: Long) {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.hitCode(codeId)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "操作失败: ${e.message}")
            }
        }
    }

    fun updatePhoto(photoPath: String) {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.updateActressPhotoPath(actressId, photoPath)
                reloadActress()
                showMessage("照片已更新")
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "更新照片失败: ${e.message}")
            }
        }
    }

    fun removePhoto() {
        viewModelScope.launch {
            try {
                val repo = repository ?: return@launch
                repo.updateActressPhotoPath(actressId, "")
                reloadActress()
                showMessage("照片已移除")
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "移除照片失败: ${e.message}")
            }
        }
    }

    private suspend fun reloadActress() {
        val repo = repository ?: return
        try {
            val updated = repo.getActressWithTags(actressId)
            val codes = repo.getCodesByActressId(actressId).first()
            _state.value = _state.value.copy(
                actressWithTags = updated,
                codes = codes,
                error = null
            )
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = "刷新数据失败: ${e.message}")
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DetailViewModel() as T
    }
}
