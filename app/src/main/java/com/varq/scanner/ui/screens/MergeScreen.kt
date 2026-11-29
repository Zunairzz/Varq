package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.pdf.formatBytes
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.Tools
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.PageThumb
import com.varq.scanner.ui.components.PrimaryButton
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.openNewDoc
import com.varq.scanner.ui.theme.Varq

@Composable
fun MergeScreen(vm: VarqViewModel, nav: NavHostController) {
    val colors = Varq.colors
    val docs by vm.docs.collectAsStateWithLifecycle()
    val queue by vm.mergeQueue.collectAsStateWithLifecycle()
    val items = queue.mapNotNull { id -> docs.firstOrNull { it.id == id } }
    val totalPages = items.sumOf { it.pageCount }
    val totalBytes = items.sumOf { vm.repo.sizeOf(it) }

    fun move(from: Int, to: Int) {
        if (to !in queue.indices) return
        vm.setMergeQueue(queue.toMutableList().apply { add(to, removeAt(from)) })
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.merge_title), onBack = { nav.popBackStack() }, subtitle = stringResource(R.string.merge_sub))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(items, key = { _, d -> d.id }) { index, doc ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(colors.accentSoft), contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelMedium, color = colors.accent)
                    }
                    Spacer(Modifier.width(12.dp))
                    PageThumb(vm.repo.pageFile(doc, 0), 36.dp, 46.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(doc.name, style = MaterialTheme.typography.labelLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text("${pagesLabel(doc.pageCount)} · ${formatBytes(vm.repo.sizeOf(doc))}", style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    }
                    IconButton(onClick = { move(index, index - 1) }, enabled = index > 0) {
                        Icon(Icons.Outlined.KeyboardArrowUp, contentDescription = stringResource(R.string.move_earlier))
                    }
                    IconButton(onClick = { move(index, index + 1) }, enabled = index < items.size - 1) {
                        Icon(Icons.Outlined.KeyboardArrowDown, contentDescription = stringResource(R.string.move_later))
                    }
                    IconButton(onClick = { vm.setMergeQueue(queue - doc.id) }) {
                        Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.delete))
                    }
                }
            }
            item {
                Box(
                    Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(16.dp))
                        .border(1.5.dp, colors.line, RoundedCornerShape(16.dp))
                        .clickable(role = Role.Button) { nav.navigate(Routes.pick(Tools.MERGE)) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(R.string.add_file), style = MaterialTheme.typography.labelLarge, color = colors.ink)
                }
            }
            if (items.isNotEmpty()) {
                item {
                    Row(
                        Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface).padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(stringResource(R.string.new_file), color = colors.muted, style = MaterialTheme.typography.bodyMedium)
                        Text("${stringResource(R.string.merge_summary, totalPages)} · ${formatBytes(totalBytes)}", color = colors.ink, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().background(colors.surface).padding(16.dp)) {
            if (items.size < 2) {
                Text(stringResource(R.string.merge_need_two), style = MaterialTheme.typography.labelSmall, color = colors.muted, modifier = Modifier.padding(bottom = 8.dp))
            }
            PrimaryButton(
                stringResource(R.string.merge_action),
                onClick = { vm.merge { doc -> nav.popBackStack(); nav.openNewDoc(doc.id) } },
                enabled = items.size >= 2,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
