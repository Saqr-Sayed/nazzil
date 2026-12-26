package com.saqr.nazzil.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskFilter
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.data.filterTasks
import com.saqr.nazzil.ui.components.EmptyState
import com.saqr.nazzil.ui.components.LogSheet
import com.saqr.nazzil.ui.components.TaskCard
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import kotlinx.coroutines.flow.Flow

@Composable
fun DownloadsScreen(
    allTasks: List<DownloadTask>,
    tasks: List<DownloadTask>,
    filter: TaskFilter,
    onFilterChange: (TaskFilter) -> Unit,
    messages: Flow<Int>,
    onPause: (String) -> Unit,
    onResume: (String) -> Unit,
    onRetry: (String) -> Unit,
    onRemove: (String) -> Unit,
    onDeleteFile: (DownloadTask) -> Unit,
    onOpen: (DownloadTask) -> Unit,
    onShare: (DownloadTask) -> Unit,
    onLoadLog: (String) -> Unit,
    onNewDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var deleteTarget by remember { mutableStateOf<DownloadTask?>(null) }
    var logTaskId by remember { mutableStateOf<String?>(null) }
    val logTask = logTaskId?.let { id -> allTasks.firstOrNull { it.id == id } }

    LaunchedEffect(logTaskId) {
        logTaskId?.let(onLoadLog)
    }

    LaunchedEffect(messages) {
        messages.collect { resId ->
            snackbarHostState.showSnackbar(context.getString(resId))
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                DownloadsHeader(allTasks = allTasks)
            }
            item(key = "filters") {
                FilterRow(
                    allTasks = allTasks,
                    selected = filter,
                    onSelect = onFilterChange,
                )
            }
            if (tasks.isEmpty()) {
                item(key = "empty") {
                    DownloadsEmpty(filter = filter, onNewDownload = onNewDownload)
                }
            } else {
                items(items = tasks, key = { it.id }) { task ->
                    TaskCard(
                        task = task,
                        onPause = { onPause(task.id) },
                        onResume = { onResume(task.id) },
                        onRetry = { onRetry(task.id) },
                        onRemove = { onRemove(task.id) },
                        onDeleteFile = { deleteTarget = task },
                        onOpen = { onOpen(task) },
                        onShare = { onShare(task) },
                        onLog = { logTaskId = task.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                    )
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }

    deleteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(text = stringResource(R.string.downloads_delete_dialog_title)) },
            text = {
                Text(
                    text = stringResource(
                        R.string.downloads_delete_dialog_body,
                        target.title.ifBlank { target.url },
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        onDeleteFile(target)
                    },
                ) {
                    Text(
                        text = stringResource(R.string.downloads_delete_confirm),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(text = stringResource(R.string.downloads_cancel))
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
        )
    }

    logTask?.let { task ->
        LogSheet(task = task, onDismiss = { logTaskId = null })
    }
}

@Composable
private fun DownloadsHeader(allTasks: List<DownloadTask>) {
    val activeCount = allTasks.count { it.status.isActive }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.downloads_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = if (activeCount > 0) {
                    stringResource(R.string.downloads_subtitle_active, activeCount)
                } else {
                    stringResource(R.string.downloads_subtitle)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.size(12.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = LocalNazzilColors.current.accentSoft,
            contentColor = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

private val filterOptions = listOf(
    TaskFilter.ALL to R.string.downloads_filter_all,
    TaskFilter.ACTIVE to R.string.downloads_filter_active,
    TaskFilter.COMPLETED to R.string.downloads_filter_completed,
    TaskFilter.ATTENTION to R.string.downloads_filter_attention,
)

@Composable
private fun FilterRow(
    allTasks: List<DownloadTask>,
    selected: TaskFilter,
    onSelect: (TaskFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp)
                .selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            filterOptions.forEach { (option, labelRes) ->
                val count = filterTasks(allTasks, option).size
                val isSelected = selected == option
                val fg = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(option) })
                        .padding(horizontal = 4.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.size(3.dp))
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = fg.copy(alpha = if (isSelected) 0.85f else 0.65f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadsEmpty(filter: TaskFilter, onNewDownload: () -> Unit) {
    val titleRes: Int
    val bodyRes: Int
    val icon: ImageVector
    when (filter) {
        TaskFilter.ALL -> {
            titleRes = R.string.downloads_empty_all_title
            bodyRes = R.string.downloads_empty_all_body
            icon = Icons.Rounded.DownloadDone
        }
        TaskFilter.ACTIVE -> {
            titleRes = R.string.downloads_empty_active_title
            bodyRes = R.string.downloads_empty_active_body
            icon = Icons.Rounded.ArrowDownward
        }
        TaskFilter.COMPLETED -> {
            titleRes = R.string.downloads_empty_completed_title
            bodyRes = R.string.downloads_empty_completed_body
            icon = Icons.Rounded.CheckCircle
        }
        TaskFilter.ATTENTION -> {
            titleRes = R.string.downloads_empty_attention_title
            bodyRes = R.string.downloads_empty_attention_body
            icon = Icons.Rounded.Pause
        }
    }
    EmptyState(
        icon = icon,
        title = stringResource(titleRes),
        body = stringResource(bodyRes),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 36.dp),
        actionLabel = if (filter == TaskFilter.ALL) stringResource(R.string.downloads_empty_action) else null,
        onAction = if (filter == TaskFilter.ALL) onNewDownload else null,
    )
}
