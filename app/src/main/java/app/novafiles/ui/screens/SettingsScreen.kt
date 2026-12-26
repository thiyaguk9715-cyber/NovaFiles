package app.novafiles.ui.screens

import android.os.Build
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderCopy
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.novafiles.BuildConfig
import app.novafiles.core.model.ThemeMode
import app.novafiles.core.model.ViewMode
import app.novafiles.data.UserPreferences
import app.novafiles.ui.components.LocalThumbnailCache

@Composable
fun SettingsScreen(
    prefs: UserPreferences,
    hasStoragePermission: Boolean,
    onBack: () -> Unit,
    onGrantAccess: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetFloatingNavBar: (Boolean) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetFoldersFirst: (Boolean) -> Unit,
    onSetShowHidden: (Boolean) -> Unit,
    onSetConfirmDelete: (Boolean) -> Unit,
    onSetLargeThresholdMb: (Int) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onClearThumbCache: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onOpenTrash: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Fylo-style Settings header with Back arrow
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Navigation section (matches Fylo's Settings layout)
            item { SettingsSectionLabel("Navigation", Icons.Rounded.ViewCarousel) }
            item {
                SettingsCardToggleRow(
                    title = "Floating navigation bar",
                    subtitle = "Use a floating pill instead of the docked bottom bar",
                    checked = prefs.floatingNavBar,
                    onCheckedChange = onSetFloatingNavBar
                )
            }

            // Browsing section (matches Fylo's inline view pills + stacked toggle cards)
            item { SettingsSectionLabel("Browsing", Icons.Rounded.Explore) }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Default view", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ViewMode.entries.forEach { mode ->
                                val selected = prefs.viewMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetViewMode(mode) },
                                    label = { Text(mode.label) },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }
            }
            item {
                SettingsCardToggleRow(
                    title = "Folders first",
                    subtitle = "Keep directories grouped above files",
                    checked = prefs.foldersFirst,
                    onCheckedChange = onSetFoldersFirst
                )
            }
            item {
                SettingsCardToggleRow(
                    title = "Show hidden files",
                    subtitle = "Display dotfiles and system folders",
                    checked = prefs.showHiddenFiles,
                    onCheckedChange = onSetShowHidden
                )
            }
            item {
                SettingsCardToggleRow(
                    title = "Confirm before delete",
                    subtitle = "Ask before moving items to Recycle Bin",
                    checked = prefs.confirmBeforeDelete,
                    onCheckedChange = onSetConfirmDelete
                )
            }
            item {
                SettingsCardToggleRow(
                    title = "Haptic feedback",
                    subtitle = "Tactile response on multi-select and long-press",
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = onSetHaptics
                )
            }

            // Appearance section
            item { SettingsSectionLabel("Appearance", Icons.Rounded.Palette) }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Theme mode", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                val selected = prefs.themeMode == mode
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                item {
                    SettingsCardToggleRow(
                        title = "Dynamic colors",
                        subtitle = "Adapt accents from your Material You wallpaper",
                        checked = prefs.useDynamicColor,
                        onCheckedChange = onSetDynamicColor,
                        leadingIcon = Icons.Rounded.ColorLens
                    )
                }
            }

            // Storage & Cleanup
            item { SettingsSectionLabel("Storage & safety", Icons.Rounded.Security) }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Large file threshold", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(10, 25, 50, 100, 250, 500).forEach { mb ->
                                val selected = prefs.largeFileThresholdMb == mb
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSetLargeThresholdMb(mb) },
                                    label = { Text("$mb MB") },
                                    shape = CircleShape,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                                    ),
                                    border = null
                                )
                            }
                        }
                    }
                }
            }
            item {
                SettingsCardActionRow(
                    title = "All files access",
                    subtitle = if (hasStoragePermission) "Granted" else "Tap to allow full storage access",
                    icon = Icons.Rounded.FolderCopy,
                    trailing = if (hasStoragePermission) Icons.Rounded.CheckCircle else null,
                    onClick = onGrantAccess
                )
            }
            item {
                SettingsCardActionRow(
                    title = "Recycle Bin",
                    subtitle = "Restore or permanently delete items",
                    icon = Icons.Rounded.DeleteOutline,
                    trailing = null,
                    onClick = onOpenTrash
                )
            }
            item {
                SettingsCardActionRow(
                    title = "Clear thumbnail cache",
                    subtitle = "Frees in-memory preview bitmaps",
                    icon = null,
                    trailing = null,
                    onClick = {
                        LocalThumbnailCache.clear()
                        onClearThumbCache()
                    }
                )
            }
            item {
                SettingsCardActionRow(
                    title = "Clear recent searches",
                    subtitle = "Removes saved search keywords",
                    icon = null,
                    trailing = null,
                    onClick = onClearRecentSearches
                )
            }

            // About & Device Tuning
            item { SettingsSectionLabel("About", Icons.Rounded.Info) }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("NovaFiles v${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            "100% local & open-source stack. No ads, no trackers, no INTERNET permission, no subscriptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Smartphone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Optimized for Nothing Phone (3a) · 120Hz AMOLED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionLabel(title: String, icon: ImageVector) {
    Row(
        modifier = Modifier.padding(start = 6.dp, top = 14.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SettingsCardToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    leadingIcon: ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onCheckedChange(!checked) }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(10.dp))
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

@Composable
private fun SettingsCardActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector?,
    trailing: ImageVector?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (trailing != null) {
                Icon(trailing, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}
