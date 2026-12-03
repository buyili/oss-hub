package com.libuy.osshub.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.libuy.osshub.OssApp
import com.libuy.osshub.data.model.RepoHost
import com.libuy.osshub.data.model.UnifiedAsset
import com.libuy.osshub.data.model.UnifiedRelease
import com.libuy.osshub.ui.vm.DetailViewModel
import com.libuy.osshub.ui.vm.HostState
import com.libuy.osshub.util.ApkInstaller
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(id: String, onBack: () -> Unit, vm: DetailViewModel = viewModel()) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val installer = remember { ApkInstaller(ctx) }
    val container = (ctx.applicationContext as OssApp).container

    LaunchedEffect(id) {
        container.projectRepo.index.collect { idx ->
            idx.projects.firstOrNull { it.id == id }?.let { vm.start(it) }
        }
    }

    val state by vm.state.collectAsStateWithLifecycle()
    val entry = state.entry
    var selectedHost by remember { mutableStateOf<RepoHost?>(null) }
    LaunchedEffect(state.availableHosts) {
        if (selectedHost == null || selectedHost !in state.availableHosts) {
            selectedHost = state.availableHosts.firstOrNull()
        }
    }
    var downloadingUrl by remember { mutableStateOf<String?>(null) }
    var progress by remember { mutableStateOf(0f) }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text(entry?.name ?: "加载中…") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                }
            }
        )
    }) { padding ->
        if (entry == null) {
            Box(Modifier.padding(padding).fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        Column(Modifier.padding(padding).fillMaxSize()) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                if (entry.description.isNotBlank())
                    Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.github?.let {
                        OutlinedButton(onClick = { openUrl(ctx, "https://github.com/$it") }) {
                            Text("GitHub 主页")
                        }
                    }
                    entry.gitee?.let {
                        OutlinedButton(onClick = { openUrl(ctx, "https://gitee.com/$it") }) {
                            Text("Gitee 主页")
                        }
                    }
                }
            }
            val tabs = state.availableHosts
            if (tabs.size > 1) {
                TabRow(selectedTabIndex = tabs.indexOf(selectedHost).coerceAtLeast(0)) {
                    tabs.forEach { h ->
                        Tab(selected = h == selectedHost,
                            onClick = { selectedHost = h },
                            text = { Text(h.label) })
                    }
                }
            }
            val hs = selectedHost?.let { state.hosts[it] }
            if (hs == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("该项目暂无可用仓库")
                }
                return@Column
            }
            ReleaseList(
                hs = hs, downloadingUrl = downloadingUrl, progress = progress,
                onLoadMore = { vm.loadMore(hs.host) },
                onRetry = { vm.retry(hs.host) },
                onOpenPage = { openUrl(ctx, it) },
                onDownload = { asset ->
                    scope.launch {
                        downloadingUrl = asset.url
                        progress = 0f
                        runCatching {
                            val file = installer.download(asset.url, asset.name) { progress = it }
                            installer.install(file)
                        }.onFailure {
                            Toast.makeText(ctx, "下载失败：${it.message}", Toast.LENGTH_LONG).show()
                        }
                        downloadingUrl = null
                    }
                }
            )
        }
    }
}

@Composable
private fun ReleaseList(
    hs: HostState, downloadingUrl: String?, progress: Float,
    onLoadMore: () -> Unit, onRetry: () -> Unit,
    onOpenPage: (String) -> Unit, onDownload: (UnifiedAsset) -> Unit
) {
    val expanded = remember { mutableStateMapOf<String, Boolean>() }
    LazyColumn(
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(hs.releases, key = { "${hs.host}-${it.tagName}" }) { r ->
            ReleaseCard(
                release = r, expanded = expanded[r.tagName] == true,
                downloadingUrl = downloadingUrl, progress = progress,
                onToggle = { expanded[r.tagName] = !(expanded[r.tagName] ?: false) },
                onOpenPage = { onOpenPage(r.pageUrl) },
                onDownload = onDownload
            )
        }
        if (hs.loading) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        if (hs.error != null) {
            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("加载失败：${hs.error}", color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = onRetry) { Text("重试") }
                }
            }
        }
        if (!hs.endReached && !hs.loading) {
            item {
                TextButton(onClick = onLoadMore, modifier = Modifier.fillMaxWidth()) {
                    Text("加载更多")
                }
            }
        }
        if (hs.releases.isEmpty() && !hs.loading && hs.error == null) {
            item { Text("${hs.host.label} 暂无 Release", modifier = Modifier.padding(16.dp)) }
        }
    }
}

@Composable
private fun ReleaseCard(
    release: UnifiedRelease, expanded: Boolean, downloadingUrl: String?, progress: Float,
    onToggle: () -> Unit, onOpenPage: () -> Unit, onDownload: (UnifiedAsset) -> Unit
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(Modifier.fillMaxWidth().clickable { onToggle() },
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(release.title, style = MaterialTheme.typography.titleSmall)
                    Text(release.tagName + " · " + release.publishedAt.take(10),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
                if (release.prerelease) SuggestionChip(onClick = {}, label = { Text("pre") })
            }
            if (expanded) {
                if (release.body.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(release.body.take(1500), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onOpenPage) { Text("在浏览器查看此 Release") }
                release.assets.forEach { asset ->
                    AssetRow(
                        asset = asset,
                        isDownloading = downloadingUrl == asset.url,
                        progress = if (downloadingUrl == asset.url) progress else 0f,
                        onDownload = { onDownload(asset) }
                    )
                }
                if (release.assets.isEmpty()) {
                    Text("该 Release 无附件，请前往网页下载",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline)
                }
            }
        }
    }
}

@Composable
private fun AssetRow(
    asset: UnifiedAsset, isDownloading: Boolean,
    progress: Float, onDownload: () -> Unit
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(asset.name, style = MaterialTheme.typography.bodySmall)
                Text("%.1f MB".format(asset.size / 1024.0 / 1024.0),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline)
            }
            if (asset.isApk) {
                Button(onClick = onDownload, enabled = !isDownloading) {
                    Text(if (isDownloading) "下载中" else "下载安装")
                }
            } else {
                OutlinedButton(onClick = onDownload, enabled = !isDownloading) {
                    Text(if (isDownloading) "下载中" else "下载")
                }
            }
        }
        if (isDownloading) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
    }
}

private fun openUrl(ctx: Context, url: String) {
    runCatching {
        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
