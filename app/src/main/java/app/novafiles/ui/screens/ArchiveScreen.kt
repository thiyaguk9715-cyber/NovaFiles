package app.novafiles.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.novafiles.core.util.FileClassifier
import app.novafiles.core.util.Formatters
import app.novafiles.ui.components.DestinationPickerSheet
import app.novafiles.ui.components.colorForCategory
import app.novafiles.ui.components.iconForCategory
import app.novafiles.ui.state.NovaUiState
import java.io.File

@Composable
fun ArchivePreviewScreen(
    state: NovaUiState,
    onBack: () -> Unit,
    onExtractAll: (String) -> Unit,
    onExtractSingle: (String, String) -> Unit,
    onCreateFolder: (String, String) -> Unit
) {
    val archiveFile = state.activeArchivePath?.let { File(it) }
    var filter by remember { mutableStateOf("") }
    var showDestPicker by remember { mutableStateOf(false) }
    var pendingSingleEntry by remember { mutableStateOf<String?>(null) }

    val filtered = remember(state.archiveEntries, filter) {
        if (filter.isBlank()) state.archiveEntries
        else state.archiveEntries.filter { it.name.contains(filter.trim(), ignoreCase = true) }
    }
    val totalUncompressed = remember(state.archiveEntries) {
        state.archiveEntries.sumOf { it.uncompressedSize }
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
                Text(
                    archiveFile?.name ?: "Archive preview",
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${Formatters.formatCount(state.archiveEntries.size, "entry", "entries")} · ${Formatters.formatBytes(totalUncompressed)} uncompressed",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (state.archiveEntries.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = filter,
                    onValueChange = { filter = it },
                    placeholder = { Text("Filter entries…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filter.isNotEmpty()) {
                            IconButton(onClick = { filter = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = { showDestPicker = true },
                    shape = CircleShape
                ) {
                    Icon(Icons.Rounded.Unarchive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Extract")
                }
            }
        }

        when {
            state.isLoadingArchive -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            state.archiveError != null -> {
                Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.FolderZip, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(56.dp))
                        Spacer(Modifier.height(10.dp))
                        Text(state.archiveError, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.name }) { entry ->
                        val ext = entry.displayName.substringAfterLast('.', "")
                        val cat = FileClassifier.classifyExtension(ext)
                        val accent = if (entry.isDirectory) MaterialTheme.colorScheme.primary else colorForCategory(cat)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (entry.isDirectory) Icons.Rounded.Folder else iconForCategory(cat),
                                        contentDescription = null,
                                        tint = accent
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        entry.displayName.ifBlank { entry.name },
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        if (entry.isDirectory) entry.name else buildString {
                                            append(Formatters.formatBytes(entry.uncompressedSize))
                                            if (entry.compressionRatio > 0) {
                                                append("  ·  -${entry.compressionRatio}%")
                                            }
                                            if (entry.name.contains('/')) {
                                                append("  ·  ${entry.name.substringBeforeLast('/')}")
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (!entry.isDirectory) {
                                    IconButton(onClick = { pendingSingleEntry = entry.name }) {
                                        Icon(
                                            Icons.Rounded.Download,
                                            contentDescription = "Extract entry",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDestPicker) {
        DestinationPickerSheet(
            title = "Extract archive to",
            startPath = archiveFile?.parent ?: state.primaryRoot,
            primaryRoot = state.primaryRoot,
            onConfirm = { dest ->
                showDestPicker = false
                onExtractAll(dest)
            },
            onCreateFolder = onCreateFolder,
            onDismiss = { showDestPicker = false }
        )
    }

    pendingSingleEntry?.let { entryName ->
        DestinationPickerSheet(
            title = "Extract file to",
            startPath = archiveFile?.parent ?: state.primaryRoot,
            primaryRoot = state.primaryRoot,
            onConfirm = { dest ->
                pendingSingleEntry = null
                onExtractSingle(entryName, dest)
            },
            onCreateFolder = onCreateFolder,
            onDismiss = { pendingSingleEntry = null }
        )
    }
}
