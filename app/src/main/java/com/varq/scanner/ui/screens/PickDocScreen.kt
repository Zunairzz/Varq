package com.varq.scanner.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.Tools
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.theme.Varq

/** Lets the user choose which document a tool should work on. */
@Composable
fun PickDocScreen(vm: VarqViewModel, nav: NavHostController, tool: String) {
    val docs by vm.docs.collectAsStateWithLifecycle()
    val queued by vm.mergeQueue.collectAsStateWithLifecycle()
    val shown = if (tool == Tools.MERGE) docs.filterNot { it.id in queued } else docs

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.pick_document), onBack = { nav.popBackStack() })
        if (shown.isEmpty()) {
            Text(stringResource(R.string.no_files), style = MaterialTheme.typography.bodyMedium, color = Varq.colors.muted, modifier = Modifier.padding(24.dp))
        }
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(shown, key = { it.id }) { doc ->
                DocRow(doc = doc, vm = vm, onShare = null, onOpen = {
                    when (tool) {
                        Tools.MERGE -> {
                            vm.queueForMerge(listOf(doc.id))
                            nav.popBackStack()
                        }
                        Tools.COMPRESS -> nav.navigate(Routes.doc(doc.id, share = true)) { popUpTo(Routes.pick(tool)) { inclusive = true } }
                        Tools.TEXT -> nav.navigate(Routes.ocr(doc.id, 0)) { popUpTo(Routes.pick(tool)) { inclusive = true } }
                        Tools.SIGN -> nav.navigate(Routes.sign(doc.id, doc.pageCount - 1)) { popUpTo(Routes.pick(tool)) { inclusive = true } }
                        else -> nav.navigate(Routes.doc(doc.id)) { popUpTo(Routes.pick(tool)) { inclusive = true } }
                    }
                })
            }
        }
    }
}
