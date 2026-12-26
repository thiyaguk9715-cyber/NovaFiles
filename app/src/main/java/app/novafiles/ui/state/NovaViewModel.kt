package app.novafiles.ui.state

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.novafiles.core.engine.AndroidStorageHelper
import app.novafiles.core.engine.ArchiveEngine
import app.novafiles.core.engine.FileOperationsEngine
import app.novafiles.core.engine.RecycleBinEngine
import app.novafiles.core.engine.StorageAnalyzerEngine
import app.novafiles.core.model.ArchiveEntry
import app.novafiles.core.model.ClipboardMode
import app.novafiles.core.model.ClipboardState
import app.novafiles.core.model.ConflictPolicy
import app.novafiles.core.model.DuplicateGroup
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileDetails
import app.novafiles.core.model.FileItem
import app.novafiles.core.model.OperationOutcome
import app.novafiles.core.model.SortOption
import app.novafiles.core.model.SortOrder
import app.novafiles.core.model.StorageAnalysisReport
import app.novafiles.core.model.StorageInfo
import app.novafiles.core.model.ThemeMode
import app.novafiles.core.model.TransferProgress
import app.novafiles.core.model.TrashEntry
import app.novafiles.core.model.ViewMode
import app.novafiles.core.util.Formatters
import app.novafiles.data.PreferencesRepository
import app.novafiles.data.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

data class NovaUiState(
    val hasStoragePermission: Boolean = false,
    val primaryRoot: String = "",
    val volumes: List<StorageInfo> = emptyList(),
    val recentFiles: List<FileItem> = emptyList(),
    val favoriteItems: List<FileItem> = emptyList(),
    val currentPath: String = "",
    val categoryFilter: FileCategory = FileCategory.ALL,
    val isCategoryMode: Boolean = false,
    val specialModeLabel: String? = null,
    val directoryItems: List<FileItem> = emptyList(),
    val searchQuery: String = "",
    val searchCategory: FileCategory = FileCategory.ALL,
    val isSearching: Boolean = false,
    val searchResults: List<FileItem> = emptyList(),
    val isLoadingBrowse: Boolean = false,
    val selectedPaths: Set<String> = emptySet(),
    val clipboard: ClipboardState? = null,
    val trashEntries: List<TrashEntry> = emptyList(),
    val trashTotalBytes: Long = 0L,
    val analysisReport: StorageAnalysisReport? = null,
    val isAnalyzing: Boolean = false,
    val largeFiles: List<FileItem> = emptyList(),
    val isScanningLarge: Boolean = false,
    val duplicateGroups: List<DuplicateGroup> = emptyList(),
    val isScanningDuplicates: Boolean = false,
    val duplicateScanStatus: String = "",
    val activeArchivePath: String? = null,
    val archiveEntries: List<ArchiveEntry> = emptyList(),
    val isLoadingArchive: Boolean = false,
    val archiveError: String? = null,
    val activeImageList: List<FileItem> = emptyList(),
    val activeImageIndex: Int = 0,
    val activePdfPath: String? = null,
    val activeMediaItem: FileItem? = null,
    val detailsSheet: FileDetails? = null,
    val computingChecksum: Boolean = false,
    val transferProgress: TransferProgress? = null,
    val pendingConflicts: List<String> = emptyList(),
    val pendingPasteDest: String? = null,
    val homeCategoryCounts: Map<FileCategory, Int> = emptyMap()
) {
    val primaryStorage: StorageInfo? get() = volumes.firstOrNull { it.isPrimary } ?: volumes.firstOrNull()
    val selectionMode: Boolean get() = selectedPaths.isNotEmpty()
    val visibleItems: List<FileItem> get() = directoryItems
}

class NovaViewModel(application: Application) : AndroidViewModel(application) {

    val storageHelper = AndroidStorageHelper(application)
    val fileOps = FileOperationsEngine()
    private val archiveEngine = ArchiveEngine()
    private val analyzer = StorageAnalyzerEngine(fileOps)
    private val prefsRepo = PreferencesRepository(application)

    private var recycleBin = RecycleBinEngine(storageHelper.getTrashDirectory(), fileOps)

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferences
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserPreferences())

    private val _uiState = MutableStateFlow(
        NovaUiState(
            hasStoragePermission = storageHelper.hasAllFilesAccess(),
            primaryRoot = storageHelper.primaryStorageRoot().absolutePath,
            currentPath = storageHelper.primaryStorageRoot().absolutePath
        )
    )
    val uiState: StateFlow<NovaUiState> = _uiState.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private var searchJob: Job? = null
    private var browseJob: Job? = null

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                refreshFavorites(prefs.favoritePaths)
                if (_uiState.value.hasStoragePermission && _uiState.value.specialModeLabel == null) {
                    if (_uiState.value.isCategoryMode) {
                        loadCategory(_uiState.value.categoryFilter, prefs)
                    } else {
                        loadDirectory(_uiState.value.currentPath, prefs)
                    }
                }
            }
        }
        refreshAll()
    }

    fun onPermissionChecked() {
        val granted = storageHelper.hasAllFilesAccess()
        val changed = granted != _uiState.value.hasStoragePermission
        _uiState.update { it.copy(hasStoragePermission = granted) }
        if (granted || changed) {
            recycleBin = RecycleBinEngine(storageHelper.getTrashDirectory(), fileOps)
            refreshAll()
        }
    }

    fun refreshAll() {
        val granted = storageHelper.hasAllFilesAccess()
        val root = storageHelper.primaryStorageRoot().absolutePath
        recycleBin = RecycleBinEngine(storageHelper.getTrashDirectory(), fileOps)
        _uiState.update { it.copy(hasStoragePermission = granted, primaryRoot = root) }
        viewModelScope.launch {
            val volumes = withContext(Dispatchers.IO) { storageHelper.getStorageVolumes() }
            val trash = withContext(Dispatchers.IO) { recycleBin.listEntries() }
            val trashBytes = trash.sumOf { it.size }
            _uiState.update {
                it.copy(
                    volumes = volumes,
                    trashEntries = trash,
                    trashTotalBytes = trashBytes
                )
            }
            if (granted) {
                val recents = withContext(Dispatchers.IO) { storageHelper.loadRecentFiles(100) }
                val catCounts = withContext(Dispatchers.IO) {
                    val map = mutableMapOf<FileCategory, Int>()
                    listOf(
                        FileCategory.IMAGES,
                        FileCategory.VIDEOS,
                        FileCategory.AUDIO,
                        FileCategory.DOCUMENTS,
                        FileCategory.PDFS,
                        FileCategory.ARCHIVES,
                        FileCategory.APKS
                    ).forEach { cat ->
                        map[cat] = storageHelper.queryCategoryFiles(cat, limit = 5000).size
                    }
                    map
                }
                _uiState.update { it.copy(recentFiles = recents, homeCategoryCounts = catCounts) }
                refreshFavorites(preferences.value.favoritePaths)
                refreshCurrentBrowse()
            }
        }
    }

    private fun refreshFavorites(favPaths: Set<String>) {
        viewModelScope.launch(Dispatchers.IO) {
            val items = favPaths.mapNotNull { path ->
                val f = File(path)
                if (f.exists()) fileOps.toFileItem(f) else null
            }.sortedBy { it.name.lowercase() }
            _uiState.update {
                val next = it.copy(favoriteItems = items)
                if (it.specialModeLabel == "Favorites") next.copy(directoryItems = items) else next
            }
        }
    }

    fun navigateToFolder(path: String) {
        _uiState.update {
            it.copy(
                currentPath = path,
                isCategoryMode = false,
                specialModeLabel = null,
                categoryFilter = FileCategory.ALL,
                selectedPaths = emptySet()
            )
        }
        loadDirectory(path)
    }

    fun openRecentFilesBrowse() {
        browseJob?.cancel()
        _uiState.update {
            it.copy(
                specialModeLabel = "Recent files",
                isCategoryMode = false,
                selectedPaths = emptySet(),
                isLoadingBrowse = true
            )
        }
        browseJob = viewModelScope.launch {
            val items = withContext(Dispatchers.IO) { storageHelper.loadRecentFiles(120) }
            _uiState.update { it.copy(recentFiles = items, directoryItems = items, isLoadingBrowse = false) }
        }
    }

    fun openFavoritesBrowse() {
        browseJob?.cancel()
        _uiState.update {
            it.copy(
                specialModeLabel = "Favorites",
                isCategoryMode = false,
                selectedPaths = emptySet(),
                directoryItems = it.favoriteItems,
                isLoadingBrowse = false
            )
        }
        refreshFavorites(preferences.value.favoritePaths)
    }

    fun navigateUp(): Boolean {
        val state = _uiState.value
        if (state.selectionMode) {
            clearSelection()
            return true
        }
        if (state.isCategoryMode || state.specialModeLabel != null) {
            navigateToFolder(state.primaryRoot)
            return true
        }
        val current = File(state.currentPath)
        val root = File(state.primaryRoot)
        if (current.canonicalPath == root.canonicalPath) return false
        val parent = current.parentFile ?: return false
        navigateToFolder(parent.absolutePath)
        return true
    }

    fun openDownloads() {
        val dl = storageHelper.downloadsFolder()
        if (!dl.exists()) dl.mkdirs()
        navigateToFolder(dl.absolutePath)
    }

    fun openCategory(category: FileCategory) {
        if (category == FileCategory.ALL) {
            navigateToFolder(_uiState.value.primaryRoot)
            return
        }
        _uiState.update {
            it.copy(
                isCategoryMode = true,
                specialModeLabel = null,
                categoryFilter = category,
                selectedPaths = emptySet()
            )
        }
        loadCategory(category)
    }

    private fun loadCategory(category: FileCategory, prefs: UserPreferences = preferences.value) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBrowse = true) }
            val items = withContext(Dispatchers.IO) {
                val raw = storageHelper.queryCategoryFiles(category, limit = 800)
                fileOps.sortItems(raw, prefs.sortOption, prefs.sortOrder, prefs.foldersFirst)
            }
            _uiState.update { it.copy(directoryItems = items, isLoadingBrowse = false) }
        }
    }

    fun loadDirectory(path: String, prefs: UserPreferences = preferences.value) {
        browseJob?.cancel()
        browseJob = viewModelScope.launch {
            _uiState.update { it.copy(isLoadingBrowse = true) }
            val items = withContext(Dispatchers.IO) {
                fileOps.listDirectory(
                    directory = File(path),
                    showHidden = prefs.showHiddenFiles,
                    sortOption = prefs.sortOption,
                    sortOrder = prefs.sortOrder,
                    excludedDirNames = setOf(RecycleBinEngine.TRASH_DIR_NAME),
                    foldersFirst = prefs.foldersFirst
                )
            }
            _uiState.update { it.copy(directoryItems = items, isLoadingBrowse = false) }
        }
    }

    fun refreshCurrentBrowse() {
        val state = _uiState.value
        when {
            state.specialModeLabel == "Recent files" -> openRecentFilesBrowse()
            state.specialModeLabel == "Favorites" -> openFavoritesBrowse()
            state.isCategoryMode -> loadCategory(state.categoryFilter)
            else -> loadDirectory(state.currentPath.ifBlank { state.primaryRoot })
        }
    }

    // Dedicated Search Tab logic
    fun updateGlobalSearch(query: String, category: FileCategory = _uiState.value.searchCategory) {
        _uiState.update { it.copy(searchQuery = query, searchCategory = category) }
        searchJob?.cancel()
        if (query.isBlank() && category == FileCategory.ALL) {
            _uiState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        if (!_uiState.value.hasStoragePermission) return
        val prefs = preferences.value
        searchJob = viewModelScope.launch {
            _uiState.update { it.copy(isSearching = true) }
            val results = withContext(Dispatchers.IO) {
                if (query.isBlank() && category != FileCategory.ALL) {
                    storageHelper.queryCategoryFiles(category, limit = 500)
                } else {
                    fileOps.search(
                        root = storageHelper.primaryStorageRoot(),
                        query = query,
                        showHidden = prefs.showHiddenFiles,
                        categoryFilter = category,
                        maxResults = 400,
                        excludedPaths = setOf(storageHelper.getTrashDirectory().absolutePath)
                    )
                }
            }
            _uiState.update { it.copy(searchResults = results, isSearching = false) }
        }
    }

    fun submitSearchQuery(query: String) {
        viewModelScope.launch { prefsRepo.recordRecentSearch(query) }
        updateGlobalSearch(query, _uiState.value.searchCategory)
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            prefsRepo.clearRecentSearches()
            emitMessage("Recent searches cleared")
        }
    }

    // Selection controls
    fun toggleSelection(path: String) {
        _uiState.update { state ->
            val next = state.selectedPaths.toMutableSet()
            if (!next.add(path)) next.remove(path)
            state.copy(selectedPaths = next)
        }
    }

    fun selectAllVisible() {
        val visible = _uiState.value.directoryItems.map { it.path }.toSet()
        _uiState.update { state ->
            val allSelected = visible.isNotEmpty() && state.selectedPaths.containsAll(visible)
            state.copy(selectedPaths = if (allSelected) emptySet() else visible)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedPaths = emptySet()) }
    }

    // File operations
    fun createFolder(parentPath: String, name: String) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { fileOps.createFolder(File(parentPath), name) }
            handleOutcome(res) { refreshCurrentBrowse() }
        }
    }

    fun renameItem(item: FileItem, newName: String) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { fileOps.rename(item.file, newName) }
            handleOutcome(res) {
                clearSelection()
                refreshAll()
            }
        }
    }

    fun stageClipboard(paths: List<String>, mode: ClipboardMode) {
        if (paths.isEmpty()) return
        _uiState.update {
            it.copy(
                clipboard = ClipboardState(paths, mode),
                selectedPaths = emptySet()
            )
        }
        val label = if (mode == ClipboardMode.COPY) "copied" else "ready to move"
        emitMessage("${Formatters.formatCount(paths.size, "item")} $label — open destination & paste")
    }

    fun clearClipboard() {
        _uiState.update { it.copy(clipboard = null, pendingConflicts = emptyList(), pendingPasteDest = null) }
    }

    fun executePaste(destinationPath: String, conflictPolicy: ConflictPolicy = ConflictPolicy.ASK) {
        val clip = _uiState.value.clipboard ?: return
        val destDir = File(destinationPath)
        val sources = clip.paths.map { File(it) }.filter { it.exists() }
        if (sources.isEmpty()) {
            clearClipboard()
            emitMessage("Source files no longer exist.")
            return
        }

        if (conflictPolicy == ConflictPolicy.ASK) {
            val conflicts = fileOps.hasConflicts(sources, destDir)
            if (conflicts.isNotEmpty()) {
                _uiState.update { it.copy(pendingConflicts = conflicts, pendingPasteDest = destinationPath) }
                return
            }
        }

        _uiState.update { it.copy(pendingConflicts = emptyList(), pendingPasteDest = null) }
        viewModelScope.launch {
            var successCount = 0
            var failMsg: String? = null
            val verb = if (clip.mode == ClipboardMode.COPY) "Copying" else "Moving"
            sources.forEachIndexed { idx, src ->
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            title = "$verb files…",
                            currentFile = src.name,
                            completedItems = idx,
                            totalItems = sources.size
                        )
                    )
                }
                val res = withContext(Dispatchers.IO) {
                    if (clip.mode == ClipboardMode.COPY) {
                        fileOps.copy(src, destDir, conflictPolicy)
                    } else {
                        fileOps.move(src, destDir, conflictPolicy)
                    }
                }
                when (res) {
                    is OperationOutcome.Success -> successCount++
                    is OperationOutcome.Failure -> failMsg = res.message
                }
            }
            _uiState.update { it.copy(transferProgress = null, clipboard = null) }
            val actionPast = if (clip.mode == ClipboardMode.COPY) "Copied" else "Moved"
            emitMessage(failMsg ?: "$actionPast ${Formatters.formatCount(successCount, "item")}")
            refreshAll()
        }
    }

    fun dismissConflictDialog() {
        _uiState.update { it.copy(pendingConflicts = emptyList(), pendingPasteDest = null) }
    }

    fun moveToTrash(paths: List<String>) {
        if (paths.isEmpty()) return
        viewModelScope.launch {
            var movedCount = 0
            var lastError: String? = null
            paths.forEachIndexed { idx, path ->
                val f = File(path)
                _uiState.update {
                    it.copy(
                        transferProgress = TransferProgress(
                            title = "Moving to Recycle Bin…",
                            currentFile = f.name,
                            completedItems = idx,
                            totalItems = paths.size
                        )
                    )
                }
                val res = withContext(Dispatchers.IO) { recycleBin.moveToTrash(f) }
                when (res) {
                    is OperationOutcome.Success -> movedCount++
                    is OperationOutcome.Failure -> lastError = res.message
                }
            }
            _uiState.update { it.copy(transferProgress = null, selectedPaths = emptySet()) }
            emitMessage(lastError ?: "Moved ${Formatters.formatCount(movedCount, "item")} to Recycle Bin")
            refreshAll()
            val trashedSet = paths.toSet()
            _uiState.update { state ->
                state.copy(
                    searchResults = state.searchResults.filterNot { it.path in trashedSet },
                    largeFiles = state.largeFiles.filterNot { it.path in trashedSet },
                    duplicateGroups = state.duplicateGroups.mapNotNull { group ->
                        val remaining = group.files.filterNot { it.path in trashedSet }
                        if (remaining.size >= 2) group.copy(files = remaining) else null
                    }
                )
            }
        }
    }

    fun sharePaths(paths: List<String>) {
        val files = paths.map { File(it) }.filter { it.exists() && it.isFile }
        if (files.isEmpty()) {
            emitMessage("Select one or more files to share.")
            return
        }
        val ok = storageHelper.shareFiles(files)
        if (!ok) emitMessage("Could not open system share sheet.")
    }

    fun openExternal(item: FileItem) {
        if (!storageHelper.openExternal(item.file)) {
            emitMessage("No app found to open ${item.name}")
        }
    }

    fun recordOpened(item: FileItem) {
        viewModelScope.launch { prefsRepo.recordRecentOpened(item.path) }
    }

    // Recycle Bin actions
    fun restoreTrashEntry(entry: TrashEntry) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { recycleBin.restore(entry) }
            handleOutcome(res) { refreshAll() }
        }
    }

    fun restoreAllTrash() {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { recycleBin.restoreAll() }
            handleOutcome(res) { refreshAll() }
        }
    }

    fun deleteTrashPermanently(entry: TrashEntry) {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { recycleBin.deletePermanently(entry) }
            handleOutcome(res) { refreshAll() }
        }
    }

    fun emptyTrash() {
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) { recycleBin.emptyTrash() }
            handleOutcome(res) { refreshAll() }
        }
    }

    // File details & SHA-256
    fun showDetails(item: FileItem) {
        _uiState.update { it.copy(detailsSheet = FileDetails(item = item)) }
        viewModelScope.launch(Dispatchers.IO) {
            val full = fileOps.buildDetails(item.file, computeChecksum = false)
            _uiState.update { state ->
                if (state.detailsSheet?.item?.path == item.path) state.copy(detailsSheet = full) else state
            }
        }
    }

    fun computeDetailsChecksum() {
        val current = _uiState.value.detailsSheet ?: return
        if (current.item.isDirectory) return
        _uiState.update { it.copy(computingChecksum = true) }
        viewModelScope.launch(Dispatchers.IO) {
            val updated = fileOps.buildDetails(current.item.file, computeChecksum = true)
            _uiState.update { state ->
                if (state.detailsSheet?.item?.path == current.item.path) {
                    state.copy(detailsSheet = updated, computingChecksum = false)
                } else {
                    state.copy(computingChecksum = false)
                }
            }
        }
    }

    fun dismissDetails() {
        _uiState.update { it.copy(detailsSheet = null, computingChecksum = false) }
    }

    // Archives
    fun compressToZip(paths: List<String>, archiveName: String, destinationDir: String? = null) {
        if (paths.isEmpty()) return
        val cleanName = if (archiveName.lowercase().endsWith(".zip")) archiveName else "$archiveName.zip"
        val destFolder = destinationDir?.let { File(it) }
            ?: File(paths.first()).parentFile
            ?: storageHelper.downloadsFolder()
        val outFile = File(destFolder, cleanName)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    transferProgress = TransferProgress(
                        title = "Creating ZIP archive…",
                        currentFile = cleanName,
                        completedItems = 0,
                        totalItems = paths.size
                    )
                )
            }
            val res = withContext(Dispatchers.IO) {
                archiveEngine.createZip(
                    sources = paths.map { File(it) },
                    outputZip = outFile,
                    onProgress = { name, done, total ->
                        _uiState.update {
                            it.copy(
                                transferProgress = TransferProgress(
                                    title = "Creating ZIP archive…",
                                    currentFile = name,
                                    completedItems = done,
                                    totalItems = total
                                )
                            )
                        }
                    }
                )
            }
            _uiState.update { it.copy(transferProgress = null, selectedPaths = emptySet()) }
            handleOutcome(res) { refreshAll() }
        }
    }

    fun openArchivePreview(zipPath: String) {
        _uiState.update {
            it.copy(
                activeArchivePath = zipPath,
                archiveEntries = emptyList(),
                isLoadingArchive = true,
                archiveError = null
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            when (val res = archiveEngine.listZipEntries(File(zipPath))) {
                is OperationOutcome.Success -> _uiState.update {
                    it.copy(archiveEntries = res.value, isLoadingArchive = false)
                }
                is OperationOutcome.Failure -> _uiState.update {
                    it.copy(archiveError = res.message, isLoadingArchive = false)
                }
            }
        }
    }

    fun extractActiveArchive(destinationParent: String) {
        val zipPath = _uiState.value.activeArchivePath ?: return
        val zipFile = File(zipPath)
        val folderName = zipFile.nameWithoutExtension.ifBlank { "Extracted" }
        val targetDir = File(destinationParent, folderName)
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    transferProgress = TransferProgress(
                        title = "Extracting archive…",
                        currentFile = zipFile.name,
                        completedItems = 0,
                        totalItems = 1
                    )
                )
            }
            val res = withContext(Dispatchers.IO) {
                archiveEngine.extractZip(
                    zipFile = zipFile,
                    destinationDir = targetDir,
                    onProgress = { name, count ->
                        _uiState.update {
                            it.copy(
                                transferProgress = TransferProgress(
                                    title = "Extracting archive…",
                                    currentFile = name,
                                    completedItems = count,
                                    totalItems = _uiState.value.archiveEntries.size.coerceAtLeast(count)
                                )
                            )
                        }
                    }
                )
            }
            _uiState.update { it.copy(transferProgress = null) }
            handleOutcome(res) { refreshAll() }
        }
    }

    fun extractSingleArchiveEntry(entryName: String, destinationDir: String) {
        val zipPath = _uiState.value.activeArchivePath ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                archiveEngine.extractSingleEntry(File(zipPath), entryName, File(destinationDir))
            }
            handleOutcome(res) { refreshAll() }
        }
    }

    // Viewers
    fun openImageViewer(item: FileItem, pool: List<FileItem> = _uiState.value.directoryItems) {
        recordOpened(item)
        val siblingImages = pool.filter { it.isImage }.ifEmpty { listOf(item) }
        val idx = siblingImages.indexOfFirst { it.path == item.path }.coerceAtLeast(0)
        _uiState.update { it.copy(activeImageList = siblingImages, activeImageIndex = idx) }
    }

    fun openPdfViewer(item: FileItem) {
        recordOpened(item)
        _uiState.update { it.copy(activePdfPath = item.path) }
    }

    fun openMediaPlayer(item: FileItem) {
        recordOpened(item)
        _uiState.update { it.copy(activeMediaItem = item) }
    }

    // Tools: Storage Analyzer, Large Files, Duplicate Finder
    fun runStorageAnalysis() {
        if (!_uiState.value.hasStoragePermission) return
        viewModelScope.launch {
            _uiState.update { it.copy(isAnalyzing = true) }
            val report = withContext(Dispatchers.IO) {
                analyzer.analyzeStorage(
                    root = storageHelper.primaryStorageRoot(),
                    excludedPaths = setOf(storageHelper.getTrashDirectory().absolutePath)
                )
            }
            _uiState.update { it.copy(analysisReport = report, isAnalyzing = false) }
        }
    }

    fun runLargeFilesScan(thresholdMb: Int = preferences.value.largeFileThresholdMb) {
        if (!_uiState.value.hasStoragePermission) return
        viewModelScope.launch {
            _uiState.update { it.copy(isScanningLarge = true) }
            val minBytes = thresholdMb.toLong() * 1024L * 1024L
            val results = withContext(Dispatchers.IO) {
                analyzer.findLargeFiles(
                    root = storageHelper.primaryStorageRoot(),
                    minSizeBytes = minBytes,
                    excludedPaths = setOf(storageHelper.getTrashDirectory().absolutePath)
                )
            }
            _uiState.update { it.copy(largeFiles = results, isScanningLarge = false) }
        }
    }

    fun runDuplicateScan() {
        if (!_uiState.value.hasStoragePermission) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(isScanningDuplicates = true, duplicateScanStatus = "Scanning files…")
            }
            val groups = withContext(Dispatchers.IO) {
                analyzer.findDuplicates(
                    root = storageHelper.primaryStorageRoot(),
                    minSizeBytes = 1024L,
                    excludedPaths = setOf(storageHelper.getTrashDirectory().absolutePath),
                    onProgress = { status ->
                        _uiState.update { it.copy(duplicateScanStatus = status) }
                    }
                )
            }
            _uiState.update {
                it.copy(duplicateGroups = groups, isScanningDuplicates = false, duplicateScanStatus = "")
            }
        }
    }

    // Settings & Preferences
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setDynamicColor(enabled) }
    }

    fun setFloatingNavBar(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setFloatingNavBar(enabled) }
    }

    fun setViewMode(mode: ViewMode) {
        viewModelScope.launch { prefsRepo.setViewMode(mode) }
    }

    fun setSort(option: SortOption, order: SortOrder) {
        viewModelScope.launch {
            prefsRepo.setSort(option, order)
            refreshCurrentBrowse()
        }
    }

    fun setFoldersFirst(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setFoldersFirst(enabled)
            refreshCurrentBrowse()
        }
    }

    fun setShowHidden(show: Boolean) {
        viewModelScope.launch {
            prefsRepo.setShowHidden(show)
            refreshCurrentBrowse()
        }
    }

    fun setConfirmBeforeDelete(confirm: Boolean) {
        viewModelScope.launch { prefsRepo.setConfirmBeforeDelete(confirm) }
    }

    fun setLargeFileThresholdMb(mb: Int) {
        viewModelScope.launch {
            prefsRepo.setLargeFileThresholdMb(mb)
            if (_uiState.value.largeFiles.isNotEmpty() || _uiState.value.isScanningLarge) {
                runLargeFilesScan(mb)
            }
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setHapticsEnabled(enabled) }
    }

    fun toggleFavorite(path: String) {
        viewModelScope.launch {
            val wasFav = path in preferences.value.favoritePaths
            prefsRepo.toggleFavorite(path)
            emitMessage(if (wasFav) "Removed from favorites" else "Added to favorites")
        }
    }

    private fun <T> handleOutcome(outcome: OperationOutcome<T>, onSuccess: () -> Unit = {}) {
        when (outcome) {
            is OperationOutcome.Success -> {
                outcome.message?.let { emitMessage(it) }
                onSuccess()
            }
            is OperationOutcome.Failure -> emitMessage(outcome.message)
        }
    }

    fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }
}
