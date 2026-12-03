package com.libuy.osshub

import android.app.Application
import android.content.Context
import com.libuy.osshub.data.LocalStore
import com.libuy.osshub.data.ProjectRepository
import com.libuy.osshub.data.remote.RepoApi

class OssApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(context: Context) {
    val store = LocalStore(context)
    val projectRepo = ProjectRepository(
        store,
        BuildConfig.INDEX_URLS.split(",").map { it.trim() }.filter { it.isNotEmpty() }
    )
    val repoApi = RepoApi()
}
