package com.varq.scanner.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.data.SizePreset
import com.varq.scanner.data.ThemeMode
import com.varq.scanner.ui.Language
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.SectionLabel
import com.varq.scanner.ui.components.TopBar
import com.varq.scanner.ui.theme.Varq

/** The privacy policy page, published with GitHub Pages from docs/privacy.html. */
private const val PRIVACY_URL = "https://zunairzz.github.io/Varq/privacy.html"

/**
 * Opens a link in another app. A phone without Play Store or a browser has no app for it:
 * the next link is tried, and a message is shown instead of crashing.
 */
private fun openLink(context: Context, vararg links: String) {
    for (link in links) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(link)))
            return
        } catch (_: ActivityNotFoundException) {
            // try the next link
        }
    }
    Toast.makeText(context, R.string.no_app_to_open, Toast.LENGTH_LONG).show()
}

@Composable
fun SettingsScreen(vm: VarqViewModel, nav: NavHostController) {
    val colors = Varq.colors
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    var picker by remember { mutableStateOf<String?>(null) }

    val themeLabel = when (settings.theme) {
        ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
        ThemeMode.LIGHT -> stringResource(R.string.theme_light)
        ThemeMode.DARK -> stringResource(R.string.theme_dark)
    }
    val sizeLabels = mapOf(
        SizePreset.WHATSAPP to stringResource(R.string.size_whatsapp),
        SizePreset.EMAIL to stringResource(R.string.size_email),
        SizePreset.BEST to stringResource(R.string.size_best),
    )
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.settings), onBack = { nav.popBackStack() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
            Group(stringResource(R.string.general)) {
                SettingRow(stringResource(R.string.language), if (Language.current() == "ur") "اردو" else "English") { picker = "lang" }
                HorizontalDivider(color = colors.line)
                SettingRow(stringResource(R.string.theme), themeLabel) { picker = "theme" }
            }
            Group(stringResource(R.string.scanning)) {
                SettingRow(stringResource(R.string.default_size), sizeLabels.getValue(settings.defaultSize)) { picker = "size" }
            }
            Group(stringResource(R.string.more_section)) {
                SettingRow(stringResource(R.string.rate_app), "") {
                    openLink(
                        context,
                        "market://details?id=${context.packageName}",
                        "https://play.google.com/store/apps/details?id=${context.packageName}",
                    )
                }
                HorizontalDivider(color = colors.line)
                SettingRow(stringResource(R.string.privacy_policy), "") {
                    openLink(context, PRIVACY_URL)
                }
                HorizontalDivider(color = colors.line)
                SettingRow(stringResource(R.string.version), version, onClick = null)
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    when (picker) {
        "lang" -> ChoiceDialog(
            title = stringResource(R.string.language),
            options = listOf("English" to "en", "اردو" to "ur"),
            onDismiss = { picker = null },
        ) { Language.set(it); picker = null }
        "theme" -> ChoiceDialog(
            title = stringResource(R.string.theme),
            options = listOf(
                stringResource(R.string.theme_system) to ThemeMode.SYSTEM,
                stringResource(R.string.theme_light) to ThemeMode.LIGHT,
                stringResource(R.string.theme_dark) to ThemeMode.DARK,
            ),
            onDismiss = { picker = null },
        ) { vm.setTheme(it); picker = null }
        "size" -> ChoiceDialog(
            title = stringResource(R.string.default_size),
            options = sizeLabels.map { (k, v) -> v to k },
            onDismiss = { picker = null },
        ) { vm.setDefaultSize(it); picker = null }
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Spacer(Modifier.height(18.dp))
    SectionLabel(title)
    Spacer(Modifier.height(8.dp))
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Varq.colors.surface).padding(horizontal = 14.dp)) {
        content()
    }
}

@Composable
private fun SettingRow(label: String, value: String, onClick: (() -> Unit)?) {
    val colors = Varq.colors
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = colors.ink, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodySmall, color = colors.muted)
    }
}

@Composable
private fun <T> ChoiceDialog(title: String, options: List<Pair<String, T>>, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                options.forEach { (label, value) ->
                    Text(
                        label,
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .clickable { onPick(value) }.padding(vertical = 14.dp, horizontal = 8.dp),
                    )
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
