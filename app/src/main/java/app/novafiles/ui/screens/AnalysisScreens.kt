package app.novafiles.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.model.FileCategory
import app.novafiles.core.model.FileItem
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.ConfirmDeleteDialog
import app.novafiles.ui.components.FileTypeBadge
import app.novafiles.ui.components.PermissionRequiredCard
import app.novafiles.ui.components.colorForCategory
import app.novafiles.ui.components.iconForCategory
import app.novafiles.ui.state.NovaUiState
import java.io.File

@Composable
fun StorageAnalysisScreen(
    state: NovaUiState,
    onBack: () -> Unit,
    onGrantAccess: () -> Unit,
    onRunScan: () -> Unit,
    onOpenFolder: (String) -> Unit,
    onOpenCategory: (FileCategory) -> Unit
) {
    LaunchedEffect(state.hasStoragePermission) {
        if (state.hasStoragePermission && state.analysisReport == null && !state.isAnalyzing) {
            onRunScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Text(
                "Storage analyzer",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onRunScan, enabled = state.hasStoragePermission && !state.isAnalyzing) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan")
            }
        }

        if (!state.hasStoragePermission) {
            Spacer(Modifier.height(16.dp))
            PermissionRequiredCard(onGrantAccess = onGrantAccess)
        } else if (state.isAnalyzing) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(14.dp))
                    Text("Analyzing local storage…", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Everything stays on your device",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val report = state.analysisReport
            if (report == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Button(onClick = onRunScan, shape = CircleShape) { Text("Start storage scan") }
                }
            } else {
                val total = report.totalScannedBytes.coerceAtLeast(1L)
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Summary card with multi-segment bar
                    item {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    Formatters.formatBytes(report.totalScannedBytes),
                                    style = MaterialTheme.typography.displaySmall
                                )
                                Text(
                                    "${Formatters.formatCount(report.totalFiles, "file")} across ${Formatters.formatCount(report.totalFolders, "folder")}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(16.dp))
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(18.dp)
                                        .clip(CircleShape)
                                ) {
                                    var offsetX = 0f
                                    report.categories.forEach { stat ->
                                        val frac = stat.totalBytes.toFloat() / total.toFloat()
                                        val w = (size.width * frac).coerceAtLeast(4f)
                                        drawRect(
                                            color = colorForCategory(stat.category),
                                            topLeft = Offset(offsetX, 0f),
                                            size = Size(w, size.height)
                                        )
                                        offsetX += w
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("By category", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 6.dp, start = 4.dp))
                    }
                    items(report.categories, key = { it.category.name }) { stat ->
                        val accent = colorForCategory(stat.category)
                        val share = (stat.totalBytes.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { onOpenCategory(stat.category) }
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(iconForCategory(stat.category), contentDescription = null, tint = accent)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stat.category.label, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            Formatters.formatCount(stat.count, "file"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(Formatters.formatBytes(stat.totalBytes), style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${(share * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent
                                        )
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { share },
                                    color = accent,
                                    trackColor = accent.copy(alpha = 0.14f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(CircleShape)
                                )
                            }
                        }
                    }

                    if (report.topFolders.isNotEmpty()) {
                        item {
                            Text("Largest folders", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
                        }
                        items(report.topFolders, key = { it.path }) { folder ->
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onOpenFolder(folder.path) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(folder.name, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            Formatters.formatCount(folder.fileCount, "file"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(Formatters.formatBytes(folder.totalBytes), style = MaterialTheme.typography.titleSmall)
                                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LargeFilesScreen(
    state: NovaUiState,
    thresholdMb: Int,
    onBack: () -> Unit,
    onGrantAccess: () -> Unit,
    onChangeThreshold: (Int) -> Unit,
    onRunScan: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onTrashPaths: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.hasStoragePermission) {
        if (state.hasStoragePermission && state.largeFiles.isEmpty() && !state.isScanningLarge) {
            onRunScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Large files", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Files larger than $thresholdMb MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRunScan, enabled = state.hasStoragePermission && !state.isScanningLarge) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan")
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(10, 25, 50, 100, 250, 500).forEach { mb ->
                FilterChip(
                    selected = thresholdMb == mb,
                    onClick = { onChangeThreshold(mb) },
                    label = { Text("≥ $mb MB") },
                    shape = CircleShape
                )
            }
        }

        if (!state.hasStoragePermission) {
            Spacer(Modifier.height(16.dp))
            PermissionRequiredCard(onGrantAccess = onGrantAccess)
        } else if (state.isScanningLarge) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Scanning for large files…", style = MaterialTheme.typography.titleMedium)
                }
            }
        } else if (state.largeFiles.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No files over $thresholdMb MB", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Lower the threshold above to inspect smaller files.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val totalFound = state.largeFiles.sumOf { it.size }
            Text(
                "${Formatters.formatCount(state.largeFiles.size, "file")} · ${Formatters.formatBytes(totalFound)} total",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(state.largeFiles, key = { it.path }) { item ->
                    val checked = item.path in selected
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenItem(item) }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = {
                                    selected = if (it) selected + item.path else selected - item.path
                                }
                            )
                            FileTypeBadge(item = item, size = 44)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    File(item.parentPath ?: "").name,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Text(
                                Formatters.formatBytes(item.size),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
            if (selected.isNotEmpty()) {
                val selBytes = state.largeFiles.filter { it.path in selected }.sumOf { it.size }
                Surface(
                    tonalElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${selected.size} selected · ${Formatters.formatBytes(selBytes)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Button(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Move to Bin")
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Move ${Formatters.formatCount(selected.size, "file")} to Recycle Bin?",
            message = "Selected large files will be moved to the Recycle Bin where you can restore them if needed.",
            confirmLabel = "Move to Bin",
            onConfirm = {
                onTrashPaths(selected.toList())
                selected = emptySet()
                confirmDelete = false
            },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
fun DuplicatesScreen(
    state: NovaUiState,
    onBack: () -> Unit,
    onGrantAccess: () -> Unit,
    onRunScan: () -> Unit,
    onOpenItem: (FileItem) -> Unit,
    onTrashPaths: (List<String>) -> Unit
) {
    var selected by remember { mutableStateOf(setOf<String>()) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state.hasStoragePermission) {
        if (state.hasStoragePermission && state.duplicateGroups.isEmpty() && !state.isScanningDuplicates) {
            onRunScan()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Duplicate finder", style = MaterialTheme.typography.headlineMedium)
                val wasted = state.duplicateGroups.sumOf { it.wastedBytes }
                Text(
                    if (state.duplicateGroups.isEmpty()) "Exact SHA-256 verification"
                    else "${Formatters.formatCount(state.duplicateGroups.size, "group")} · ${Formatters.formatBytes(wasted)} reclaimable",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onRunScan, enabled = state.hasStoragePermission && !state.isScanningDuplicates) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Rescan")
            }
        }

        if (!state.hasStoragePermission) {
            Spacer(Modifier.height(16.dp))
            PermissionRequiredCard(onGrantAccess = onGrantAccess)
        } else if (state.isScanningDuplicates) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text(
                        state.duplicateScanStatus.ifBlank { "Scanning…" },
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Comparing byte size, partial hash, and full SHA-256",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else if (state.duplicateGroups.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No duplicates found", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Your storage is clean — zero identical duplicate files detected.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        // Smart select: keep the newest file in each group, select all extra copies
                        selected = state.duplicateGroups.flatMap { group ->
                            group.files.sortedByDescending { it.lastModified }.drop(1).map { it.path }
                        }.toSet()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Keep newest")
                }
                OutlinedButton(
                    onClick = {
                        selected = state.duplicateGroups.flatMap { group ->
                            group.files.sortedBy { it.lastModified }.drop(1).map { it.path }
                        }.toSet()
                    },
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Keep oldest")
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(state.duplicateGroups, key = { it.sha256 }) { group ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${group.files.size} identical · ${Formatters.formatBytes(group.fileSize)} each",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "SHA ${group.sha256.take(8)}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                            group.files.forEach { file ->
                                val isChecked = file.path in selected
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenItem(file) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isChecked,
                                        onCheckedChange = {
                                            selected = if (it) selected + file.path else selected - file.path
                                        }
                                    )
                                    FileTypeBadge(item = file, size = 36)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            Formatters.friendlyPath(file.parentPath ?: "", state.primaryRoot),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (selected.isNotEmpty()) {
                val allFiles = state.duplicateGroups.flatMap { it.files }.associateBy { it.path }
                val selBytes = selected.sumOf { allFiles[it]?.size ?: 0L }
                Surface(tonalElevation = 6.dp, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "${selected.size} selected · ${Formatters.formatBytes(selBytes)}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        Button(
                            onClick = { confirmDelete = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError
                            ),
                            shape = CircleShape
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Move to Bin")
                        }
                    }
                }
            }
        }
    }

    if (confirmDelete) {
        ConfirmDeleteDialog(
            title = "Move ${Formatters.formatCount(selected.size, "duplicate")} to Recycle Bin?",
            message = "Files will be safely moved to the Recycle Bin so you can restore them anytime.",
            confirmLabel = "Move to Bin",
            onConfirm = {
                onTrashPaths(selected.toList())
                selected = emptySet()
                confirmDelete = false
            },
            onDismiss = { confirmDelete = false }
        )
    }
}
