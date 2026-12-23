package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserPreferences
import com.example.model.PackageScope
import com.example.model.ShizukuState
import com.example.model.ThemeMode
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoIdStyle
import com.example.ui.theme.PermScopeTokens

@Composable
fun ShizukuScreen(
    shizukuState: ShizukuState,
    prefs: UserPreferences,
    currentUserId: String,
    onRequestPermission: () -> Unit,
    onReconnect: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onGetShizuku: () -> Unit,
    onOpenSetupGuide: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onToggleShowOsLocked: (Boolean) -> Unit,
    onToggleDefaultScopeAll: (Boolean) -> Unit,
    onToggleAdbPrefix: (Boolean) -> Unit,
    onToggleRollbackComments: (Boolean) -> Unit,
    onToggleUserFlag: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val statusColors = PermScopeTokens.status

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        item {
            Column {
                Text(
                    text = stringResource(R.string.shizuku_screen_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.shizuku_screen_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Hero Banner Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    Image(
                        painter = painterResource(id = R.drawable.img_shizuku_hero_1797985028503),
                        contentDescription = "Shizuku privileged permission bridge illustration",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 7.5f)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)),
                    )
                    Column(modifier = Modifier.padding(16.dp)) {
                        val (bg, fg, icon, title, desc) = when (shizukuState) {
                            is ShizukuState.Connected -> StatusCardVisual(
                                bg = statusColors.connectedBg,
                                fg = statusColors.connectedFg,
                                icon = Icons.Rounded.CheckCircle,
                                title = "Connected · ${shizukuState.modeLabel}",
                                desc = "UserService bound (Shizuku API v${shizukuState.serverVersion}). Direct runtime revokes and live AppOps writes are active.",
                            )
                            is ShizukuState.PermissionRequired -> StatusCardVisual(
                                bg = statusColors.warningBg,
                                fg = statusColors.warningFg,
                                icon = Icons.Rounded.Security,
                                title = stringResource(R.string.shizuku_permission_needed),
                                desc = "Shizuku is running! Grant PermScope access so it can bind the isolated shell UserService.",
                            )
                            is ShizukuState.Connecting -> StatusCardVisual(
                                bg = MaterialTheme.colorScheme.primaryContainer,
                                fg = MaterialTheme.colorScheme.onPrimaryContainer,
                                icon = Icons.Rounded.Sync,
                                title = stringResource(R.string.shizuku_connecting),
                                desc = "Waiting for the privileged UserService process to respond.",
                            )
                            is ShizukuState.Stopped -> StatusCardVisual(
                                bg = statusColors.warningBg,
                                fg = statusColors.warningFg,
                                icon = Icons.Rounded.WarningAmber,
                                title = stringResource(R.string.shizuku_stopped),
                                desc = "Open Shizuku and start the service via Wireless Debugging or ADB to enable direct controls.",
                            )
                            is ShizukuState.NotInstalled -> StatusCardVisual(
                                bg = statusColors.lockedBg,
                                fg = statusColors.lockedFg,
                                icon = Icons.Rounded.ErrorOutline,
                                title = stringResource(R.string.shizuku_not_installed),
                                desc = "PermScope uses Shizuku exclusively for privileged permission control. Install Shizuku to unlock live toggling.",
                            )
                            is ShizukuState.Error -> StatusCardVisual(
                                bg = statusColors.dangerBg,
                                fg = statusColors.dangerFg,
                                icon = Icons.Rounded.ErrorOutline,
                                title = stringResource(R.string.shizuku_error),
                                desc = shizukuState.message,
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = bg,
                                shape = CircleShape,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (shizukuState is ShizukuState.Connecting) {
                                        CircularProgressIndicator(
                                            color = fg,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    } else {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = fg,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            when (shizukuState) {
                                is ShizukuState.NotInstalled -> {
                                    Button(
                                        onClick = onGetShizuku,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("get_shizuku_btn"),
                                    ) {
                                        Text(stringResource(R.string.action_get_shizuku))
                                    }
                                    OutlinedButton(
                                        onClick = onReconnect,
                                        modifier = Modifier.testTag("recheck_shizuku_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_check))
                                    }
                                }
                                is ShizukuState.Stopped -> {
                                    Button(
                                        onClick = onOpenShizukuApp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("open_shizuku_btn"),
                                    ) {
                                        Text(stringResource(R.string.action_open_shizuku))
                                    }
                                    OutlinedButton(
                                        onClick = onReconnect,
                                        modifier = Modifier.testTag("recheck_shizuku_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_refresh))
                                    }
                                }
                                is ShizukuState.PermissionRequired -> {
                                    Button(
                                        onClick = onRequestPermission,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("grant_shizuku_btn"),
                                    ) {
                                        Text(stringResource(R.string.action_grant_shizuku))
                                    }
                                    OutlinedButton(
                                        onClick = onReconnect,
                                        modifier = Modifier.testTag("recheck_shizuku_btn"),
                                    ) {
                                        Text(stringResource(R.string.action_refresh))
                                    }
                                }
                                is ShizukuState.Connected,
                                is ShizukuState.Connecting,
                                is ShizukuState.Error -> {
                                    Button(
                                        onClick = onReconnect,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("reconnect_shizuku_btn"),
                                    ) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text(stringResource(R.string.action_reconnect))
                                    }
                                    OutlinedButton(
                                        onClick = onOpenShizukuApp,
                                        modifier = Modifier.testTag("open_shizuku_btn"),
                                    ) {
                                        Text(stringResource(R.string.action_open_app))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Appearance / Dark Mode selector
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.appearance_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("theme_mode_segmented_row"),
                    ) {
                        val options = listOf(
                            ThemeMode.SYSTEM to R.string.theme_system,
                            ThemeMode.LIGHT to R.string.theme_light,
                            ThemeMode.DARK to R.string.theme_dark,
                        )
                        options.forEachIndexed { index, (mode, labelRes) ->
                            SegmentedButton(
                                selected = prefs.themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = options.size),
                                modifier = Modifier.testTag("theme_mode_${mode.name.lowercase()}"),
                            ) {
                                Text(
                                    text = stringResource(labelRes),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick-start guide card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.shizuku_guide_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    GuideStep(
                        step = "1",
                        title = "Enable Wireless Debugging",
                        detail = "Settings → Developer options → Wireless debugging.",
                    )
                    GuideStep(
                        step = "2",
                        title = "Pair & start Shizuku",
                        detail = "Open Shizuku, pair with the 6-digit code, and tap Start.",
                    )
                    GuideStep(
                        step = "3",
                        title = "Authorize PermScope",
                        detail = "Return here and tap Grant Access to bind live AppOps & pm control.",
                    )
                    OutlinedButton(
                        onClick = onOpenSetupGuide,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("shizuku_guide_btn"),
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.shizuku_guide_btn))
                    }
                }
            }
        }

        // Preferences
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(10.dp))
                    PreferenceToggleRow(
                        title = stringResource(R.string.pref_all_packages_title),
                        subtitle = stringResource(R.string.pref_all_packages_desc),
                        checked = prefs.defaultScope == PackageScope.ALL,
                        onCheckedChange = onToggleDefaultScopeAll,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    PreferenceToggleRow(
                        title = stringResource(R.string.pref_show_locked_title),
                        subtitle = stringResource(R.string.pref_show_locked_desc),
                        checked = prefs.showOsLockedByDefault,
                        onCheckedChange = onToggleShowOsLocked,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    PreferenceToggleRow(
                        title = stringResource(R.string.pref_adb_prefix_title),
                        subtitle = stringResource(R.string.pref_adb_prefix_desc),
                        checked = prefs.includeAdbPrefix,
                        onCheckedChange = onToggleAdbPrefix,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    PreferenceToggleRow(
                        title = stringResource(R.string.pref_rollback_title),
                        subtitle = stringResource(R.string.pref_rollback_desc),
                        checked = prefs.includeRollbackComments,
                        onCheckedChange = onToggleRollbackComments,
                    )
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                    PreferenceToggleRow(
                        title = stringResource(R.string.pref_user_flag_title),
                        subtitle = stringResource(R.string.pref_user_flag_desc_format, currentUserId),
                        checked = prefs.includeUserFlag,
                        onCheckedChange = onToggleUserFlag,
                    )
                }
            }
        }

        // Package Identity & Privacy card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(14.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            StatusPill(
                                text = stringResource(R.string.local_only_badge),
                                containerColor = statusColors.connectedBg,
                                contentColor = statusColors.connectedFg,
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "com.one.permissions · zero cloud calls · parameterized Shizuku shell",
                            style = MonoIdStyle,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private data class StatusCardVisual(
    val bg: androidx.compose.ui.graphics.Color,
    val fg: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val desc: String,
)

@Composable
private fun GuideStep(
    step: String,
    title: String,
    detail: String,
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            shape = CircleShape,
            modifier = Modifier.size(24.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = step,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
