package com.varq.scanner.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.print.PrintHelper
import com.varq.scanner.R
import com.varq.scanner.ocr.TextReader
import com.varq.scanner.pdf.IdCardMaker
import com.varq.scanner.pdf.Images
import com.varq.scanner.scan.rememberScanner
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.PrimaryButton
import com.varq.scanner.ui.components.SecondaryButton
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.openNewDoc
import com.varq.scanner.ui.theme.Varq
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun IdCardScreen(vm: VarqViewModel, nav: NavHostController) {
    val colors = Varq.colors
    val context = LocalContext.current
    val uris by vm.idCardUris.collectAsStateWithLifecycle()
    val rescan = rememberScanner(pageLimit = 2) { vm.setIdCardUris(it) }
    var sides by remember { mutableStateOf<List<IdCardMaker.Side>?>(null) }
    var hideNumber by remember { mutableStateOf(false) }
    var stampOn by remember { mutableStateOf(true) }
    val defaultStamp = stringResource(R.string.stamp_default)
    var stampText by remember { mutableStateOf(defaultStamp) }
    var editStamp by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf<Bitmap?>(null) }

    // Load both sides and find card numbers once per scan.
    LaunchedEffect(uris) {
        sides = null
        if (uris.size < 2) return@LaunchedEffect
        sides = withContext(Dispatchers.Default) {
            uris.take(2).map { uri ->
                val bitmap = Images.decode(context.contentResolver, uri, 1600)
                val boxes = runCatching { TextReader.numberBoxesToHide(TextReader.read(bitmap)) }.getOrDefault(emptyList())
                IdCardMaker.Side(bitmap, boxes)
            }
        }
    }

    LaunchedEffect(sides, hideNumber, stampOn, stampText) {
        val s = sides ?: return@LaunchedEffect
        page = withContext(Dispatchers.Default) {
            IdCardMaker.compose(s[0], s[1], hideNumber, if (stampOn) stampText else null)
        }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.id_card), onBack = { nav.popBackStack() }, subtitle = stringResource(R.string.id_card_sub))
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.align(Alignment.CenterHorizontally).width(250.dp).aspectRatio(210f / 297f)
                    .shadow(10.dp, RoundedCornerShape(4.dp)).background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                val current = page
                when {
                    uris.size < 2 -> Text(
                        stringResource(R.string.id_need_two),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.muted,
                        modifier = Modifier.padding(20.dp),
                    )
                    current == null -> CircularProgressIndicator(color = colors.accent)
                    else -> Image(current.asImageBitmap(), contentDescription = stringResource(R.string.id_card), modifier = Modifier.fillMaxSize())
                }
            }
            Spacer(Modifier.height(24.dp))
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surface).padding(horizontal = 16.dp)) {
                ToggleRow(stringResource(R.string.hide_number), stringResource(R.string.hide_number_sub), hideNumber) { hideNumber = it }
                HorizontalDivider(color = colors.line)
                ToggleRow(
                    stringResource(R.string.copy_for_stamp),
                    stampText,
                    stampOn,
                    onSubtitleClick = { editStamp = true },
                ) { stampOn = it }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.stamp_note), style = MaterialTheme.typography.labelSmall, color = colors.muted, modifier = Modifier.padding(horizontal = 4.dp))
            Spacer(Modifier.height(16.dp))
        }
        Row(
            Modifier.fillMaxWidth().background(colors.surface).padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (uris.size < 2) {
                PrimaryButton(stringResource(R.string.quick_id), rescan, Modifier.weight(1f))
            } else {
                SecondaryButton(stringResource(R.string.print), onClick = {
                    page?.let { PrintHelper(context).apply { scaleMode = PrintHelper.SCALE_MODE_FIT }.printBitmap("ID card", it) }
                })
                PrimaryButton(
                    stringResource(R.string.save_id_card),
                    onClick = { page?.let { vm.saveIdCard(it) { doc -> nav.popBackStack(); nav.openNewDoc(doc.id) } } },
                    modifier = Modifier.weight(1f),
                    enabled = page != null,
                )
            }
        }
    }

    if (editStamp) {
        TextInputDialog(stringResource(R.string.stamp_text), stampText, onDismiss = { editStamp = false }) {
            stampText = it.uppercase()
            editStamp = false
        }
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onSubtitleClick: (() -> Unit)? = null,
    onChange: (Boolean) -> Unit,
) {
    val colors = Varq.colors
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.ink)
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (onSubtitleClick != null) colors.accent else colors.muted,
                modifier = if (onSubtitleClick != null) Modifier.clickable(role = Role.Button, onClick = onSubtitleClick) else Modifier,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = colors.accent),
        )
    }
}
