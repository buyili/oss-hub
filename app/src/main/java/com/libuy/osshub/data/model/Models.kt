package com.libuy.osshub.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ProjectIndex(
    val version: Int = 1,
    val updatedAt: String = "",
    val projects: List<ProjectEntry> = emptyList()
)

@Serializable
data class ProjectEntry(
    val id: String,
    val name: String,
    val description: String = "",
    val category: String = "其他",
    val icon: String? = null,
    val github: String? = null,
    val gitee: String? = null,
    val tags: List<String> = emptyList(),
    val homepage: String? = null
)

enum class RepoHost(val label: String) { GITHUB("GitHub"), GITEE("Gitee") }

data class RepoRef(val host: RepoHost, val owner: String, val name: String) {
    val fullName: String get() = "$owner/$name"
    val webUrl: String get() = when (host) {
        RepoHost.GITHUB -> "https://github.com/$fullName"
        RepoHost.GITEE -> "https://gitee.com/$fullName"
    }
    companion object {
        fun parse(raw: String, defaultHost: RepoHost = RepoHost.GITHUB): RepoRef? {
            var s = raw.trim().removeSuffix("/")
            if (s.isBlank()) return null
            val host = when {
                s.contains("github.com", true) -> RepoHost.GITHUB
                s.contains("gitee.com", true) -> RepoHost.GITEE
                else -> defaultHost
            }
            s = s.removePrefix("git@").replace(":", "/")
            if (s.contains("://")) s = s.substringAfter("://")
            var parts = s.split("/").filter { it.isNotBlank() }
            if (parts.size > 2 && parts[0].contains('.')) parts = parts.drop(1)
            if (parts.size < 2) return null
            val owner = parts[0]
            val repo = parts[1].removeSuffix(".git")
            val safe = Regex("^[A-Za-z0-9_.\\-]+$")
            if (!owner.matches(safe) || !repo.matches(safe)) return null
            return RepoRef(host, owner, repo)
        }
    }
}

fun ProjectEntry.toRefs(): List<RepoRef> = buildList {
    github?.takeIf { it.isNotBlank() }
        ?.let { RepoRef.parse(it, RepoHost.GITHUB) }?.let { add(it) }
    gitee?.takeIf { it.isNotBlank() }
        ?.let { RepoRef.parse(it, RepoHost.GITEE) }?.let { add(it) }
}

data class UnifiedAsset(
    val name: String,
    val url: String,
    val size: Long
) {
    val isApk: Boolean get() = name.endsWith(".apk", ignoreCase = true)
}

data class UnifiedRelease(
    val host: RepoHost,
    val tagName: String,
    val title: String,
    val body: String,
    val publishedAt: String,
    val prerelease: Boolean,
    val pageUrl: String,
    val assets: List<UnifiedAsset>
)
