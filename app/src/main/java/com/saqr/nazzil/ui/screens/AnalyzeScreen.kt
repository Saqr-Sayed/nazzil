package com.saqr.nazzil.ui.screens

import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.saqr.nazzil.R
import com.saqr.nazzil.downloads.PermissionRules
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.ErrorCode
import com.saqr.nazzil.engine.FormatRow
import com.saqr.nazzil.engine.PlaylistEntry
import com.saqr.nazzil.engine.PlaylistMode
import com.saqr.nazzil.engine.PlaylistRules
import com.saqr.nazzil.engine.QualityPreset
import com.saqr.nazzil.ui.AnalysisState
import com.saqr.nazzil.ui.components.FormatSheet
import com.saqr.nazzil.ui.components.NazzilButton
import com.saqr.nazzil.ui.components.NazzilCard
import com.saqr.nazzil.ui.components.NazzilMark
import com.saqr.nazzil.ui.components.NazzilTopBar
import com.saqr.nazzil.ui.components.PillChip
import com.saqr.nazzil.ui.components.QualityBadge
import com.saqr.nazzil.ui.components.RemoteThumbnail
import com.saqr.nazzil.ui.components.SkeletonBox
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import com.saqr.nazzil.ui.util.formatDuration
import com.saqr.nazzil.ui.util.formatUploadDate
import com.saqr.nazzil.ui.util.formatViews
import com.saqr.nazzil.ui.util.optionsSummary
import com.saqr.nazzil.ui.util.qualityLabel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@StringRes
fun friendlyErrorRes(code: ErrorCode): Int = when (code) {
    ErrorCode.INVALID_URL -> R.string.analyze_error_invalid
    ErrorCode.UNSUPPORTED_URL -> R.string.analyze_error_unsupported
    ErrorCode.VIDEO_UNAVAILABLE -> R.string.analyze_error_unavailable
    ErrorCode.PRIVATE_VIDEO -> R.string.analyze_error_private
    ErrorCode.LOGIN_REQUIRED -> R.string.analyze_error_login
    ErrorCode.GEO_BLOCKED -> R.string.analyze_error_geo
    ErrorCode.FORMAT_UNAVAILABLE -> R.string.analyze_error_format
    ErrorCode.STORAGE_FULL -> R.string.analyze_error_storage_full
    ErrorCode.STORAGE_PERMISSION -> R.string.analyze_error_storage_permission
    ErrorCode.NETWORK -> R.string.analyze_error_network
    ErrorCode.TIMEOUT -> R.string.analyze_error_timeout
    ErrorCode.FFMPEG_ERROR -> R.string.analyze_error_ffmpeg
    ErrorCode.PROCESS_FAILED -> R.string.analyze_error_process_failed
    ErrorCode.ENGINE_INIT -> R.string.analyze_error_engine
    ErrorCode.CANCELLED -> R.string.analyze_error_cancelled
    ErrorCode.UNKNOWN -> R.string.analyze_error_generic
}

@StringRes
private fun playlistModeLabelRes(mode: PlaylistMode): Int = when (mode) {
    PlaylistMode.ALL -> R.string.analyze_playlist_mode_all
    PlaylistMode.CURRENT -> R.string.analyze_playlist_mode_current
    PlaylistMode.SELECTED -> R.string.analyze_playlist_mode_selected
    PlaylistMode.NONE -> R.string.analyze_playlist_mode_all
}

@StringRes
private fun playlistModeHintRes(mode: PlaylistMode): Int = when (mode) {
    PlaylistMode.CURRENT -> R.string.analyze_playlist_hint_current
    PlaylistMode.SELECTED -> R.string.analyze_playlist_hint_selected
    else -> R.string.analyze_playlist_hint_all
}

private data class PresetSpec(val preset: QualityPreset, @StringRes val labelRes: Int)

private val presetSpecs = listOf(
    PresetSpec(QualityPreset.BEST, R.string.analyze_quality_preset_best),
    PresetSpec(QualityPreset.P1080, R.string.analyze_quality_1080),
    PresetSpec(QualityPreset.P720, R.string.analyze_quality_720),
    PresetSpec(QualityPreset.P480, R.string.analyze_quality_480),
    PresetSpec(QualityPreset.AUDIO_MP3, R.string.analyze_quality_mp3),
    PresetSpec(QualityPreset.AUDIO_M4A, R.string.analyze_quality_m4a),
    PresetSpec(QualityPreset.CUSTOM, R.string.analyze_quality_preset_custom),
)

@Composable
fun AnalyzeScreen(
    state: AnalysisState,
    url: String,
    draft: DownloadOptions,
    canDownload: Boolean,
    outputFolder: String,
    messages: Flow<Int>,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onSelectPreset: (QualityPreset) -> Unit,
    onSelectFormat: (FormatRow) -> Unit,
    onClearSelectedFormat: () -> Unit,
    onSetPlaylistMode: (PlaylistMode) -> Unit,
    onToggleEntry: (Int) -> Unit,
    onSelectAllEntries: () -> Unit,
    onSetPlaylistFolder: (Boolean) -> Unit,
    onOpenOptions: () -> Unit,
    onDownload: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val storageMessage = stringResource(R.string.analyze_storage_permission_required)

    LaunchedEffect(messages) {
        messages.collect { res -> snackbarHostState.showSnackbar(context.getString(res)) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (PermissionRules.storageDenied(Build.VERSION.SDK_INT, grants)) {
            scope.launch { snackbarHostState.showSnackbar(storageMessage) }
        } else {
            onDownload()
        }
    }
    val requestDownload: () -> Unit = {
        val missing = PermissionRules.requiredPermissions(Build.VERSION.SDK_INT).filter {
            ContextCompat.checkSelfPermission(context, it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) onDownload() else permissionLauncher.launch(missing.toTypedArray())
    }

    var showFormats by remember(state) { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            NazzilTopBar(
                title = stringResource(R.string.analyze_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        },
        bottomBar = {
            if (state is AnalysisState.Success) {
                DownloadBar(
                    draft = draft,
                    canDownload = canDownload,
                    outputFolder = outputFolder,
                    onRequestDownload = requestDownload,
                )
            }
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { inner ->
        Box(modifier = Modifier.fillMaxSize().padding(inner)) {
            AnimatedContent(
                targetState = state,
                contentKey = { current ->
                    when (current) {
                        AnalysisState.Idle, AnalysisState.Loading -> "loading"
                        is AnalysisState.Failed -> "error"
                        is AnalysisState.Success -> "success"
                    }
                },
                transitionSpec = {
                    (fadeIn(tween(420)) + slideInVertically(tween(420)) { it / 18 }) togetherWith
                        (fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it / 24 })
                },
                label = "analysisState",
            ) { current ->
                when (current) {
                    AnalysisState.Idle, AnalysisState.Loading -> AnalyzeLoading(url = url)
                    is AnalysisState.Failed -> AnalyzeError(state = current, onRetry = onRetry)
                    is AnalysisState.Success -> AnalyzeContent(
                        state = current,
                        draft = draft,
                        outputFolder = outputFolder,
                        onSelectPreset = onSelectPreset,
                        onOpenFormats = { showFormats = true },
                        onSetPlaylistMode = onSetPlaylistMode,
                        onToggleEntry = onToggleEntry,
                        onSelectAllEntries = onSelectAllEntries,
                        onSetPlaylistFolder = onSetPlaylistFolder,
                        onOpenOptions = onOpenOptions,
                    )
                }
            }
        }
    }

    if (showFormats && state is AnalysisState.Success) {
        FormatSheet(
            rows = state.rows,
            draft = draft,
            onSelectFormat = onSelectFormat,
            onClearSelectedFormat = onClearSelectedFormat,
            onDismiss = { showFormats = false },
        )
    }
}

@Composable
private fun AnalyzeLoading(url: String) {
    val host = remember(url) { Uri.parse(url).host?.removePrefix("www.").orEmpty() }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ScanHero(host = host)
        LoadingStatus()
        LoadingQualityPreview()
        LoadingOptionsPreview()
    }
}

@Composable
private fun ScanHero(host: String) {
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    val transition = rememberInfiniteTransition(label = "scanHero")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing)),
        label = "wave",
    )
    val glint by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2400, easing = FastOutSlowInEasing)),
        label = "glint",
    )
    val bob by transition.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "bob",
    )
    val dark = scheme.background.luminance() < 0.5f
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        scheme.primaryContainer,
                        colors.accentSoft,
                        scheme.tertiaryContainer,
                    )
                )
            ),
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val haloRadius = size.minDimension * 0.52f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(scheme.surface.copy(alpha = if (dark) 0.28f else 0.62f), Color.Transparent),
                    center = center,
                    radius = haloRadius,
                ),
                radius = haloRadius,
                center = center,
            )
            val maxRadius = size.minDimension * 0.62f
            repeat(3) { index ->
                val raw = (wave + index / 3f) % 1f
                val radius = maxRadius * (0.32f + raw * 0.68f)
                drawCircle(
                    color = scheme.primary.copy(alpha = (1f - raw) * 0.34f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx()),
                )
            }
            val band = size.width * 0.34f
            val x = -band + (size.width + band * 2f) * glint
            rotate(degrees = -16f, pivot = center) {
                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = if (dark) 0.10f else 0.30f),
                            Color.Transparent,
                        ),
                        startX = x,
                        endX = x + band,
                    ),
                    topLeft = Offset(x, -size.height * 0.5f),
                    size = Size(band, size.height * 2f),
                )
            }
        }
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .graphicsLayer { translationY = bob * 5.dp.toPx() },
        ) {
            NazzilMark(
                modifier = Modifier
                    .shadow(14.dp, RoundedCornerShape(22.dp))
                    .clip(RoundedCornerShape(22.dp)),
                size = 72.dp,
                shape = RoundedCornerShape(22.dp),
            )
        }
        if (host.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = CircleShape,
                color = scheme.surface.copy(alpha = if (dark) 0.82f else 0.88f),
                contentColor = scheme.onSurfaceVariant,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = scheme.primary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = host,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 180.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingStatus() {
    var stage by remember { mutableIntStateOf(0) }
    var showSlow by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(2_400)
        stage = 1
        delay(4_200)
        stage = 2
        delay(3_200)
        showSlow = true
    }
    val scheme = MaterialTheme.colorScheme
    val colors = LocalNazzilColors.current
    val pulse by rememberInfiniteTransition(label = "statusPulse").animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "pulse",
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                Modifier
                    .size(9.dp)
                    .graphicsLayer { alpha = pulse }
                    .background(scheme.primary, CircleShape),
            )
            Text(
                text = stringResource(R.string.analyze_loading_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface,
            )
        }
        CometBar()
        AnimatedContent(
            targetState = stage,
            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(160)) },
            label = "loadingStage",
        ) { current ->
            val textRes = when (current) {
                0 -> R.string.analyze_loading_stage_connect
                1 -> R.string.analyze_loading_stage_extract
                else -> R.string.analyze_loading_stage_wait
            }
            Text(
                text = stringResource(textRes),
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
            )
        }
        AnimatedVisibility(
            visible = showSlow,
            enter = fadeIn(tween(320)) + expandVertically(tween(320)),
            exit = fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.accentSoft)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = stringResource(R.string.analyze_loading_slow_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onAccentSoft,
                )
            }
        }
    }
}

@Composable
private fun CometBar() {
    val scheme = MaterialTheme.colorScheme
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val progress by rememberInfiniteTransition(label = "comet").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(1500, easing = CubicBezierEasing(0.45f, 0.05f, 0.35f, 1f)),
        ),
        label = "cometProgress",
    )
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(scheme.surfaceVariant),
    ) {
        val beam = size.width * 0.38f
        val travel = (size.width + beam) * progress - beam
        val startX = if (rtl) size.width - travel - beam else travel
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, scheme.primary, scheme.tertiary, Color.Transparent),
                startX = startX,
                endX = startX + beam,
            ),
            topLeft = Offset(startX, 0f),
            size = Size(beam, size.height),
        )
    }
}

@Composable
private fun LoadingQualityPreview() {
    val scheme = MaterialTheme.colorScheme
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = scheme.surface,
        border = BorderStroke(1.dp, LocalNazzilColors.current.hairline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBox(Modifier.fillMaxWidth(0.38f).height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(4) {
                    SkeletonBox(
                        modifier = Modifier.height(34.dp).weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    )
                }
            }
            SkeletonBox(Modifier.fillMaxWidth().height(64.dp), shape = RoundedCornerShape(16.dp))
        }
    }
}

@Composable
private fun LoadingOptionsPreview() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, LocalNazzilColors.current.hairline),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SkeletonBox(Modifier.size(40.dp), shape = RoundedCornerShape(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SkeletonBox(Modifier.fillMaxWidth(0.72f).height(14.dp))
                SkeletonBox(Modifier.fillMaxWidth(0.45f).height(12.dp))
            }
        }
    }
}

@Composable
private fun AnalyzeError(state: AnalysisState.Failed, onRetry: () -> Unit) {
    var expanded by remember(state) { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(84.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.errorContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(40.dp),
            )
        }
        Spacer(Modifier.height(22.dp))
        Text(
            text = stringResource(R.string.analyze_error_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = stringResource(friendlyErrorRes(state.code)),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 6.dp),
        )
        Spacer(Modifier.height(26.dp))
        NazzilButton(
            text = stringResource(R.string.analyze_error_retry),
            onClick = onRetry,
            icon = Icons.Rounded.Refresh,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        TextButton(onClick = { expanded = !expanded }) {
            Text(
                text = stringResource(
                    if (expanded) R.string.analyze_error_hide_details else R.string.analyze_error_show_details,
                ),
                color = MaterialTheme.colorScheme.secondary,
            )
        }
        AnimatedVisibility(visible = expanded) {
            NazzilCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = state.detail.ifBlank { "—" },
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun DownloadBar(
    draft: DownloadOptions,
    canDownload: Boolean,
    outputFolder: String,
    onRequestDownload: () -> Unit,
) {
    val hint: String
    val hintIsError: Boolean
    when {
        draft.playlistMode == PlaylistMode.SELECTED && draft.playlistItems.isEmpty() -> {
            hint = stringResource(R.string.analyze_select_at_least_one)
            hintIsError = true
        }
        draft.playlistMode == PlaylistMode.SELECTED -> {
            hint = stringResource(R.string.analyze_selected_count_hint, draft.playlistItems.size)
            hintIsError = false
        }
        draft.playlistMode == PlaylistMode.ALL -> {
            hint = stringResource(R.string.analyze_playlist_hint_all)
            hintIsError = false
        }
        draft.playlistMode == PlaylistMode.CURRENT -> {
            hint = stringResource(R.string.analyze_playlist_hint_current)
            hintIsError = false
        }
        else -> {
            hint = stringResource(R.string.analyze_download_hint_folder, "Download/$outputFolder")
            hintIsError = false
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        shadowElevation = 12.dp,
    ) {
        Column(
            modifier = Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
        ) {
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = if (hintIsError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(bottom = 8.dp),
            )
            NazzilButton(
                text = stringResource(R.string.analyze_download_now),
                onClick = onRequestDownload,
                enabled = canDownload,
                icon = Icons.Rounded.Download,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun AnalyzeContent(
    state: AnalysisState.Success,
    draft: DownloadOptions,
    outputFolder: String,
    onSelectPreset: (QualityPreset) -> Unit,
    onOpenFormats: () -> Unit,
    onSetPlaylistMode: (PlaylistMode) -> Unit,
    onToggleEntry: (Int) -> Unit,
    onSelectAllEntries: () -> Unit,
    onSetPlaylistFolder: (Boolean) -> Unit,
    onOpenOptions: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "hero") { MediaHero(state) }
        if (state.isPlaylist) {
            item(key = "playlist") {
                PlaylistCard(
                    success = state,
                    draft = draft,
                    onSetPlaylistMode = onSetPlaylistMode,
                    onToggleEntry = onToggleEntry,
                    onSelectAllEntries = onSelectAllEntries,
                    onSetPlaylistFolder = onSetPlaylistFolder,
                )
            }
        }
        item(key = "quality") {
            QualityCard(
                draft = draft,
                rows = state.rows,
                onSelectPreset = onSelectPreset,
                onOpenFormats = onOpenFormats,
            )
        }
        item(key = "options") {
            OptionsSummaryCard(draft = draft, onOpenOptions = onOpenOptions)
        }
        item(key = "folder") { OutputFolderRow(outputFolder = outputFolder) }
    }
}

@Composable
private fun prettySource(key: String?): String? {
    val raw = key?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return when (raw.lowercase()) {
        "youtube" -> "YouTube"
        "vimeo" -> "Vimeo"
        "soundcloud" -> "SoundCloud"
        "twitter" -> "X"
        "tiktok" -> "TikTok"
        "instagram" -> "Instagram"
        "facebook" -> "Facebook"
        "twitch" -> "Twitch"
        "reddit" -> "Reddit"
        "dailymotion" -> "Dailymotion"
        else -> raw.replace('_', ' ').split(' ').filter { it.isNotEmpty() }.joinToString(" ") { word ->
            word.replaceFirstChar { it.uppercase() }
        }
    }
}

@Composable
private fun MediaHero(state: AnalysisState.Success) {
    val info = state.info
    val colors = MaterialTheme.colorScheme
    val entriesCount = info.entries.size
    val live = info.is_live || info.live_status == "is_live"
    val upcoming = info.live_status == "is_upcoming"
    val thumbUrl = info.thumbnail?.takeIf { it.isNotBlank() } ?: info.thumbnails.lastOrNull()?.url

    NazzilCard(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) {
        Box(modifier = Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            RemoteThumbnail(
                url = thumbUrl,
                modifier = Modifier.fillMaxSize(),
                shape = RectangleShape,
            )
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f)))),
            )
            prettySource(info.extractor_key)?.let { source ->
                HeroBadge(
                    text = source,
                    container = colors.surface.copy(alpha = 0.94f),
                    content = colors.onSurface,
                    modifier = Modifier.align(Alignment.TopStart).padding(12.dp),
                )
            }
            Row(
                modifier = Modifier.align(Alignment.BottomStart).padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when {
                    live -> HeroBadge(stringResource(R.string.analyze_live), container = colors.error, content = colors.onError)
                    upcoming -> HeroBadge(stringResource(R.string.analyze_upcoming), container = colors.tertiary, content = colors.onTertiary)
                    (info.duration ?: 0.0) > 0.0 -> HeroBadge(formatDuration(info.duration?.toLong()))
                }
                if (state.isPlaylist) {
                    HeroBadge(
                        text = stringResource(R.string.analyze_playlist_badge, entriesCount),
                        container = colors.primary,
                        content = colors.onPrimary,
                    )
                }
            }
        }
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 16.dp)) {
            Text(
                text = info.title?.takeIf { it.isNotBlank() } ?: state.currentUrl,
                style = MaterialTheme.typography.headlineSmall,
                color = colors.onSurface,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            val channel = info.uploader?.takeIf { it.isNotBlank() } ?: info.channel?.takeIf { it.isNotBlank() }
            if (channel != null) {
                Row(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = colors.secondary,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = channel,
                        style = MaterialTheme.typography.titleSmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            val views = info.view_count?.takeIf { it > 0 }?.let { stringResource(R.string.analyze_views, formatViews(it)) }
            val date = formatUploadDate(info.upload_date)?.let { stringResource(R.string.analyze_date, it) }
            if (views != null || date != null) {
                Row(
                    modifier = Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (views != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = views,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                    if (date != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = date,
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroBadge(
    text: String,
    modifier: Modifier = Modifier,
    container: Color = Color.Black.copy(alpha = 0.66f),
    content: Color = Color.White,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
        color = content,
        maxLines = 1,
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(container)
            .padding(horizontal = 8.dp, vertical = 4.dp),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PlaylistCard(
    success: AnalysisState.Success,
    draft: DownloadOptions,
    onSetPlaylistMode: (PlaylistMode) -> Unit,
    onToggleEntry: (Int) -> Unit,
    onSelectAllEntries: () -> Unit,
    onSetPlaylistFolder: (Boolean) -> Unit,
) {
    val info = success.info
    val entries = info.entries
    val analyzed = entries.size
    val total = info.playlist_count ?: analyzed
    val modes = PlaylistRules.allowedModes(success.isPlaylist, success.watchAndList)
    val mode = draft.playlistMode
    val colors = MaterialTheme.colorScheme
    val nazzil = LocalNazzilColors.current

    NazzilCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlaylistPlay,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    val playlistHeading = success.playlistTitle?.takeIf { it.isNotBlank() }
                        ?: stringResource(R.string.analyze_playlist_title)
                    val countText = stringResource(R.string.analyze_playlist_count, analyzed) +
                        if (total > analyzed) " · " + stringResource(R.string.analyze_playlist_total, total) else ""
                    Text(
                        text = playlistHeading,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = countText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                modes.forEach { m ->
                    PillChip(
                        label = stringResource(playlistModeLabelRes(m)),
                        selected = mode == m,
                        onClick = { onSetPlaylistMode(m) },
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = stringResource(playlistModeHintRes(mode)),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
            )

            if (mode == PlaylistMode.SELECTED) {
                Spacer(Modifier.height(14.dp))
                if (entries.isEmpty()) {
                    Text(
                        text = stringResource(R.string.analyze_playlist_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant,
                    )
                } else {
                    val allSelected = draft.playlistItems.containsAll((1..entries.size).toList())
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.analyze_playlist_selected_count, draft.playlistItems.size, entries.size),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onSelectAllEntries) {
                            Text(
                                text = stringResource(
                                    if (allSelected) R.string.analyze_playlist_clear_all else R.string.analyze_playlist_select_all,
                                ),
                                color = colors.primary,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceVariant.copy(alpha = 0.5f)),
                    ) {
                        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                            itemsIndexed(
                                items = entries,
                                key = { index, entry -> "${index}-${entry.id ?: "entry"}" },
                            ) { index, entry ->
                                PlaylistEntryRow(
                                    position = index + 1,
                                    entry = entry,
                                    checked = (index + 1) in draft.playlistItems,
                                    onToggle = { onToggleEntry(index + 1) },
                                )
                                if (index < entries.lastIndex) {
                                    HorizontalDivider(
                                        color = nazzil.hairline,
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (mode != PlaylistMode.CURRENT) {
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = nazzil.hairline)
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.analyze_playlist_folder),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.analyze_playlist_folder_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Switch(checked = draft.playlistFolder, onCheckedChange = onSetPlaylistFolder)
                }
            }
        }
    }
}

@Composable
private fun PlaylistEntryRow(
    position: Int,
    entry: PlaylistEntry,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = { onToggle() })
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            colors = CheckboxDefaults.colors(
                checkedColor = colors.primary,
                checkmarkColor = colors.onPrimary,
                uncheckedColor = colors.outline,
            ),
        )
        Text(
            text = position.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(22.dp),
        )
        RemoteThumbnail(
            url = entry.thumbnails.lastOrNull()?.url,
            modifier = Modifier.size(width = 62.dp, height = 40.dp),
            shape = RoundedCornerShape(8.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = entry.title?.takeIf { it.isNotBlank() } ?: entry.id ?: "—",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if ((entry.duration ?: 0.0) > 0.0) {
                Text(
                    text = formatDuration(entry.duration?.toLong()),
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun QualityCard(
    draft: DownloadOptions,
    rows: List<FormatRow>,
    onSelectPreset: (QualityPreset) -> Unit,
    onOpenFormats: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val nazzil = LocalNazzilColors.current
    val canPickFormat = rows.isNotEmpty()

    NazzilCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(colors.primary),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.analyze_quality_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                presetSpecs.forEach { spec ->
                    PillChip(
                        label = stringResource(spec.labelRes),
                        selected = draft.quality == spec.preset,
                        enabled = spec.preset != QualityPreset.CUSTOM || canPickFormat,
                        onClick = {
                            if (spec.preset == QualityPreset.CUSTOM) onOpenFormats() else onSelectPreset(spec.preset)
                        },
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(nazzil.accentSoft)
                    .then(if (canPickFormat) Modifier.clickable(onClick = onOpenFormats) else Modifier)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.secondaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.analyze_quality_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = nazzil.onAccentSoft.copy(alpha = 0.75f),
                    )
                    Text(
                        text = qualityLabel(draft, rows),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = nazzil.onAccentSoft,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
                if (canPickFormat) {
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = nazzil.onAccentSoft.copy(alpha = 0.8f),
                    )
                }
            }
            if (!canPickFormat) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.analyze_playlist_quality_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun OptionsSummaryCard(draft: DownloadOptions, onOpenOptions: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    NazzilCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(LocalNazzilColors.current.accentSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = LocalNazzilColors.current.onAccentSoft,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.analyze_options_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onOpenOptions) {
                    Text(
                        text = stringResource(R.string.analyze_options_customize),
                        color = colors.primary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            Text(
                text = optionsSummary(draft),
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
        }
    }
}

@Composable
private fun OutputFolderRow(outputFolder: String) {
    val colors = MaterialTheme.colorScheme
    NazzilCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Folder,
                    contentDescription = null,
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(22.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.analyze_output_folder_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.onSurfaceVariant,
                )
                Text(
                    text = stringResource(R.string.analyze_output_folder_path, outputFolder),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                    modifier = Modifier.padding(top = 2.dp),
                )
                Text(
                    text = stringResource(R.string.analyze_output_folder_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}
