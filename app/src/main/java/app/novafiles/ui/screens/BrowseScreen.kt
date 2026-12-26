package app.novafiles.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.SortOption
import app.novafiles.core.model.SortOrder
import app.novafiles.core.model.ViewMode
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.BreadcrumbBar
import app.novafiles.ui.components.FileGridItem
import app.novafiles.ui.components.FileRowItem
import app.novafiles.ui.components.PermissionRequiredCard
import app.novafiles.ui.components.SortFilterSheet
import app.novafiles.ui.state.NovaUiState
import java.io.File

@Composable
fun BrowseScreen(
    state: NovaUiState,
    viewMode: ViewMode,
    sortOption: SortOption,
    sortOrder: SortOrder,
    showHidden: Boolean,
    favoritePaths: Set<String>,
    hapticsEnabled: Boolean,
    searchInitiallyFocused: Boolean,
    onSearchFocusConsumed: () -> Unit,
    onGrantAccess: () -> Unit,
    onNavigateFolder: (String) -> Unit,
    onNavigateUp: () -> Unit,
    onSelectCategory: (FileCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onToggleViewMode: () -> Unit,
    onApplySort: (SortOption, SortOrder) -> Unit,
    onToggleHidden: (Boolean) -> Unit,
    onRefresh: () -> Unit,
    onNewFolder: () -> Unit,
    onPasteHere: () -> Unit,
    onCancelClipboard: () -> Unit,
    onItemClick: (FileItem) -> Unit,
    onItemLongClick: (FileItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onRenameItem: (FileItem) -> Unit,
    onCopyItem: (FileItem) -> Unit,
    onMoveItem: (FileItem) -> Unit,
    onCompressItem: (FileItem) -> Unit,
    onShareItem: (FileItem) -> Unit,
    onDetailsItem: (FileItem) -> Unit,
    onDeleteItem: (FileItem) -> Unit
) {
    var showSortSheet by remember { mutableStateOf(false) }
    var searchOpen by remember(searchInitiallyFocused) {
        mutableStateOf(searchInitiallyFocused || state.searchQuery.isNotBlank())
    }
    if (searchInitiallyFocused) {
        onSearchFocusConsumed()
    }

    val title = when {
        state.isCategoryMode -> state.categoryFilter.label
        state.currentPath == state.primaryRoot -> "Internal storage"
        else -> File(state.currentPath).name.ifBlank { "Browse" }
    }
    val visibleItems = state.visibleItems

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Top toolbar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (state.isCategoryMode || state.currentPath != state.primaryRoot) {
                IconButton(onClick = onNavigateUp) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
            } else {
                Spacer(Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (state.searchQuery.isNotBlank()) {
                        "${Formatters.formatCount(visibleItems.size, "match", "matches")}"
                    } else {
                        Formatters.formatCount(visibleItems.size, "item")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = {
                searchOpen = !searchOpen
                if (!searchOpen) onSearchQueryChange("")
            }) {
                Icon(
                    if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                    contentDescription = "Search"
                )
            }
            IconButton(onClick = onToggleViewMode) {
                Icon(
                    if (viewMode == ViewMode.LIST) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                    contentDescription = "Toggle grid or list"
                )
            }
            IconButton(onClick = { showSortSheet = true }) {
                Icon(Icons.AutoMirrored.Rounded.Sort, contentDescription = "Sort and filter")
            }
            if (!state.isCategoryMode) {
                IconButton(onClick = onNewFolder) {
                    Icon(Icons.Rounded.CreateNewFolder, contentDescription = "New folder")
                }
            }
        }

        // Animated search input
        AnimatedVisibility(visible = searchOpen, enter = fadeIn(), exit = fadeOut()) {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search in $title…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        // Breadcrumbs or category chips
        if (!state.isCategoryMode) {
            BreadcrumbBar(
                currentPath = state.currentPath,
                primaryRoot = state.primaryRoot,
                onNavigate = onNavigateFolder
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FileCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = cat == state.categoryFilter,
                        onClick = { onSelectCategory(cat) },
                        label = { Text(cat.label) },
                        shape = CircleShape
                    )
                }
            }
        }

        // Active Copy / Move clipboard banner
        state.clipboard?.let { clip ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.ContentPaste,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${clip.label} ${Formatters.formatCount(clip.count, "item")}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onCancelClipboard) { Text("Cancel") }
                    if (!state.isCategoryMode) {
                        Button(onClick = onPasteHere, shape = CircleShape) {
                            Text("${clip.label} here")
                        }
                    }
                }
            }
        }

        if (!state.hasStoragePermission) {
            Spacer(Modifier.height(16.dp))
            PermissionRequiredCard(onGrantAccess = onGrantAccess)
        } else if (state.isLoadingBrowse || state.isSearching) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (state.isSearching) "Searching…" else "Loading files…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (visibleItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.FolderOpen,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = if (state.searchQuery.isNotBlank()) "No matching files" else "This folder is empty",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (state.searchQuery.isNotBlank()) {
                            "Try another keyword or clear filters."
                        } else {
                            "Create a new folder or paste items here."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.clickable(onClick = onRefresh)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Refresh", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        } else if (viewMode == ViewMode.LIST) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 4.dp, bottom = 128.dp)
            ) {
                items(visibleItems, key = { it.path }) { item ->
                    FileRowItem(
                        item = item,
                        selected = item.path in state.selectedPaths,
                        selectionMode = state.selectionMode,
                        isFavorite = item.path in favoritePaths,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        onToggleFavorite = { onToggleFavorite(item.path) },
                        onRename = { onRenameItem(item) },
                        onCopy = { onCopyItem(item) },
                        onMove = { onMoveItem(item) },
                        onCompress = { onCompressItem(item) },
                        onShare = { onShareItem(item) },
                        onDetails = { onDetailsItem(item) },
                        onDelete = { onDeleteItem(item) },
                        subtitleOverride = if (state.searchQuery.isNotBlank() || state.isCategoryMode) {
                            "${Formatters.formatBytes(item.size)} · ${File(item.parentPath ?: "").name}"
                        } else null
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 128.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(visibleItems, key = { it.path }) { item ->
                    FileGridItem(
                        item = item,
                        selected = item.path in state.selectedPaths,
                        isFavorite = item.path in favoritePaths,
                        hapticsEnabled = hapticsEnabled,
                        onClick = { onItemClick(item) },
                        onLongClick = { onItemLongClick(item) },
                        onDetails = { onDetailsItem(item) }
                    )
                }
            }
        }
    }

    if (showSortSheet) {
        SortFilterSheet(
            currentOption = sortOption,
            currentOrder = sortOrder,
            showHidden = showHidden,
            onApply = { opt, ord ->
                onApplySort(opt, ord)
            },
            onToggleHidden = onToggleHidden,
            onDismiss = { showSortSheet = false }
        )
    }
}
