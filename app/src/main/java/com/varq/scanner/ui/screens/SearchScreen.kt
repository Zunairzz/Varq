package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.ui.Routes
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.Pill
import com.varq.scanner.ui.theme.Varq

@Composable
fun SearchScreen(vm: VarqViewModel, nav: NavHostController) {
    val colors = Varq.colors
    val docs by vm.docs.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var inside by rememberSaveable { mutableStateOf(true) }
    val focus = remember { FocusRequester() }
    val hits = remember(query, inside, docs) { vm.repo.search(query, inside) }

    LaunchedEffect(Unit) { focus.requestFocus() }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                Modifier.weight(1f).height(52.dp).clip(RoundedCornerShape(16.dp)).background(colors.surface)
                    .border(1.5.dp, colors.accent, RoundedCornerShape(16.dp)).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.muted, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                    cursorBrush = SolidColor(colors.accent),
                    modifier = Modifier.weight(1f).focusRequester(focus),
                    decorationBox = { field ->
                        if (query.isEmpty()) Text(stringResource(R.string.search_hint), style = MaterialTheme.typography.bodyMedium, color = colors.muted, maxLines = 1)
                        field()
                    },
                )
            }
            Text(
                stringResource(R.string.cancel),
                style = MaterialTheme.typography.labelLarge,
                color = colors.accent,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button) { nav.popBackStack() }.padding(10.dp),
            )
        }
        Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill(stringResource(R.string.search_text_inside), inside, { inside = true })
            Pill(stringResource(R.string.search_names), !inside, { inside = false })
        }
        if (query.trim().length >= 2) {
            Text(
                if (hits.isEmpty()) stringResource(R.string.search_nothing) else stringResource(R.string.search_results, hits.size),
                style = MaterialTheme.typography.bodySmall,
                color = colors.muted,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(hits, key = { it.doc.id }) { hit ->
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surface)
                        .clickable(role = Role.Button) { nav.navigate(Routes.doc(hit.doc.id)) }.padding(14.dp),
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(hit.doc.name, style = MaterialTheme.typography.labelLarge, color = colors.ink, modifier = Modifier.weight(1f))
                        if (hit.before.isNotEmpty()) {
                            Text(stringResource(R.string.page_n, hit.pageIndex + 1), style = MaterialTheme.typography.labelSmall, color = colors.muted)
                        }
                    }
                    if (hit.before.isNotEmpty() || hit.after.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            buildAnnotatedString {
                                append(hit.before)
                                withStyle(SpanStyle(background = colors.accentSoft, color = colors.accent, fontWeight = FontWeight.SemiBold)) {
                                    append(hit.match)
                                }
                                append(hit.after)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.muted,
                        )
                    }
                }
            }
        }
    }
}
