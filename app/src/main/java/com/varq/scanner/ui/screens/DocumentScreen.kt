package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.varq.scanner.R
import com.varq.scanner.pdf.formatBytes
import com.varq.scanner.scan.rememberScanner
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.CircleIconButton
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.theme.Varq
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DocumentScreen(vm: VarqViewModel, nav: NavHostController, docId: String, openShare: Boolean) {
    val colors = Varq.colors
    val docs by vm.docs.collectAsStateWithLifecycle()
    val doc = docs.firstOrNull { it.id == docId }
    var showShare by rememberSaveable { mutableStateOf(openShare) }
    var menu by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    var picked by remember { mutableStateOf(setOf<Int>()) }
    val addPages = rememberScanner { uris -> vm.addPages(docId, uris) }

    if (doc == null) {
        LaunchedEffect(Unit) { nav.popBackStack() }
        return
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            TopBar(title = "", onBack = {
                if (selecting) { selecting = false; picked = emptySet() } else nav.popBackStack()
            }) {
                Box {
                    CircleIconButton(Icons.Outlined.MoreHoriz, stringResource(R.string.more), { menu = true })
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.rename)) }, onClick = { menu = false; renaming = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.select_pages)) }, onClick = { menu = false; selecting = true })
                        DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = colors.danger) }, onClick = { menu = false; askDelete = true })
                    }
                }
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(doc.name, style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(
                    listOfNotNull(
                        pagesLabel(doc.pageCount),
                        formatBytes(vm.repo.sizeOf(doc)),
                        doc.folder,
                        SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(doc.createdAt)),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.muted,
                )
                if (selecting) {
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.tap_to_select), style = MaterialTheme.typography.labelSmall, color = colors.accent)
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 120.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                itemsIndexed(doc.pages, key = { _, page -> page }) { index, _ ->
                    val isPicked = index in picked
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier.fillMaxWidth().aspectRatio(0.72f).clip(RoundedCornerShape(6.dp))
                                .background(colors.surface)
                                .then(if (isPicked) Modifier.background(colors.accentSoft) else Modifier)
                                .clickable(role = Role.Button) {
                                    if (selecting) picked = if (isPicked) picked - index else picked + index
                                    else nav.navigate(Routes.ocr(doc.id, index))
                                },
                        ) {
                            AsyncImage(
                                model = vm.repo.pageFile(doc, index),
                                contentDescription = stringResource(R.string.page_n, index + 1),
                                modifier = Modifier.fillMaxSize().padding(if (isPicked) 6.dp else 0.dp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text("${index + 1}", style = MaterialTheme.typography.labelSmall, color = if (isPicked) colors.accent else colors.muted)
                    }
                }
            }
        }

        val barModifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(colors.surface).padding(12.dp)
        if (selecting) {
            Row(barModifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val single = picked.singleOrNull()
                BottomAction(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.move_earlier), Modifier.weight(1f), enabled = single != null && single > 0) {
                    single?.let { vm.movePage(doc.id, it, it - 1); picked = setOf(it - 1) }
                }
                BottomAction(Icons.AutoMirrored.Outlined.ArrowForward, stringResource(R.string.move_later), Modifier.weight(1f), enabled = single != null && single < doc.pageCount - 1) {
                    single?.let { vm.movePage(doc.id, it, it + 1); picked = setOf(it + 1) }
                }
                BottomAction(Icons.Outlined.ContentCut, stringResource(R.string.extract_pages), Modifier.weight(1f), enabled = picked.isNotEmpty()) {
                    vm.extractPages(doc.id, picked.toList()) { nav.navigate(Routes.doc(it.id, share = true)) }
                    selecting = false; picked = emptySet()
                }
                BottomAction(Icons.Outlined.Delete, stringResource(R.string.delete_pages), Modifier.weight(1f), enabled = picked.isNotEmpty(), tint = colors.danger) {
                    vm.deletePages(doc.id, picked)
                    selecting = false; picked = emptySet()
                }
            }
        } else {
            Row(barModifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BottomAction(Icons.Outlined.Add, stringResource(R.string.add_page), Modifier.weight(1f), onClick = addPages)
                BottomAction(Icons.Outlined.TextFields, stringResource(R.string.quick_text), Modifier.weight(1f)) { nav.navigate(Routes.ocr(doc.id, 0)) }
                BottomAction(Icons.Outlined.Draw, stringResource(R.string.sign), Modifier.weight(1f)) { nav.navigate(Routes.sign(doc.id, doc.pageCount - 1)) }
                BottomAction(Icons.Outlined.Share, stringResource(R.string.share), Modifier.weight(1f), filled = true) { showShare = true }
            }
        }
    }

    if (showShare) ExportSheet(vm, doc) { showShare = false }

    if (renaming) {
        TextInputDialog(stringResource(R.string.rename), doc.name, onDismiss = { renaming = false }) {
            vm.rename(doc.id, it)
            renaming = false
        }
    }

    if (askDelete) {
        AlertDialog(
            onDismissRequest = { askDelete = false },
            title = { Text(stringResource(R.string.delete_confirm_title, 1)) },
            text = { Text(stringResource(R.string.delete_confirm_body)) },
            confirmButton = {
                TextButton(onClick = { askDelete = false; vm.delete(listOf(doc.id)) }) {
                    Text(stringResource(R.string.delete), color = colors.danger)
                }
            },
            dismissButton = { TextButton(onClick = { askDelete = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
}

@Composable
private fun BottomAction(
    icon: ImageVector,
    label: String,
    modifier: Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    tint: Color = Varq.colors.ink,
    onClick: () -> Unit,
) {
    val colors = Varq.colors
    val fg = when {
        !enabled -> colors.line
        filled -> colors.onAccent
        else -> tint
    }
    Column(
        modifier.heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
            .background(if (filled) colors.accent else Color.Transparent)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = fg, maxLines = 1)
    }
}
