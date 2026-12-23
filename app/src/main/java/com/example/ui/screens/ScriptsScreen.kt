package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ScriptBuilder
import com.example.data.UserPreferences
import com.example.model.ScriptCommand
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.MonoIdStyle
import com.example.ui.theme.PermScopeTokens

@Composable
fun ScriptsScreen(
    commands: List<ScriptCommand>,
    prefs: UserPreferences,
    currentUserId: String,
    onToggleAdbPrefix: (Boolean) -> Unit,
    onToggleRollback: (Boolean) -> Unit,
    onToggleUserFlag: (Boolean) -> Unit,
    onToggleCommand: (String) -> Unit,
    onRemoveCommand: (String) -> Unit,
    onClearAll: () -> Unit,
    onCopyScript: (String) -> Unit,
    onShareScript: (String) -> Unit,
    onSaveScript: (String) -> Unit,
    onBrowseApps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeCount = commands.count { it.enabled }
    val scriptText = remember(
        commands,
        prefs.includeAdbPrefix,
        prefs.includeRollbackComments,
        prefs.includeUserFlag,
        currentUserId,
    ) {
        ScriptBuilder.formatScript(
            commands = commands,
            includeAdbPrefix = prefs.includeAdbPrefix,
            includeRollbackComments = prefs.includeRollbackComments,
            includeUserFlag = prefs.includeUserFlag,
            userId = currentUserId,
        )
    }
    val statusColors = PermScopeTokens.status

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 6.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.scripts_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = stringResource(R.string.scripts_subtitle_format, activeCount),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (commands.isNotEmpty()) {
                TextButton(
                    onClick = onClearAll,
                    modifier = Modifier.testTag("scripts_clear_all_btn"),
                ) {
                    Text(stringResource(R.string.action_clear_staged))
                }
            }
        }

        if (commands.isEmpty()) {
            EmptyStatePanel(
                icon = Icons.Rounded.Terminal,
                title = stringResource(R.string.scripts_empty_title),
                subtitle = stringResource(R.string.scripts_empty_subtitle),
                modifier = Modifier.weight(1f),
                action = {
                    Button(
                        onClick = onBrowseApps,
                        modifier = Modifier.testTag("scripts_browse_apps_btn"),
                    ) {
                        Text(stringResource(R.string.scripts_inspect_apps))
                    }
                },
            )
            return@Column
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.weight(1f),
        ) {
            // Options chips
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                ) {
                    FilterChip(
                        selected = prefs.includeAdbPrefix,
                        onClick = { onToggleAdbPrefix(!prefs.includeAdbPrefix) },
                        label = { Text(stringResource(R.string.scripts_prefix_chip)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("script_prefix_chip"),
                    )
                    FilterChip(
                        selected = prefs.includeRollbackComments,
                        onClick = { onToggleRollback(!prefs.includeRollbackComments) },
                        label = { Text(stringResource(R.string.scripts_rollback_chip)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("script_rollback_chip"),
                    )
                    FilterChip(
                        selected = prefs.includeUserFlag,
                        onClick = { onToggleUserFlag(!prefs.includeUserFlag) },
                        label = { Text(stringResource(R.string.scripts_user_chip_format, currentUserId)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ),
                        modifier = Modifier.testTag("script_user_flag_chip"),
                    )
                }
            }

            // Styled Script Preview
            item {
                Surface(
                    color = statusColors.codeBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, statusColors.codeBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            StatusPill(
                                text = stringResource(R.string.scripts_filename),
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                isMono = true,
                            )
                            Text(
                                text = stringResource(R.string.scripts_lines_format, scriptText.lines().size),
                                style = MaterialTheme.typography.labelMedium,
                                color = statusColors.codeComment,
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        val annotated = remember(scriptText, statusColors) {
                            buildAnnotatedString {
                                scriptText.lines().forEachIndexed { idx, line ->
                                    if (idx > 0) append('\n')
                                    when {
                                        line.trimStart().startsWith("#") -> {
                                            withStyle(SpanStyle(color = statusColors.codeComment)) {
                                                append(line)
                                            }
                                        }
                                        line.startsWith("adb shell ") -> {
                                            withStyle(
                                                SpanStyle(
                                                    color = statusColors.codeKeyword,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            ) {
                                                append("adb shell ")
                                            }
                                            withStyle(SpanStyle(color = statusColors.codeCommand)) {
                                                append(line.removePrefix("adb shell "))
                                            }
                                        }
                                        line.startsWith("pm ") || line.startsWith("appops ") -> {
                                            val keyword = line.substringBefore(' ')
                                            withStyle(
                                                SpanStyle(
                                                    color = statusColors.codeKeyword,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                            ) {
                                                append("$keyword ")
                                            }
                                            withStyle(SpanStyle(color = statusColors.codeCommand)) {
                                                append(line.removePrefix("$keyword "))
                                            }
                                        }
                                        else -> {
                                            withStyle(SpanStyle(color = statusColors.codeCommand)) {
                                                append(line)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            text = annotated,
                            style = MonoCodeStyle,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        )
                    }
                }
            }

            // Export Actions
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Button(
                        onClick = { onCopyScript(scriptText) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_script_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_copy), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onShareScript(scriptText) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_script_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_share_script), maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { onSaveScript(scriptText) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_script_btn"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.action_save_sh), maxLines = 1)
                    }
                }
            }

            item {
                Text(
                    text = stringResource(R.string.scripts_staged_header, commands.size),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            items(items = commands, key = { it.id }) { cmd ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                    ) {
                        Checkbox(
                            checked = cmd.enabled,
                            onCheckedChange = { onToggleCommand(cmd.id) },
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = cmd.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = cmd.appLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (cmd.isCommentOnly) "# ${cmd.command}" else cmd.command,
                                style = MonoIdStyle,
                                color = if (cmd.isCommentOnly) statusColors.codeComment else MaterialTheme.colorScheme.primary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        IconButton(onClick = { onRemoveCommand(cmd.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Remove staged command",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
