@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.gerardo.wurf.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.gerardo.wurf.BuildConfig
import com.gerardo.wurf.R
import com.gerardo.wurf.data.BackupManager
import com.gerardo.wurf.ui.components.rememberBackgroundImage
import com.gerardo.wurf.ui.theme.WurfAccents
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    tracks: List<com.gerardo.wurf.data.Track> = emptyList(),
    songCount: Int,
    safCount: Int,
    permissionGranted: Boolean,
    notificationsGranted: Boolean,
    theme: String,
    accent: String,
    backgroundUri: String?,
    backgroundDim: Int,
    languageTag: String,
    speed: Float,
    skipSilence: Boolean,
    onSetTheme: (String) -> Unit,
    onSetAccent: (String) -> Unit,
    onPickBackground: () -> Unit,
    onRemoveBackground: () -> Unit,
    onSetBackgroundDim: (Int) -> Unit,
    onSetLanguage: (String) -> Unit,
    onOpenEqualizer: () -> Unit,
    onAddFiles: () -> Unit,
    onAddFolder: () -> Unit,
    onRescan: () -> Unit,
    onRemoveImported: () -> Unit,
    onRequestPermission: () -> Unit,
    onRequestNotifications: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onSetSkipSilence: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var themeDialog by remember { mutableStateOf(false) }
    var languageDialog by remember { mutableStateOf(false) }
    var speedDialog by remember { mutableStateOf(false) }
    var removeDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val ok = BackupManager.export(context, uri, tracks)
            Toast.makeText(
                context,
                context.getString(if (ok) R.string.backup_exported else R.string.backup_export_failed),
                Toast.LENGTH_LONG
            ).show()
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val summary = BackupManager.import(context, uri, tracks)
            val message = if (summary != null) {
                context.getString(
                    R.string.backup_imported,
                    summary.playlists,
                    summary.favorites
                )
            } else {
                context.getString(R.string.backup_import_failed)
            }
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 8.dp)
            )
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_appearance)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Language,
                    title = stringResource(R.string.settings_language),
                    subtitle = if (languageTag == "es") stringResource(R.string.language_es)
                    else stringResource(R.string.language_en),
                    onClick = { languageDialog = true }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.DarkMode,
                    title = stringResource(R.string.settings_theme),
                    subtitle = themeLabel(theme),
                    onClick = { themeDialog = true }
                )
                RowDivider()
                AccentPicker(current = accent, onSelect = onSetAccent)
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_wallpaper)) }
        item {
            SettingsCard {
                WallpaperRow(
                    backgroundUri = backgroundUri,
                    backgroundDim = backgroundDim,
                    onPick = onPickBackground,
                    onRemove = onRemoveBackground,
                    onSetDim = onSetBackgroundDim
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_audio)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.GraphicEq,
                    title = stringResource(R.string.settings_equalizer),
                    subtitle = stringResource(R.string.settings_equalizer_sub),
                    onClick = onOpenEqualizer
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_playback)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Speed,
                    title = stringResource(R.string.settings_speed),
                    subtitle = "${formatSpeed(speed)}×",
                    onClick = { speedDialog = true }
                )
                RowDivider()
                SettingsSwitchRow(
                    icon = Icons.Rounded.FastForward,
                    title = stringResource(R.string.settings_skip_silence),
                    subtitle = stringResource(R.string.settings_skip_silence_sub),
                    checked = skipSilence,
                    onCheckedChange = onSetSkipSilence
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_library)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.LibraryMusic,
                    title = stringResource(R.string.settings_permission),
                    subtitle = stringResource(
                        if (permissionGranted) R.string.permission_granted
                        else R.string.permission_denied
                    ),
                    onClick = onRequestPermission,
                    trailingText = if (permissionGranted) null
                    else stringResource(R.string.action_grant)
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.LibraryMusic,
                    title = stringResource(R.string.settings_add_files),
                    subtitle = stringResource(R.string.settings_add_files_sub),
                    onClick = onAddFiles
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Folder,
                    title = stringResource(R.string.settings_add_folder),
                    subtitle = stringResource(R.string.settings_add_folder_sub),
                    onClick = onAddFolder
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Refresh,
                    title = stringResource(R.string.settings_rescan),
                    subtitle = stringResource(R.string.settings_rescan_sub),
                    onClick = onRescan
                )
                if (safCount > 0) {
                    RowDivider()
                    SettingsRow(
                        icon = Icons.Rounded.DeleteOutline,
                        title = stringResource(R.string.settings_remove_imported),
                        subtitle = stringResource(R.string.settings_remove_imported_sub, safCount),
                        onClick = { removeDialog = true }
                    )
                }
            }
        }

        if (!notificationsGranted) {
            item { SettingsSectionTitle(stringResource(R.string.settings_notifications)) }
            item {
                SettingsCard {
                    SettingsRow(
                        icon = Icons.Rounded.NotificationsActive,
                        title = stringResource(R.string.notif_title),
                        subtitle = stringResource(R.string.notif_sub),
                        onClick = onRequestNotifications,
                        trailingText = stringResource(R.string.action_grant)
                    )
                }
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_backup)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.FileDownload,
                    title = stringResource(R.string.backup_export),
                    subtitle = stringResource(R.string.backup_export_sub),
                    onClick = { exportLauncher.launch(BackupManager.suggestedName()) }
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.FileUpload,
                    title = stringResource(R.string.backup_import),
                    subtitle = stringResource(R.string.backup_import_sub),
                    onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_storage)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_tracks_total, songCount),
                    subtitle = stringResource(R.string.settings_saf_total, safCount),
                    onClick = null
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_about)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Info,
                    title = stringResource(R.string.settings_version),
                    subtitle = BuildConfig.VERSION_NAME,
                    onClick = null
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Shield,
                    title = stringResource(R.string.settings_privacy),
                    subtitle = stringResource(R.string.settings_privacy_sub),
                    onClick = null
                )
            }
        }

        item { SettingsSectionTitle(stringResource(R.string.settings_credits)) }
        item {
            SettingsCard {
                SettingsRow(
                    icon = Icons.Rounded.Person,
                    title = stringResource(R.string.settings_creator),
                    subtitle = "Gerardo Ernesto Morataya Bernabe",
                    onClick = null
                )
                RowDivider()
                SettingsRow(
                    icon = Icons.Rounded.Campaign,
                    title = stringResource(R.string.settings_marketing),
                    subtitle = "Polaya",
                    onClick = null
                )
            }
        }

        item {
            Text(
                text = stringResource(R.string.app_name) + " · " +
                    stringResource(R.string.app_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(20.dp)
            )
        }
    }

    if (themeDialog) {
        ChoiceDialog(
            title = stringResource(R.string.settings_theme),
            options = listOf(
                "dark" to stringResource(R.string.theme_dark),
                "light" to stringResource(R.string.theme_light),
                "system" to stringResource(R.string.theme_system)
            ),
            selected = theme,
            onSelect = {
                onSetTheme(it)
                themeDialog = false
            },
            onDismiss = { themeDialog = false }
        )
    }

    if (languageDialog) {
        ChoiceDialog(
            title = stringResource(R.string.settings_language),
            options = listOf(
                "es" to stringResource(R.string.language_es),
                "en" to stringResource(R.string.language_en)
            ),
            selected = languageTag,
            onSelect = {
                onSetLanguage(it)
                languageDialog = false
            },
            onDismiss = { languageDialog = false }
        )
    }

    if (speedDialog) {
        var value by remember { mutableFloatStateOf(speed) }
        AlertDialog(
            onDismissRequest = { speedDialog = false },
            title = { Text(stringResource(R.string.settings_speed)) },
            text = {
                Column {
                    Text(
                        text = "${formatSpeed(value)}×",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Slider(
                        value = value,
                        onValueChange = {
                            value = it
                            onSetSpeed(it)
                        },
                        valueRange = 0.5f..2f,
                        steps = 29,
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            activeTrackColor = MaterialTheme.colorScheme.primary,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            activeTickColor = androidx.compose.ui.graphics.Color.Transparent,
                            inactiveTickColor = androidx.compose.ui.graphics.Color.Transparent
                        ),
                        thumb = {
                            androidx.compose.foundation.layout.Box(
                                Modifier
                                    .size(18.dp)
                                    .clip(androidx.compose.foundation.shape.CircleShape)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { speedDialog = false }) {
                    Text(stringResource(R.string.action_done))
                }
            }
        )
    }

    if (removeDialog) {
        AlertDialog(
            onDismissRequest = { removeDialog = false },
            title = { Text(stringResource(R.string.delete_imported_title)) },
            text = { Text(stringResource(R.string.delete_imported_msg)) },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveImported()
                    removeDialog = false
                }) {
                    Text(stringResource(R.string.action_remove))
                }
            },
            dismissButton = {
                TextButton(onClick = { removeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}

@Composable
private fun AccentPicker(current: String, onSelect: (String) -> Unit) {
    val dark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stringResource(R.string.accent_color),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            WurfAccents.forEach { palette ->
                val color = if (dark) palette.darkPrimary else palette.lightPrimary
                val selected = palette.id == current
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(color)
                        .then(
                            if (selected) Modifier.border(
                                2.dp,
                                MaterialTheme.colorScheme.onSurface,
                                CircleShape
                            ) else Modifier
                        )
                        .clickable { onSelect(palette.id) }
                )
            }
        }
    }
}

@Composable
private fun WallpaperRow(
    backgroundUri: String?,
    backgroundDim: Int,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onSetDim: (Int) -> Unit
) {
    val preview = rememberBackgroundImage(backgroundUri)
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                if (preview != null) {
                    Image(
                        bitmap = preview,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.Wallpaper,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.settings_wallpaper_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (backgroundUri == null) {
                        stringResource(R.string.settings_wallpaper_none)
                    } else {
                        stringResource(R.string.settings_wallpaper_sub)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onPick) {
                Text(
                    if (backgroundUri == null) stringResource(R.string.action_choose)
                    else stringResource(R.string.action_change)
                )
            }
            if (backgroundUri != null) {
                TextButton(onClick = onRemove) {
                    Text(stringResource(R.string.action_remove))
                }
            }
        }
        if (backgroundUri != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.wallpaper_dim),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Slider(
                    value = backgroundDim / 100f,
                    onValueChange = { onSetDim((it * 100).roundToInt()) },
                    valueRange = 0f..0.85f,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                )
                Text(
                    text = "$backgroundDim%",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 24.dp, top = 18.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(vertical = 4.dp)
    ) {
        content()
    }
}

@Composable
private fun RowDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 54.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    onClick: (() -> Unit)?,
    trailingText: String? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (trailingText != null) {
            Text(
                text = trailingText,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChoiceDialog(
    title: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(value) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = value == selected,
                            onClick = { onSelect(value) }
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (value == selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}

@Composable
private fun themeLabel(theme: String): String = stringResource(
    when (theme) {
        "light" -> R.string.theme_light
        "system" -> R.string.theme_system
        else -> R.string.theme_dark
    }
)

fun formatSpeed(value: Float): String {
    val rounded = (value * 100).toInt() / 100f
    return if (rounded == rounded.toInt().toFloat()) {
        rounded.toInt().toString()
    } else {
        String.format(java.util.Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
    }
}
