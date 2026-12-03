package com.libuy.osshub.ui.vm

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.libuy.osshub.OssApp
import com.libuy.osshub.data.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HostState(
    val host: RepoHost,
    val loading: Boolean = false,
    val releases: List<UnifiedRelease> = emptyList(),
    val page: Int = 0,
    val endReached: Boolean = false,
    val error: String? = null
)

data class DetailUiState(
    val entry: ProjectEntry? = null,
    val hosts: Map<RepoHost, HostState> = emptyMap()
) {
    val availableHosts: List<RepoHost>
        get() = listOf(RepoHost.GITHUB, RepoHost.GITEE).filter { hosts.containsKey(it) }
}

class DetailViewModel(app: Application) : AndroidViewModel(app) {
    private val container = (app as OssApp).container
    private val api = container.repoApi
    private val store = container.store

    private val entry = MutableStateFlow<ProjectEntry?>(null)
    private val hosts = MutableStateFlow<Map<RepoHost, HostState>>(emptyMap())

    val state: StateFlow<DetailUiState> = combine(entry, hosts) { e, h ->
        DetailUiState(e, h)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    fun start(e: ProjectEntry) {
        if (entry.value?.id == e.id) return
        entry.value = e
        val refs = e.toRefs()
        hosts.value = refs.associate { it.host to HostState(it.host, loading = true) }
        refs.forEach { loadPage(it, 1) }
    }

    fun loadMore(host: RepoHost) {
        val ref = entry.value?.toRefs()?.firstOrNull { it.host == host } ?: return
        val cur = hosts.value[host] ?: return
        if (cur.loading || cur.endReached) return
        loadPage(ref, cur.page + 1)
    }

    fun retry(host: RepoHost) {
        val ref = entry.value?.toRefs()?.firstOrNull { it.host == host } ?: return
        loadPage(ref, 1)
    }

    private fun loadPage(ref: RepoRef, page: Int) {
        viewModelScope.launch {
            val cur = hosts.value[ref.host] ?: HostState(ref.host)
            hosts.value = hosts.value + (ref.host to cur.copy(loading = true, error = null))
            runCatching { api.fetchReleases(ref, page, store.githubToken()) }
                .onSuccess { list ->
                    val base = hosts.value[ref.host] ?: HostState(ref.host)
                    hosts.value = hosts.value + (ref.host to base.copy(
                        loading = false,
                        releases = if (page == 1) list else base.releases + list,
                        page = page, endReached = list.isEmpty(), error = null
                    ))
                }
                .onFailure { t ->
                    val base = hosts.value[ref.host] ?: HostState(ref.host)
                    hosts.value = hosts.value + (ref.host to base.copy(
                        loading = false, error = t.message ?: "加载失败"
                    ))
                }
        }
    }
}
