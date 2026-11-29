package com.varq.scanner.ui.screens

import android.content.ClipData
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.varq.scanner.R
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.Pill
import com.varq.scanner.ui.components.PrimaryButton
import com.varq.scanner.ui.components.SecondaryButton
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.theme.Varq
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope

/** Shows a page and the text read from it, ready to edit, copy or share. */
@Composable
fun OcrScreen(vm: VarqViewModel, nav: NavHostController, docId: String, startPage: Int) {
    val colors = Varq.colors
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val docs by vm.docs.collectAsStateWithLifecycle()
    val doc = docs.firstOrNull { it.id == docId } ?: return
    var page by remember { mutableStateOf(startPage.coerceIn(0, doc.pageCount - 1)) }
    val pageText = doc.pageText.getOrNull(page)
    var edited by remember(page, pageText) { mutableStateOf(pageText.orEmpty()) }
    val copiedText = stringResource(R.string.copied)

    LaunchedEffect(docId, pageText == null) { if (pageText == null) vm.readText(docId) }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.text_from_page, page + 1), onBack = { nav.popBackStack() }, subtitle = stringResource(R.string.text_sub))
        if (doc.pageCount > 1) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (0 until doc.pageCount).take(8).forEach { i -> Pill("${i + 1}", i == page, { page = i }) }
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            Box(Modifier.fillMaxWidth().height(140.dp).clip(RoundedCornerShape(14.dp)).background(colors.surface)) {
                AsyncImage(
                    model = vm.repo.pageFile(doc, page),
                    contentDescription = stringResource(R.string.original_page),
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(Modifier.height(12.dp))
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surface).padding(18.dp)) {
                when {
                    pageText == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = colors.accent, modifier = Modifier.padding(end = 12.dp))
                        Text(stringResource(R.string.reading_text), color = colors.muted)
                    }
                    pageText.isBlank() -> Text(stringResource(R.string.no_text_found), color = colors.muted)
                    else -> BasicTextField(
                        value = edited,
                        onValueChange = { edited = it },
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.ink),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().background(colors.surface).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SecondaryButton(stringResource(R.string.share), onClick = {
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, edited)
                context.startActivity(Intent.createChooser(send, null))
            })
            PrimaryButton(
                stringResource(R.string.copy_all),
                onClick = {
                    scope.launch {
                        clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(doc.name, edited)))
                        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.weight(1f),
                enabled = edited.isNotBlank(),
            )
        }
    }
}
