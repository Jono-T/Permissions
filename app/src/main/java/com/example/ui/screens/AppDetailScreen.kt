package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppDetailData
import com.example.model.AppOpEntry
import com.example.model.AppOpMode
import com.example.model.AppPermissionItem
import com.example.model.ControlCapability
import com.example.model.DetailTab
import com.example.model.PermissionFilter
import com.example.model.ProtectionKind
import com.example.model.ShizukuState
import com.example.ui.components.AppIconBadge
import com.example.ui.components.AppOpModeSelector
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SearchInputBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoIdStyle
import com.example.ui.theme.PermScopeTokens
import com.example.ui.viewmodel.DetailUiState

@Composable
fun AppDetailScreen(
    detailState: DetailUiState,
    shizukuState: ShizukuState,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onTabChange: (DetailTab) -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (PermissionFilter) -> Unit,
    onToggleRuntimePermission: (AppPermissionItem, Boolean) -> Unit,
    onSetAppOp: (opName: String, mode: AppOpMode, label: String?) -> Unit,
    onStagePermission: (AppPermissionItem) -> Unit,
    onExportAppScript: () -> Unit,
    onOpenSystemInfo: (String) -> Unit,
    onCopyText: (String, String) -> Unit,
    onOpenShizukuTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isConnected = shizukuState is ShizukuState.Connected
    val detail = detailState.detail

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_back),
                        )
                    }
                } else {
                    Spacer(Modifier.width(12.dp))
                }
                Text(
                    text = detail?.app?.label ?: stringResource(R.string.inspector_title_fallback),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (detail != null) {
                    IconButton(
                        onClick = onExportAppScript,
                        modifier = Modifier.testTag("detail_export_script_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Terminal,
                            contentDescription = stringResource(R.string.action_export_script),
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }
                    IconButton(
                        onClick = { onOpenSystemInfo(detail.app.packageName) },
                        modifier = Modifier.testTag("detail_system_info_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.action_app_info),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("detail_refresh_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.action_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

        when {
            detailState.isLoading && detail == null -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            }

            detail == null -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.Security,
                    title = stringResource(R.string.inspector_empty_title),
                    subtitle = detailState.error ?: stringResource(R.string.inspector_empty_subtitle),
                    modifier = Modifier.fillMaxSize(),
                )
            }

            else -> {
                AppSummaryCard(
                    detail = detail,
                    isConnected = isConnected,
                    onCopyPackage = { onCopyText(detail.app.packageName, "Package ID copied") },
                    onOpenShizukuTab = onOpenShizukuTab,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                )

                // Sub-tabs
                val tabIndex = detailState.activeTab.ordinal
                PrimaryTabRow(
                    selectedTabIndex = tabIndex,
                    containerColor = MaterialTheme.colorScheme.background,
                    divider = { HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant) },
                ) {
                    Tab(
                        selected = detailState.activeTab == DetailTab.PERMISSIONS,
                        onClick = { onTabChange(DetailTab.PERMISSIONS) },
                        text = {
                            Text(
                                text = stringResource(R.string.tab_permissions_count, detail.permissions.size),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("tab_permissions"),
                    )
                    Tab(
                        selected = detailState.activeTab == DetailTab.APP_OPS,
                        onClick = { onTabChange(DetailTab.APP_OPS) },
                        text = {
                            Text(
                                text = if (detail.appOpsLoaded) {
                                    stringResource(R.string.tab_appops_count, detail.appOps.size)
                                } else {
                                    stringResource(R.string.tab_appops)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("tab_appops"),
                    )
                    Tab(
                        selected = detailState.activeTab == DetailTab.HIDDEN_CUSTOM,
                        onClick = { onTabChange(DetailTab.HIDDEN_CUSTOM) },
                        text = {
                            Text(
                                text = stringResource(R.string.tab_hidden_count, detail.app.hiddenPermissions),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        modifier = Modifier.testTag("tab_hidden"),
                    )
                }

                // Search bar inside detail
                SearchInputBar(
                    query = detailState.searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = if (detailState.activeTab == DetailTab.APP_OPS) {
                        stringResource(R.string.search_appops_hint)
                    } else {
                        stringResource(R.string.search_permissions_hint)
                    },
                    testTag = "detail_search_input",
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )

                if (detailState.activeTab != DetailTab.APP_OPS) {
                    PermissionFilterRow(
                        activeFilter = detailState.permissionFilter,
                        onFilterChange = onFilterChange,
                    )
                }

                when (detailState.activeTab) {
                    DetailTab.PERMISSIONS -> {
                        val items = filterPermissions(
                            items = detail.permissions,
                            query = detailState.searchQuery,
                            filter = detailState.permissionFilter,
                            hiddenOnly = false,
                        )
                        PermissionListContent(
                            items = items,
                            isConnected = isConnected,
                            busyKeys = detailState.busyKeys,
                            onToggleRuntime = onToggleRuntimePermission,
                            onSetAppOp = onSetAppOp,
                            onStage = onStagePermission,
                            onCopy = { name -> onCopyText(name, "Permission copied") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DetailTab.HIDDEN_CUSTOM -> {
                        val items = filterPermissions(
                            items = detail.permissions,
                            query = detailState.searchQuery,
                            filter = detailState.permissionFilter,
                            hiddenOnly = true,
                        )
                        PermissionListContent(
                            items = items,
                            isConnected = isConnected,
                            busyKeys = detailState.busyKeys,
                            onToggleRuntime = onToggleRuntimePermission,
                            onSetAppOp = onSetAppOp,
                            onStage = onStagePermission,
                            onCopy = { name -> onCopyText(name, "Permission copied") },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    DetailTab.APP_OPS -> {
                        AppOpsListContent(
                            detail = detail,
                            isConnected = isConnected,
                            query = detailState.searchQuery,
                            busyKeys = detailState.busyKeys,
                            onSetAppOp = onSetAppOp,
                            onCopy = { name -> onCopyText(name, "AppOp name copied") },
                            onOpenShizukuTab = onOpenShizukuTab,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

private fun filterPermissions(
    items: List<AppPermissionItem>,
    query: String,
    filter: PermissionFilter,
    hiddenOnly: Boolean,
): List<AppPermissionItem> {
    val q = query.trim().lowercase()
    return items.filter { item ->
        val matchesScope = !hiddenOnly || !item.isRuntime
        val matchesFilter = when (filter) {
            PermissionFilter.ALL -> true
            PermissionFilter.GRANTED -> item.isGranted
            PermissionFilter.DENIED -> !item.isGranted || item.isModifiedOrRestricted
            PermissionFilter.CONTROLLABLE -> item.controlCapability != ControlCapability.OS_LOCKED
            PermissionFilter.OS_LOCKED -> item.controlCapability == ControlCapability.OS_LOCKED
        }
        val matchesQuery = q.isEmpty() ||
            item.name.lowercase().contains(q) ||
            item.label.lowercase().contains(q) ||
            item.description.lowercase().contains(q) ||
            (item.mappedAppOp?.lowercase()?.contains(q) == true)
        matchesScope && matchesFilter && matchesQuery
    }
}

@Composable
private fun AppSummaryCard(
    detail: AppDetailData,
    isConnected: Boolean,
    onCopyPackage: () -> Unit,
    onOpenShizukuTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = PermScopeTokens.status
    val app = detail.app

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AppIconBadge(
                    drawable = app.icon,
                    contentDescription = "${app.label} icon",
                    size = 48.dp,
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCopyPackage)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = app.packageName,
                            style = MonoIdStyle,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "v${app.versionName} · API ${app.targetSdk} · UID ${app.uid}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                StatChip(
                    value = "${app.grantedPermissions}",
                    label = stringResource(R.string.label_granted),
                    bg = statusColors.connectedBg.copy(alpha = 0.7f),
                    fg = statusColors.connectedFg,
                    modifier = Modifier.weight(1f),
                )
                StatChip(
                    value = "${app.runtimePermissions}",
                    label = stringResource(R.string.label_runtime),
                    bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    fg = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.weight(1f),
                )
                StatChip(
                    value = "${app.hiddenPermissions}",
                    label = stringResource(R.string.label_install),
                    bg = statusColors.lockedBg,
                    fg = statusColors.lockedFg,
                    modifier = Modifier.weight(1f),
                )
                StatChip(
                    value = "${app.modifiedCount}",
                    label = stringResource(R.string.label_modified),
                    bg = if (app.modifiedCount > 0) statusColors.warningBg else MaterialTheme.colorScheme.surfaceContainer,
                    fg = if (app.modifiedCount > 0) statusColors.warningFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!isConnected) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    color = statusColors.warningBg.copy(alpha = 0.75f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenShizukuTab),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = statusColors.warningFg,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.inspector_readonly_banner),
                            style = MaterialTheme.typography.bodySmall,
                            color = statusColors.warningFg,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    value: String,
    label: String,
    bg: androidx.compose.ui.graphics.Color,
    fg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = fg,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun PermissionFilterRow(
    activeFilter: PermissionFilter,
    onFilterChange: (PermissionFilter) -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 2.dp),
    ) {
        val options = listOf(
            PermissionFilter.ALL to stringResource(R.string.filter_all),
            PermissionFilter.CONTROLLABLE to stringResource(R.string.filter_controllable),
            PermissionFilter.GRANTED to stringResource(R.string.filter_granted),
            PermissionFilter.DENIED to stringResource(R.string.filter_denied),
            PermissionFilter.OS_LOCKED to stringResource(R.string.filter_locked),
        )
        options.forEach { (filter, label) ->
            FilterChip(
                selected = activeFilter == filter,
                onClick = { onFilterChange(filter) },
                label = { Text(text = label, style = MaterialTheme.typography.labelLarge) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            )
        }
    }
}

@Composable
private fun PermissionListContent(
    items: List<AppPermissionItem>,
    isConnected: Boolean,
    busyKeys: Set<String>,
    onToggleRuntime: (AppPermissionItem, Boolean) -> Unit,
    onSetAppOp: (opName: String, mode: AppOpMode, label: String?) -> Unit,
    onStage: (AppPermissionItem) -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (items.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Rounded.Security,
            title = stringResource(R.string.empty_permissions_title),
            subtitle = stringResource(R.string.empty_permissions_subtitle),
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        items(items = items, key = { it.name }) { item ->
            PermissionDetailCard(
                item = item,
                isConnected = isConnected,
                isBusy = ("perm:${item.name}" in busyKeys) ||
                    (item.mappedAppOp != null && "op:${item.mappedAppOp}" in busyKeys),
                onToggleRuntime = { grant -> onToggleRuntime(item, grant) },
                onSetAppOp = { opName, mode -> onSetAppOp(opName, mode, "Restrict ${item.label} ($opName)") },
                onStage = { onStage(item) },
                onCopy = { onCopy(item.name) },
            )
        }
    }
}

@Composable
private fun PermissionDetailCard(
    item: AppPermissionItem,
    isConnected: Boolean,
    isBusy: Boolean,
    onToggleRuntime: (Boolean) -> Unit,
    onSetAppOp: (String, AppOpMode) -> Unit,
    onStage: () -> Unit,
    onCopy: () -> Unit,
) {
    val statusColors = PermScopeTokens.status
    var expanded by remember(item.name) { mutableStateOf(false) }

    val (protBg, protFg) = when (item.protectionKind) {
        ProtectionKind.RUNTIME -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ProtectionKind.INSTALL -> statusColors.warningBg to statusColors.warningFg
        ProtectionKind.SIGNATURE -> statusColors.lockedBg to statusColors.lockedFg
        ProtectionKind.PRIVILEGED -> statusColors.dangerBg to statusColors.dangerFg
        ProtectionKind.CUSTOM -> statusColors.lockedBg to statusColors.lockedFg
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.isModifiedOrRestricted) {
                statusColors.warningFg.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("perm_card_${item.name.substringAfterLast('.')}"),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(3.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCopy)
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = item.name,
                            style = MonoIdStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = stringResource(R.string.action_copy),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(12.dp),
                        )
                    }
                }
                if (item.isRuntime) {
                    Spacer(Modifier.width(10.dp))
                    if (isBusy) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            modifier = Modifier
                                .padding(8.dp)
                                .size(22.dp),
                        )
                    } else {
                        Switch(
                            checked = item.isGranted,
                            onCheckedChange = onToggleRuntime,
                            enabled = isConnected,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("perm_switch_${item.name.substringAfterLast('.')}"),
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Badges row
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState()),
            ) {
                StatusPill(
                    text = item.protectionKind.label,
                    containerColor = protBg,
                    contentColor = protFg,
                )
                StatusPill(
                    text = if (item.isGranted) stringResource(R.string.label_granted) else stringResource(R.string.label_denied),
                    containerColor = if (item.isGranted) statusColors.connectedBg else statusColors.dangerBg,
                    contentColor = if (item.isGranted) statusColors.connectedFg else statusColors.dangerFg,
                )
                when (item.controlCapability) {
                    ControlCapability.RUNTIME_TOGGLE -> StatusPill(
                        text = stringResource(R.string.label_pm_toggle),
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        leadingIcon = Icons.Rounded.Tune,
                    )
                    ControlCapability.APPOP_OVERRIDE -> StatusPill(
                        text = "AppOp: ${item.mappedAppOp}",
                        containerColor = statusColors.warningBg,
                        contentColor = statusColors.warningFg,
                        isMono = true,
                    )
                    ControlCapability.OS_LOCKED -> StatusPill(
                        text = stringResource(R.string.label_os_locked),
                        containerColor = statusColors.lockedBg,
                        contentColor = statusColors.lockedFg,
                        leadingIcon = Icons.Rounded.Lock,
                    )
                }
            }

            if (!item.isRuntime && item.mappedAppOp != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (item.isAppOpAvailableOnDevice) {
                        "Live AppOp override (${item.mappedAppOp})"
                    } else {
                        "Mapped AppOp (${item.mappedAppOp}) · ${if (isConnected) "not listed on this ROM" else "connect Shizuku to read live state"}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(6.dp))
                AppOpModeSelector(
                    selectedMode = item.liveAppOpMode ?: AppOpMode.DEFAULT,
                    enabled = isConnected,
                    isBusy = isBusy,
                    onSelect = { mode -> onSetAppOp(item.mappedAppOp, mode) },
                )
            }

            Spacer(Modifier.height(6.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (expanded) R.string.action_hide_details else R.string.action_show_details
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                TextButton(
                    onClick = onStage,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("stage_perm_${item.name.substringAfterLast('.')}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = stringResource(
                            if (item.controlCapability == ControlCapability.OS_LOCKED) {
                                R.string.action_audit_note
                            } else {
                                R.string.action_stage_script
                            }
                        ),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(10.dp),
                    ) {
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (!item.osLockReason.isNullOrBlank()) {
                            Text(
                                text = item.osLockReason,
                                style = MaterialTheme.typography.bodySmall,
                                color = statusColors.warningFg,
                            )
                        }
                        Text(
                            text = "Category: ${item.category.label}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppOpsListContent(
    detail: AppDetailData,
    isConnected: Boolean,
    query: String,
    busyKeys: Set<String>,
    onSetAppOp: (opName: String, mode: AppOpMode, label: String?) -> Unit,
    onCopy: (String) -> Unit,
    onOpenShizukuTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isConnected) {
        EmptyStatePanel(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.appops_shizuku_required_title),
            subtitle = stringResource(R.string.appops_shizuku_required_subtitle),
            modifier = modifier,
            action = {
                TextButton(onClick = onOpenShizukuTab) {
                    Text(stringResource(R.string.action_open_shizuku_setup))
                }
            },
        )
        return
    }

    if (!detail.appOpsLoaded) {
        EmptyStatePanel(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.appops_error_title),
            subtitle = detail.appOpsError ?: "Refresh to query appops output again.",
            modifier = modifier,
        )
        return
    }

    val q = query.trim().lowercase()
    val filtered = detail.appOps.filter { entry ->
        q.isEmpty() ||
            entry.opName.lowercase().contains(q) ||
            entry.description.lowercase().contains(q)
    }

    if (filtered.isEmpty()) {
        EmptyStatePanel(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.appops_empty_title),
            subtitle = stringResource(R.string.appops_empty_subtitle),
            modifier = modifier,
        )
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier,
    ) {
        items(items = filtered, key = { "${it.isUidMode}_${it.opName}" }) { entry ->
            AppOpCard(
                entry = entry,
                isBusy = "op:${entry.opName}" in busyKeys,
                onSelectMode = { mode -> onSetAppOp(entry.opName, mode, null) },
                onCopy = { onCopy(entry.opName) },
            )
        }
    }
}

@Composable
private fun AppOpCard(
    entry: AppOpEntry,
    isBusy: Boolean,
    onSelectMode: (AppOpMode) -> Unit,
    onCopy: () -> Unit,
) {
    val statusColors = PermScopeTokens.status

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (entry.isModified) statusColors.warningFg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCopy),
                    ) {
                        Text(
                            text = entry.opName,
                            style = MonoIdStyle,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        if (entry.isUidMode) {
                            StatusPill(
                                text = "UID",
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                isMono = true,
                            )
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = entry.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (entry.details.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = entry.details,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isBusy) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            AppOpModeSelector(
                selectedMode = entry.mode,
                enabled = true,
                isBusy = isBusy,
                onSelect = onSelectMode,
            )
        }
    }
}
