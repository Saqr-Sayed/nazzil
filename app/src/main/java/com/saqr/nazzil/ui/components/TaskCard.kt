package com.saqr.nazzil.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import com.saqr.nazzil.ui.util.formatBytes
import com.saqr.nazzil.ui.util.formatEta
import com.saqr.nazzil.ui.util.formatPercent
import com.saqr.nazzil.ui.util.formatSpeed
import com.saqr.nazzil.ui.util.ltrIsolated

private data class StatusStyle(
    val labelRes: Int,
    val icon: ImageVector,
    val container: Color,
    val content: Color,
)

/**
 * Drawn on a Canvas so progress always fills left to right, even in RTL layouts.
 * A null fraction shows a soft travelling beam (preparing / post-processing).
 */
@Composable
private fun TaskProgressBar(fraction: Float?, color: Color, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(scheme.surfaceVariant),
    ) {
        if (fraction == null) {
            val transition = rememberInfiniteTransition(label = "taskBar")
            val phase by transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
                label = "taskBarPhase",
            )
            Canvas(Modifier.fillMaxSize()) {
                val beam = size.width * 0.38f
                val startX = -beam * 0.55f
                val endX = size.width - beam * 0.45f
                val x = startX + (endX - startX) * phase
                val brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, scheme.primary, scheme.tertiary, Color.Transparent),
                    startX = x,
                    endX = x + beam,
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = Offset(x, 0f),
                    size = Size(beam, size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
        } else {
            Canvas(Modifier.fillMaxSize()) {
                val width = size.width * fraction.coerceIn(0f, 1f)
                if (width > 0f) {
                    drawRoundRect(
                        color = color,
                        size = Size(width, size.height),
                        cornerRadius = CornerRadius(size.height / 2f),
                    )
                }
            }
        }
    }
}

@Composable
private fun statusStyle(status: TaskStatus): StatusStyle {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    return when (status) {
        TaskStatus.QUEUED -> StatusStyle(R.string.downloads_status_queued, Icons.Rounded.Schedule, scheme.surfaceVariant, scheme.onSurfaceVariant)
        TaskStatus.DOWNLOADING -> StatusStyle(R.string.downloads_status_downloading, Icons.Rounded.ArrowDownward, scheme.primaryContainer, scheme.onPrimaryContainer)
        TaskStatus.PROCESSING -> StatusStyle(R.string.downloads_status_processing, Icons.Rounded.Settings, scheme.tertiaryContainer, scheme.onTertiaryContainer)
        TaskStatus.COMPLETED -> StatusStyle(R.string.downloads_status_completed, Icons.Rounded.CheckCircle, colors.successContainer, colors.onSuccessContainer)
        TaskStatus.FAILED -> StatusStyle(R.string.downloads_status_failed, Icons.Rounded.ErrorOutline, scheme.errorContainer, scheme.onErrorContainer)
        TaskStatus.PAUSED -> StatusStyle(R.string.downloads_status_paused, Icons.Rounded.Pause, colors.warningContainer, colors.onWarningContainer)
    }
}

private enum class ActionTone { PRIMARY, TONAL, NEUTRAL, DANGER }

@Composable
fun TaskCard(
    task: DownloadTask,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetry: () -> Unit,
    onRemove: () -> Unit,
    onDeleteFile: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onLog: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    val style = statusStyle(task.status)
    val hasFile = !task.outputPath.isNullOrBlank()
    val fraction = (task.progress / 100f).coerceIn(0f, 1f)
    val preparing = task.status == TaskStatus.DOWNLOADING && task.progress <= 0f
    val animatedFraction by animateFloatAsState(
        targetValue = fraction,
        animationSpec = tween(450, easing = FastOutSlowInEasing),
        label = "taskProgress",
    )
    val canRemove = task.status == TaskStatus.PAUSED || task.status == TaskStatus.FAILED || task.status == TaskStatus.COMPLETED
    val canLog = task.status != TaskStatus.QUEUED
    val canDeleteFile = task.status == TaskStatus.COMPLETED && hasFile && !task.isPlaylist

    NazzilCard(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(modifier = Modifier.size(width = 108.dp, height = 74.dp)) {
                RemoteThumbnail(
                    url = task.thumbnail,
                    modifier = Modifier.matchParentSize(),
                    shape = RoundedCornerShape(14.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(style)
                    if (task.status == TaskStatus.PROCESSING || (task.status == TaskStatus.DOWNLOADING && !preparing)) {
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = ltrIsolated(formatPercent(task.progress)),
                            style = MaterialTheme.typography.labelMedium,
                            color = scheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Spacer(Modifier.height(5.dp))
                Text(
                    text = task.title.ifBlank { task.url },
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                task.uploader?.takeIf { it.isNotBlank() }?.let { uploader ->
                    Spacer(Modifier.height(1.dp))
                    Text(
                        text = uploader,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (task.qualityLabel.isNotBlank() || (task.status == TaskStatus.COMPLETED && task.fileSizeBytes != null)) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (task.qualityLabel.isNotBlank()) {
                            QualityBadge(text = task.qualityLabel)
                        }
                        if (task.status == TaskStatus.COMPLETED) {
                            val size = formatBytes(task.fileSizeBytes)
                            if (size.isNotEmpty()) {
                                Text(
                                    text = ltrIsolated(size),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = scheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        if (task.status == TaskStatus.QUEUED) {
            Text(
                text = stringResource(R.string.downloads_queued_waiting),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
            )
        } else {
            AnimatedVisibility(visible = task.status != TaskStatus.COMPLETED) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 14.dp, bottom = 10.dp),
                ) {
                    when (task.status) {
                        TaskStatus.DOWNLOADING, TaskStatus.PROCESSING, TaskStatus.PAUSED -> {
                            TaskProgressBar(
                                fraction = if (task.status == TaskStatus.PROCESSING || preparing) null else animatedFraction,
                                color = if (task.status == TaskStatus.PAUSED) scheme.onSurfaceVariant else scheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp),
                            )
                            Spacer(Modifier.height(7.dp))
                            val parts = buildList {
                                if (preparing) add(stringResource(R.string.downloads_preparing))
                                if (task.status != TaskStatus.PAUSED && !preparing) add(ltrIsolated(formatPercent(task.progress)))
                                val count = task.itemCount ?: 0
                                if (count > 1) {
                                    val index = task.itemIndex
                                    if (index != null) {
                                        add(stringResource(R.string.downloads_item_of, index, count))
                                    } else {
                                        add(stringResource(R.string.downloads_playlist_count, count))
                                    }
                                }
                                when (task.status) {
                                    TaskStatus.DOWNLOADING -> if (!preparing) {
                                        task.speedBytesPerSec?.takeIf { it > 0 }?.let { add(ltrIsolated(formatSpeed(it))) }
                                        task.etaSeconds?.let {
                                            add(stringResource(R.string.downloads_eta_left, ltrIsolated(formatEta(it))))
                                        }
                                    }
                                    TaskStatus.PROCESSING -> add(stringResource(R.string.downloads_processing_note))
                                    TaskStatus.PAUSED -> add(
                                        stringResource(R.string.downloads_paused_at, ltrIsolated(formatPercent(task.progress))),
                                    )
                                    else -> Unit
                                }
                            }
                            Text(
                                text = parts.joinToString(" · "),
                                style = MaterialTheme.typography.labelMedium,
                                color = scheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        TaskStatus.FAILED -> {
                            val detail = task.errorDetail?.lineSequence()
                                ?.map { it.trim() }
                                ?.lastOrNull { it.isNotEmpty() }
                                ?.take(200)
                            Text(
                                text = detail ?: stringResource(R.string.downloads_error_generic),
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.error,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        else -> Unit
                    }
                }
            }
        }

        if (task.status == TaskStatus.COMPLETED && !hasFile) {
            Text(
                text = stringResource(R.string.downloads_deleted_note),
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 8.dp),
            )
        }

        HorizontalDivider(color = colors.hairline, thickness = 1.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val buttonModifier = Modifier.weight(1f)
            when (task.status) {
                TaskStatus.QUEUED -> {
                    CardActionButton(R.string.downloads_action_cancel, Icons.Rounded.Close, onRemove, ActionTone.TONAL, buttonModifier)
                }
                TaskStatus.DOWNLOADING, TaskStatus.PROCESSING -> {
                    CardActionButton(R.string.downloads_action_pause, Icons.Rounded.Pause, onPause, ActionTone.TONAL, buttonModifier)
                }
                TaskStatus.PAUSED -> {
                    CardActionButton(R.string.downloads_action_resume, Icons.Rounded.PlayArrow, onResume, ActionTone.PRIMARY, buttonModifier)
                }
                TaskStatus.FAILED -> {
                    CardActionButton(R.string.downloads_action_retry, Icons.Rounded.Refresh, onRetry, ActionTone.PRIMARY, buttonModifier)
                }
                TaskStatus.COMPLETED -> {
                    if (hasFile) {
                        CardActionButton(R.string.downloads_action_open, Icons.Rounded.OpenInNew, onOpen, ActionTone.PRIMARY, buttonModifier)
                        CardActionButton(R.string.downloads_action_share, Icons.Rounded.Share, onShare, ActionTone.TONAL, buttonModifier)
                    }
                }
            }
            if (canLog) CardActionButton(R.string.downloads_action_log, Icons.Rounded.Article, onLog, ActionTone.NEUTRAL, buttonModifier)
            if (canDeleteFile) CardActionButton(R.string.downloads_action_delete_file, Icons.Rounded.DeleteOutline, onDeleteFile, ActionTone.DANGER, buttonModifier)
            if (canRemove) CardActionButton(R.string.downloads_action_remove, Icons.Rounded.Close, onRemove, ActionTone.DANGER, buttonModifier)
        }
    }
}

@Composable
private fun CardActionButton(
    labelRes: Int,
    icon: ImageVector,
    onClick: () -> Unit,
    tone: ActionTone,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    // Quiet text-style actions: only color carries emphasis, so the row stays light on the card.
    val content = when (tone) {
        ActionTone.PRIMARY -> scheme.primary
        ActionTone.TONAL -> scheme.onSurface
        ActionTone.NEUTRAL -> scheme.onSurfaceVariant
        ActionTone.DANGER -> scheme.error
    }
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 54.dp),
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        contentColor = content,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        ) {
            Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(
                text = stringResource(labelRes),
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 14.sp),
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun StatusChip(style: StatusStyle) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = style.container,
        contentColor = style.content,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(imageVector = style.icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(
                text = stringResource(style.labelRes),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}
