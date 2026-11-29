package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.pdf.formatBytes
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.Pill
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.theme.Varq

@Composable
fun FilesScreen(vm: VarqViewModel, nav: NavHostController) {
    val docs by vm.docs.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var folder by rememberSaveable { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf(setOf<String>()) }
    var askDelete by remember { mutableStateOf(false) }
    var askMove by remember { mutableStateOf(false) }
    var askNewFolder by remember { mutableStateOf(false) }

    val shown = docs.filter { folder == null || it.folder == folder }
    val selecting = selected.isNotEmpty()
    val colors = Varq.colors

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(
                title = if (selecting) stringResource(R.string.selected_count, selected.size) else stringResource(R.string.files),
                onBack = { if (selecting) selected = emptySet() else nav.popBackStack() },
            ) {
                if (selecting) {
                    Text(
                        stringResource(R.string.select_all),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.accent,
                        modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) {
                            selected = shown.map { it.id }.toSet()
                        }.padding(10.dp),
                    )
                }
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Pill(stringResource(R.string.folder_all), folder == null, { folder = null })
                settings.folders.forEach { name -> Pill(name, folder == name, { folder = name }) }
                Pill(stringResource(R.string.new_folder), false, { askNewFolder = true }, dashed = true)
            }
            Text(
                stringResource(R.string.docs_summary, shown.size, formatBytes(shown.sumOf { vm.repo.sizeOf(it) })),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
            )
            if (shown.isEmpty()) {
                Text(
                    stringResource(R.string.no_files),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.muted,
                    modifier = Modifier.padding(24.dp),
                )
            }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(shown, key = { it.id }) { doc ->
                    val isSelected = doc.id in selected
                    DocRow(
                        doc = doc,
                        vm = vm,
                        selected = isSelected,
                        onOpen = {
                            if (selecting) selected = if (isSelected) selected - doc.id else selected + doc.id
                            else nav.navigate(Routes.doc(doc.id))
                        },
                        onShare = null,
                        onLongPress = { selected = selected + doc.id },
                    )
                }
            }
        }

        if (selecting) {
            Row(
                Modifier.align(Alignment.BottomCenter).padding(16.dp).fillMaxWidth().height(68.dp)
                    .clip(RoundedCornerShape(22.dp)).background(colors.bar),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BarAction(stringResource(R.string.quick_merge), colors.onBar, Modifier.weight(1f)) {
                    vm.setMergeQueue(shown.filter { it.id in selected }.map { it.id })
                    selected = emptySet()
                    nav.navigate(Routes.MERGE)
                }
                BarAction(stringResource(R.string.move), colors.onBar, Modifier.weight(1f)) { askMove = true }
                BarAction(stringResource(R.string.share), colors.onBar, Modifier.weight(1f)) {
                    val first = selected.first()
                    if (selected.size == 1) {
                        selected = emptySet()
                        nav.navigate(Routes.doc(first, share = true))
                    } else {
                        // Several files: join them first, then share the one PDF.
                        vm.setMergeQueue(shown.filter { it.id in selected }.map { it.id })
                        selected = emptySet()
                        nav.navigate(Routes.MERGE)
                    }
                }
                BarAction(stringResource(R.string.delete), Color(0xFFFFB4A0), Modifier.weight(1f)) { askDelete = true }
            }
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text(stringResource(R.string.delete_confirm_title, selected.size)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(selected)
                    selected = emptySet()
                    askDelete = false
                }) { Text(stringResource(R.string.delete), color = colors.danger) }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (askMove) {
        AlertDialog(
            onDismissRequest = { askMove = false },
            title = { Text(stringResource(R.string.move_to)) },
            text = {
                Column {
                    (listOf<String?>(null) + settings.folders).forEach { name ->
                        Text(
                            name ?: stringResource(R.string.no_folder),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable {
                                vm.moveToFolder(selected, name)
                                selected = emptySet()
                                askMove = false
                            }.padding(vertical = 14.dp, horizontal = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { askMove = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }

    if (askNewFolder) {
        TextInputDialog(
            title = stringResource(R.string.folder_name),
            initial = "",
            onDismiss = { askNewFolder = false },
            onConfirm = {
                vm.addFolder(it)
                askNewFolder = false
            },
        )
    }
}

@Composable
private fun BarAction(label: String, color: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.fillMaxSize().clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

/** A small dialog with one text field, used for folder names, renaming and stamp text. */
@Composable
fun TextInputDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var value by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { OutlinedTextField(value = value, onValueChange = { value = it }, singleLine = true) },
        confirmButton = {
            TextButton(onClick = { if (value.isNotBlank()) onConfirm(value.trim()) }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
