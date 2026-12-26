package app.novafiles.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FileCopy
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.StorageInfo
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.FileRowItem
import app.novafiles.ui.components.FileTypeBadge
import app.novafiles.ui.components.PermissionRequiredCard
import app.novafiles.ui.components.colorForCategory
import app.novafiles.ui.components.iconForCategory
import app.novafiles.ui.state.NovaUiState
import app.novafiles.ui.theme.CategoryPalette

@Composable
fun HomeScreen(
    state: NovaUiState,
    favoritePaths: Set<String>,
    hapticsEnabled: Boolean,
    onGrantAccess: () -> Unit,
    onRefresh: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenStorageRoot: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenAnalyzer: () -> Unit,
    onOpenDuplicates: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameItem: (FileItem) -> Unit,
    onCopyItem: (FileItem) -> Unit,
    onMoveItem: (FileItem) -> Unit,
    onCompressItem: (FileItem) -> Unit,
    onShareItem: (FileItem) -> Unit,
    onDetailsItem: (FileItem) -> Unit,
    onDeleteItem: (FileItem) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(bottom = 120.dp)
    ) {
        // Expressive header with NovaFiles brand mark & search pill
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 12.dp, top = 14.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NovaFiles",
                        style = MaterialTheme.typography.headlineLarge
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "100% local · Zero ads",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onOpenSearch) {
                    Icon(Icons.Rounded.Search, contentDescription = "Search files")
                }
                IconButton(onClick = onRefresh) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh")
                }
            }
        }

        if (!state.hasStoragePermission) {
            item {
                Spacer(Modifier.height(8.dp))
                PermissionRequiredCard(onGrantAccess = onGrantAccess)
                Spacer(Modifier.height(16.dp))
            }
        }

        // Hero storage dashboard card
        item {
            state.primaryStorage?.let { primary ->
                StorageDashboardHeroCard(
                    storage = primary,
                    trashBytes = state.trashTotalBytes,
                    onClick = { onOpenStorageRoot(primary.rootPath) },
                    onAnalyzeClick = onOpenAnalyzer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Secondary volumes if present (SD card / USB OTG)
        val extras = state.volumes.filterNot { it.isPrimary }
        if (extras.isNotEmpty()) {
            items(extras, key = { it.rootPath }) { vol ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenStorageRoot(vol.rootPath) },
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Storage, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(vol.name, style = MaterialTheme.typography.titleMedium)
                            Text(
                                "${Formatters.formatBytes(vol.freeBytes)} free of ${Formatters.formatBytes(vol.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }

        // Quick action pills (Analyze, Duplicates, Recycle Bin)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionPill(
                    label = "Analyze",
                    icon = Icons.Rounded.PieChart,
                    accent = CategoryPalette.Documents,
                    onClick = onOpenAnalyzer,
                    modifier = Modifier.weight(1f)
                )
                QuickActionPill(
                    label = "Duplicates",
                    icon = Icons.Rounded.FileCopy,
                    accent = CategoryPalette.Archives,
                    onClick = onOpenDuplicates,
                    modifier = Modifier.weight(1f)
                )
                QuickActionPill(
                    label = if (state.trashEntries.isEmpty()) "Bin" else "Bin (${state.trashEntries.size})",
                    icon = Icons.Rounded.DeleteOutline,
                    accent = CategoryPalette.Pdfs,
                    onClick = onOpenTrash,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Category tiles grid (4 columns x 2 rows)
        item {
            SectionHeader(title = "Categories")
            val tiles = listOf(
                CategoryTileData("Images", FileCategory.IMAGES, CategoryPalette.Images, state.homeCategoryCounts[FileCategory.IMAGES]),
                CategoryTileData("Videos", FileCategory.VIDEOS, CategoryPalette.Videos, state.homeCategoryCounts[FileCategory.VIDEOS]),
                CategoryTileData("Audio", FileCategory.AUDIO, CategoryPalette.Audio, state.homeCategoryCounts[FileCategory.AUDIO]),
                CategoryTileData("PDFs", FileCategory.PDFS, CategoryPalette.Pdfs, state.homeCategoryCounts[FileCategory.PDFS]),
                CategoryTileData("Docs", FileCategory.DOCUMENTS, CategoryPalette.Documents, state.homeCategoryCounts[FileCategory.DOCUMENTS]),
                CategoryTileData("Archives", FileCategory.ARCHIVES, CategoryPalette.Archives, state.homeCategoryCounts[FileCategory.ARCHIVES]),
                CategoryTileData("APKs", FileCategory.APKS, CategoryPalette.Apks, state.homeCategoryCounts[FileCategory.APKS]),
                CategoryTileData("Downloads", null, CategoryPalette.Downloads, null, Icons.Rounded.Download)
            )
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                tiles.chunked(4).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        row.forEach { tile ->
                            CategoryTile(
                                data = tile,
                                onClick = {
                                    if (tile.category != null) onOpenCategory(tile.category)
                                    else onOpenDownloads()
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Favorites strip
        if (state.favoriteItems.isNotEmpty()) {
            item {
                SectionHeader(title = "Favorites", icon = Icons.Rounded.Star)
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.favoriteItems, key = { it.path }) { fav ->
                        FavoriteChipCard(
                            item = fav,
                            onClick = { onOpenItem(fav) }
                        )
                    }
                }
            }
        }

        // Recent files section
        if (state.recentFiles.isNotEmpty()) {
            item {
                SectionHeader(
                    title = "Recent files",
                    actionLabel = "Browse all",
                    onAction = { onOpenStorageRoot(state.primaryRoot) }
                )
            }
            items(state.recentFiles.take(10), key = { it.path }) { file ->
                FileRowItem(
                    item = file,
                    selected = false,
                    selectionMode = false,
                    isFavorite = file.path in favoritePaths,
                    hapticsEnabled = hapticsEnabled,
                    onClick = { onOpenItem(file) },
                    onLongClick = { onDetailsItem(file) },
                    onToggleFavorite = { onToggleFavorite(file.path) },
                    onRename = { onRenameItem(file) },
                    onCopy = { onCopyItem(file) },
                    onMove = { onMoveItem(file) },
                    onCompress = { onCompressItem(file) },
                    onShare = { onShareItem(file) },
                    onDetails = { onDetailsItem(file) },
                    onDelete = { onDeleteItem(file) }
                )
            }
        }
    }
}

@Composable
private fun StorageDashboardHeroCard(
    storage: StorageInfo,
    trashBytes: Long,
    onClick: () -> Unit,
    onAnalyzeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animatedFraction by animateFloatAsState(
        targetValue = storage.usedFraction,
        animationSpec = spring(stiffness = Spring.StiffnessVeryLow),
        label = "storage_arc"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(30.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeWidth = 10.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = trackColor,
                            startAngle = 140f,
                            sweepAngle = 260f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(primaryColor, secondaryColor, primaryColor)),
                            startAngle = 140f,
                            sweepAngle = (260f * animatedFraction).coerceAtLeast(6f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(animatedFraction * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "used",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = storage.name,
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = Formatters.formatBytes(storage.freeBytes) + " available",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${Formatters.formatBytes(storage.usedBytes)} / ${Formatters.formatBytes(storage.totalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (trashBytes > 0L) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Recycle Bin: ${Formatters.formatBytes(trashBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CategoryPalette.Pdfs
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            // Minimalist rounded usage bar + CTA
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
            ) {
                drawRoundRect(
                    color = trackColor,
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    size = size
                )
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(primaryColor, secondaryColor)),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    size = Size(size.width * animatedFraction.coerceAtLeast(0.02f), size.height)
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tap to browse internal files",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onAnalyzeClick)
                ) {
                    Text(
                        text = "Deep scan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private data class CategoryTileData(
    val title: String,
    val category: FileCategory?,
    val accent: Color,
    val count: Int?,
    val customIcon: ImageVector? = null
)

@Composable
private fun CategoryTile(
    data: CategoryTileData,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(data.accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = data.customIcon ?: iconForCategory(data.category ?: FileCategory.OTHER),
                    contentDescription = data.title,
                    tint = data.accent,
                    modifier = Modifier.size(23.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = data.title,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (data.count != null) {
                Text(
                    text = data.count.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    text = "Folder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuickActionPill(
    label: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FavoriteChipCard(
    item: FileItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .width(156.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FileTypeBadge(item = item, size = 38)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isDirectory) "Folder" else Formatters.formatBytes(item.size),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    icon: ImageVector? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 12.dp, top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = CategoryPalette.Archives,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(text = title, style = MaterialTheme.typography.titleLarge)
        }
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
