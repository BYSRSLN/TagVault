package com.tagvault.ui.codes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tagvault.TagVaultApp
import com.tagvault.data.dao.ActressWithTags
import com.tagvault.data.dao.CodeWithActresses
import com.tagvault.data.entity.CodeEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class CodeFilter { ALL, UNHIT, HIT }

class CodeManageViewModel : ViewModel() {

    private val repository by lazy {
        try { TagVaultApp.instance.repository } catch (e: Exception) { null }
    }

    private val _filter = MutableStateFlow(CodeFilter.ALL)
    val filter: StateFlow<CodeFilter> = _filter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val allCodes: StateFlow<List<CodeWithActresses>> = repository?.allCodesWithActresses
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val allActresses: StateFlow<List<ActressWithTags>> = repository?.allActressesWithTags
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    val filteredCodes: StateFlow<List<CodeWithActresses>> = combine(allCodes, _filter, _searchQuery) { list, filter, query ->
        var result = when (filter) {
            CodeFilter.ALL -> list
            CodeFilter.UNHIT -> list.filter { it.code.hitCount == 0 }
            CodeFilter.HIT -> list.filter { it.code.hitCount > 0 }
        }
        if (query.isNotBlank()) {
            result = result.filter { it.code.code.contains(query, ignoreCase = true) || it.code.title.contains(query, ignoreCase = true) }
        }
        result
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setFilter(f: CodeFilter) { _filter.value = f }
    fun setSearchQuery(q: String) { _searchQuery.value = q }

    fun hitCode(codeId: Long) {
        viewModelScope.launch { repository?.hitCode(codeId) }
    }

    fun deleteCode(code: CodeEntity) {
        viewModelScope.launch { repository?.deleteCode(code) }
    }

    fun addCodeWithActresses(code: String, title: String, actressIds: List<Long>, callback: (Boolean) -> Unit) {
        viewModelScope.launch {
            val repo = repository
            if (repo != null) {
                repo.addCodeFull(code.trim().uppercase(), title.trim(), actressIds)
                callback(true)
            } else callback(false)
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CodeManageViewModel() as T
    }
}

data class CodeDetailState(
    val codeWithActresses: CodeWithActresses? = null,
    val loading: Boolean = true,
    val error: String? = null
)

class CodeDetailViewModel : ViewModel() {

    private val repository by lazy {
        try { TagVaultApp.instance.repository } catch (e: Exception) { null }
    }

    private val _state = MutableStateFlow(CodeDetailState())
    val state: StateFlow<CodeDetailState> = _state.asStateFlow()

    private var codeId: Long = 0

    fun loadCode(id: Long) {
        codeId = id
        viewModelScope.launch {
            try {
                val repo = repository
                if (repo == null) {
                    _state.value = CodeDetailState(loading = false, error = "应用初始化未完成")
                    return@launch
                }
                _state.value = _state.value.copy(loading = true, error = null)
                val cwa = repo.getCodeWithActresses(id)
                if (cwa == null) {
                    _state.value = CodeDetailState(loading = false, error = "未找到番号")
                } else {
                    _state.value = CodeDetailState(codeWithActresses = cwa, loading = false)
                }
            } catch (e: Exception) {
                _state.value = CodeDetailState(loading = false, error = "加载失败: ${e.message}")
            }
        }
    }

    fun hitCode() {
        viewModelScope.launch {
            repository?.hitCode(codeId)
            repository?.getCodeWithActresses(codeId)?.let {
                _state.value = _state.value.copy(codeWithActresses = it)
            }
        }
    }

    fun unlinkActress(actressId: Long) {
        viewModelScope.launch {
            repository?.unlinkCodeFromActress(actressId, codeId)
            repository?.getCodeWithActresses(codeId)?.let {
                _state.value = _state.value.copy(codeWithActresses = it)
            }
        }
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = CodeDetailViewModel() as T
    }
}
