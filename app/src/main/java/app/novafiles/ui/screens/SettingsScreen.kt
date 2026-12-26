package app.novafiles.ui.screens

import android.os.Build
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
    onGrantAccess: () -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onSetViewMode: (ViewMode) -> Unit,
    onSetShowHidden: (Boolean) -> Unit,
    onSetLargeThresholdMb: (Int) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onClearThumbCache: () -> Unit,
    onOpenTrash: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                Text("Settings", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Personalize NovaFiles for your display & workflow",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Appearance card
        item {
            SettingsSectionCard(title = "Appearance", icon = Icons.Rounded.DarkMode) {
                Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { onSetThemeMode(mode) },
                            label = { Text(mode.label) },
                            shape = CircleShape
                        )
                    }
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    Spacer(Modifier.height(10.dp))
                    SettingsToggleRow(
                        title = "Dynamic colors",
                        subtitle = "Match system wallpaper palette (Material You)",
                        checked = prefs.useDynamicColor,
                        onCheckedChange = onSetDynamicColor,
                        icon = Icons.Rounded.ColorLens
                    )
                }
            }
        }

        // Browsing & Display
        item {
            SettingsSectionCard(title = "Files & display", icon = Icons.Rounded.GridView) {
                Text("Default layout", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = prefs.viewMode == ViewMode.LIST,
                        onClick = { onSetViewMode(ViewMode.LIST) },
                        label = { Text("List view") },
                        shape = CircleShape
                    )
                    FilterChip(
                        selected = prefs.viewMode == ViewMode.GRID,
                        onClick = { onSetViewMode(ViewMode.GRID) },
                        label = { Text("Grid view") },
                        shape = CircleShape
                    )
                }
                Spacer(Modifier.height(10.dp))
                SettingsToggleRow(
                    title = "Show hidden files",
                    subtitle = "Include dotfiles and hidden folders in Browse & Search",
                    checked = prefs.showHiddenFiles,
                    onCheckedChange = onSetShowHidden,
                    icon = Icons.Rounded.Visibility
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                SettingsToggleRow(
                    title = "Haptic feedback",
                    subtitle = "Subtle tactile response on selection and long-press",
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = onSetHaptics,
                    icon = Icons.Rounded.Vibration
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    "Large file threshold",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 25, 50, 100, 250, 500).forEach { mb ->
                        FilterChip(
                            selected = prefs.largeFileThresholdMb == mb,
                            onClick = { onSetLargeThresholdMb(mb) },
                            label = { Text("$mb MB") },
                            shape = CircleShape
                        )
                    }
                }
            }
        }

        // Storage & Safety
        item {
            SettingsSectionCard(title = "Storage & safety", icon = Icons.Rounded.VerifiedUser) {
                SettingsActionRow(
                    title = "All files access",
                    subtitle = if (hasStoragePermission) "Granted" else "Tap to allow storage permission",
                    trailingIcon = if (hasStoragePermission) Icons.Rounded.CheckCircle else null,
                    onClick = onGrantAccess
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                SettingsActionRow(
                    title = "Open Recycle Bin",
                    subtitle = "Restore or permanently delete items",
                    trailingIcon = Icons.Rounded.DeleteOutline,
                    onClick = onOpenTrash
                )
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                SettingsActionRow(
                    title = "Clear thumbnail cache",
                    subtitle = "Frees in-memory preview bitmaps",
                    trailingIcon = null,
                    onClick = {
                        LocalThumbnailCache.clear()
                        onClearThumbCache()
                    }
                )
            }
        }

        // Nothing Phone 3a tuning note + Privacy proof
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Smartphone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text("Tuned for Nothing Phone (3a)", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        "True #000000 AMOLED surface option, 120Hz Material 3 Expressive spring physics, punch-hole cutout & gesture edge-to-edge padding, monochrome themed icon, and one-handed floating toolbar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // About
        item {
            SettingsSectionCard(title = "About NovaFiles", icon = Icons.Rounded.Info) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            "NovaFiles v${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "Original Kotlin + Jetpack Compose + Material 3 Expressive file manager. No ads, no trackers, no internet permission, no subscriptions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    trailingIcon: ImageVector?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (trailingIcon != null) {
            Icon(
                trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
