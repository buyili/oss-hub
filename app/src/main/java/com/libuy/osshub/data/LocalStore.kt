package com.libuy.osshub.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.libuy.osshub.data.model.ProjectIndex
import com.libuy.osshub.data.remote.Http
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore("osshub")

class LocalStore(private val context: Context) {
    private val KEY_INDEX = stringPreferencesKey("index_json")
    private val KEY_TOKEN = stringPreferencesKey("github_token")

    val indexFlow: Flow<ProjectIndex> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_INDEX]
        if (raw.isNullOrBlank()) ProjectIndex()
        else runCatching { Http.json.decodeFromString<ProjectIndex>(raw) }
            .getOrElse { ProjectIndex() }
    }

    suspend fun saveIndex(rawJson: String) {
        context.dataStore.edit { it[KEY_INDEX] = rawJson }
    }

    suspend fun saveGithubToken(token: String) {
        context.dataStore.edit { it[KEY_TOKEN] = token }
    }

    suspend fun githubToken(): String? =
        context.dataStore.data.map { it[KEY_TOKEN] }.first()
}
