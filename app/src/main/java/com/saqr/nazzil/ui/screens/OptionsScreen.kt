package com.saqr.nazzil.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.saqr.nazzil.R
import com.saqr.nazzil.engine.AudioFormat
import com.saqr.nazzil.engine.Container
import com.saqr.nazzil.engine.DownloadArgsBuilder
import com.saqr.nazzil.engine.DownloadOptions
import com.saqr.nazzil.engine.QualityPreset
import com.saqr.nazzil.engine.Recode
import com.saqr.nazzil.engine.SponsorMode
import com.saqr.nazzil.engine.SubConvert
import com.saqr.nazzil.ui.components.ChipGroup
import com.saqr.nazzil.ui.components.DropdownOption
import com.saqr.nazzil.ui.components.HelperText
import com.saqr.nazzil.ui.components.MultiChipGroup
import com.saqr.nazzil.ui.components.NazzilButton
import com.saqr.nazzil.ui.components.NazzilCard
import com.saqr.nazzil.ui.components.TemplatePreview
import com.saqr.nazzil.ui.components.NazzilTopBar
import com.saqr.nazzil.ui.components.NumberField
import com.saqr.nazzil.ui.components.OptionSection
import com.saqr.nazzil.ui.components.OptionTextField
import com.saqr.nazzil.ui.components.SwitchOption
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import kotlin.math.roundToInt

private val sponsorCategoryKeys = listOf(
    "sponsor",
    "selfpromo",
    "interaction",
    "intro",
    "outro",
    "music_offtopic",
    "preview",
    "filler",
)

@Composable
fun OptionsScreen(
    draft: DownloadOptions,
    hasPlaylist: Boolean,
    cookiesName: String?,
    onUpdate: ((DownloadOptions) -> DownloadOptions) -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme

    val containerLabels = listOf(
        stringResource(R.string.options_container_auto),
        "MP4",
        "MKV",
        "WEBM",
    )
    val recodeLabels = listOf(
        stringResource(R.string.options_recode_none),
        "MP4",
        "MKV",
        "WEBM",
    )
    val convertLabels = listOf(
        stringResource(R.string.options_convert_subs_none),
        "SRT",
        "VTT",
        "ASS",
        "LRC",
    )
    val audioFormatBestLabel = stringResource(R.string.options_audio_format_best)
    val audioFormatOptions = AudioFormat.entries.map { fmt ->
        fmt to if (fmt == AudioFormat.BEST) audioFormatBestLabel else fmt.displayName
    }
    val sponsorModeOptions = listOf(
        SponsorMode.OFF to stringResource(R.string.options_sponsor_mode_off),
        SponsorMode.MARK to stringResource(R.string.options_sponsor_mode_mark),
        SponsorMode.REMOVE to stringResource(R.string.options_sponsor_mode_remove),
    )
    val sponsorCategoryOptions = listOf(
        sponsorCategoryKeys[0] to stringResource(R.string.options_sponsor_cat_sponsor),
        sponsorCategoryKeys[1] to stringResource(R.string.options_sponsor_cat_selfpromo),
        sponsorCategoryKeys[2] to stringResource(R.string.options_sponsor_cat_interaction),
        sponsorCategoryKeys[3] to stringResource(R.string.options_sponsor_cat_intro),
        sponsorCategoryKeys[4] to stringResource(R.string.options_sponsor_cat_outro),
        sponsorCategoryKeys[5] to stringResource(R.string.options_sponsor_cat_music_offtopic),
        sponsorCategoryKeys[6] to stringResource(R.string.options_sponsor_cat_preview),
        sponsorCategoryKeys[7] to stringResource(R.string.options_sponsor_cat_filler),
    )

    val audioMode = draft.extractAudio ||
        draft.quality == QualityPreset.AUDIO_MP3 ||
        draft.quality == QualityPreset.AUDIO_M4A
    val templatePreview = DownloadArgsBuilder.sanitizeTemplate(draft.outputTemplate)

    Scaffold(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        containerColor = Color.Transparent,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            NazzilTopBar(
                title = stringResource(R.string.options_title),
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 8.dp),
                actions = {
                    TextButton(onClick = onReset) {
                        Text(
                            text = stringResource(R.string.options_reset),
                            color = colors.primary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = colors.surface,
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                shadowElevation = 12.dp,
            ) {
                Column(
                    modifier = Modifier
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                ) {
                    NazzilButton(
                        text = stringResource(R.string.options_done),
                        onClick = onDone,
                        icon = Icons.Rounded.Check,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
    ) { inner ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(inner),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Audio & video
            item(key = "audio_video") {
                OptionSection(
                    title = stringResource(R.string.options_section_audio_video),
                    icon = Icons.Rounded.MusicNote,
                ) {
                    DropdownOption(
                        label = stringResource(R.string.options_container),
                        options = containerLabels,
                        selectedIndex = draft.container.ordinal,
                        onSelect = { index ->
                            onUpdate { it.copy(container = Container.entries[index]) }
                        },
                    )
                    DropdownOption(
                        label = stringResource(R.string.options_recode),
                        options = recodeLabels,
                        selectedIndex = draft.recode.ordinal,
                        onSelect = { index ->
                            onUpdate { it.copy(recode = Recode.entries[index]) }
                        },
                        helper = stringResource(R.string.options_recode_helper),
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_extract_audio),
                        description = stringResource(R.string.options_extract_audio_desc),
                        checked = audioMode,
                        onCheckedChange = { checked ->
                            onUpdate { o ->
                                if (checked) {
                                    o.copy(
                                        extractAudio = true,
                                        quality = when {
                                            o.quality == QualityPreset.AUDIO_MP3 || o.quality == QualityPreset.AUDIO_M4A -> o.quality
                                            o.audioFormat == AudioFormat.M4A -> QualityPreset.AUDIO_M4A
                                            else -> QualityPreset.AUDIO_MP3
                                        },
                                    )
                                } else {
                                    o.copy(
                                        extractAudio = false,
                                        quality = if (o.quality == QualityPreset.AUDIO_MP3 || o.quality == QualityPreset.AUDIO_M4A) {
                                            QualityPreset.BEST
                                        } else {
                                            o.quality
                                        },
                                    )
                                }
                            }
                        },
                    )
                    AnimatedVisibility(visible = audioMode) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = stringResource(R.string.options_audio_format),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            ChipGroup(
                                options = audioFormatOptions,
                                selected = draft.audioFormat,
                                onSelect = { fmt ->
                                    onUpdate { o ->
                                        o.copy(
                                            extractAudio = true,
                                            audioFormat = fmt,
                                            quality = when {
                                                o.quality == QualityPreset.AUDIO_MP3 || o.quality == QualityPreset.AUDIO_M4A ->
                                                    if (fmt == AudioFormat.M4A) QualityPreset.AUDIO_M4A else QualityPreset.AUDIO_MP3
                                                else -> o.quality
                                            },
                                        )
                                    }
                                },
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(R.string.options_audio_quality),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (draft.audioQuality <= 0) {
                                        stringResource(R.string.options_audio_quality_value_best)
                                    } else {
                                        stringResource(R.string.options_audio_quality_value, draft.audioQuality)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = colors.primary,
                                )
                            }
                            Slider(
                                value = draft.audioQuality.coerceIn(0, 10).toFloat(),
                                onValueChange = { value ->
                                    onUpdate { it.copy(audioQuality = value.roundToInt().coerceIn(0, 10)) }
                                },
                                valueRange = 0f..10f,
                                steps = 9,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            HelperText(stringResource(R.string.options_audio_quality_helper))
                        }
                    }
                    OptionTextField(
                        value = draft.customFormatExpr,
                        onValueChange = { raw ->
                            onUpdate {
                                it.copy(
                                    customFormatExpr = raw.take(MAX_FORMAT_EXPR),
                                    quality = QualityPreset.CUSTOM,
                                    selectedFormatId = null,
                                    selectedFormatVideoOnly = false,
                                )
                            }
                        },
                        label = stringResource(R.string.options_custom_format),
                        placeholder = stringResource(R.string.options_custom_format_placeholder),
                        helper = stringResource(R.string.options_custom_format_helper),
                        singleLine = true,
                        ltr = true,
                    )
                }
            }

            // 2. Subtitles
            item(key = "subtitles") {
                OptionSection(
                    title = stringResource(R.string.options_section_subtitles),
                    icon = Icons.Rounded.Subtitles,
                ) {
                    SwitchOption(
                        title = stringResource(R.string.options_write_subs),
                        description = stringResource(R.string.options_write_subs_desc),
                        checked = draft.writeSubs,
                        onCheckedChange = { checked -> onUpdate { it.copy(writeSubs = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_write_auto_subs),
                        description = stringResource(R.string.options_write_auto_subs_desc),
                        checked = draft.writeAutoSubs,
                        onCheckedChange = { checked -> onUpdate { it.copy(writeAutoSubs = checked) } },
                    )
                    OptionTextField(
                        value = draft.subLangs,
                        onValueChange = { raw -> onUpdate { it.copy(subLangs = raw.take(128)) } },
                        label = stringResource(R.string.options_sub_langs),
                        placeholder = stringResource(R.string.options_sub_langs_placeholder),
                        helper = stringResource(R.string.options_sub_langs_helper),
                        singleLine = true,
                        ltr = true,
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_embed_subs),
                        description = stringResource(R.string.options_embed_subs_desc),
                        checked = draft.embedSubs,
                        onCheckedChange = { checked -> onUpdate { it.copy(embedSubs = checked) } },
                    )
                    DropdownOption(
                        label = stringResource(R.string.options_convert_subs),
                        options = convertLabels,
                        selectedIndex = draft.convertSubs.ordinal,
                        onSelect = { index -> onUpdate { it.copy(convertSubs = SubConvert.entries[index]) } },
                    )
                }
            }

            // 3. Thumbnail & metadata
            item(key = "image_meta") {
                OptionSection(
                    title = stringResource(R.string.options_section_image_meta),
                    icon = Icons.Rounded.Image,
                ) {
                    SwitchOption(
                        title = stringResource(R.string.options_write_thumbnail),
                        description = stringResource(R.string.options_write_thumbnail_desc),
                        checked = draft.writeThumbnail,
                        onCheckedChange = { checked -> onUpdate { it.copy(writeThumbnail = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_embed_thumbnail),
                        description = stringResource(R.string.options_embed_thumbnail_desc),
                        checked = draft.embedThumbnail,
                        onCheckedChange = { checked -> onUpdate { it.copy(embedThumbnail = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_embed_metadata),
                        description = stringResource(R.string.options_embed_metadata_desc),
                        checked = draft.embedMetadata,
                        onCheckedChange = { checked -> onUpdate { it.copy(embedMetadata = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_write_info_json),
                        description = stringResource(R.string.options_write_info_json_desc),
                        checked = draft.writeInfoJson,
                        onCheckedChange = { checked -> onUpdate { it.copy(writeInfoJson = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_embed_chapters),
                        description = stringResource(R.string.options_embed_chapters_desc),
                        checked = draft.embedChapters,
                        onCheckedChange = { checked -> onUpdate { it.copy(embedChapters = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_split_chapters),
                        description = stringResource(R.string.options_split_chapters_desc),
                        checked = draft.splitChapters,
                        onCheckedChange = { checked -> onUpdate { it.copy(splitChapters = checked) } },
                    )
                }
            }

            // 4. SponsorBlock
            item(key = "sponsorblock") {
                OptionSection(
                    title = stringResource(R.string.options_section_sponsor),
                    icon = Icons.Rounded.FastForward,
                ) {
                    ChipGroup(
                        options = sponsorModeOptions,
                        selected = draft.sponsorMode,
                        onSelect = { mode -> onUpdate { it.copy(sponsorMode = mode) } },
                    )
                    HelperText(
                        stringResource(
                            when (draft.sponsorMode) {
                                SponsorMode.OFF -> R.string.options_sponsor_helper_off
                                SponsorMode.MARK -> R.string.options_sponsor_helper_mark
                                SponsorMode.REMOVE -> R.string.options_sponsor_helper_remove
                            },
                        ),
                    )
                    Text(
                        text = stringResource(R.string.options_sponsor_categories),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    MultiChipGroup(
                        options = sponsorCategoryOptions,
                        selected = draft.sponsorCategories.toSet(),
                        enabled = draft.sponsorMode != SponsorMode.OFF,
                        onToggle = { category ->
                            onUpdate { o ->
                                val next = if (category in o.sponsorCategories) {
                                    o.sponsorCategories - category
                                } else {
                                    o.sponsorCategories + category
                                }
                                o.copy(sponsorCategories = sponsorCategoryKeys.filter { it in next })
                            }
                        },
                    )
                    if (draft.sponsorMode == SponsorMode.OFF) {
                        HelperText(stringResource(R.string.options_sponsor_categories_off_hint))
                    }
                }
            }

            // 5. Playlist & files
            item(key = "playlist_files") {
                OptionSection(
                    title = stringResource(R.string.options_section_playlist_files),
                    icon = Icons.Rounded.PlaylistPlay,
                ) {
                    if (hasPlaylist) {
                        SwitchOption(
                            title = stringResource(R.string.options_playlist_folder),
                            description = stringResource(R.string.options_playlist_folder_desc),
                            checked = draft.playlistFolder,
                            onCheckedChange = { checked -> onUpdate { it.copy(playlistFolder = checked) } },
                        )
                        SwitchOption(
                            title = stringResource(R.string.options_playlist_reverse),
                            description = stringResource(R.string.options_playlist_reverse_desc),
                            checked = draft.playlistReverse,
                            onCheckedChange = { checked -> onUpdate { it.copy(playlistReverse = checked) } },
                        )
                    }
                    SwitchOption(
                        title = stringResource(R.string.options_download_archive),
                        description = stringResource(R.string.options_download_archive_desc),
                        checked = draft.downloadArchive,
                        onCheckedChange = { checked -> onUpdate { it.copy(downloadArchive = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_no_overwrites),
                        description = stringResource(R.string.options_no_overwrites_desc),
                        checked = draft.noOverwrites,
                        onCheckedChange = { checked -> onUpdate { it.copy(noOverwrites = checked) } },
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_restrict_filenames),
                        description = stringResource(R.string.options_restrict_filenames_desc),
                        checked = draft.restrictFilenames,
                        onCheckedChange = { checked -> onUpdate { it.copy(restrictFilenames = checked) } },
                    )
                    OptionTextField(
                        value = draft.outputTemplate,
                        onValueChange = { raw -> onUpdate { it.copy(outputTemplate = raw.take(256)) } },
                        label = stringResource(R.string.options_output_template),
                        placeholder = stringResource(R.string.options_output_template_placeholder),
                        helper = stringResource(R.string.options_output_template_helper),
                        singleLine = true,
                        ltr = true,
                    )
                    HelperText(stringResource(R.string.options_output_template_preview))
                    TemplatePreview(text = templatePreview)
                }
            }

            // 6. Network & performance
            item(key = "network") {
                OptionSection(
                    title = stringResource(R.string.options_section_network),
                    icon = Icons.Rounded.Speed,
                ) {
                    OptionTextField(
                        value = draft.downloadSections,
                        onValueChange = { raw -> onUpdate { it.copy(downloadSections = raw.take(256)) } },
                        label = stringResource(R.string.options_download_sections),
                        placeholder = stringResource(R.string.options_download_sections_placeholder),
                        helper = stringResource(R.string.options_download_sections_helper),
                        singleLine = true,
                        ltr = true,
                    )
                    NumberField(
                        value = draft.maxFilesizeMb,
                        onValueChange = { value -> onUpdate { it.copy(maxFilesizeMb = value) } },
                        label = stringResource(R.string.options_max_filesize),
                        placeholder = stringResource(R.string.options_max_filesize_placeholder),
                        helper = stringResource(R.string.options_max_filesize_helper),
                        trailingText = stringResource(R.string.options_unit_mb),
                    )
                    NumberField(
                        value = draft.concurrentFragments,
                        onValueChange = { value -> onUpdate { it.copy(concurrentFragments = value) } },
                        label = stringResource(R.string.options_concurrent_fragments),
                        placeholder = stringResource(R.string.options_concurrent_fragments_placeholder),
                        helper = stringResource(R.string.options_concurrent_fragments_helper),
                        trailingText = stringResource(R.string.options_unit_x),
                    )
                    NumberField(
                        value = draft.limitRateKib,
                        onValueChange = { value -> onUpdate { it.copy(limitRateKib = value) } },
                        label = stringResource(R.string.options_limit_rate),
                        placeholder = stringResource(R.string.options_limit_rate_placeholder),
                        helper = stringResource(R.string.options_limit_rate_helper),
                        trailingText = stringResource(R.string.options_unit_kib),
                    )
                    NumberField(
                        value = draft.retries,
                        onValueChange = { value -> onUpdate { it.copy(retries = value ?: DEFAULT_RETRIES) } },
                        label = stringResource(R.string.options_retries),
                        helper = stringResource(R.string.options_retries_helper),
                        emptyValue = DEFAULT_RETRIES,
                    )
                    OptionTextField(
                        value = draft.proxy,
                        onValueChange = { raw -> onUpdate { it.copy(proxy = raw.take(256).trim()) } },
                        label = stringResource(R.string.options_proxy),
                        placeholder = stringResource(R.string.options_proxy_placeholder),
                        helper = stringResource(R.string.options_proxy_helper),
                        singleLine = true,
                        ltr = true,
                    )
                    SwitchOption(
                        title = stringResource(R.string.options_use_aria2),
                        description = stringResource(R.string.options_use_aria2_desc),
                        checked = draft.useAria2,
                        onCheckedChange = { checked -> onUpdate { it.copy(useAria2 = checked) } },
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceVariant.copy(alpha = 0.55f))
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = colors.onSecondaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.options_cookies_label),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = colors.onSurface,
                            )
                            Text(
                                text = if (cookiesName.isNullOrBlank()) {
                                    stringResource(R.string.options_cookies_none)
                                } else {
                                    stringResource(R.string.options_cookies_active, cookiesName)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (cookiesName.isNullOrBlank()) colors.onSurfaceVariant else colors.secondary,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                            HelperText(stringResource(R.string.options_cookies_helper))
                        }
                    }
                    OptionTextField(
                        value = draft.extraArgs,
                        onValueChange = { raw -> onUpdate { it.copy(extraArgs = raw.take(1024)) } },
                        label = stringResource(R.string.options_extra_args),
                        placeholder = stringResource(R.string.options_extra_args_placeholder),
                        helper = stringResource(R.string.options_extra_args_helper),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4,
                        ltr = true,
                    )
                }
            }
        }
    }
}

private const val MAX_FORMAT_EXPR = 512
private const val DEFAULT_RETRIES = 10
