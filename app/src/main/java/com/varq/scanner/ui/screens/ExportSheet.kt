package com.varq.scanner.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.varq.scanner.R
import com.varq.scanner.data.Doc
import com.varq.scanner.data.SizePreset
import com.varq.scanner.pdf.ExportFormat
import com.varq.scanner.pdf.formatBytes
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.CircleIconButton
import com.varq.scanner.ui.components.PrimaryButton
import com.varq.scanner.ui.theme.Varq
import kotlinx.coroutines.launch

/**
 * The share sheet: file name, PDF or images, and three sizes with their real file size,
 * worked out by building each file before the user picks.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(vm: VarqViewModel, doc: Doc, onDismiss: () -> Unit) {
    val colors = Varq.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by vm.settings.collectAsStateWithLifecycle()
    var name by remember(doc.id) { mutableStateOf(doc.name) }
    var format by remember { mutableStateOf(ExportFormat.PDF) }
    var preset by remember { mutableStateOf(settings.defaultSize) }
    val sizes = remember(doc.pages) { mutableStateMapOf<Pair<ExportFormat, SizePreset>, Long>() }

    // Keep the field in step when OCR renames the document while the sheet is open.
    LaunchedEffect(doc.name) { if (doc.nameIsAuto) name = doc.name }

    LaunchedEffect(doc.id, doc.pages, format) {
        SizePreset.entries.forEach { p ->
            if ((format to p) !in sizes) {
                sizes[format to p] = runCatching { vm.export(doc, p, format, name).bytes }.getOrDefault(0L)
            }
        }
    }

    fun commitName() {
        if (name.isNotBlank() && name != doc.name) vm.rename(doc.id, name)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surface,
    ) {
        Column(Modifier.padding(horizontal = 20.dp).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(stringResource(R.string.ready_to_share), style = MaterialTheme.typography.headlineMedium, color = colors.ink)
            Spacer(Modifier.height(16.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.file_name)) },
                singleLine = true,
                suffix = { Text(if (format == ExportFormat.PDF) ".pdf" else ".jpg", color = colors.muted) },
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = colors.accent, unfocusedBorderColor = colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
            if (doc.nameIsAuto) {
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.named_from_text), style = MaterialTheme.typography.labelSmall, color = colors.muted)
            }

            Spacer(Modifier.height(16.dp))
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.sunken).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Segment(stringResource(R.string.format_pdf), format == ExportFormat.PDF, Modifier.weight(1f)) { format = ExportFormat.PDF }
                Segment(stringResource(R.string.format_jpg), format == ExportFormat.JPG, Modifier.weight(1f)) { format = ExportFormat.JPG }
            }

            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.size), style = MaterialTheme.typography.labelMedium, color = colors.muted)
            Spacer(Modifier.height(8.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SizeOption(stringResource(R.string.size_whatsapp), stringResource(R.string.size_whatsapp_sub), sizes[format to SizePreset.WHATSAPP], preset == SizePreset.WHATSAPP) { preset = SizePreset.WHATSAPP }
                SizeOption(stringResource(R.string.size_email), stringResource(R.string.size_email_sub), sizes[format to SizePreset.EMAIL], preset == SizePreset.EMAIL) { preset = SizePreset.EMAIL }
                SizeOption(stringResource(R.string.size_best), stringResource(R.string.size_best_sub), sizes[format to SizePreset.BEST], preset == SizePreset.BEST) { preset = SizePreset.BEST }
            }

            Spacer(Modifier.height(14.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Check, contentDescription = null, tint = colors.good, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.no_watermark), style = MaterialTheme.typography.bodySmall, color = colors.good)
            }

            Spacer(Modifier.height(18.dp))
            val sizeText = sizes[format to preset]?.let { formatBytes(it) } ?: "…"
            val savedText = stringResource(R.string.saved_to_downloads)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                CircleIconButton(Icons.Outlined.Download, stringResource(R.string.save_to_phone), onClick = {
                    commitName()
                    scope.launch {
                        vm.saveToDownloads(vm.export(doc, preset, format, name))
                        Toast.makeText(context, savedText, Toast.LENGTH_SHORT).show()
                    }
                })
                PrimaryButton(
                    text = if (format == ExportFormat.PDF) stringResource(R.string.share_pdf_size, sizeText) else stringResource(R.string.share_images_size, sizeText),
                    onClick = {
                        commitName()
                        scope.launch { context.startActivity(vm.shareIntent(vm.export(doc, preset, format, name))) }
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun Segment(text: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = Varq.colors
    Box(
        modifier.height(40.dp).clip(RoundedCornerShape(10.dp))
            .background(if (selected) colors.surface else colors.sunken)
            .clickable(role = Role.Tab, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = if (selected) colors.ink else colors.muted)
    }
}

@Composable
private fun SizeOption(title: String, subtitle: String, bytes: Long?, selected: Boolean, onClick: () -> Unit) {
    val colors = Varq.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(14.dp))
            .background(if (selected) colors.accentSoft else colors.surface)
            .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.line, RoundedCornerShape(14.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(20.dp).clip(CircleShape)
                .border(if (selected) 6.dp else 2.dp, if (selected) colors.accent else colors.line, CircleShape),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.ink)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = colors.muted)
        }
        Text(bytes?.let { formatBytes(it) } ?: "…", style = MaterialTheme.typography.labelMedium, color = colors.ink)
    }
}
