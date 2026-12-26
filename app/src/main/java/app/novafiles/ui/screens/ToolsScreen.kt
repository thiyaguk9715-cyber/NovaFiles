package app.novafiles.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import app.novafiles.core.util.Formatters
import app.novafiles.ui.state.NovaUiState
import app.novafiles.ui.theme.CategoryPalette

@Composable
fun ToolsScreen(
    state: NovaUiState,
    largeThresholdMb: Int,
    onOpenAnalyzer: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenArchives: () -> Unit,
    onOpenBrowseToZip: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)) {
                Text("Tools", style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(2.dp))
                Text(
                    "Local storage intelligence — zero cloud uploads",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            Text(
                "Cleanup & analysis",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp)
            )
        }

        item {
            ToolFeatureCard(
                title = "Storage analyzer",
                subtitle = "Visual breakdown by category and largest folders on your device",
                badge = state.analysisReport?.let { Formatters.formatBytes(it.totalScannedBytes) },
                icon = Icons.Rounded.PieChart,
                accent = CategoryPalette.Documents,
                onClick = onOpenAnalyzer
            )
        }

        item {
            ToolFeatureCard(
                title = "Large file finder",
                subtitle = "Find files larger than $largeThresholdMb MB to reclaim space quickly",
                badge = if (state.largeFiles.isNotEmpty()) "${state.largeFiles.size} found" else null,
                icon = Icons.Rounded.DataUsage,
                accent = CategoryPalette.Videos,
                onClick = onOpenLargeFiles
            )
        }

        item {
            val wasted = state.duplicateGroups.sumOf { it.wastedBytes }
            ToolFeatureCard(
                title = "Duplicate file finder",
                subtitle = "3-stage byte size + partial & full SHA-256 checksum matching",
                badge = if (wasted > 0L) "${Formatters.formatBytes(wasted)} extra" else null,
                icon = Icons.Rounded.FileCopy,
                accent = CategoryPalette.Archives,
                onClick = onOpenDuplicates
            )
        }

        item {
            ToolFeatureCard(
                title = "Recycle Bin",
                subtitle = if (state.trashEntries.isEmpty()) {
                    "Deleted items land here first so you can restore anytime"
                } else {
                    "${Formatters.formatCount(state.trashEntries.size, "item")} · ${Formatters.formatBytes(state.trashTotalBytes)}"
                },
                badge = if (state.trashEntries.isNotEmpty()) "${state.trashEntries.size}" else null,
                icon = Icons.Rounded.DeleteOutline,
                accent = CategoryPalette.Pdfs,
                onClick = onOpenTrash
            )
        }

        item {
            Text(
                "Archives",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 4.dp, top = 8.dp)
            )
        }

        item {
            ToolFeatureCard(
                title = "Browse & extract archives",
                subtitle = "Preview ZIP contents, inspect ratios, and extract safely with Zip Slip protection",
                badge = state.homeCategoryCounts[app.novafiles.core.model.FileCategory.ARCHIVES]?.let { "$it files" },
                icon = Icons.Rounded.Archive,
                accent = CategoryPalette.Images,
                onClick = onOpenArchives
            )
        }

        item {
            ToolFeatureCard(
                title = "Create ZIP archive",
                subtitle = "Long-press files or folders in Browse and tap the ZIP icon to pack them locally",
                badge = null,
                icon = Icons.Rounded.FolderZip,
                accent = CategoryPalette.Apks,
                onClick = onOpenBrowseToZip
            )
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text("Offline by design", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "NovaFiles does not request the INTERNET permission. Every scan, checksum, preview, and ZIP runs directly on your phone.",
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
private fun ToolFeatureCard(
    title: String,
    subtitle: String,
    badge: String?,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(50.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline
            )
        }
    }
}
