package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PermScopeApp
import com.example.data.ScriptBuilder
import com.example.data.UserPreferences
import com.example.model.AppDetailData
import com.example.model.AppListFilter
import com.example.model.AppOpMode
import com.example.model.AppPermissionItem
import com.example.model.DetailTab
import com.example.model.InstalledApp
import com.example.model.PackageScope
import com.example.model.PermissionFilter
import com.example.model.ScriptCommand
import com.example.model.ShizukuState
import com.example.model.ThemeMode
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AppsUiState(
    val isLoading: Boolean = true,
    val scope: PackageScope = PackageScope.LAUNCHABLE,
    val filter: AppListFilter = AppListFilter.ALL,
    val searchQuery: String = "",
    val allApps: List<InstalledApp> = emptyList(),
) {
    val filteredApps: List<InstalledApp>
        get() {
            val query = searchQuery.trim().lowercase()
            return allApps.filter { app ->
                val matchesFilter = when (filter) {
                    AppListFilter.ALL -> true
                    AppListFilter.USER -> !app.isSystemApp
                    AppListFilter.SYSTEM -> app.isSystemApp
                    AppListFilter.MODIFIED -> app.modifiedCount > 0
                }
                val matchesQuery = query.isEmpty() ||
                    app.label.lowercase().contains(query) ||
                    app.packageName.lowercase().contains(query)
                matchesFilter && matchesQuery
            }
        }
}

data class DetailUiState(
    val selectedPackage: String? = null,
    val isLoading: Boolean = false,
    val detail: AppDetailData? = null,
    val activeTab: DetailTab = DetailTab.PERMISSIONS,
    val searchQuery: String = "",
    val permissionFilter: PermissionFilter = PermissionFilter.ALL,
    val busyKeys: Set<String> = emptySet(),
    val error: String? = null,
)

class PermScopeViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as PermScopeApp
    private val shizukuManager = app.shizukuManager
    private val packageRepository = app.packageRepository
    private val prefsRepository = app.preferencesRepository
    private val scriptStorage = app.scriptStorageRepository

    val shizukuState: StateFlow<ShizukuState> = shizukuManager.state
    val currentUserId: String get() = shizukuManager.getCurrentUserId()

    private val _prefs = MutableStateFlow(UserPreferences())
    val prefs: StateFlow<UserPreferences> = _prefs.asStateFlow()

    private val _appsState = MutableStateFlow(AppsUiState())
    val appsState: StateFlow<AppsUiState> = _appsState.asStateFlow()

    private val _detailState = MutableStateFlow(DetailUiState())
    val detailState: StateFlow<DetailUiState> = _detailState.asStateFlow()

    private val _scriptCommands = MutableStateFlow<List<ScriptCommand>>(emptyList())
    val scriptCommands: StateFlow<List<ScriptCommand>> = _scriptCommands.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val modifiedCounts = mutableMapOf<String, Int>()
    private var loadAppsJob: Job? = null
    private var loadDetailJob: Job? = null

    init {
        viewModelScope.launch {
            val savedScripts = scriptStorage.loadCommands()
            if (savedScripts.isNotEmpty() && _scriptCommands.value.isEmpty()) {
                _scriptCommands.value = savedScripts
            }
        }

        viewModelScope.launch {
            val initialPrefs = prefsRepository.preferences.first()
            _prefs.value = initialPrefs
            _appsState.update { it.copy(scope = initialPrefs.defaultScope) }
            startLoadApps(initialPrefs.defaultScope)

            // Keep prefs reactive
            prefsRepository.preferences.collect { updated ->
                _prefs.value = updated
            }
        }

        // Reload AppOps automatically if Shizuku finishes connecting while viewing an app
        viewModelScope.launch {
            shizukuState.collect { state ->
                if (state is ShizukuState.Connected) {
                    val pkg = _detailState.value.selectedPackage
                    if (pkg != null && _detailState.value.detail?.appOpsLoaded != true) {
                        refreshDetail()
                    }
                }
            }
        }
    }

    fun refreshShizuku() = shizukuManager.refreshStatus()

    fun requestShizukuPermission() = shizukuManager.requestPermission()

    fun reconnectShizuku() {
        shizukuManager.unbindShellService()
        shizukuManager.refreshStatus()
    }

    fun setScope(scope: PackageScope) {
        if (_appsState.value.scope == scope) return
        _appsState.update { it.copy(scope = scope) }
        viewModelScope.launch {
            prefsRepository.setDefaultScope(scope)
        }
        startLoadApps(scope)
    }

    fun setAppFilter(filter: AppListFilter) {
        _appsState.update { it.copy(filter = filter) }
    }

    fun setAppSearch(query: String) {
        _appsState.update { it.copy(searchQuery = query) }
    }

    fun refreshApps() {
        startLoadApps(_appsState.value.scope)
    }

    private fun startLoadApps(scope: PackageScope) {
        loadAppsJob?.cancel()
        loadAppsJob = viewModelScope.launch {
            _appsState.update { it.copy(isLoading = true) }
            val loaded = runCatching {
                packageRepository.loadApps(scope, modifiedCounts.toMap())
            }.getOrElse {
                if (scope == _appsState.value.scope) {
                    _messages.tryEmit("Failed to query installed apps.")
                }
                emptyList()
            }
            if (_appsState.value.scope != scope) return@launch
            _appsState.update { it.copy(isLoading = false, allApps = loaded) }
        }
    }

    fun selectApp(packageName: String) {
        val currentPkg = _detailState.value.selectedPackage
        if (currentPkg == packageName && _detailState.value.detail != null) {
            return
        }
        loadDetailJob?.cancel()
        val initialFilter = if (_prefs.value.showOsLockedByDefault) {
            PermissionFilter.ALL
        } else {
            PermissionFilter.CONTROLLABLE
        }
        _detailState.value = DetailUiState(
            selectedPackage = packageName,
            isLoading = true,
            activeTab = DetailTab.PERMISSIONS,
            permissionFilter = initialFilter,
        )
        loadDetailJob = viewModelScope.launch { loadDetailInternal(packageName) }
    }

    fun clearSelectedApp() {
        loadDetailJob?.cancel()
        _detailState.value = DetailUiState()
    }

    fun refreshDetail() {
        val pkg = _detailState.value.selectedPackage ?: return
        loadDetailJob?.cancel()
        loadDetailJob = viewModelScope.launch {
            _detailState.update { it.copy(isLoading = true, error = null) }
            loadDetailInternal(pkg)
        }
    }

    private suspend fun loadDetailInternal(packageName: String) {
        val detail = packageRepository.loadAppDetail(packageName)
        // Guard against stale async completion after user switched to another app
        if (_detailState.value.selectedPackage != packageName) return

        if (detail == null) {
            _detailState.update {
                it.copy(isLoading = false, error = "App details are no longer available.")
            }
            return
        }
        modifiedCounts[packageName] = detail.app.modifiedCount
        _detailState.update {
            it.copy(isLoading = false, detail = detail, error = null)
        }
        // Sync updated modified badge back into list without reloading all icons
        _appsState.update { state ->
            state.copy(
                allApps = state.allApps.map { app ->
                    if (app.packageName == packageName) {
                        app.copy(modifiedCount = detail.app.modifiedCount)
                    } else {
                        app
                    }
                }
            )
        }
    }

    fun setDetailTab(tab: DetailTab) {
        _detailState.update { it.copy(activeTab = tab) }
    }

    fun setPermissionSearch(query: String) {
        _detailState.update { it.copy(searchQuery = query) }
    }

    fun setPermissionFilter(filter: PermissionFilter) {
        _detailState.update { it.copy(permissionFilter = filter) }
    }

    fun toggleRuntimePermission(item: AppPermissionItem, grant: Boolean) {
        val detail = _detailState.value.detail ?: return
        val pkg = detail.app.packageName
        if (shizukuState.value !is ShizukuState.Connected) {
            _messages.tryEmit("Connect Shizuku first to toggle permissions directly.")
            return
        }

        val busyKey = "perm:${item.name}"
        if (busyKey in _detailState.value.busyKeys) return

        viewModelScope.launch {
            _detailState.update { it.copy(busyKeys = it.busyKeys + busyKey) }
            val result = if (grant) {
                shizukuManager.grantPermission(pkg, item.name)
            } else {
                shizukuManager.revokePermission(pkg, item.name)
            }

            if (result.isSuccess) {
                val action = if (grant) "grant" else "revoke"
                val inverse = if (grant) "revoke" else "grant"
                stageCommand(
                    ScriptCommand(
                        id = "perm_${pkg}_${item.name}",
                        packageName = pkg,
                        appLabel = detail.app.label,
                        label = "${if (grant) "Grant" else "Revoke"} ${item.label}",
                        command = "pm $action $pkg ${item.name}",
                        rollbackCommand = "pm $inverse $pkg ${item.name}",
                    )
                )
                _messages.tryEmit(
                    "${if (grant) "Granted" else "Revoked"} ${item.name.substringAfterLast('.')}"
                )
            } else {
                val msg = result.output.lineSequence().firstOrNull()?.take(120)
                    ?: "Android rejected this permission change."
                _messages.tryEmit(msg)
            }

            if (_detailState.value.selectedPackage == pkg) {
                loadDetailInternal(pkg)
            }
            _detailState.update { it.copy(busyKeys = it.busyKeys - busyKey) }
        }
    }

    fun setAppOpMode(opName: String, mode: AppOpMode, humanLabel: String? = null) {
        val detail = _detailState.value.detail ?: return
        val pkg = detail.app.packageName
        if (shizukuState.value !is ShizukuState.Connected) {
            _messages.tryEmit("Connect Shizuku first to modify AppOps.")
            return
        }

        val busyKey = "op:$opName"
        if (busyKey in _detailState.value.busyKeys) return

        viewModelScope.launch {
            _detailState.update { it.copy(busyKeys = it.busyKeys + busyKey) }
            val result = shizukuManager.setAppOp(pkg, opName, mode)
            if (result.isSuccess) {
                stageCommand(
                    ScriptCommand(
                        id = "op_${pkg}_$opName",
                        packageName = pkg,
                        appLabel = detail.app.label,
                        label = humanLabel ?: "AppOp $opName → ${mode.cliValue}",
                        command = "appops set $pkg $opName ${mode.cliValue}",
                        rollbackCommand = "appops set $pkg $opName default",
                    )
                )
                _messages.tryEmit("$opName set to ${mode.cliValue}")
            } else {
                val msg = result.output.lineSequence().firstOrNull()?.take(120)
                    ?: "Device rejected AppOp $opName."
                _messages.tryEmit(msg)
            }

            if (_detailState.value.selectedPackage == pkg) {
                loadDetailInternal(pkg)
            }
            _detailState.update { it.copy(busyKeys = it.busyKeys - busyKey) }
        }
    }

    fun stagePermissionCommand(item: AppPermissionItem) {
        val detail = _detailState.value.detail ?: return
        val pkg = detail.app.packageName
        val label = detail.app.label

        val cmd = when {
            item.isRuntime -> {
                val action = if (item.isGranted) "revoke" else "grant"
                val inverse = if (item.isGranted) "grant" else "revoke"
                val verb = if (item.isGranted) "Revoke" else "Grant"
                ScriptCommand(
                    id = "perm_${pkg}_${item.name}",
                    packageName = pkg,
                    appLabel = label,
                    label = "$verb ${item.label}",
                    command = "pm $action $pkg ${item.name}",
                    rollbackCommand = "pm $inverse $pkg ${item.name}",
                )
            }
            item.mappedAppOp != null -> ScriptCommand(
                id = "op_${pkg}_${item.mappedAppOp}",
                packageName = pkg,
                appLabel = label,
                label = "Restrict ${item.label} (${item.mappedAppOp})",
                command = "appops set $pkg ${item.mappedAppOp} ignore",
                rollbackCommand = "appops set $pkg ${item.mappedAppOp} default",
            )
            else -> ScriptCommand(
                id = "note_${pkg}_${item.name}",
                packageName = pkg,
                appLabel = label,
                label = "OS-locked audit note (${item.label})",
                command = "${item.name} cannot be revoked via pm revoke on stock Android.",
                rollbackCommand = null,
                isCommentOnly = true,
            )
        }
        stageCommand(cmd)
        _messages.tryEmit("Added to Scripts queue")
    }

    fun snapshotCurrentAppToScript() {
        val detail = _detailState.value.detail ?: return
        val snapshot = ScriptBuilder.snapshotFromAppDetail(detail)
        if (snapshot.isEmpty()) {
            _messages.tryEmit("No revoked permissions or modified AppOps to snapshot yet.")
            return
        }
        snapshot.forEach { newCmd ->
            _scriptCommands.update { current ->
                listOf(newCmd) + current.filterNot { it.id == newCmd.id }
            }
        }
        persistScripts()
        _messages.tryEmit("Staged ${snapshot.size} commands from ${detail.app.label}")
    }

    private fun stageCommand(newCommand: ScriptCommand) {
        _scriptCommands.update { current ->
            val filtered = current.filterNot { it.id == newCommand.id }
            listOf(newCommand) + filtered
        }
        persistScripts()
    }

    fun toggleScriptCommand(id: String) {
        _scriptCommands.update { list ->
            list.map { if (it.id == id) it.copy(enabled = !it.enabled) else it }
        }
        persistScripts()
    }

    fun removeScriptCommand(id: String) {
        _scriptCommands.update { list -> list.filterNot { it.id == id } }
        persistScripts()
    }

    fun clearScriptCommands() {
        _scriptCommands.value = emptyList()
        persistScripts()
    }

    private fun persistScripts() {
        val snapshot = _scriptCommands.value
        viewModelScope.launch {
            scriptStorage.saveCommands(snapshot)
        }
    }

    fun setShowOsLockedByDefault(show: Boolean) {
        viewModelScope.launch { prefsRepository.setShowOsLockedByDefault(show) }
    }

    fun setIncludeAdbPrefix(include: Boolean) {
        viewModelScope.launch { prefsRepository.setIncludeAdbPrefix(include) }
    }

    fun setIncludeRollbackComments(include: Boolean) {
        viewModelScope.launch { prefsRepository.setIncludeRollbackComments(include) }
    }

    fun setIncludeUserFlag(include: Boolean) {
        viewModelScope.launch { prefsRepository.setIncludeUserFlag(include) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepository.setThemeMode(mode) }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}
