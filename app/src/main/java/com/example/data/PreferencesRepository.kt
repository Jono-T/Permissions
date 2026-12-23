package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.PackageScope
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.permScopeDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "permscope_prefs"
)

data class UserPreferences(
    val defaultScope: PackageScope = PackageScope.LAUNCHABLE,
    val showOsLockedByDefault: Boolean = true,
    val includeAdbPrefix: Boolean = true,
    val includeRollbackComments: Boolean = true,
    val includeUserFlag: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
)

class PreferencesRepository(private val context: Context) {

    val preferences: Flow<UserPreferences> = context.permScopeDataStore.data.map { prefs ->
        val scopeName = prefs[KEY_DEFAULT_SCOPE] ?: PackageScope.LAUNCHABLE.name
        val scope = runCatching { PackageScope.valueOf(scopeName) }.getOrDefault(PackageScope.LAUNCHABLE)
        val themeName = prefs[KEY_THEME_MODE] ?: ThemeMode.SYSTEM.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }.getOrDefault(ThemeMode.SYSTEM)
        UserPreferences(
            defaultScope = scope,
            showOsLockedByDefault = prefs[KEY_SHOW_OS_LOCKED] ?: true,
            includeAdbPrefix = prefs[KEY_INCLUDE_ADB_PREFIX] ?: true,
            includeRollbackComments = prefs[KEY_INCLUDE_ROLLBACK] ?: true,
            includeUserFlag = prefs[KEY_INCLUDE_USER_FLAG] ?: false,
            themeMode = themeMode,
        )
    }

    suspend fun setDefaultScope(scope: PackageScope) {
        context.permScopeDataStore.edit { it[KEY_DEFAULT_SCOPE] = scope.name }
    }

    suspend fun setShowOsLockedByDefault(show: Boolean) {
        context.permScopeDataStore.edit { it[KEY_SHOW_OS_LOCKED] = show }
    }

    suspend fun setIncludeAdbPrefix(include: Boolean) {
        context.permScopeDataStore.edit { it[KEY_INCLUDE_ADB_PREFIX] = include }
    }

    suspend fun setIncludeRollbackComments(include: Boolean) {
        context.permScopeDataStore.edit { it[KEY_INCLUDE_ROLLBACK] = include }
    }

    suspend fun setIncludeUserFlag(include: Boolean) {
        context.permScopeDataStore.edit { it[KEY_INCLUDE_USER_FLAG] = include }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.permScopeDataStore.edit { it[KEY_THEME_MODE] = mode.name }
    }

    companion object {
        private val KEY_DEFAULT_SCOPE = stringPreferencesKey("default_scope")
        private val KEY_SHOW_OS_LOCKED = booleanPreferencesKey("show_os_locked")
        private val KEY_INCLUDE_ADB_PREFIX = booleanPreferencesKey("include_adb_prefix")
        private val KEY_INCLUDE_ROLLBACK = booleanPreferencesKey("include_rollback_comments")
        private val KEY_INCLUDE_USER_FLAG = booleanPreferencesKey("include_user_flag")
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
    }
}
