package app.novafiles.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DataUsage
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.model.FileCategory
import app.novafiles.core.util.Formatters
import app.novafiles.ui.state.NovaUiState
import app.novafiles.ui.theme.LocalNovaIsDark
import app.novafiles.ui.theme.categoryTileColors

private data class ToolGridItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val badgeBg: Color,
    val iconTint: Color,
    val onClick: () -> Unit
)

@Composable
fun ToolsScreen(
    state: NovaUiState,
    largeThresholdMb: Int,
    onOpenAnalyzer: () -> Unit,
    onOpenLargeFiles: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenArchives: () -> Unit,
    onOpenBrowseToZip: () -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenRecents: () -> Unit
) {
    val isDark = LocalNovaIsDark.current
    val docs = categoryTileColors(FileCategory.DOCUMENTS, isDark)
    val images = categoryTileColors(FileCategory.IMAGES, isDark)
    val videos = categoryTileColors(FileCategory.VIDEOS, isDark)
    val audio = categoryTileColors(FileCategory.AUDIO, isDark)
    val pdfs = categoryTileColors(FileCategory.PDFS, isDark)
    val archives = categoryTileColors(FileCategory.ARCHIVES, isDark)
    val apks = categoryTileColors(FileCategory.APKS, isDark)

    val tools = listOf(
        ToolGridItem(
            title = "Storage analyzer",
            subtitle = "See what's using space",
            icon = Icons.Rounded.PieChart,
            badgeBg = docs.badge,
            iconTint = docs.content,
            onClick = onOpenAnalyzer
        ),
        ToolGridItem(
            title = "Duplicate finder",
            subtitle = "Find identical files",
            icon = Icons.Rounded.FileCopy,
            badgeBg = archives.badge,
            iconTint = archives.content,
            onClick = onOpenDuplicates
        ),
        ToolGridItem(
            title = "Large files",
            subtitle = "Files larger than $largeThresholdMb MB",
            icon = Icons.Rounded.DataUsage,
            badgeBg = videos.badge,
            iconTint = videos.content,
            onClick = onOpenLargeFiles
        ),
        ToolGridItem(
            title = "Recycle Bin",
            subtitle = if (state.trashEntries.isEmpty()) "Restore deleted items"
            else "${Formatters.formatCount(state.trashEntries.size, "item")} waiting",
            icon = Icons.Rounded.DeleteOutline,
            badgeBg = pdfs.badge,
            iconTint = pdfs.content,
            onClick = onOpenTrash
        ),
        ToolGridItem(
            title = "Archive viewer",
            subtitle = "Preview & extract ZIPs",
            icon = Icons.Rounded.Archive,
            badgeBg = images.badge,
            iconTint = images.content,
            onClick = onOpenArchives
        ),
        ToolGridItem(
            title = "Create ZIP",
            subtitle = "Pack files & folders",
            icon = Icons.Rounded.FolderZip,
            badgeBg = apks.badge,
            iconTint = apks.content,
            onClick = onOpenBrowseToZip
        ),
        ToolGridItem(
            title = "Favorites",
            subtitle = "Your pinned items",
            icon = Icons.Rounded.Star,
            badgeBg = audio.badge,
            iconTint = audio.content,
            onClick = onOpenFavorites
        ),
        ToolGridItem(
            title = "Recent files",
            subtitle = "Recently modified",
            icon = Icons.Rounded.History,
            badgeBg = docs.badge,
            iconTint = docs.content,
            onClick = onOpenRecents
        )
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 124.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Large bold header matching Fylo Tools tab
        item {
            Text(
                text = "Tools",
                style = MaterialTheme.typography.headlineLarge,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
            )
        }

        // Top highlighted banner card (matching Fylo's top banner slot — 100% honest offline privacy banner)
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Local & private",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "No ads, no internet permission",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                    }
                    Button(
                        onClick = onOpenAnalyzer,
                        shape = CircleShape
                    ) {
                        Text("Scan")
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // Uniform 2-column tool card grid
        tools.chunked(2).forEach { pair ->
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tool ->
                        ToolGridCard(
                            item = tool,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolGridCard(
    item: ToolGridItem,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(142.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = item.onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(item.badgeBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
