package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppListFilter
import com.example.model.InstalledApp
import com.example.model.PackageScope
import com.example.model.ShizukuState
import com.example.model.ThemeMode
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.SearchInputBar
import com.example.ui.components.ShizukuCompactBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoIdStyle
import com.example.ui.theme.PermScopeTokens
import com.example.ui.viewmodel.AppsUiState

@Composable
fun AppsScreen(
    appsState: AppsUiState,
    shizukuState: ShizukuState,
    themeMode: ThemeMode,
    selectedPackage: String?,
    onScopeChange: (PackageScope) -> Unit,
    onFilterChange: (AppListFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onToggleTheme: (ThemeMode) -> Unit,
    onAppClick: (String) -> Unit,
    onShizukuBannerClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val filteredApps = appsState.filteredApps
    val isDarkActive = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 4.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.apps_count_format, filteredApps.size, appsState.allApps.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = {
                    val next = if (isDarkActive) ThemeMode.LIGHT else ThemeMode.DARK
                    onToggleTheme(next)
                },
                modifier = Modifier.testTag("apps_theme_toggle_button"),
            ) {
                Icon(
                    imageVector = if (isDarkActive) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = stringResource(R.string.action_toggle_theme),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("apps_refresh_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = stringResource(R.string.action_refresh),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Shizuku status banner
        ShizukuCompactBanner(
            state = shizukuState,
            onClick = onShizukuBannerClick,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
        )

        // Scope Toggle: Launchable vs All Packages
        SingleChoiceSegmentedButtonRow(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .testTag("scope_segmented_row"),
        ) {
            SegmentedButton(
                selected = appsState.scope == PackageScope.LAUNCHABLE,
                onClick = { onScopeChange(PackageScope.LAUNCHABLE) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                icon = {
                    if (appsState.scope == PackageScope.LAUNCHABLE) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                modifier = Modifier.testTag("scope_launchable_btn"),
            ) {
                Text(
                    text = stringResource(R.string.scope_launchable),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            SegmentedButton(
                selected = appsState.scope == PackageScope.ALL,
                onClick = { onScopeChange(PackageScope.ALL) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                icon = {
                    if (appsState.scope == PackageScope.ALL) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                },
                modifier = Modifier.testTag("scope_all_packages_btn"),
            ) {
                Text(
                    text = stringResource(R.string.scope_all_packages),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Search input
        SearchInputBar(
            query = appsState.searchQuery,
            onQueryChange = onSearchChange,
            placeholder = stringResource(R.string.search_apps_hint),
            testTag = "apps_search_input",
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        // Filter Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
        ) {
            val filters = listOf(
                AppListFilter.ALL to stringResource(R.string.filter_all),
                AppListFilter.USER to stringResource(R.string.filter_user),
                AppListFilter.SYSTEM to stringResource(R.string.filter_system),
                AppListFilter.MODIFIED to stringResource(R.string.filter_modified),
            )
            filters.forEach { (filter, label) ->
                val selected = appsState.filter == filter
                FilterChip(
                    selected = selected,
                    onClick = { onFilterChange(filter) },
                    label = {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    ),
                    modifier = Modifier.testTag("app_filter_${filter.name.lowercase()}"),
                )
            }
        }

        // Content
        when {
            appsState.isLoading -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 3.dp,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = if (appsState.scope == PackageScope.ALL) {
                                stringResource(R.string.scanning_all_packages)
                            } else {
                                stringResource(R.string.scanning_launchable_apps)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            filteredApps.isEmpty() -> {
                EmptyStatePanel(
                    icon = Icons.Rounded.SearchOff,
                    title = stringResource(R.string.empty_apps_title),
                    subtitle = if (appsState.filter == AppListFilter.MODIFIED) {
                        stringResource(R.string.empty_apps_modified)
                    } else {
                        stringResource(R.string.empty_apps_search)
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    items(
                        items = filteredApps,
                        key = { it.packageName },
                    ) { app ->
                        AppInventoryCard(
                            app = app,
                            isSelected = app.packageName == selectedPackage,
                            onClick = { onAppClick(app.packageName) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppInventoryCard(
    app: InstalledApp,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val statusColors = PermScopeTokens.status
    val borderColor = if (isSelected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val containerColor = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.surface
    }

    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("app_card_${app.packageName}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            AppIconBadge(
                drawable = app.icon,
                contentDescription = "${app.label} icon",
                size = 44.dp,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (app.isSystemApp) {
                        StatusPill(
                            text = "SYS",
                            containerColor = statusColors.lockedBg,
                            contentColor = statusColors.lockedFg,
                            isMono = true,
                        )
                    }
                    if (!app.isLaunchable) {
                        StatusPill(
                            text = "HIDDEN",
                            containerColor = statusColors.warningBg,
                            contentColor = statusColors.warningFg,
                            isMono = true,
                        )
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = app.packageName,
                    style = MonoIdStyle,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatusPill(
                        text = "${app.grantedPermissions}/${app.totalPermissions} granted",
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (app.hiddenPermissions > 0) {
                        StatusPill(
                            text = "${app.hiddenPermissions} install/hidden",
                            containerColor = statusColors.lockedBg,
                            contentColor = statusColors.lockedFg,
                            leadingIcon = Icons.Rounded.Lock,
                        )
                    }
                    if (app.modifiedCount > 0) {
                        StatusPill(
                            text = "${app.modifiedCount} mod",
                            containerColor = statusColors.warningBg,
                            contentColor = statusColors.warningFg,
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Inspect ${app.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
