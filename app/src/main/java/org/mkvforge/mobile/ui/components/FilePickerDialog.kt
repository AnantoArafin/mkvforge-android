// SPDX-License-Identifier: GPL-2.0-or-later
// Copyright (C) 2026 AnantoArafin

package org.mkvforge.mobile.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.InsertDriveFile
import androidx.compose.material.icons.rounded.SdStorage
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.mkvforge.mobile.data.BrowserItem
import org.mkvforge.mobile.data.FileBrowser
import org.mkvforge.mobile.data.StorageRoot
import java.io.File

enum class PickerMode { File, Files, Folder }

/**
 * The built-in file manager. It browses folders on the device and returns the chosen file paths
 * or folder path. When storage access is off, it asks for it and offers the system picker.
 */
@Composable
fun FilePickerDialog(
    title: String,
    mode: PickerMode,
    hasAccess: Boolean,
    roots: List<StorageRoot>,
    initialPath: String? = null,
    onRequestAccess: () -> Unit,
    onOpenSystemPicker: (() -> Unit)?,
    onPickFiles: (List<String>) -> Unit,
    onPickFolder: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var currentPath by remember {
        val start = initialPath?.takeIf { path ->
            hasAccess && path.isNotBlank() && File(path).isDirectory &&
                roots.any { path == it.path || path.startsWith(it.path.trimEnd('/') + "/") }
        }
        mutableStateOf(start ?: roots.firstOrNull()?.path.orEmpty())
    }
    var items by remember { mutableStateOf<List<BrowserItem>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Set<String>>(emptySet()) }
    var reloadKey by remember { mutableIntStateOf(0) }

    val activeRoot = roots.firstOrNull { currentPath == it.path || currentPath.startsWith(it.path.trimEnd('/') + "/") }
    val atRoots = currentPath.isBlank()

    LaunchedEffect(currentPath, hasAccess, reloadKey) {
        selected = emptySet()
        if (currentPath.isBlank() || !hasAccess) {
            items = emptyList()
            error = null
            loading = false
            return@LaunchedEffect
        }
        loading = true
        val result = withContext(Dispatchers.IO) { FileBrowser.list(currentPath) }
        loading = false
        result.onSuccess { list ->
            items = if (mode == PickerMode.Folder) list.filter { it.isDirectory } else list
            error = null
        }.onFailure { e ->
            items = emptyList()
            error = e.message ?: "This folder cannot be opened."
        }
    }

    fun goUp() {
        val root = activeRoot
        if (root == null || currentPath == root.path) {
            currentPath = ""
        } else {
            val parent = File(currentPath).parentFile?.absolutePath
            currentPath = if (parent != null && parent.startsWith(root.path.trimEnd('/') + "/")) parent else ""
        }
    }

    BackHandler {
        if (!atRoots && hasAccess) goUp() else onDismiss()
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 6.dp, end = 6.dp, top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (hasAccess) {
                        IconButton(onClick = { currentPath = "" }) {
                            Icon(Icons.Rounded.SdStorage, contentDescription = "Storage locations")
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { goUp() }, enabled = !atRoots) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Up one folder")
                    }
                    val place = when {
                        atRoots -> "Storage locations"
                        activeRoot != null -> activeRoot.label + currentPath.removePrefix(activeRoot.path).replace("/", " / ")
                        else -> currentPath
                    }
                    Text(
                        text = place,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        !hasAccess -> AccessPanel(
                            onRequestAccess = onRequestAccess,
                            onOpenSystemPicker = onOpenSystemPicker,
                        )
                        atRoots -> RootsList(roots = roots, onOpen = { currentPath = it })
                        loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        error != null -> Column(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = error ?: "",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(12.dp))
                            Row {
                                TextButton(onClick = { reloadKey++ }) { Text("Try again") }
                                if (onOpenSystemPicker != null) {
                                    TextButton(onClick = onOpenSystemPicker) { Text("Open system file picker") }
                                }
                            }
                        }
                        items.isEmpty() -> Box(
                            modifier = Modifier.fillMaxSize().padding(24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (mode == PickerMode.Folder) "No folders in this folder." else "This folder is empty.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(items, key = { it.path }) { item ->
                                BrowserRow(
                                    item = item,
                                    mode = mode,
                                    selected = item.path in selected,
                                    onClick = {
                                        when {
                                            item.isDirectory -> currentPath = item.path
                                            mode == PickerMode.File -> onPickFiles(listOf(item.path))
                                            mode == PickerMode.Files ->
                                                selected = if (item.path in selected) selected - item.path else selected + item.path
                                        }
                                    },
                                )
                            }
                        }
                    }
                }

                if (hasAccess && !atRoots && !loading && error == null && mode != PickerMode.File) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        when (mode) {
                            PickerMode.Folder -> {
                                Text(
                                    text = activeRoot?.let { "${it.label} folder" } ?: "Selected folder",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = { onPickFolder(currentPath) }) {
                                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Use this folder")
                                }
                            }
                            PickerMode.Files -> {
                                Text(
                                    text = if (selected.isEmpty()) "Select files" else "${selected.size} selected",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Button(onClick = { onPickFiles(selected.toList()) }, enabled = selected.isNotEmpty()) {
                                    Text(if (selected.size > 1) "Add ${selected.size} files" else "Add file")
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AccessPanel(
    onRequestAccess: () -> Unit,
    onOpenSystemPicker: (() -> Unit)?,
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(52.dp),
        )
        Spacer(Modifier.height(14.dp))
        Text("Allow file access", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(
            text = "To show your files here, the app needs permission to read and write files on this device. Tap the button below and allow access.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Button(onClick = onRequestAccess) { Text("Allow access") }
        if (onOpenSystemPicker != null) {
            Spacer(Modifier.height(6.dp))
            TextButton(onClick = onOpenSystemPicker) { Text("Open system file picker instead") }
        }
    }
}

@Composable
private fun RootsList(roots: List<StorageRoot>, onOpen: (String) -> Unit) {
    if (roots.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(
                text = "No storage was found on this device.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(roots, key = { it.path }) { root ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpen(root.path) }
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.SdStorage, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(root.label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    Text(
                        text = root.path,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BrowserRow(item: BrowserItem, mode: PickerMode, selected: Boolean, onClick: () -> Unit) {
    val background = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else Color.Transparent
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (mode == PickerMode.Files && !item.isDirectory) {
            Checkbox(checked = selected, onCheckedChange = { onClick() })
            Spacer(Modifier.width(4.dp))
        }
        Icon(
            imageVector = if (item.isDirectory) Icons.Rounded.Folder else Icons.Rounded.InsertDriveFile,
            contentDescription = null,
            tint = if (item.isDirectory) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(24.dp),
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!item.isDirectory) {
                val detail = buildString {
                    append(FileBrowser.formatSize(item.sizeBytes))
                    if (item.lastModified > 0) append(" · ${FileBrowser.formatDate(item.lastModified)}")
                }
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }
    }
}
