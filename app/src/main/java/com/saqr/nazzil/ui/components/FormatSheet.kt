package com.saqr.nazzil.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.R
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.FormatRow
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import com.saqr.nazzil.ui.util.autoQualityLabel
import com.saqr.nazzil.ui.util.formatBytes
import com.saqr.nazzil.ui.util.ltrIsolated
import kotlin.math.roundToInt

private enum class FormatFilter { ALL, VIDEO, AUDIO }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormatSheet(
    rows: List<FormatRow>,
    draft: DownloadOptions,
    onSelectFormat: (FormatRow) -> Unit,
    onClearSelectedFormat: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filter by rememberSaveable { mutableStateOf(FormatFilter.ALL) }
    val filtered = when (filter) {
        FormatFilter.ALL -> rows
        FormatFilter.VIDEO -> rows.filter { it.hasVideo }
        FormatFilter.AUDIO -> rows.filter { it.isAudioOnly }
    }
    val autoSelected = draft.selectedFormatId == null && draft.customFormatExpr.isBlank()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Text(
                text = stringResource(R.string.format_sheet_title),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.format_sheet_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillChip(
                    label = stringResource(R.string.format_filter_all),
                    selected = filter == FormatFilter.ALL,
                    onClick = { filter = FormatFilter.ALL },
                )
                PillChip(
                    label = stringResource(R.string.format_filter_video),
                    selected = filter == FormatFilter.VIDEO,
                    onClick = { filter = FormatFilter.VIDEO },
                )
                PillChip(
                    label = stringResource(R.string.format_filter_audio),
                    selected = filter == FormatFilter.AUDIO,
                    onClick = { filter = FormatFilter.AUDIO },
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 28.dp),
            ) {
                item(key = "auto") {
                    AutoOptionRow(
                        selected = autoSelected,
                        subtitle = stringResource(R.string.format_auto_subtitle, autoQualityLabel(draft)),
                        onClick = {
                            onClearSelectedFormat()
                            onDismiss()
                        },
                    )
                }
                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        Text(
                            text = stringResource(
                                when (filter) {
                                    FormatFilter.ALL -> R.string.format_empty_all
                                    FormatFilter.VIDEO -> R.string.format_empty_video
                                    FormatFilter.AUDIO -> R.string.format_empty_audio
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 20.dp),
                        )
                    }
                } else {
                    items(items = filtered, key = { "fmt-${it.formatId}" }) { row ->
                        FormatOptionRow(
                            row = row,
                            selected = draft.quality == com.saqr.nazzil.engine.QualityPreset.CUSTOM &&
                                draft.selectedFormatId == row.formatId,
                            onClick = {
                                onSelectFormat(row)
                                onDismiss()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoOptionRow(selected: Boolean, subtitle: String, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val nazzil = LocalNazzilColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) nazzil.accentSoft else colors.surface)
            .border(1.dp, if (selected) colors.primary else nazzil.hairline, RoundedCornerShape(16.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.outline),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.format_auto_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@Composable
private fun FormatOptionRow(row: FormatRow, selected: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val nazzil = LocalNazzilColors.current

    val audioTitle = stringResource(R.string.format_audio_title)
    val kbps = row.abr?.takeIf { it > 0.0 }?.let { stringResource(R.string.format_kbps, it.roundToInt()) }
    val title = if (row.isAudioOnly) {
        listOfNotNull(audioTitle, row.ext.uppercase().takeIf { it.isNotBlank() }, kbps).joinToString(" · ")
    } else {
        listOfNotNull(row.resolutionLabel, row.ext.uppercase().takeIf { it.isNotBlank() }).joinToString(" · ")
    }
    val subtitle = listOfNotNull(
        row.codecLabel,
        row.sizeBytes?.let { ltrIsolated(formatBytes(it)) }?.takeIf { it.isNotBlank() },
        stringResource(R.string.format_id, row.formatId),
    ).joinToString(" · ")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) nazzil.accentSoft else colors.surface)
            .border(1.dp, if (selected) colors.primary else nazzil.hairline, RoundedCornerShape(16.dp))
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
            colors = RadioButtonDefaults.colors(selectedColor = colors.primary, unselectedColor = colors.outline),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (row.hasVideo) {
                    Spacer(Modifier.width(8.dp))
                    QualityBadge(
                        text = stringResource(
                            if (row.videoOnly) R.string.format_badge_video_only else R.string.format_badge_with_audio,
                        ),
                        container = if (row.videoOnly) colors.tertiaryContainer else colors.secondaryContainer,
                        content = if (row.videoOnly) colors.onTertiaryContainer else colors.onSecondaryContainer,
                    )
                }
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 3.dp),
            )
        }
    }
}
