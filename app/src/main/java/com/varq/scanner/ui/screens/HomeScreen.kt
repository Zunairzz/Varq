package com.varq.scanner.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.CallMerge
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.data.Doc
import com.varq.scanner.pdf.formatBytes
import com.varq.scanner.scan.rememberPhotoPicker
import com.varq.scanner.scan.rememberScanner
import com.varq.scanner.ui.Language
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.Tools
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.CircleIconButton
import com.varq.scanner.ui.components.PageThumb
import com.varq.scanner.ui.components.SectionLabel
import com.varq.scanner.ui.components.ToolBadge
import com.varq.scanner.ui.openNewDoc
import com.varq.scanner.ui.theme.Varq
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(vm: VarqViewModel, nav: NavHostController) {
    val docs by vm.docs.collectAsStateWithLifecycle()
    val scan = rememberScanner { uris -> vm.saveScan(uris, folder = null) { nav.openNewDoc(it.id) } }
    val scanId = rememberScanner(pageLimit = 2) { uris ->
        vm.setIdCardUris(uris)
        nav.navigate(Routes.ID_CARD)
    }
    val pickPhotos = rememberPhotoPicker { uris -> vm.savePhotos(uris) { nav.openNewDoc(it.id) } }

    // The scan button and the bottom bar sit below the content, not on top of it,
    // so no card is ever hidden behind them, whatever the screen or font size.
    Column(Modifier.fillMaxSize()) {
            HomeHeader(onSettings = { nav.navigate(Routes.SETTINGS) })
            if (docs.isEmpty()) {
                EmptyHome(onIdCard = scanId, onPhotos = pickPhotos, onText = scan, modifier = Modifier.weight(1f))
                ScanFirstButton(onClick = scan, modifier = Modifier.align(Alignment.CenterHorizontally).padding(vertical = 12.dp))
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    item { SearchField(onClick = { nav.navigate(Routes.SEARCH) }) }
                    item {
                        Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuickAction(Icons.Outlined.Badge, stringResource(R.string.quick_id), scanId, Modifier.weight(1f))
                            QuickAction(Icons.Outlined.PhotoLibrary, stringResource(R.string.quick_photos), pickPhotos, Modifier.weight(1f))
                            QuickAction(Icons.Outlined.TextFields, stringResource(R.string.quick_text), { nav.navigate(Routes.pick(Tools.TEXT)) }, Modifier.weight(1f))
                            QuickAction(Icons.AutoMirrored.Outlined.CallMerge, stringResource(R.string.quick_merge), { nav.navigate(Routes.MERGE) }, Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(
                            Modifier.fillMaxWidth().padding(top = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(stringResource(R.string.recent), style = MaterialTheme.typography.titleLarge, color = Varq.colors.ink)
                            Text(
                                stringResource(R.string.all_files),
                                style = MaterialTheme.typography.labelMedium,
                                color = Varq.colors.accent,
                                modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                    .clickable(role = Role.Button) { nav.navigate(Routes.FILES) }
                                    .padding(8.dp),
                            )
                        }
                    }
                    items(docs.take(6), key = { it.id }) { doc ->
                        DocRow(
                            doc = doc,
                            vm = vm,
                            onOpen = { nav.navigate(Routes.doc(doc.id)) },
                            onShare = { nav.navigate(Routes.doc(doc.id, share = true)) },
                        )
                    }
                    item {
                        Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Lock, contentDescription = null, tint = Varq.colors.good, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.offline_note), style = MaterialTheme.typography.bodySmall, color = Varq.colors.good)
                        }
                    }
                }
            }
        BottomBar(
            modifier = Modifier,
            homeSelected = true,
            onHome = {},
            onScan = scan,
            onTools = { nav.navigate(Routes.TOOLS) { launchSingleTop = true } },
            showScan = docs.isNotEmpty(),
        )
    }
}

/** The large "Scan your first page" button shown while there are no documents yet. */
@Composable
private fun ScanFirstButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(30.dp),
        color = Varq.colors.accent,
        modifier = modifier.shadow(12.dp, RoundedCornerShape(30.dp)),
    ) {
        Row(Modifier.padding(horizontal = 28.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.DocumentScanner, contentDescription = null, tint = Varq.colors.onAccent)
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.scan_first), style = MaterialTheme.typography.labelLarge, color = Varq.colors.onAccent)
        }
    }
}

@Composable
private fun HomeHeader(onSettings: () -> Unit) {
    val colors = Varq.colors
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                append("varq")
                withStyle(SpanStyle(color = colors.accent)) { append(".") }
            },
            fontSize = 26.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp, color = colors.ink,
            modifier = Modifier.weight(1f),
        )
        val lang = Language.current()
        Surface(
            onClick = { Language.set(if (lang == "ur") "en" else "ur") },
            shape = RoundedCornerShape(22.dp),
            color = colors.surface,
            border = BorderStroke(1.dp, colors.line),
            modifier = Modifier.heightIn(min = 44.dp),
        ) {
            Box(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
                Text("EN · اردو", style = MaterialTheme.typography.labelMedium, color = colors.ink)
            }
        }
        Spacer(Modifier.width(8.dp))
        CircleIconButton(Icons.Outlined.Settings, stringResource(R.string.settings), onSettings)
    }
}

@Composable
private fun SearchField(onClick: () -> Unit) {
    val colors = Varq.colors
    Row(
        Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface)
            .border(1.dp, colors.line, RoundedCornerShape(16.dp)).clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyMedium, color = colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier) {
    val colors = Varq.colors
    Column(
        modifier.height(88.dp).clip(RoundedCornerShape(18.dp)).background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ToolBadge(icon, colors.accent, colors.accentSoft)
        Spacer(Modifier.height(8.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** One document in a list: first page, name, pages · size · date, and a share button. */
@Composable
fun DocRow(doc: Doc, vm: VarqViewModel, onOpen: () -> Unit, onShare: (() -> Unit)?, selected: Boolean = false, onLongPress: (() -> Unit)? = null) {
    val colors = Varq.colors
    val meta = buildString {
        append(pagesLabel(doc.pageCount))
        append(" · ")
        append(formatBytes(vm.repo.sizeOf(doc)))
        append(" · ")
        append(SimpleDateFormat("d MMM", Locale.getDefault()).format(Date(doc.createdAt)))
    }
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surface)
            .border(2.dp, if (selected) colors.accent else androidx.compose.ui.graphics.Color.Transparent, RoundedCornerShape(18.dp))
            .combinedClickableCompat(onClick = onOpen, onLongClick = onLongPress)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PageThumb(vm.repo.pageFile(doc, 0), 48.dp, 62.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(doc.name, style = MaterialTheme.typography.labelLarge, color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(3.dp))
            Text(meta, style = MaterialTheme.typography.bodySmall, color = colors.muted, maxLines = 1)
        }
        if (onShare != null) {
            CircleIconButton(Icons.Outlined.Share, stringResource(R.string.share), onShare, background = colors.ground)
        }
    }
}

@Composable
fun pagesLabel(count: Int): String =
    if (count == 1) stringResource(R.string.one_page) else stringResource(R.string.pages_count, count)

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: (() -> Unit)?): Modifier =
    this.then(Modifier.combinedClickable(onClick = onClick, onLongClick = onLongClick))

@Composable
private fun EmptyHome(onIdCard: () -> Unit, onPhotos: () -> Unit, onText: () -> Unit, modifier: Modifier = Modifier) {
    val colors = Varq.colors
    // Scrolls when the tips do not fit, on a small phone or with a large font.
    Column(
        modifier.fillMaxWidth().verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp).padding(bottom = 16.dp),
    ) {
        Spacer(Modifier.height(28.dp))
        Box(
            Modifier.align(Alignment.CenterHorizontally).size(120.dp, 150.dp)
                .border(2.dp, colors.line, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = colors.muted, modifier = Modifier.size(36.dp))
        }
        Spacer(Modifier.height(20.dp))
        Text(
            stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, color = colors.ink,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.empty_body), style = MaterialTheme.typography.bodyMedium, color = colors.muted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(horizontal = 20.dp).align(Alignment.CenterHorizontally),
        )
        Spacer(Modifier.height(28.dp))
        SectionLabel(stringResource(R.string.try_these))
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TipRow(Icons.Outlined.Badge, stringResource(R.string.tip_id), stringResource(R.string.tip_id_sub), onIdCard)
            TipRow(Icons.Outlined.PhotoLibrary, stringResource(R.string.tip_photos), stringResource(R.string.tip_photos_sub), onPhotos)
            TipRow(Icons.Outlined.TextFields, stringResource(R.string.tip_text), stringResource(R.string.tip_text_sub), onText)
        }
    }
}

@Composable
fun TipRow(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = Varq.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 60.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ToolBadge(icon, colors.accent, colors.accentSoft, size = 36.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.ink)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.muted)
        }
    }
}

/** Bottom navigation with the big round scan button in the middle. */
@Composable
fun BottomBar(
    modifier: Modifier,
    homeSelected: Boolean,
    onHome: () -> Unit,
    onScan: () -> Unit,
    onTools: () -> Unit,
    showScan: Boolean = true,
) {
    val colors = Varq.colors
    // The bar grows with the font size instead of cutting its labels; the scan button sits on its top edge.
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(top = 24.dp).fillMaxWidth().heightIn(min = 72.dp).background(colors.surface),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NavItem(Icons.Outlined.Home, stringResource(R.string.nav_home), homeSelected, onHome)
            Spacer(Modifier.width(72.dp))
            NavItem(Icons.Outlined.GridView, stringResource(R.string.nav_tools), !homeSelected, onTools)
        }
        if (showScan) {
            Box(
                Modifier.align(Alignment.TopCenter).size(72.dp).shadow(12.dp, CircleShape).clip(CircleShape)
                    .background(colors.accent).clickable(role = Role.Button, onClickLabel = stringResource(R.string.scan_document), onClick = onScan),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Outlined.DocumentScanner, contentDescription = stringResource(R.string.scan_document), tint = colors.onAccent, modifier = Modifier.size(30.dp))
            }
        }
    }
}

@Composable
private fun NavItem(icon: ImageVector, label: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Varq.colors
    val tint = if (selected) colors.ink else colors.muted
    Column(
        Modifier.clip(RoundedCornerShape(12.dp)).clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = tint, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium)
    }
}
