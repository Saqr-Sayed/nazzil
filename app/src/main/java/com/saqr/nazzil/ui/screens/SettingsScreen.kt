package com.saqr.nazzil.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.saqr.nazzil.BuildConfig
import com.saqr.nazzil.R
import com.saqr.nazzil.data.AppSettings
import com.saqr.nazzil.data.AppTheme
import com.saqr.nazzil.data.OutputFolder
import com.saqr.nazzil.ui.UpdateUiState
import com.saqr.nazzil.ui.components.BrandLockup
import com.saqr.nazzil.ui.components.DropdownOption
import com.saqr.nazzil.ui.components.EngineBadge
import com.saqr.nazzil.ui.components.FieldLabel
import com.saqr.nazzil.ui.components.HelperText
import com.saqr.nazzil.ui.components.NazzilButton
import com.saqr.nazzil.ui.components.NazzilCard
import com.saqr.nazzil.ui.components.OptionTextField
import com.saqr.nazzil.ui.components.SwitchOption
import com.saqr.nazzil.ui.components.TemplateBlockEditor
import com.saqr.nazzil.ui.theme.LocalNazzilColors
import com.saqr.nazzil.ui.util.ltrIsolated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

private const val CUSTOM_FOLDER_KEY = "__custom__"
private val presetFolders = listOf("Nazzil", "Nazzil/Video", "Nazzil/Audio")

private data class LicenseEntry(val titleRes: Int, val asset: String)

private val appLicense = LicenseEntry(R.string.settings_license_app, "licenses/GPL-3.0.txt")

@Composable
fun SettingsScreen(
    settings: AppSettings,
    engineVersion: String?,
    updateState: UpdateUiState,
    updatesBlocked: Boolean,
    messages: Flow<Int>,
    onSetTheme: (AppTheme) -> Unit,
    onSetLanguage: (String) -> Unit,
    onSetOutputFolder: (String) -> Unit,
    onSetMaxConcurrent: (Int) -> Unit,
    onSetDefaultTemplate: (String) -> Unit,
    onSetUpdateChannel: (String) -> Unit,
    onSetAutoUpdate: (Boolean) -> Unit,
    onUpdateEngine: () -> Unit,
    onPickCookies: (Uri) -> Unit,
    onClearCookies: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var license by remember { mutableStateOf<LicenseEntry?>(null) }

    var customFolderMode by rememberSaveable {
        mutableStateOf(settings.outputFolder !in presetFolders)
    }
    var customFolderText by rememberSaveable { mutableStateOf(settings.outputFolder) }
    var templateText by rememberSaveable { mutableStateOf(settings.defaultTemplate) }

    val pickCookiesLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) onPickCookies(uri)
    }

    LaunchedEffect(messages) {
        messages.collect { resId -> snackbarHostState.showSnackbar(context.getString(resId)) }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                SettingsHeader()
            }

            item(key = "appearance") {
                SettingsSection(
                    title = stringResource(R.string.settings_section_appearance_language),
                    icon = Icons.Rounded.Palette,
                ) {
                    FieldLabel(
                        text = stringResource(R.string.settings_theme_label),
                        icon = Icons.Rounded.Tune,
                    )
                    ThemeSelector(selected = settings.theme, onSelect = onSetTheme)
                    HelperText(stringResource(R.string.settings_theme_helper))
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = LocalNazzilColors.current.hairline,
                    )
                    FieldLabel(
                        text = stringResource(R.string.settings_language_label),
                        icon = Icons.Rounded.Translate,
                    )
                    LanguageSelector(selected = settings.language, onSelect = onSetLanguage)
                    HelperText(stringResource(R.string.settings_language_helper))
                }
            }

            item(key = "storage") {
                SettingsSection(
                    title = stringResource(R.string.settings_section_storage),
                    icon = Icons.Rounded.Folder,
                ) {
                    DropdownOption(
                        label = stringResource(R.string.settings_folder_label),
                        options = presetFolders.map { "Download/$it" } + stringResource(R.string.settings_folder_custom),
                        selectedIndex = if (customFolderMode) presetFolders.size else presetFolders.indexOf(settings.outputFolder).coerceAtLeast(0),
                        onSelect = { index ->
                            if (index == presetFolders.size) {
                                customFolderMode = true
                                if (customFolderText.isBlank()) customFolderText = settings.outputFolder
                                onSetOutputFolder(customFolderText)
                            } else {
                                customFolderMode = false
                                onSetOutputFolder(presetFolders[index])
                            }
                        },
                        labelIcon = Icons.Rounded.FolderOpen,
                    )
                    if (customFolderMode) {
                        OptionTextField(
                            value = customFolderText,
                            onValueChange = { value ->
                                val clipped = value.take(64)
                                customFolderText = clipped
                                onSetOutputFolder(clipped)
                            },
                            label = stringResource(R.string.settings_folder_custom_label),
                            placeholder = stringResource(R.string.settings_folder_custom_placeholder),
                            helper = stringResource(R.string.settings_folder_custom_helper),
                            ltr = true,
                        )
                    }
                    val effectiveFolder = if (customFolderMode) {
                        OutputFolder.sanitize(customFolderText)
                    } else {
                        OutputFolder.sanitize(settings.outputFolder)
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(
                                    R.string.settings_folder_path,
                                    ltrIsolated("Download/$effectiveFolder"),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                    HelperText(stringResource(R.string.settings_folder_helper))
                }
            }

            item(key = "downloads") {
                SettingsSection(
                    title = stringResource(R.string.settings_section_downloads),
                    icon = Icons.Rounded.Download,
                ) {
                    FieldLabel(
                        text = stringResource(R.string.settings_concurrent_label),
                        icon = Icons.Rounded.Layers,
                    )
                    ChoiceTiles(
                        options = listOf(1 to "1", 2 to "2", 3 to "3"),
                        selected = settings.maxConcurrent,
                        onSelect = onSetMaxConcurrent,
                    )
                    HelperText(stringResource(R.string.settings_concurrent_helper))
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = LocalNazzilColors.current.hairline,
                    )
                    TemplateBlockEditor(
                        label = stringResource(R.string.settings_template_label),
                        template = templateText,
                        onTemplateChange = { value ->
                            val clipped = value.take(256)
                            templateText = clipped
                            onSetDefaultTemplate(clipped)
                        },
                        helper = stringResource(R.string.settings_template_helper),
                    )
                }
            }

            item(key = "engine") {
                val running = updateState is UpdateUiState.Running
                val done = updateState as? UpdateUiState.Done
                SettingsSection(
                    title = stringResource(R.string.settings_section_engine),
                    icon = Icons.Rounded.Tune,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        FieldLabel(
                            text = stringResource(R.string.settings_engine_version_label),
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Memory,
                        )
                        EngineBadge(version = engineVersion)
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = LocalNazzilColors.current.hairline,
                    )
                    FieldLabel(
                        text = stringResource(R.string.settings_engine_channel_label),
                        icon = Icons.Rounded.SwapVert,
                    )
                    ChoiceTiles(
                        options = listOf(
                            "stable" to stringResource(R.string.settings_engine_channel_stable),
                            "nightly" to stringResource(R.string.settings_engine_channel_nightly),
                            "master" to stringResource(R.string.settings_engine_channel_master),
                        ),
                        selected = settings.updateChannel,
                        onSelect = onSetUpdateChannel,
                        enabled = !running,
                    )
                    HelperText(stringResource(R.string.settings_engine_channel_helper))
                    SwitchOption(
                        title = stringResource(R.string.settings_engine_auto_update),
                        description = stringResource(R.string.settings_engine_auto_update_helper),
                        checked = settings.autoUpdateEngine,
                        onCheckedChange = onSetAutoUpdate,
                    )
                    NazzilButton(
                        text = stringResource(
                            if (running) R.string.settings_engine_updating else R.string.settings_engine_update,
                        ),
                        onClick = onUpdateEngine,
                        enabled = !running && !updatesBlocked,
                        loading = running,
                        icon = Icons.Rounded.Update,
                    )
                    if (updatesBlocked && !running) {
                        HelperText(stringResource(R.string.settings_engine_blocked))
                    }
                    AnimatedVisibility(visible = done != null) {
                        if (done != null) {
                            val nazzil = LocalNazzilColors.current
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (done.success) nazzil.successContainer else MaterialTheme.colorScheme.errorContainer,
                                contentColor = if (done.success) nazzil.onSuccessContainer else MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(
                                        imageVector = if (done.success) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    val message = if (done.arg != null) {
                                        context.getString(done.messageRes, ltrIsolated(done.arg))
                                    } else {
                                        context.getString(done.messageRes)
                                    }
                                    Text(
                                        text = message,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                    HelperText(stringResource(R.string.settings_engine_note))
                }
            }

            item(key = "cookies") {
                val cookiesName = settings.cookiesName
                SettingsSection(
                    title = stringResource(R.string.settings_section_cookies),
                    icon = Icons.Rounded.Key,
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    start = 12.dp,
                                    end = if (cookiesName != null) 4.dp else 12.dp,
                                    top = if (cookiesName != null) 4.dp else 10.dp,
                                    bottom = if (cookiesName != null) 4.dp else 10.dp,
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (cookiesName != null) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                            Text(
                                text = cookiesName ?: stringResource(R.string.settings_cookies_none),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (cookiesName != null) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (cookiesName != null) {
                                IconButton(onClick = onClearCookies) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = stringResource(R.string.settings_cookies_clear),
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { pickCookiesLauncher.launch(arrayOf("*/*")) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FileOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.settings_cookies_pick),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    HelperText(stringResource(R.string.settings_cookies_helper))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                modifier = Modifier
                                    .padding(top = 1.dp)
                                    .size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.settings_cookies_warning),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }

            item(key = "about") {
                val nazzil = LocalNazzilColors.current
                SettingsSection(
                    title = stringResource(R.string.settings_section_about),
                    icon = Icons.Rounded.Article,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrandLockup(markSize = 40.dp)
                        Spacer(Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.settings_about_version,
                                    BuildConfig.VERSION_NAME,
                                    BuildConfig.VERSION_CODE,
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_about_tagline),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Person,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_about_developer),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(R.string.developer_name),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                    FieldLabel(
                        text = stringResource(R.string.settings_about_licenses),
                        icon = Icons.Rounded.Gavel,
                    )
                    Surface(
                        onClick = { license = appLicense },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Article,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.settings_license_app),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(18.dp)
                                    .rotate(180f),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = nazzil.warningContainer,
                        contentColor = nazzil.onWarningContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_about_disclaimer),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Text(
                                text = stringResource(R.string.settings_about_privacy),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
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

    license?.let { entry ->
        LicenseDialog(entry = entry, onDismiss = { license = null })
    }
}

@Composable
private fun SettingsSection(
    title: String,
    icon: ImageVector,
    content: @Composable ColumnScope.() -> Unit,
) {
    NazzilCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = content,
            )
        }
    }
}

@Composable
private fun <T> ChoiceTiles(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val hairline = LocalNazzilColors.current.hairline
    Row(
        modifier = modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .selectable(
                        selected = isSelected,
                        enabled = enabled,
                        onClick = { onSelect(value) },
                        role = Role.RadioButton,
                    ),
                shape = RoundedCornerShape(16.dp),
                color = when {
                    isSelected -> if (enabled) scheme.primary else scheme.primary.copy(alpha = 0.55f)
                    enabled -> scheme.surfaceVariant.copy(alpha = 0.5f)
                    else -> scheme.surfaceVariant.copy(alpha = 0.3f)
                },
                contentColor = when {
                    isSelected -> scheme.onPrimary
                    enabled -> scheme.onSurface
                    else -> scheme.onSurface.copy(alpha = 0.45f)
                },
                border = if (isSelected) null else BorderStroke(1.dp, hairline),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemeSelector(selected: AppTheme, onSelect: (AppTheme) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val hairline = LocalNazzilColors.current.hairline
    val options = listOf(
        Triple(AppTheme.SYSTEM, R.string.settings_theme_system, Icons.Rounded.BrightnessAuto),
        Triple(AppTheme.LIGHT, R.string.settings_theme_light, Icons.Rounded.LightMode),
        Triple(AppTheme.DARK, R.string.settings_theme_dark, Icons.Rounded.DarkMode),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (theme, labelRes, icon) ->
            val isSelected = theme == selected
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .selectable(selected = isSelected, onClick = { onSelect(theme) }, role = Role.RadioButton),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                border = if (isSelected) null else BorderStroke(1.dp, hairline),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterVertically),
                ) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(24.dp))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageSelector(selected: String, onSelect: (String) -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val hairline = LocalNazzilColors.current.hairline
    val options = listOf(
        "ar" to R.string.settings_language_arabic,
        "en" to R.string.settings_language_english,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { (code, labelRes) ->
            val isSelected = selected == code
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 54.dp)
                    .selectable(selected = isSelected, onClick = { onSelect(code) }, role = Role.RadioButton),
                shape = RoundedCornerShape(16.dp),
                color = if (isSelected) scheme.primary else scheme.surfaceVariant.copy(alpha = 0.5f),
                contentColor = if (isSelected) scheme.onPrimary else scheme.onSurface,
                border = if (isSelected) null else BorderStroke(1.dp, hairline),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Language,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsHeader() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.settings_subtitle),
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
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun LicenseDialog(entry: LicenseEntry, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val content by produceState<String?>(initialValue = null, entry.asset) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                context.assets.open(entry.asset).bufferedReader().use { it.readText() }
            }.getOrDefault("")
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = stringResource(entry.titleRes),
                style = MaterialTheme.typography.titleLarge,
            )
        },
        text = {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth(),
            ) {
                val loaded = content
                if (loaded == null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    }
                } else {
                    SelectionContainer {
                        Text(
                            text = loaded,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 420.dp)
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp),
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 18.sp,
                                textDirection = TextDirection.Ltr,
                                textAlign = TextAlign.Start,
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.settings_license_dialog_close))
            }
        },
    )
}
