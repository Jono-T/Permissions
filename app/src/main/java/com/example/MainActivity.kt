package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.PackageScope
import com.example.shizuku.ShizukuManager
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.ScriptsScreen
import com.example.ui.screens.ShizukuScreen
import com.example.ui.theme.PermScopeTheme
import com.example.ui.viewmodel.PermScopeViewModel

enum class MainDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    APPS("apps", R.string.nav_apps, Icons.Rounded.Apps, Icons.Outlined.Apps),
    SCRIPTS("scripts", R.string.nav_scripts, Icons.Rounded.Terminal, Icons.Outlined.Terminal),
    SHIZUKU("shizuku", R.string.nav_shizuku, Icons.Rounded.Security, Icons.Outlined.Security),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: PermScopeViewModel = viewModel()
            val prefs by vm.prefs.collectAsStateWithLifecycle()
            PermScopeTheme(themeMode = prefs.themeMode) {
                PermScopeRoot(vm = vm)
            }
        }
    }
}

@Composable
private fun PermScopeRoot(
    vm: PermScopeViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    val shizukuState by vm.shizukuState.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val appsState by vm.appsState.collectAsStateWithLifecycle()
    val detailState by vm.detailState.collectAsStateWithLifecycle()
    val scriptCommands by vm.scriptCommands.collectAsStateWithLifecycle()
    val currentUserId = remember { vm.currentUserId }

    var currentDestination by rememberSaveable { mutableStateOf(MainDestination.APPS) }
    var pendingScriptToSave by remember { mutableStateOf<String?>(null) }

    val savedMsg = stringResource(R.string.msg_script_saved)
    val saveFailedMsg = stringResource(R.string.msg_script_save_failed)
    val shareFailedMsg = stringResource(R.string.msg_share_failed)
    val openAppInfoFailedMsg = stringResource(R.string.msg_open_app_info_failed)
    val openLinkFailedMsg = stringResource(R.string.msg_open_link_failed)
    val scriptCopiedMsg = stringResource(R.string.msg_script_copied)

    // Zero-permission Storage Access Framework saver for .sh scripts
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/x-shellscript")
    ) { uri: Uri? ->
        val content = pendingScriptToSave
        pendingScriptToSave = null
        if (uri != null && content != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { stream ->
                    stream.write(content.toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                vm.emitMessage(savedMsg)
            }.onFailure {
                vm.emitMessage(saveFailedMsg)
            }
        }
    }

    // Re-check Shizuku status whenever returning to the app
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                vm.refreshShizuku()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val copyToClipboard: (String, String) -> Unit = { text, msg ->
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("PermScope", text))
        vm.emitMessage(msg)
    }

    val shareScript: (String) -> Unit = { script ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "PermScope ADB Script")
            putExtra(Intent.EXTRA_TEXT, script)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share ADB Script"))
        }.onFailure {
            vm.emitMessage(shareFailedMsg)
        }
    }

    val openSystemAppInfo: (String) -> Unit = { pkg ->
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", pkg, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
            .onFailure { vm.emitMessage(openAppInfoFailedMsg) }
    }

    val openShizukuApp: () -> Unit = {
        val launchIntent = context.packageManager.getLaunchIntentForPackage(ShizukuManager.SHIZUKU_PACKAGE_NAME)
        if (launchIntent != null) {
            runCatching { context.startActivity(launchIntent) }
                .onFailure { vm.emitMessage(openLinkFailedMsg) }
        } else {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ShizukuManager.SHIZUKU_PLAY_URL)))
            }.onFailure {
                vm.emitMessage(openLinkFailedMsg)
            }
        }
    }

    val openExternalUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        }.onFailure {
            vm.emitMessage(openLinkFailedMsg)
        }
    }

    val stagedActiveCount = scriptCommands.count { it.enabled }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val useRail = maxWidth >= 600.dp
        val useListDetail = maxWidth >= 840.dp
        val showingDetailFullScreen = !useListDetail &&
            currentDestination == MainDestination.APPS &&
            detailState.selectedPackage != null

        BackHandler(enabled = showingDetailFullScreen) {
            vm.clearSelectedApp()
        }

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (!useRail && !showingDetailFullScreen) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    currentDestination = dest
                                    if (dest != MainDestination.APPS && !useListDetail) {
                                        vm.clearSelectedApp()
                                    }
                                },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        scriptCount = stagedActiveCount,
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("nav_${dest.route}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentDestination == dest
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentDestination = dest },
                                icon = {
                                    DestinationIcon(
                                        dest = dest,
                                        selected = selected,
                                        scriptCount = stagedActiveCount,
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag("rail_${dest.route}"),
                            )
                        }
                    }
                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentDestination) {
                        MainDestination.APPS -> {
                            if (useListDetail) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    AppsScreen(
                                        appsState = appsState,
                                        shizukuState = shizukuState,
                                        themeMode = prefs.themeMode,
                                        selectedPackage = detailState.selectedPackage,
                                        onScopeChange = vm::setScope,
                                        onFilterChange = vm::setAppFilter,
                                        onSearchChange = vm::setAppSearch,
                                        onRefresh = vm::refreshApps,
                                        onToggleTheme = vm::setThemeMode,
                                        onAppClick = vm::selectApp,
                                        onShizukuBannerClick = { currentDestination = MainDestination.SHIZUKU },
                                        modifier = Modifier.width(360.dp),
                                    )
                                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    AppDetailScreen(
                                        detailState = detailState,
                                        shizukuState = shizukuState,
                                        showBackButton = false,
                                        onBack = vm::clearSelectedApp,
                                        onRefresh = vm::refreshDetail,
                                        onTabChange = vm::setDetailTab,
                                        onSearchChange = vm::setPermissionSearch,
                                        onFilterChange = vm::setPermissionFilter,
                                        onToggleRuntimePermission = vm::toggleRuntimePermission,
                                        onSetAppOp = vm::setAppOpMode,
                                        onStagePermission = vm::stagePermissionCommand,
                                        onExportAppScript = {
                                            vm.snapshotCurrentAppToScript()
                                            currentDestination = MainDestination.SCRIPTS
                                        },
                                        onOpenSystemInfo = openSystemAppInfo,
                                        onCopyText = copyToClipboard,
                                        onOpenShizukuTab = { currentDestination = MainDestination.SHIZUKU },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            } else if (showingDetailFullScreen) {
                                AppDetailScreen(
                                    detailState = detailState,
                                    shizukuState = shizukuState,
                                    showBackButton = true,
                                    onBack = vm::clearSelectedApp,
                                    onRefresh = vm::refreshDetail,
                                    onTabChange = vm::setDetailTab,
                                    onSearchChange = vm::setPermissionSearch,
                                    onFilterChange = vm::setPermissionFilter,
                                    onToggleRuntimePermission = vm::toggleRuntimePermission,
                                    onSetAppOp = vm::setAppOpMode,
                                    onStagePermission = vm::stagePermissionCommand,
                                    onExportAppScript = {
                                        vm.snapshotCurrentAppToScript()
                                        vm.clearSelectedApp()
                                        currentDestination = MainDestination.SCRIPTS
                                    },
                                    onOpenSystemInfo = openSystemAppInfo,
                                    onCopyText = copyToClipboard,
                                    onOpenShizukuTab = {
                                        vm.clearSelectedApp()
                                        currentDestination = MainDestination.SHIZUKU
                                    },
                                )
                            } else {
                                AppsScreen(
                                    appsState = appsState,
                                    shizukuState = shizukuState,
                                    themeMode = prefs.themeMode,
                                    selectedPackage = detailState.selectedPackage,
                                    onScopeChange = vm::setScope,
                                    onFilterChange = vm::setAppFilter,
                                    onSearchChange = vm::setAppSearch,
                                    onRefresh = vm::refreshApps,
                                    onToggleTheme = vm::setThemeMode,
                                    onAppClick = vm::selectApp,
                                    onShizukuBannerClick = { currentDestination = MainDestination.SHIZUKU },
                                )
                            }
                        }

                        MainDestination.SCRIPTS -> {
                            ScriptsScreen(
                                commands = scriptCommands,
                                prefs = prefs,
                                currentUserId = currentUserId,
                                onToggleAdbPrefix = vm::setIncludeAdbPrefix,
                                onToggleRollback = vm::setIncludeRollbackComments,
                                onToggleUserFlag = vm::setIncludeUserFlag,
                                onToggleCommand = vm::toggleScriptCommand,
                                onRemoveCommand = vm::removeScriptCommand,
                                onClearAll = vm::clearScriptCommands,
                                onCopyScript = { script -> copyToClipboard(script, scriptCopiedMsg) },
                                onShareScript = shareScript,
                                onSaveScript = { script ->
                                    pendingScriptToSave = script
                                    createDocumentLauncher.launch("permscope_rules.sh")
                                },
                                onBrowseApps = { currentDestination = MainDestination.APPS },
                            )
                        }

                        MainDestination.SHIZUKU -> {
                            ShizukuScreen(
                                shizukuState = shizukuState,
                                prefs = prefs,
                                currentUserId = currentUserId,
                                onRequestPermission = vm::requestShizukuPermission,
                                onReconnect = vm::reconnectShizuku,
                                onOpenShizukuApp = openShizukuApp,
                                onGetShizuku = { openExternalUrl(ShizukuManager.SHIZUKU_PLAY_URL) },
                                onOpenSetupGuide = { openExternalUrl(ShizukuManager.SHIZUKU_GUIDE_URL) },
                                onThemeModeChange = vm::setThemeMode,
                                onToggleShowOsLocked = vm::setShowOsLockedByDefault,
                                onToggleDefaultScopeAll = { all ->
                                    vm.setScope(if (all) PackageScope.ALL else PackageScope.LAUNCHABLE)
                                },
                                onToggleAdbPrefix = vm::setIncludeAdbPrefix,
                                onToggleRollbackComments = vm::setIncludeRollbackComments,
                                onToggleUserFlag = vm::setIncludeUserFlag,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DestinationIcon(
    dest: MainDestination,
    selected: Boolean,
    scriptCount: Int,
) {
    val label = stringResource(dest.labelRes)
    val icon = if (selected) dest.selectedIcon else dest.unselectedIcon
    if (dest == MainDestination.SCRIPTS && scriptCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(if (scriptCount > 99) "99+" else scriptCount.toString())
                }
            }
        ) {
            Icon(imageVector = icon, contentDescription = label)
        }
    } else {
        Icon(imageVector = icon, contentDescription = label)
    }
}
