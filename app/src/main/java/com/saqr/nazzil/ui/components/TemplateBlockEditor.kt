package com.saqr.nazzil.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.R
import com.saqr.nazzil.engine.DownloadArgsBuilder
import com.saqr.nazzil.engine.OutputTemplate
import com.saqr.nazzil.engine.TemplateField
import com.saqr.nazzil.ui.theme.LocalNazzilColors

/**
 * Builds the yt-dlp filename template from readable, reorderable blocks instead of raw syntax.
 * Templates the editor cannot represent safely fall back to a read-only notice.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TemplateBlockEditor(
    label: String,
    template: String,
    onTemplateChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    helper: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val parsed = remember(template) { OutputTemplate.parse(template) }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FieldLabel(text = label, icon = Icons.Rounded.TextFields)
        if (parsed == null) {
            CustomTemplateNotice(
                template = template,
                onUseBlocks = { onTemplateChange(OutputTemplate.DEFAULT) },
            )
        } else {
            TemplateBlockList(
                fields = parsed,
                onFieldsChange = { fields -> onTemplateChange(OutputTemplate.build(fields)) },
            )
            val available = TemplateField.entries.filter { it != TemplateField.EXT && it !in parsed }
            if (available.isNotEmpty()) {
                Text(
                    text = stringResource(R.string.template_blocks_add),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    available.forEach { field ->
                        PillChip(
                            label = stringResource(templateFieldLabelRes(field)),
                            selected = false,
                            onClick = { onTemplateChange(OutputTemplate.build(parsed + field)) },
                            leadingIcon = Icons.Rounded.Add,
                        )
                    }
                }
            }
            Text(
                text = stringResource(R.string.options_output_template_preview),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurfaceVariant,
            )
            TemplatePreview(text = DownloadArgsBuilder.sanitizeTemplate(template))
        }
        if (helper != null) HelperText(helper)
    }
}

@Composable
private fun TemplateBlockList(
    fields: List<TemplateField>,
    onFieldsChange: (List<TemplateField>) -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val hairline = LocalNazzilColors.current.hairline
    val nonExtCount = fields.count { it != TemplateField.EXT }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, hairline),
    ) {
        Column {
            fields.forEachIndexed { index, field ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(start = 12.dp), color = hairline)
                }
                val isExt = field == TemplateField.EXT
                TemplateBlockRow(
                    field = field,
                    position = index + 1,
                    canMoveUp = !isExt && index > 0,
                    canMoveDown = !isExt && index < nonExtCount - 1,
                    // Keep at least one naming block; a template of only %(ext)s produces colliding names like "mp4".
                    canRemove = !isExt && nonExtCount > 1,
                    onMoveUp = {
                        if (index > 0) {
                            val next = fields.toMutableList()
                            val previous = next[index - 1]
                            next[index - 1] = next[index]
                            next[index] = previous
                            onFieldsChange(next)
                        }
                    },
                    onMoveDown = {
                        if (index < fields.lastIndex) {
                            val next = fields.toMutableList()
                            val following = next[index + 1]
                            next[index + 1] = next[index]
                            next[index] = following
                            onFieldsChange(next)
                        }
                    },
                    onRemove = { onFieldsChange(fields - field) },
                )
            }
        }
    }
}

@Composable
private fun TemplateBlockRow(
    field: TemplateField,
    position: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    canRemove: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    val isExt = field == TemplateField.EXT
    val labelColor = if (isExt) colors.onAccentSoft else scheme.onSurface
    val tokenColor = if (isExt) colors.onAccentSoft.copy(alpha = 0.75f) else scheme.onSurfaceVariant
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isExt) colors.accentSoft else Color.Transparent)
            .padding(
                start = 10.dp,
                end = if (isExt) 12.dp else 2.dp,
                top = 6.dp,
                bottom = 6.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isExt) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(scheme.primary, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        } else {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(scheme.surfaceVariant, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = position.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(templateFieldLabelRes(field)),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = field.token,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    textDirection = TextDirection.Ltr,
                ),
                color = tokenColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isExt) {
            Text(
                text = stringResource(R.string.template_blocks_fixed),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = colors.onAccentSoft,
                maxLines = 1,
            )
        } else {
            IconButton(onClick = onMoveUp, enabled = canMoveUp, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = stringResource(R.string.template_blocks_move_up),
                    tint = if (canMoveUp) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onMoveDown, enabled = canMoveDown, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = stringResource(R.string.template_blocks_move_down),
                    tint = if (canMoveDown) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRemove, enabled = canRemove, modifier = Modifier.size(34.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.template_blocks_remove),
                    tint = if (canRemove) scheme.onSurfaceVariant else scheme.onSurfaceVariant.copy(alpha = 0.3f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun CustomTemplateNotice(
    template: String,
    onUseBlocks: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val hairline = LocalNazzilColors.current.hairline
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = scheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, hairline),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.template_blocks_custom_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                )
            }
            Text(
                text = stringResource(R.string.template_blocks_custom_hint),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
            TemplatePreview(text = template)
            TextButton(onClick = onUseBlocks) {
                Text(stringResource(R.string.template_blocks_use_blocks))
            }
        }
    }
}

@StringRes
private fun templateFieldLabelRes(field: TemplateField): Int = when (field) {
    TemplateField.TITLE -> R.string.template_block_title
    TemplateField.ID -> R.string.template_block_id
    TemplateField.UPLOADER -> R.string.template_block_uploader
    TemplateField.UPLOAD_DATE -> R.string.template_block_upload_date
    TemplateField.DURATION -> R.string.template_block_duration
    TemplateField.RESOLUTION -> R.string.template_block_resolution
    TemplateField.PLAYLIST_INDEX -> R.string.template_block_playlist_index
    TemplateField.EXT -> R.string.template_block_ext
}
