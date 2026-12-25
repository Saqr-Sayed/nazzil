package com.saqr.nazzil.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.R
import com.saqr.nazzil.data.DownloadTask
import com.saqr.nazzil.data.TaskStatus
import com.saqr.nazzil.ui.components.BrandLockup
import com.saqr.nazzil.ui.components.EngineBadge
import com.saqr.nazzil.ui.components.NazzilButton
import com.saqr.nazzil.ui.components.NazzilCard
import com.saqr.nazzil.ui.components.QualityBadge
import com.saqr.nazzil.ui.components.RemoteThumbnail
import com.saqr.nazzil.ui.components.SectionTitle
import com.saqr.nazzil.ui.theme.DisplayHero
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import com.saqr.nazzil.ui.util.formatBytes
import com.saqr.nazzil.ui.util.formatEta
import com.saqr.nazzil.ui.util.formatPercent
import com.saqr.nazzil.ui.util.formatSpeed
import com.saqr.nazzil.ui.util.ltrIsolated

@Composable
fun HomeScreen(
    url: String,
    onUrlChange: (String) -> Unit,
    onPaste: (String) -> Unit,
    error: String?,
    engineVersion: String?,
    activeTask: DownloadTask?,
    recentCompleted: List<DownloadTask>,
    analyzing: Boolean,
    onSubmit: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenRecent: (DownloadTask) -> Unit,
    onShowAllDownloads: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                BrandLockup()
                EngineBadge(version = engineVersion)
            }
        }
        item(key = "hero") { HeroBlock() }
        item(key = "input") {
            LinkInputCard(
                url = url,
                onUrlChange = onUrlChange,
                onPaste = onPaste,
                error = error,
                analyzing = analyzing,
                onSubmit = onSubmit,
            )
        }
        item(key = "features") { FeatureGrid() }
        if (activeTask != null) {
            item(key = "active") {
                ActiveDownloadCard(task = activeTask, onOpenDownloads = onOpenDownloads)
            }
        }
        item(key = "recent") {
            RecentSection(
                recent = recentCompleted,
                onOpenRecent = onOpenRecent,
                onShowAll = onShowAllDownloads,
            )
        }
        item(key = "privacy") { PrivacyNote() }
    }
}

@Composable
private fun HeroBlock() {
    val primary = MaterialTheme.colorScheme.primary
    val title = stringResource(R.string.home_hero_title)
    val accentStart = title.indexOf('\n') + 1
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(26.dp)
                    .height(2.dp)
                    .clip(CircleShape)
                    .background(primary),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.home_kicker),
                style = MaterialTheme.typography.labelLarge,
                color = primary,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = buildAnnotatedString {
                append(title)
                if (accentStart in 1 until title.length) {
                    addStyle(SpanStyle(color = primary), accentStart, title.length)
                }
            },
            style = DisplayHero,
            color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
            text = stringResource(R.string.home_hero_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(0.96f),
        )
    }
}

@Composable
private fun LinkInputCard(
    url: String,
    onUrlChange: (String) -> Unit,
    onPaste: (String) -> Unit,
    error: String?,
    analyzing: Boolean,
    onSubmit: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    val clipboard = LocalClipboardManager.current
    NazzilCard(contentPadding = PaddingValues(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.home_input_label),
                style = MaterialTheme.typography.titleSmall,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (url.isNotEmpty()) {
                TextButton(
                    onClick = { onUrlChange("") },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_clear),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = url,
            onValueChange = onUrlChange,
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = stringResource(R.string.home_url_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant.copy(alpha = 0.75f),
                )
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = scheme.onSurface),
            minLines = 3,
            maxLines = 5,
            isError = error != null,
            shape = RoundedCornerShape(18.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            trailingIcon = {
                IconButton(
                    onClick = { clipboard.getText()?.text?.let(onPaste) },
                    enabled = !analyzing,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = stringResource(R.string.cd_paste),
                        tint = scheme.primary,
                    )
                }
            },
            supportingText = {
                Text(
                    text = error ?: stringResource(R.string.home_input_helper),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) scheme.error else scheme.onSurfaceVariant,
                )
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = scheme.primary,
                unfocusedBorderColor = colors.hairline,
                errorBorderColor = scheme.error,
                cursorColor = scheme.primary,
                errorCursorColor = scheme.error,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                errorContainerColor = Color.Transparent,
            ),
        )
        Spacer(Modifier.height(10.dp))
        NazzilButton(
            text = stringResource(R.string.home_analyze),
            onClick = onSubmit,
            enabled = url.isNotBlank() && !analyzing,
            loading = analyzing,
            icon = Icons.Rounded.AutoAwesome,
        )
        if (analyzing) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(R.string.home_analyzing),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun FeatureGrid() {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureItem(Icons.Rounded.Public, stringResource(R.string.feature_sites), Modifier.weight(1f))
            FeatureItem(Icons.Rounded.HighQuality, stringResource(R.string.feature_quality), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FeatureItem(Icons.Rounded.Subtitles, stringResource(R.string.feature_subs), Modifier.weight(1f))
            FeatureItem(Icons.Rounded.SkipNext, stringResource(R.string.feature_sponsor), Modifier.weight(1f))
        }
    }
}

@Composable
private fun FeatureItem(icon: ImageVector, label: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = scheme.surface.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, colors.hairline.copy(alpha = 0.8f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = scheme.secondary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ActiveDownloadCard(task: DownloadTask, onOpenDownloads: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    NazzilCard(onClick = onOpenDownloads, contentPadding = PaddingValues(14.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RemoteThumbnail(
                url = task.thumbnail,
                modifier = Modifier
                    .width(76.dp)
                    .height(54.dp),
                shape = RoundedCornerShape(14.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PulsingDot()
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            if (task.status == TaskStatus.PROCESSING) R.string.home_active_processing
                            else R.string.home_active_title
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = task.title.ifBlank { task.url },
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(7.dp))
                if (task.status == TaskStatus.PROCESSING) {
                    LinearProgressIndicator(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = scheme.primary,
                        trackColor = scheme.surfaceVariant,
                    )
                } else {
                    LinearProgressIndicator(
                        progress = { (task.progress / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = scheme.primary,
                        trackColor = scheme.surfaceVariant,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val remaining = formatEta(task.etaSeconds).takeIf { it.isNotEmpty() }
                        ?.let { stringResource(R.string.home_eta_left, ltrIsolated(it)) }
                    val meta = buildList {
                        add(ltrIsolated(formatPercent(task.progress)))
                        formatSpeed(task.speedBytesPerSec).takeIf { it.isNotEmpty() }?.let { add(ltrIsolated(it)) }
                        remaining?.let(::add)
                    }.joinToString(" · ")
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_active_open),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.onAccentSoft,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun PulsingDot() {
    val transition = rememberInfiniteTransition(label = "activePulse")
    val pulse by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "activePulseAlpha",
    )
    Box(
        Modifier
            .size(8.dp)
            .alpha(pulse)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
    )
}

@Composable
private fun RecentSection(
    recent: List<DownloadTask>,
    onOpenRecent: (DownloadTask) -> Unit,
    onShowAll: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(
            text = stringResource(R.string.home_recent_title),
            trailing = if (recent.isNotEmpty()) {
                {
                    TextButton(
                        onClick = onShowAll,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.home_recent_all),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            } else null,
        )
        if (recent.isEmpty()) {
            EmptyRecentCard()
        } else {
            recent.forEach { task ->
                RecentCard(task = task, onClick = { onOpenRecent(task) })
            }
        }
    }
}

@Composable
private fun EmptyRecentCard() {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    NazzilCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(colors.accentSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.DownloadDone,
                    contentDescription = null,
                    tint = colors.onAccentSoft,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.home_recent_empty_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.onSurface,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_recent_empty_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RecentCard(task: DownloadTask, onClick: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    NazzilCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RemoteThumbnail(
                url = task.thumbnail,
                modifier = Modifier
                    .width(88.dp)
                    .height(58.dp),
                shape = RoundedCornerShape(14.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title.ifBlank { task.url },
                    style = MaterialTheme.typography.titleSmall,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (task.qualityLabel.isNotBlank()) {
                        QualityBadge(text = task.qualityLabel)
                    }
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
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onClick,
                shape = CircleShape,
                color = colors.accentSoft,
                contentColor = colors.onAccentSoft,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.cd_open_task),
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrivacyNote() {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = scheme.onSurfaceVariant.copy(alpha = 0.8f),
            modifier = Modifier
                .padding(top = 2.dp)
                .size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.home_privacy),
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
