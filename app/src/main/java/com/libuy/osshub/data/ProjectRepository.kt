package com.libuy.osshub.data

import com.libuy.osshub.data.model.ProjectIndex
import com.libuy.osshub.data.remote.Http
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.IOException

class ProjectRepository(
    private val store: LocalStore,
    private val indexUrls: List<String>
) {
    val index: Flow<ProjectIndex> = store.indexFlow

    suspend fun refresh(): Result<ProjectIndex> = withContext(Dispatchers.IO) {
        var last: Throwable? = null
        for (url in indexUrls) {
            try {
                val text = Http.get(url)
                val idx = Http.json.decodeFromString<ProjectIndex>(text)
                store.saveIndex(text)
                return@withContext Result.success(idx)
            } catch (t: Throwable) {
                last = t
            }
        }
        Result.failure(last ?: IOException("没有可用的索引源"))
    }
}
