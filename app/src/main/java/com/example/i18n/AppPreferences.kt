package com.example.i18n

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.qanaterDataStore by preferencesDataStore(name = "qanater_maintenance_prefs")

class AppPreferences(private val context: Context) {
    private val languageKey = stringPreferencesKey("app_language")
    private val activeWorkspaceIdKey = stringPreferencesKey("active_workspace_id")

    val languageFlow: Flow<AppLanguage> = context.qanaterDataStore.data.map { prefs ->
        AppLanguage.fromCode(prefs[languageKey])
    }

    val activeWorkspaceIdFlow: Flow<String?> = context.qanaterDataStore.data.map { prefs ->
        prefs[activeWorkspaceIdKey]
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.qanaterDataStore.edit { prefs ->
            prefs[languageKey] = language.code
        }
    }

    suspend fun setActiveWorkspaceId(workspaceId: String?) {
        context.qanaterDataStore.edit { prefs ->
            if (workspaceId.isNullOrBlank()) {
                prefs.remove(activeWorkspaceIdKey)
            } else {
                prefs[activeWorkspaceIdKey] = workspaceId
            }
        }
    }
}
