package app.novafiles.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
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
import app.novafiles.ui.screens.SettingsScreen
import app.novafiles.ui.screens.StorageAnalysisScreen
import app.novafiles.ui.screens.TrashScreen
import app.novafiles.ui.screens.ToolsScreen
import app.novafiles.ui.state.NovaViewModel
import java.io.File

private object Routes {
    const val HOME = "home"
    const val BROWSE = "browse"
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

private val primaryTabs = listOf(
    NavTab(Routes.HOME, "Home", Icons.Rounded.Home),
    NavTab(Routes.BROWSE, "Browse", Icons.Rounded.Folder),
    NavTab(Routes.TOOLS, "Tools", Icons.Rounded.Build),
    NavTab(Routes.SETTINGS, "Settings", Icons.Rounded.Settings)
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

    var searchFocusRequested by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var pendingRename by remember { mutableStateOf<FileItem?>(null) }
    var pendingDeletePaths by remember { mutableStateOf<List<String>?>(null) }
    var pendingZipPaths by remember { mutableStateOf<List<String>?>(null) }

    val openItemSmart: (FileItem) -> Unit = { item ->
        when {
            item.isDirectory -> {
                viewModel.navigateToFolder(item.path)
                if (currentRoute != Routes.BROWSE) {
                    navController.navigate(Routes.BROWSE) { launchSingleTop = true }
                }
            }
            item.isImage -> {
                viewModel.openImageViewer(item)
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

    // Smart back handling when browsing nested folders or multi-select
    BackHandler(enabled = currentRoute == Routes.BROWSE && (state.selectionMode || state.searchQuery.isNotBlank() || state.isCategoryMode || state.currentPath != state.primaryRoot)) {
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
                    favoritePaths = prefs.favoritePaths,
                    hapticsEnabled = prefs.hapticsEnabled,
                    onGrantAccess = onRequestStoragePermission,
                    onRefresh = { viewModel.refreshAll() },
                    onOpenSearch = {
                        searchFocusRequested = true
                        viewModel.navigateToFolder(state.primaryRoot)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenStorageRoot = { path ->
                        viewModel.navigateToFolder(path)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenCategory = { cat ->
                        viewModel.openCategory(cat)
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenDownloads = {
                        viewModel.openDownloads()
                        navigateTab(Routes.BROWSE)
                    },
                    onOpenAnalyzer = { navController.navigate(Routes.ANALYZER) },
                    onOpenDuplicates = { navController.navigate(Routes.DUPLICATES) },
                    onOpenTrash = { navController.navigate(Routes.TRASH) },
                    onOpenItem = openItemSmart,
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
                    onDeleteItem = { pendingDeletePaths = listOf(it.path) }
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
                    searchInitiallyFocused = searchFocusRequested,
                    onSearchFocusConsumed = { searchFocusRequested = false },
                    onGrantAccess = onRequestStoragePermission,
                    onNavigateFolder = { viewModel.navigateToFolder(it) },
                    onNavigateUp = {
                        if (!viewModel.navigateUp()) {
                            navigateTab(Routes.HOME)
                        }
                    },
                    onSelectCategory = { viewModel.openCategory(it) },
                    onSearchQueryChange = { viewModel.updateSearchQuery(it) },
                    onToggleViewMode = { viewModel.toggleViewMode() },
                    onApplySort = { opt, ord -> viewModel.setSort(opt, ord) },
                    onToggleHidden = { viewModel.setShowHidden(it) },
                    onRefresh = { viewModel.refreshCurrentBrowse() },
                    onNewFolder = { showNewFolderDialog = true },
                    onPasteHere = { viewModel.executePaste(state.currentPath) },
                    onCancelClipboard = { viewModel.clearClipboard() },
                    onItemClick = { item ->
                        if (state.selectionMode) {
                            viewModel.toggleSelection(item.path)
                        } else {
                            openItemSmart(item)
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
                    onDeleteItem = { pendingDeletePaths = listOf(it.path) }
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
                    }
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    prefs = prefs,
                    hasStoragePermission = state.hasStoragePermission,
                    onGrantAccess = onRequestStoragePermission,
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onSetDynamicColor = { viewModel.setDynamicColor(it) },
                    onSetViewMode = { viewModel.setViewMode(it) },
                    onSetShowHidden = { viewModel.setShowHidden(it) },
                    onSetLargeThresholdMb = { viewModel.setLargeFileThresholdMb(it) },
                    onSetHaptics = { viewModel.setHapticsEnabled(it) },
                    onClearThumbCache = { viewModel.emitMessage("Thumbnail cache cleared") },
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
                    onOpenItem = openItemSmart,
                    onTrashPaths = { viewModel.moveToTrash(it) }
                )
            }

            composable(Routes.DUPLICATES) {
                DuplicatesScreen(
                    state = state,
                    onBack = { navController.popBackStack() },
                    onGrantAccess = onRequestStoragePermission,
                    onRunScan = { viewModel.runDuplicateScan() },
                    onOpenItem = openItemSmart,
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

        // Snackbar positioned cleanly above floating nav bar
        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = if (isMainTab) 86.dp else 16.dp, start = 16.dp, end = 16.dp)
        )

        // Contextual multi-select floating toolbar
        AnimatedVisibility(
            visible = currentRoute == Routes.BROWSE && state.selectionMode,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            val allVisible = state.visibleItems.map { it.path }.toSet()
            SelectionFloatingToolbar(
                selectedCount = state.selectedPaths.size,
                allSelected = allVisible.isNotEmpty() && state.selectedPaths.containsAll(allVisible),
                onSelectAll = { viewModel.selectAllVisible() },
                onCopy = { viewModel.stageClipboard(state.selectedPaths.toList(), ClipboardMode.COPY) },
                onMove = { viewModel.stageClipboard(state.selectedPaths.toList(), ClipboardMode.MOVE) },
                onZip = { pendingZipPaths = state.selectedPaths.toList() },
                onShare = { viewModel.sharePaths(state.selectedPaths.toList()) },
                onDelete = { pendingDeletePaths = state.selectedPaths.toList() },
                onClear = { viewModel.clearSelection() }
            )
        }

        // Expressive floating pill bottom navigation bar
        AnimatedVisibility(
            visible = isMainTab && !(currentRoute == Routes.BROWSE && state.selectionMode),
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            ExpressiveFloatingNavBar(
                currentRoute = currentRoute,
                onSelect = navigateTab
            )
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
                viewModel.createFolder(state.currentPath, name)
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
private fun ExpressiveFloatingNavBar(
    currentRoute: String,
    onSelect: (String) -> Unit
) {
    Surface(
        modifier = Modifier
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .fillMaxWidth(),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
        tonalElevation = 6.dp,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            primaryTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0f)
                        )
                        .clickable { onSelect(tab.route) }
                        .padding(horizontal = if (selected) 16.dp else 12.dp, vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(22.dp)
                        )
                        if (selected) {
                            Spacer(Modifier.width(6.dp))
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
    }
}
