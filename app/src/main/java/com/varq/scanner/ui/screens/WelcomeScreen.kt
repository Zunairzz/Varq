package com.varq.scanner.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.varq.scanner.R
import com.varq.scanner.ui.Language
import com.varq.scanner.ui.components.Card
import com.varq.scanner.ui.components.Pill
import com.varq.scanner.ui.components.PrimaryButton
import com.varq.scanner.ui.theme.Varq

@Composable
fun WelcomeScreen(onStart: () -> Unit) {
    val colors = Varq.colors
    val lang = Language.current()
    // The start button stays pinned at the bottom; everything above it scrolls, so a small
    // phone or a large font never pushes the button off the screen.
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp).padding(bottom = 24.dp),
    ) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            Column(Modifier.fillMaxWidth().heightIn(min = maxHeight).verticalScroll(rememberScrollState())) {
                Spacer(Modifier.height(48.dp))
                PaperStack(Modifier.fillMaxWidth().height(280.dp))
                Spacer(Modifier.height(24.dp))
                Text(stringResource(R.string.welcome_title), style = MaterialTheme.typography.headlineLarge, color = colors.ink)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.welcome_body), style = MaterialTheme.typography.bodyLarge, color = colors.muted)
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("English", selected = lang == "en", onClick = { Language.set("en") })
                    Pill("اردو", selected = lang == "ur", onClick = { Language.set("ur") })
                }
                Spacer(Modifier.height(20.dp))
                Spacer(Modifier.weight(1f))
                Card(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, tint = colors.ink)
                        Spacer(Modifier.size(12.dp))
                        Text(stringResource(R.string.welcome_privacy), style = MaterialTheme.typography.bodySmall, color = colors.muted)
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(stringResource(R.string.welcome_start), onStart, Modifier.fillMaxWidth())
    }
}

/** Two tilted pages with scan corners, as drawn in the design. */
@Composable
private fun PaperStack(modifier: Modifier) {
    val colors = Varq.colors
    Box(modifier, contentAlignment = Alignment.Center) {
        Box(
            Modifier.offset(x = (-30).dp, y = 10.dp).size(160.dp, 210.dp).rotate(-8f)
                .shadow(8.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)).background(colors.surface),
        )
        Box(
            Modifier.offset(x = 20.dp).size(190.dp, 248.dp).rotate(5f)
                .border(2.5.dp, colors.accent, RoundedCornerShape(10.dp)),
        )
        Column(
            Modifier.offset(x = 20.dp).size(170.dp, 224.dp).rotate(5f)
                .shadow(12.dp, RoundedCornerShape(8.dp)).clip(RoundedCornerShape(8.dp)).background(colors.surface)
                .padding(horizontal = 22.dp, vertical = 26.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp),
        ) {
            Line(0.55f, 9, colors.ink.copy(alpha = 0.8f))
            Spacer(Modifier.height(4.dp))
            Line(1f, 5, colors.line)
            Line(0.9f, 5, colors.line)
            Line(0.96f, 5, colors.line)
            Line(0.6f, 5, colors.line)
        }
    }
}

@Composable
private fun Line(fraction: Float, heightDp: Int, color: androidx.compose.ui.graphics.Color) {
    Box(Modifier.fillMaxWidth(fraction).height(heightDp.dp).clip(RoundedCornerShape(3.dp)).background(color))
}
