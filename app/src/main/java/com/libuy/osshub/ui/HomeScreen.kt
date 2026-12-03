package com.libuy.osshub.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.libuy.osshub.data.model.ProjectEntry
import com.libuy.osshub.ui.vm.ProjectsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onOpen: (ProjectEntry) -> Unit,
    onAdd: () -> Unit,
    vm: ProjectsViewModel = viewModel()
) {
    val state by vm.state.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("开源项目库") },
                actions = {
                    IconButton(onClick = onAdd) {
                        Icon(Icons.Default.Add, contentDescription = "收录项目")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.refresh() },
                icon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                text = { Text(if (state.refreshing) "刷新中…" else "刷新") }
            )
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize()) {
            OutlinedTextField(
                value = state.query,
                onValueChange = vm::setQuery,
                label = { Text("搜索项目 / 标签") },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                singleLine = true
            )
            if (state.refreshing) LinearProgressIndicator(Modifier.fillMaxWidth())
            state.error?.let {
                Text("⚠ $it", color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(12.dp))
            }
            if (!state.refreshing && state.projects.isEmpty() && state.error == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("暂无项目，点击右上角 + 收录一个")
                }
            }
            LazyColumn(
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.projects, key = { it.id }) { p -> ProjectCard(p) { onOpen(p) } }
            }
        }
    }
}

@Composable
private fun ProjectCard(p: ProjectEntry, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(p.name, style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f))
                if (p.github != null) HostBadge("GH", MaterialTheme.colorScheme.primary)
                if (p.gitee != null) {
                    Spacer(Modifier.width(4.dp))
                    HostBadge("GE", MaterialTheme.colorScheme.tertiary)
                }
            }
            if (p.description.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(p.description, style = MaterialTheme.typography.bodySmall, maxLines = 2)
            }
            if (p.tags.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(p.tags.joinToString(" · ") { "#$it" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun HostBadge(text: String, color: Color) {
    Surface(color = color.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
        Text(text, color = color, style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}
