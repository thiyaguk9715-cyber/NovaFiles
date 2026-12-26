package app.novafiles.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CreateNewFolder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import app.novafiles.core.model.ClipboardMode
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.ConfirmDeleteDialog
import app.novafiles.ui.components.ConflictResolutionDialog
import app.novafiles.ui.components.FileDetailsSheet
import app.novafiles.ui.components.ProgressOverlayDialog
import app.novafiles.ui.components.SelectionFloatingToolbar
import app.novafiles.ui.components.TextInputDialog
import app.novafiles.ui.screens.ArchivePreviewScreen
import app.novafiles.ui.screens.BrowseScreen
import app.novafiles.ui.screens.DuplicatesScreen
import app.novafiles.ui.screens.HomeScreen
import app.novafiles.ui.screens.ImageViewerScreen
import app.novafiles.ui.screens.LargeFilesScreen
import app.novafiles.ui.screens.MediaPlayerScreen
import app.novafiles.ui.screens.PdfViewerScreen
import app.novafiles.ui.screens.SearchScreen
import app.novafiles.ui.screens.SettingsScreen
import app.novafiles.ui.screens.StorageAnalysisScreen
import app.novafiles.ui.screens.ToolsScreen
import app.novafiles.ui.screens.TrashScreen
import app.novafiles.ui.state.NovaViewModel
import java.io.File

private object Routes {
    const val HOME = "home"
    const val BROWSE = "browse"
    const val SEARCH = "search"
    const val TOOLS = "tools"
    const val SETTINGS = "settings"
    const val TRASH = "trash"
    const val ANALYZER = "analyzer"
    const val LARGE_FILES = "large_files"
    const val DUPLICATES = "duplicates"
    const val ARCHIVE = "archive"
    const val IMAGE_VIEWER = "image_viewer"
    const val PDF_VIEWER = "pdf_viewer"
    const val MEDIA_PLAYER = "media_player"
}

private data class NavTab(
    val route: String,
    val label: String,
    val icon: ImageVector
)

// Exact 4-tab structure matching Fylo: Home, Browse, Search, Tools (Settings is in Home top-right gear!)
private val primaryTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Rounded.Home),
    NavTab(Routes.BROWSE, "Browse", Icons.Rounded.Folder),
    NavTab(Routes.SEARCH, "Search", Icons.Rounded.Search),
    NavTab(Routes.TOOLS, "Tools", Icons.Rounded.GridView)
)

@Composable
fun NovaFilesRoot(
    viewModel: NovaViewModel,
    onRequestStoragePermission: () -> Unit
) {
    val navController = rememberNavController()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val backEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backEntry?.destination?.route ?: Routes.HOME

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var showNewFolderDialog by remember { mutableStateOf(false) }
    var showQuickAddMenu by remember { mutableStateOf(false) }
    var pendingRename by remember { mutableStateOf<FileItem?>(null) }
    var pendingDeletePaths by remember { mutableStateOf<List<String>?>(null) }
    var pendingZipPaths by remember { mutableStateOf<List<String>?>(null) }

    val requestDelete: (List<String>) -> Unit = { paths ->
        if (prefs.confirmBeforeDelete) {
            pendingDeletePaths = paths
        } else {
            viewModel.moveToTrash(paths)
        }
    }

    val openItemSmart: (FileItem, List<FileItem>) -> Unit = { item, pool ->
        when {
            item.isDirectory -> {
                viewModel.navigateToFolder(item.path)
                if (currentRoute != Routes.BROWSE) {
                    navController.navigate(Routes.BROWSE) { launchSingleTop = true }
                }
            }
            item.isImage -> {
                viewModel.openImageViewer(item, pool)
                navController.navigate(Routes.IMAGE_VIEWER)
            }
            item.isPdf -> {
                viewModel.openPdfViewer(item)
                navController.navigate(Routes.PDF_VIEWER)
            }
            item.isVideo || item.isAudio -> {
                viewModel.openMediaPlayer(item)
                navController.navigate(Routes.MEDIA_PLAYER)
            }
            item.isArchive -> {
                viewModel.openArchivePreview(item.path)
                navController.navigate(Routes.ARCHIVE)
            }
            else -> {
                viewModel.recordOpened(item)
                viewModel.openExternal(item)
            }
        }
    }

    val navigateTab: (String) -> Unit = { route ->
        if (currentRoute != route) {
            navController.navigate(route) {
                popUpTo(Routes.HOME) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    val isMainTab = currentRoute in primaryTabs.map { it.route }
    val showFab = currentRoute == Routes.HOME || currentRoute == Routes.BROWSE

    BackHandler(
        enabled = currentRoute == Routes.BROWSE &&
            (state.selectionMode || state.isCategoryMode || state.specialModeLabel != null || state.currentPath != state.primaryRoot)
    ) {
        viewModel.navigateUp()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    favoritesCount = prefs.favoritePaths.size,
                    onGrantAccess = onRequestStoragePermission,
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onOpenStorageRoot = { path ->
                        viewModel.navigateToFolder(path)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenCategory = { cat ->
                        viewModel.openCategory(cat)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenRecentFiles = {
                        viewModel.openRecentFilesBrowse()
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenDownloads = {
                        viewModel.openDownloads()
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenFavorites = {
                        viewModel.openFavoritesBrowse()
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenCleanup = { navController.navigate(Routes.DUPLICATES) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) }
                )
            }

            composable(Routes.BROWSE) {
                BrowseScreen(
                    state = state,
                    viewMode = prefs.viewMode,
                    sortOption = prefs.sortOption,
                    sortOrder = prefs.sortOrder,
                    showHidden = prefs.showHiddenFiles,
                    favoritePaths = prefs.favoritePaths,
                    hapticsEnabled = prefs.hapticsEnabled,
                    onGrantAccess = onRequestStoragePermission,
                    onNavigateFolder = { viewModel.navigateToFolder(it) },
                    onNavigateUp = {
                        if (!viewModel.navigateUp()) {
                            navigateTab(Routes.HOME)
                        }
                    },
                    onSelectCategory = { viewModel.openCategory(it) },
                    onSetViewMode = { viewModel.setViewMode(it) },
                    onApplySort = { opt, ord -> viewModel.setSort(opt, ord) },
                    onToggleHidden = { viewModel.setShowHidden(it) },
                    onRefresh = { viewModel.refreshCurrentBrowse() },
                    onNewFolder = { showNewFolderDialog = true },
                    onSelectAll = { viewModel.selectAllVisible() },
                    onPasteHere = { viewModel.executePaste(state.currentPath) },
                    onCancelClipboard = { viewModel.clearClipboard() },
                    onItemClick = { item ->
                        if (state.selectionMode) {
                            viewModel.toggleSelection(item.path)
                        } else {
                            openItemSmart(item, state.directoryItems)
                        }
                    },
                    onItemLongClick = { item -> viewModel.toggleSelection(item.path) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onRenameItem = { pendingRename = it },
                    onCopyItem = { viewModel.stageClipboard(listOf(it.path), ClipboardMode.COPY) },
                    onMoveItem = { viewModel.stageClipboard(listOf(it.path), ClipboardMode.MOVE) },
                    onCompressItem = { pendingZipPaths = listOf(it.path) },
                    onShareItem = { viewModel.sharePaths(listOf(it.path)) },
                    onDetailsItem = { viewModel.showDetails(it) },
                    onDeleteItem = { requestDelete(listOf(it.path)) }
                )
            }

            composable(Routes.SEARCH) {
                SearchScreen(
                    state = state,
                    recentSearches = prefs.recentSearches,
                    favoritePaths = prefs.favoritePaths,
                    hapticsEnabled = prefs.hapticsEnabled,
                    onGrantAccess = onRequestStoragePermission,
                    onQueryChange = { viewModel.updateGlobalSearch(it) },
                    onSubmitQuery = { viewModel.submitSearchQuery(it) },
                    onCategoryChange = { viewModel.updateGlobalSearch(state.searchQuery, it) },
                    onClearRecentSearches = { viewModel.clearRecentSearches() },
                    onItemClick = { openItemSmart(it, state.searchResults) },
                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                    onRenameItem = { pendingRename = it },
                    onCopyItem = {
                        viewModel.stageClipboard(listOf(it.path), ClipboardMode.COPY)
                        navigateTab(Routes.BROWSE)
                    },
                    onMoveItem = {
                        viewModel.stageClipboard(listOf(it.path), ClipboardMode.MOVE)
                        navigateTab(Routes.BROWSE)
                    },
                    onCompressItem = { pendingZipPaths = listOf(it.path) },
                    onShareItem = { viewModel.sharePaths(listOf(it.path)) },
                    onDetailsItem = { viewModel.showDetails(it) },
                    onDeleteItem = { requestDelete(listOf(it.path)) }
                )
            }

            composable(Routes.TOOLS) {
                ToolsScreen(
                    state = state,
                    largeThresholdMb = prefs.largeFileThresholdMb,
                    onOpenAnalyzer = { navController.navigate(Routes.ANALYZER) },
                    onOpenLargeFiles = { navController.navigate(Routes.LARGE_FILES) },
                    onOpenDuplicates = { navController.navigate(Routes.DUPLICATES) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenArchives = {
                        viewModel.openCategory(FileCategory.ARCHIVES)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenBrowseToZip = {
                        viewModel.navigateToFolder(state.primaryRoot)
                        viewModel.emitMessage("Long-press items, then tap the ZIP icon to compress")
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenFavorites = {
                        viewModel.openFavoritesBrowse()
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenRecents = {
                        viewModel.openRecentFilesBrowse()
                        navigateTab(Routes.BROWSE)
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    hasStoragePermission = state.hasStoragePermission,
                    onBack = { navController.popBackStack() },
                    onGrantAccess = onRequestStoragePermission,
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetDynamicColor = { viewModel.setDynamicColor(it) },
                    onSetFloatingNavBar = { viewModel.setFloatingNavBar(it) },
                    onSetViewMode = { viewModel.setViewMode(it) },
                    onSetFoldersFirst = { viewModel.setFoldersFirst(it) },
                    onSetShowHidden = { viewModel.setShowHidden(it) },
                    onSetConfirmDelete = { viewModel.setConfirmBeforeDelete(it) },
                    onSetLargeThresholdMb = { viewModel.setLargeFileThresholdMb(it) },
                    onSetHaptics = { viewModel.setHapticsEnabled(it) },
                    onClearThumbCache = { viewModel.emitMessage("Thumbnail cache cleared") },
                    onClearRecentSearches = { viewModel.clearRecentSearches() },
                    onOpenTrash = { navController.navigate(Routes.TRASH) }
                )
            }

            composable(Routes.TRASH) {
                TrashScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onRestore = { viewModel.restoreTrashEntry(it) },
                    onRestoreAll = { viewModel.restoreAllTrash() },
                    onDeletePermanently = { viewModel.deleteTrashPermanently(it) },
                    onEmptyTrash = { viewModel.emptyTrash() }
                )
            }

            composable(Routes.ANALYZER) {
                StorageAnalysisScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onGrantAccess = onRequestStoragePermission,
                    onRunScan = { viewModel.runStorageAnalysis() },
                    onOpenFolder = { path ->
                        viewModel.navigateToFolder(path)
                        navController.navigate(Routes.BROWSE) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    },
                    onOpenCategory = { cat ->
                        viewModel.openCategory(cat)
                        navController.navigate(Routes.BROWSE) {
                            popUpTo(Routes.HOME)
                            launchSingleTop = true
                        }
                    }
                )
            }

            composable(Routes.LARGE_FILES) {
                LargeFilesScreen(
                    state = state,
                    thresholdMb = prefs.largeFileThresholdMb,
                    onBack = { navController.popBackStack() },
                    onGrantAccess = onRequestStoragePermission,
                    onChangeThreshold = { viewModel.setLargeFileThresholdMb(it) },
                    onRunScan = { viewModel.runLargeFilesScan() },
                    onOpenItem = { openItemSmart(it, state.largeFiles) },
                    onTrashPaths = { viewModel.moveToTrash(it) }
                )
            }

            composable(Routes.DUPLICATES) {
                DuplicatesScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onGrantAccess = onRequestStoragePermission,
                    onRunScan = { viewModel.runDuplicateScan() },
                    onOpenItem = { openItemSmart(it, state.duplicateGroups.flatMap { g -> g.files }) },
                    onTrashPaths = { viewModel.moveToTrash(it) }
                )
            }

            composable(Routes.ARCHIVE) {
                ArchivePreviewScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onExtractAll = { dest -> viewModel.extractActiveArchive(dest) },
                    onExtractSingle = { entry, dest -> viewModel.extractSingleArchiveEntry(entry, dest) },
                    onCreateFolder = { parent, name -> viewModel.createFolder(parent, name) }
                )
            }

            composable(Routes.IMAGE_VIEWER) {
                ImageViewerScreen(
                    images = state.activeImageList,
                    initialIndex = state.activeImageIndex,
                    onBack = { navController.popBackStack() },
                    onShare = { viewModel.sharePaths(listOf(it.path)) },
                    onDetails = { viewModel.showDetails(it) },
                    onDelete = { viewModel.moveToTrash(listOf(it.path)) }
                )
            }

            composable(Routes.PDF_VIEWER) {
                val path = state.activePdfPath
                if (path != null) {
                    PdfViewerScreen(
                        pdfPath = path,
                        onBack = { navController.popBackStack() },
                        onShare = { viewModel.sharePaths(listOf(it.absolutePath)) }
                    )
                }
            }

            composable(Routes.MEDIA_PLAYER) {
                val item = state.activeMediaItem
                if (item != null) {
                    MediaPlayerScreen(
                        item = item,
                        onBack = { navController.popBackStack() },
                        onShare = { viewModel.sharePaths(listOf(it.path)) }
                    )
                }
            }
        }

        // Snackbar positioned above bottom navigation
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (isMainTab) 92.dp else 16.dp, start = 16.dp, end = 16.dp)
        )

        // Contextual multi-select floating toolbar
        AnimatedVisibility(
            visible = currentRoute == Routes.BROWSE && state.selectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val allVisible = state.directoryItems.map { it.path }.toSet()
            SelectionFloatingToolbar(
                selectedCount = state.selectedPaths.size,
                allSelected = allVisible.isNotEmpty() && state.selectedPaths.containsAll(allVisible),
                onSelectAll = { viewModel.selectAllVisible() },
                onCopy = { viewModel.stageClipboard(state.selectedPaths.toList(), ClipboardMode.COPY) },
                onMove = { viewModel.stageClipboard(state.selectedPaths.toList(), ClipboardMode.MOVE) },
                onZip = { pendingZipPaths = state.selectedPaths.toList() },
                onShare = { viewModel.sharePaths(state.selectedPaths.toList()) },
                onDelete = { requestDelete(state.selectedPaths.toList()) },
                onClear = { viewModel.clearSelection() }
            )
        }

        // Fylo-style bottom chrome: compact floating pill + detached right-side squircle + FAB
        AnimatedVisibility(
            visible = isMainTab && !(currentRoute == Routes.BROWSE && state.selectionMode),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            if (prefs.floatingNavBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    FloatingPillNavCapsule(
                        currentRoute = currentRoute,
                        onSelect = navigateTab,
                        modifier = Modifier.weight(1f)
                    )
                    if (showFab) {
                        Spacer(Modifier.width(12.dp))
                        Box {
                            FloatingActionButton(
                                onClick = {
                                    if (currentRoute == Routes.BROWSE && !state.isCategoryMode && state.specialModeLabel == null) {
                                        showNewFolderDialog = true
                                    } else {
                                        showQuickAddMenu = true
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                elevation = FloatingActionButtonDefaults.elevation(
                                    defaultElevation = 6.dp,
                                    pressedElevation = 10.dp
                                ),
                                modifier = Modifier.size(58.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Quick actions",
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            DropdownMenu(
                                expanded = showQuickAddMenu,
                                onDismissRequest = { showQuickAddMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("New folder") },
                                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, contentDescription = null) },
                                    onClick = {
                                        showQuickAddMenu = false
                                        viewModel.navigateToFolder(state.primaryRoot)
                                        navigateTab(Routes.BROWSE)
                                        showNewFolderDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Analyze storage") },
                                    leadingIcon = { Icon(Icons.Rounded.PieChart, contentDescription = null) },
                                    onClick = {
                                        showQuickAddMenu = false
                                        navController.navigate(Routes.ANALYZER)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Create ZIP") },
                                    leadingIcon = { Icon(Icons.Rounded.FolderZip, contentDescription = null) },
                                    onClick = {
                                        showQuickAddMenu = false
                                        viewModel.navigateToFolder(state.primaryRoot)
                                        viewModel.emitMessage("Long-press items, then tap the ZIP icon to compress")
                                        navigateTab(Routes.BROWSE)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Recycle Bin") },
                                    leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                                    onClick = {
                                        showQuickAddMenu = false
                                        navController.navigate(Routes.TRASH)
                                    }
                                )
                            }
                        }
                    }
                }
            } else {
                // Docked bottom bar when "Floating navigation bar" is toggled OFF in Settings
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    tonalElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        primaryTabs.forEach { tab ->
                            ExpandableNavTabItem(
                                tab = tab,
                                selected = currentRoute == tab.route,
                                onClick = { navigateTab(tab.route) }
                            )
                        }
                    }
                }
            }
        }
    }

    // Shared dialogs & sheets
    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New folder",
            label = "Folder name",
            initialValue = "",
            confirmLabel = "Create",
            onConfirm = { name ->
                viewModel.createFolder(state.currentPath.ifBlank { state.primaryRoot }, name)
                showNewFolderDialog = false
            },
            onDismiss = { showNewFolderDialog = false }
        )
    }

    pendingRename?.let { item ->
        TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = item.name,
            confirmLabel = "Save",
            onConfirm = { name ->
                viewModel.renameItem(item, name)
                pendingRename = null
            },
            onDismiss = { pendingRename = null }
        )
    }

    pendingZipPaths?.let { paths ->
        val defaultName = if (paths.size == 1) {
            File(paths.first()).nameWithoutExtension.ifBlank { "archive" }
        } else {
            "NovaFiles_${paths.size}_items"
        }
        TextInputDialog(
            title = "Create ZIP archive",
            label = "Archive name (.zip)",
            initialValue = defaultName,
            confirmLabel = "Compress",
            onConfirm = { name ->
                viewModel.compressToZip(paths, name)
                pendingZipPaths = null
            },
            onDismiss = { pendingZipPaths = null }
        )
    }

    pendingDeletePaths?.let { paths ->
        val label = if (paths.size == 1) "\"${File(paths.first()).name}\"" else Formatters.formatCount(paths.size, "item")
        ConfirmDeleteDialog(
            title = "Move to Recycle Bin?",
            message = "$label will be moved to the Recycle Bin. You can restore it anytime from Tools → Recycle Bin.",
            confirmLabel = "Move to Bin",
            onConfirm = {
                viewModel.moveToTrash(paths)
                pendingDeletePaths = null
            },
            onDismiss = { pendingDeletePaths = null }
        )
    }

    if (state.pendingConflicts.isNotEmpty() && state.pendingPasteDest != null) {
        ConflictResolutionDialog(
            conflictNames = state.pendingConflicts,
            onSelect = { policy ->
                viewModel.executePaste(state.pendingPasteDest!!, policy)
            },
            onDismiss = { viewModel.dismissConflictDialog() }
        )
    }

    state.detailsSheet?.let { details ->
        FileDetailsSheet(
            details = details,
            primaryRoot = state.primaryRoot,
            computingChecksum = state.computingChecksum,
            onComputeChecksum = { viewModel.computeDetailsChecksum() },
            onDismiss = { viewModel.dismissDetails() }
        )
    }

    state.transferProgress?.let { progress ->
        ProgressOverlayDialog(progress = progress)
    }
}

@Composable
private fun FloatingPillNavCapsule(
    currentRoute: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shadowElevation = 10.dp,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryTabs.forEach { tab ->
                ExpandableNavTabItem(
                    tab = tab,
                    selected = currentRoute == tab.route,
                    onClick = { onSelect(tab.route) }
                )
            }
        }
    }
}

@Composable
private fun ExpandableNavTabItem(
    tab: NavTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(
                if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
            )
            .clickable(onClick = onClick)
            .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = selected,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "nav_tab_expand"
        ) { isSelected ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(22.dp)
                )
                if (isSelected) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = tab.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}
