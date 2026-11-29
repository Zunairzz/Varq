package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Compress
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.scan.rememberPhotoPicker
import com.varq.scanner.scan.rememberScanner
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.Tools
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.ToolBadge
import com.varq.scanner.ui.openNewDoc
import com.varq.scanner.ui.theme.Varq

private class ToolItem(val icon: ImageVector, val name: Int, val sub: Int, val tint: Color, val bg: Color, val onClick: () -> Unit)

@Composable
fun ToolsScreen(vm: VarqViewModel, nav: NavHostController) {
    val colors = Varq.colors
    val scan = rememberScanner { uris -> vm.saveScan(uris, null) { nav.openNewDoc(it.id) } }
    val scanId = rememberScanner(pageLimit = 2) { uris ->
        vm.setIdCardUris(uris)
        nav.navigate(Routes.ID_CARD)
    }
    val photos = rememberPhotoPicker { uris -> vm.savePhotos(uris) { nav.openNewDoc(it.id) } }
    val green = Color(0xFF2F6B47) to Color(0xFFE1F0E7)
    val orange = Color(0xFFA8441F) to Color(0xFFFCE9E1)
    val blue = colors.accent to colors.accentSoft

    val tools = listOf(
        ToolItem(Icons.Outlined.Compress, R.string.tool_compress, R.string.tool_compress_sub, blue.first, blue.second) { nav.navigate(Routes.pick(Tools.COMPRESS)) },
        ToolItem(Icons.AutoMirrored.Outlined.CallMerge, R.string.tool_merge, R.string.tool_merge_sub, blue.first, blue.second) { nav.navigate(Routes.MERGE) },
        ToolItem(Icons.Outlined.TextFields, R.string.tool_text, R.string.tool_text_sub, green.first, green.second) { nav.navigate(Routes.pick(Tools.TEXT)) },
        ToolItem(Icons.Outlined.Draw, R.string.tool_sign, R.string.tool_sign_sub, green.first, green.second) { nav.navigate(Routes.pick(Tools.SIGN)) },
        ToolItem(Icons.Outlined.PhotoLibrary, R.string.tool_photos, R.string.tool_photos_sub, orange.first, orange.second, photos),
        ToolItem(Icons.Outlined.ContentCut, R.string.tool_split, R.string.tool_split_sub, orange.first, orange.second) { nav.navigate(Routes.pick(Tools.SPLIT)) },
        ToolItem(Icons.Outlined.Badge, R.string.tool_id, R.string.tool_id_sub, blue.first, blue.second, scanId),
    )

    // The bottom bar sits below the grid, not on top of it, so the last row is never hidden.
    Column(Modifier.fillMaxSize()) {
            Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp)) {
                Text(stringResource(R.string.tools_title), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
                Text(stringResource(R.string.tools_sub), style = MaterialTheme.typography.bodyMedium, color = colors.muted)
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(tools) { tool ->
                    Column(
                        Modifier.heightIn(min = 108.dp).clip(RoundedCornerShape(18.dp)).background(colors.surface)
                            .clickable(role = Role.Button, onClick = tool.onClick).padding(14.dp),
                    ) {
                        ToolBadge(tool.icon, tool.tint, tool.bg, size = 36.dp)
                        Spacer(Modifier.height(14.dp))
                        Text(stringResource(tool.name), style = MaterialTheme.typography.labelLarge, color = colors.ink)
                        Text(stringResource(tool.sub), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                    }
                }
            }
        BottomBar(
            modifier = Modifier,
            homeSelected = false,
            onHome = { nav.popBackStack(Routes.HOME, inclusive = false) },
            onScan = scan,
            onTools = {},
        )
    }
}
