package com.libuy.osshub.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.libuy.osshub.BuildConfig
import com.libuy.osshub.OssApp
import com.libuy.osshub.data.model.ProjectEntry
import com.libuy.osshub.data.model.RepoHost
import com.libuy.osshub.data.model.RepoRef
import com.libuy.osshub.data.remote.Http
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val api = (ctx.applicationContext as OssApp).container.repoApi

    var input by remember { mutableStateOf("") }
    var ref by remember { mutableStateOf<RepoRef?>(null) }
    var mirror by remember { mutableStateOf<RepoRef?>(null) }
    var mirrorChecked by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("工具") }
    var tags by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    fun probe() {
        val r = RepoRef.parse(input) ?: run {
            Toast.makeText(ctx, "地址无法识别", Toast.LENGTH_SHORT).show()
            return
        }
        ref = r
        mirror = null
        mirrorChecked = false
        name = r.name
        busy = true
        scope.launch {
            api.fetchInfo(r)?.let { if (desc.isBlank()) desc = it.description }
            val otherHost = if (r.host == RepoHost.GITHUB) RepoHost.GITEE else RepoHost.GITHUB
            val otherRef = RepoRef(otherHost, r.owner, r.name)
            mirror = if (api.fetchInfo(otherRef) != null) otherRef else null
            mirrorChecked = true
            busy = false
        }
    }

    fun submit() {
        val r = ref ?: return
        val github = when {
            r.host == RepoHost.GITHUB -> r.fullName
            mirror?.host == RepoHost.GITHUB -> mirror?.fullName
            else -> null
        }
        val gitee = when {
            r.host == RepoHost.GITEE -> r.fullName
            mirror?.host == RepoHost.GITEE -> mirror?.fullName
            else -> null
        }
        val entry = ProjectEntry(
            id = (gitee ?: github ?: r.fullName).replace("/", "-").lowercase(),
            name = name.ifBlank { r.name },
            description = desc,
            category = category,
            github = github,
            gitee = gitee,
            tags = tags.split(",", "，", " ").map { it.trim() }.filter { it.isNotBlank() }
        )
        val fence = "\u0060\u0060\u0060"
        val jsonBlock = fence + "json\n" + Http.json.encodeToString(entry) + "\n" + fence

        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("project", jsonBlock))
        val bodyText = "### 收录项目\n\n" + jsonBlock + "\n\n> 提交后由 Actions 自动校验并合并。"
        val url = "https://github.com/${BuildConfig.REPO_OWNER}/${BuildConfig.REPO_NAME}/issues/new" +
                "?title=" + Uri.encode("[收录] ${entry.name}") +
                "&body=" + Uri.encode(bodyText) +
                "&labels=project-submission"
        runCatching {
            ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        Toast.makeText(ctx, "JSON 已复制，请在 Issue 中提交", Toast.LENGTH_LONG).show()
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("收录项目") },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                }
            }
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).padding(16.dp).fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = input, onValueChange = { input = it },
                label = { Text("GitHub / Gitee 仓库地址") },
                placeholder = { Text("https://github.com/owner/repo") },
                modifier = Modifier.fillMaxWidth(), singleLine = true
            )
            Button(onClick = ::probe, enabled = !busy && input.isNotBlank(),
                modifier = Modifier.fillMaxWidth()) {
                Text(if (busy) "解析中…" else "解析仓库")
            }
            ref?.let { r ->
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp)) {
                        Text("已识别：${r.host.label}  ${r.fullName}",
                            style = MaterialTheme.typography.titleSmall)
                        if (mirrorChecked) {
                            Text(
                                mirror?.let { "检测到另一端的同名仓库：${it.host.label} ${it.fullName}" }
                                    ?: "另一端未检测到同名仓库",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }
            OutlinedTextField(value = name, onValueChange = { name = it },
                label = { Text("显示名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = desc, onValueChange = { desc = it },
                label = { Text("简介") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
            OutlinedTextField(value = category, onValueChange = { category = it },
                label = { Text("分类") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            OutlinedTextField(value = tags, onValueChange = { tags = it },
                label = { Text("标签（逗号分隔）") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
            Button(onClick = ::submit, enabled = ref != null,
                modifier = Modifier.fillMaxWidth()) {
                Text("提交收录（生成 Issue）")
            }
        }
    }
}
