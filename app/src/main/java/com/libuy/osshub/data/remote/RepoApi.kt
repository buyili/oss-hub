package com.libuy.osshub.data.remote

import com.libuy.osshub.data.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.*

class RepoApi {
    private val ghBase = "https://api.github.com"
    private val geBase = "https://gitee.com/api/v5"

    private fun ghHeaders(token: String?): Map<String, String> = buildMap {
        put("Accept", "application/vnd.github+json")
        put("X-GitHub-Api-Version", "2022-11-28")
        if (!token.isNullOrBlank()) put("Authorization", "Bearer $token")
    }

    suspend fun fetchInfo(ref: RepoRef, token: String? = null): RepoMeta? =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = when (ref.host) {
                    RepoHost.GITHUB -> "$ghBase/repos/${ref.owner}/${ref.name}"
                    RepoHost.GITEE -> "$geBase/repos/${ref.owner}/${ref.name}"
                }
                val o = Json.parseToJsonElement(Http.get(url, ghHeaders(token))).jsonObject
                val stars = o.long("stargazers_count").takeIf { it > 0 } ?: o.long("stars_count")
                RepoMeta(
                    fullName = o.str("full_name").ifBlank { ref.fullName },
                    description = o.str("description"),
                    stars = stars,
                    avatar = o.obj("owner")?.str("avatar_url") ?: ""
                )
            }.getOrNull()
        }

    suspend fun fetchReleases(
        ref: RepoRef, page: Int, token: String? = null
    ): List<UnifiedRelease> = withContext(Dispatchers.IO) {
        when (ref.host) {
            RepoHost.GITHUB -> fetchGithubReleases(ref, page, token)
            RepoHost.GITEE -> fetchGiteeReleases(ref, page)
        }
    }

    private suspend fun fetchGithubReleases(
        ref: RepoRef, page: Int, token: String?
    ): List<UnifiedRelease> {
        val url = "$ghBase/repos/${ref.owner}/${ref.name}/releases?per_page=30&page=$page"
        val arr = Json.parseToJsonElement(Http.get(url, ghHeaders(token))).jsonArray
        return arr.mapNotNull { it as? JsonObject }
            .filter { !it.bool("draft") }
            .map { o ->
                UnifiedRelease(
                    host = RepoHost.GITHUB,
                    tagName = o.str("tag_name"),
                    title = o.str("name").ifBlank { o.str("tag_name") },
                    body = o.str("body"),
                    publishedAt = o.str("published_at").ifBlank { o.str("created_at") },
                    prerelease = o.bool("prerelease"),
                    pageUrl = o.str("html_url"),
                    assets = o.arr("assets")?.mapNotNull { it as? JsonObject }?.map { a ->
                        UnifiedAsset(a.str("name"), a.str("browser_download_url"), a.long("size"))
                    } ?: emptyList()
                )
            }
    }

    private suspend fun fetchGiteeReleases(ref: RepoRef, page: Int): List<UnifiedRelease> {
        val url = "$geBase/repos/${ref.owner}/${ref.name}/releases?page=$page&per_page=20&direction=desc"
        val arr = Json.parseToJsonElement(Http.get(url)).jsonArray
        return arr.mapNotNull { it as? JsonObject }.map { o ->
            UnifiedRelease(
                host = RepoHost.GITEE,
                tagName = o.str("tag_name"),
                title = o.str("name").ifBlank { o.str("tag_name") },
                body = o.str("body"),
                publishedAt = o.str("created_at"),
                prerelease = o.bool("prerelease"),
                pageUrl = "${ref.webUrl}/releases/tag/${o.str("tag_name")}",
                assets = o.arr("attach_files")?.mapNotNull { it as? JsonObject }?.map { a ->
                    UnifiedAsset(
                        a.str("name"),
                        a.str("browser_download_url").ifBlank { a.str("download_url") },
                        a.long("size")
                    )
                } ?: emptyList()
            )
        }
    }
}

data class RepoMeta(
    val fullName: String,
    val description: String,
    val stars: Long,
    val avatar: String
)
