package com.libuy.osshub.ui.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.libuy.osshub.OssApp
import com.libuy.osshub.data.model.ProjectEntry
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val projects: List<ProjectEntry> = emptyList(),
    val refreshing: Boolean = false,
    val error: String? = null,
    val updatedAt: String = "",
    val query: String = ""
)

class ProjectsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = (app as OssApp).container.projectRepo
    private val refreshing = MutableStateFlow(false)
    private val error = MutableStateFlow<String?>(null)
    private val query = MutableStateFlow("")

    val state: StateFlow<HomeUiState> = combine(repo.index, refreshing, error, query) {
        idx, busy, err, q ->
        val filtered = idx.projects.filter { p ->
            q.isBlank() || p.name.contains(q, true) ||
                p.description.contains(q, true) ||
                p.tags.any { it.contains(q, true) }
        }
        HomeUiState(filtered, busy, err, idx.updatedAt, q)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    init { refresh() }

    fun setQuery(q: String) { query.value = q }

    fun refresh() {
        if (refreshing.value) return
        viewModelScope.launch {
            refreshing.value = true
            error.value = null
            repo.refresh().onFailure { error.value = it.message ?: "刷新失败" }
            refreshing.value = false
        }
    }
}
