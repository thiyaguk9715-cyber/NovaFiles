package app.novafiles.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.StorageInfo
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.PermissionRequiredCard
import app.novafiles.ui.components.ScallopedShape
import app.novafiles.ui.components.iconForCategory
import app.novafiles.ui.state.NovaUiState
import app.novafiles.ui.theme.LocalNovaIsDark
import app.novafiles.ui.theme.categoryTileColors

@Composable
fun HomeScreen(
    state: NovaUiState,
    favoritesCount: Int,
    onGrantAccess: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenStorageRoot: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenRecentFiles: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenCleanup: () -> Unit,
    onOpenTrash: () -> Unit
) {
    val isDark = LocalNovaIsDark.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Minimalist Fylo-style top bar: bold wordmark + Settings gear
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 10.dp, top = 16.dp, bottom = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "NovaFiles",
                    style = MaterialTheme.typography.headlineLarge
                )
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        if (!state.hasStoragePermission) {
            item {
                PermissionRequiredCard(onGrantAccess = onGrantAccess)
                Spacer(Modifier.height(16.dp))
            }
        }

        // Storage Card with 8-lobed scalloped percentage badge
        item {
            state.primaryStorage?.let { primary ->
                StorageRosetteCard(
                    storage = primary,
                    onClick = { onOpenStorageRoot(primary.rootPath) },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }

        // Categories horizontal carousel (~3.4 tall pastel/rich-dark cards visible)
        item {
            Text(
                text = "Categories",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, top = 24.dp, bottom = 12.dp)
            )
            val categories = listOf(
                FileCategory.IMAGES,
                FileCategory.VIDEOS,
                FileCategory.AUDIO,
                FileCategory.DOCUMENTS,
                FileCategory.PDFS,
                FileCategory.ARCHIVES,
                FileCategory.APKS
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(categories, key = { it.name }) { category ->
                    val palette = categoryTileColors(category, isDark)
                    val count = state.homeCategoryCounts[category] ?: 0
                    CategoryCarouselTile(
                        title = category.label,
                        subtitle = Formatters.formatCount(count, "item"),
                        icon = iconForCategory(category),
                        containerColor = palette.container,
                        badgeColor = palette.badge,
                        accentColor = palette.content,
                        onClick = { onOpenCategory(category) }
                    )
                }
            }
        }

        // Shortcuts vertical stack of full-width rounded cards
        item {
            Text(
                text = "Shortcuts",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 20.dp, top = 26.dp, bottom = 12.dp)
            )
        }

        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortcutCardRow(
                    title = "Recent files",
                    subtitle = "Recently opened and modified",
                    icon = Icons.Rounded.History,
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onOpenRecentFiles
                )
                ShortcutCardRow(
                    title = "Downloads",
                    subtitle = "Newest downloads first",
                    icon = Icons.Rounded.Download,
                    badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onOpenDownloads
                )
                ShortcutCardRow(
                    title = "Favorites",
                    subtitle = if (favoritesCount == 0) "Pin your important folders & files"
                    else "${Formatters.formatCount(favoritesCount, "pinned item")}",
                    icon = Icons.Rounded.Star,
                    badgeBg = categoryTileColors(FileCategory.AUDIO, isDark).badge,
                    iconTint = categoryTileColors(FileCategory.AUDIO, isDark).content,
                    onClick = onOpenFavorites
                )
                ShortcutCardRow(
                    title = "Storage cleanup",
                    subtitle = "Large & duplicate files",
                    icon = Icons.Rounded.CleaningServices,
                    badgeBg = categoryTileColors(FileCategory.IMAGES, isDark).badge,
                    iconTint = categoryTileColors(FileCategory.IMAGES, isDark).content,
                    onClick = onOpenCleanup
                )
                ShortcutCardRow(
                    title = "Recycle Bin",
                    subtitle = if (state.trashEntries.isEmpty()) "Deleted items appear here safely"
                    else "${Formatters.formatCount(state.trashEntries.size, "item")} · ${Formatters.formatBytes(state.trashTotalBytes)}",
                    icon = Icons.Rounded.DeleteOutline,
                    badgeBg = categoryTileColors(FileCategory.PDFS, isDark).badge,
                    iconTint = categoryTileColors(FileCategory.PDFS, isDark).content,
                    onClick = onOpenTrash
                )
            }
        }

        // Additional mounted storage volumes (SD card / USB OTG)
        val extras = state.volumes.filterNot { it.isPrimary }
        if (extras.isNotEmpty()) {
            item {
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    extras.forEach { vol ->
                        ShortcutCardRow(
                            title = vol.name,
                            subtitle = "${Formatters.formatBytes(vol.freeBytes)} free of ${Formatters.formatBytes(vol.totalBytes)}",
                            icon = Icons.Rounded.SdStorage,
                            badgeBg = MaterialTheme.colorScheme.secondaryContainer,
                            iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                            onClick = { onOpenStorageRoot(vol.rootPath) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StorageRosetteCard(
    storage: StorageInfo,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedPct by animateFloatAsState(
        targetValue = storage.usedFraction,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "rosette_pct"
    )
    val rosetteShape = ScallopedShape(lobes = 8, amplitudeFraction = 0.085f)
    val primary = MaterialTheme.colorScheme.primary
    val container = MaterialTheme.colorScheme.surfaceContainer

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = container
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Signature 8-lobed scalloped percentage badge
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(rosetteShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    val outline = rosetteShape.createOutline(size, layoutDirection, this)
                    if (outline is androidx.compose.ui.graphics.Outline.Generic) {
                        drawPath(
                            path = outline.path,
                            color = primary,
                            style = Stroke(width = 2.8.dp.toPx())
                        )
                    }
                }
                Text(
                    text = "${(animatedPct * 100).toInt()}%",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = storage.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.formatBytes(storage.freeBytes)} free",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${Formatters.formatBytes(storage.usedBytes)} / ${Formatters.formatBytes(storage.totalBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open storage",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun CategoryCarouselTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    badgeColor: Color,
    accentColor: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(114.dp)
            .height(132.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(badgeColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor.copy(alpha = 0.78f),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun ShortcutCardRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    badgeBg: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
