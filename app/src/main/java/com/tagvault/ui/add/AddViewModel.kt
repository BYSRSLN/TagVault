package com.tagvault.ui.add

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.tagvault.TagVaultApp
import com.tagvault.data.entity.TagEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AddViewModel : ViewModel() {

    private val repository by lazy {
        try { TagVaultApp.instance.repository } catch (e: Exception) { null }
    }

    val allTags: StateFlow<List<TagEntity>> = repository?.allTags
        ?.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
        ?: MutableStateFlow(emptyList())

    private val _selectedTagIds = MutableStateFlow<Set<Long>>(emptySet())
    val selectedTagIds: StateFlow<Set<Long>> = _selectedTagIds

    private val _saving = MutableStateFlow(false)
    val saving: StateFlow<Boolean> = _saving

    fun toggleTag(tagId: Long) {
        _selectedTagIds.update { ids -> if (tagId in ids) ids - tagId else ids + tagId }
    }

    suspend fun addActress(name: String, tagIds: List<Long>, note: String = "", photoUri: android.net.Uri? = null): Boolean {
        val repo = repository ?: return false
        _saving.value = true
        try {
            val actressId = repo.addActress(name)
            tagIds.forEach { tagId -> repo.linkTag(actressId, tagId) }
            if (note.isNotBlank()) {
                repo.updateActressNote(actressId, note.trim())
            }
            if (photoUri != null) {
                try {
                    val context = TagVaultApp.instance.applicationContext
                    val dir = java.io.File(context.filesDir, "seed_photos")
                    if (!dir.exists()) dir.mkdirs()
                    val safeName = name.trim().replace(Regex("[/\\\\?%*:|\"<>]"), "_")
                    val destFile = java.io.File(dir, "${safeName}_custom.jpg")
                    context.contentResolver.openInputStream(photoUri)?.use { input ->
                        destFile.outputStream().use { output -> input.copyTo(output) }
                    }
                    if (destFile.exists() && destFile.length() > 0) {
                        repo.updateActressPhotoPath(actressId, destFile.absolutePath)
                    }
                } catch (_: Exception) {}
            }
            _selectedTagIds.value = emptySet()
            return true
        } catch (e: Exception) {
            return false
        } finally {
            _saving.value = false
        }
    }

    suspend fun addTagSuspend(name: String): Long {
        val repo = repository ?: return -1
        return repo.addTag(name)
    }

    class Factory : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AddViewModel() as T
    }
}
