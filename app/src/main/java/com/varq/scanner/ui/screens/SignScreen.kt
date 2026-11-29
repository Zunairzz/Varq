package com.varq.scanner.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.varq.scanner.R
import com.varq.scanner.pdf.Images
import com.varq.scanner.ui.VarqViewModel
import com.varq.scanner.ui.components.Pill
import com.varq.scanner.ui.components.SectionLabel
import com.varq.scanner.ui.theme.Varq
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private const val INK = 0xFF1B2A8C.toInt()

/** Something placed on the page: the saved signature or a line of text. Positions are fractions of the page. */
private class Placed(val signature: Bitmap?, val text: String?, x: Float, y: Float, width: Float) {
    var x by mutableStateOf(x)
    var y by mutableStateOf(y)
    var width by mutableStateOf(width)
}

@Composable
fun SignScreen(vm: VarqViewModel, nav: NavHostController, docId: String, pageIndex: Int) {
    val colors = Varq.colors
    val context = LocalContext.current
    val docs by vm.docs.collectAsStateWithLifecycle()
    val doc = docs.firstOrNull { it.id == docId } ?: return
    val index = pageIndex.coerceIn(0, doc.pageCount - 1)
    var page by remember { mutableStateOf<Bitmap?>(null) }
    var signature by remember { mutableStateOf(SignatureStore.load(context)) }
    val items = remember { mutableStateListOf<Placed>() }
    var selected by remember { mutableStateOf<Placed?>(null) }
    var drawing by remember { mutableStateOf(false) }
    var addingText by remember { mutableStateOf(false) }

    LaunchedEffect(doc.pages[index]) {
        page = withContext(Dispatchers.IO) { Images.decodeFile(vm.repo.pageFile(doc, index), 2400) }
    }

    fun place(item: Placed) {
        items.add(item)
        selected = item
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TextButton(onClick = { nav.popBackStack() }) { Text(stringResource(R.string.cancel), color = colors.ink) }
            Text(
                stringResource(R.string.sign_page, index + 1),
                style = MaterialTheme.typography.titleMedium,
                color = colors.ink,
                modifier = Modifier.weight(1f),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            TextButton(
                enabled = page != null && items.isNotEmpty(),
                onClick = {
                    val base = page ?: return@TextButton
                    vm.replacePage(doc.id, index, stamp(base, items)) { nav.popBackStack() }
                },
            ) { Text(stringResource(R.string.done), color = colors.accent) }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            val current = page
            if (current == null) {
                CircularProgressIndicator(color = colors.accent)
            } else {
                val ratio = current.width.toFloat() / current.height
                val boxRatio = constraints.maxWidth.toFloat() / constraints.maxHeight
                val pageModifier = if (ratio > boxRatio) Modifier.fillMaxWidth().height(maxWidth / ratio) else Modifier.fillMaxSize().width(maxHeight * ratio)
                var size by remember { mutableStateOf(IntSize.Zero) }
                Box(pageModifier.onSizeChanged { size = it }.background(Color.White)) {
                    Image(current.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxSize())
                    items.forEach { item -> PlacedView(item, size, item === selected) { selected = item } }
                }
            }
        }
        Text(
            stringResource(R.string.drag_hint),
            style = MaterialTheme.typography.labelSmall,
            color = colors.muted,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )

        Column(Modifier.fillMaxWidth().background(colors.surface).padding(16.dp)) {
            val sel = selected
            if (sel != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.item_size), style = MaterialTheme.typography.labelMedium, color = colors.muted)
                    Slider(
                        value = sel.width,
                        onValueChange = { sel.width = it },
                        valueRange = 0.1f..0.8f,
                        colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent),
                        modifier = Modifier.weight(1f).padding(start = 12.dp),
                    )
                    TextButton(onClick = { items.remove(sel); selected = null }) {
                        Text(stringResource(R.string.delete), color = colors.danger)
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            SectionLabel(stringResource(R.string.your_signatures))
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val sig = signature
                if (sig != null) {
                    Box(
                        Modifier.size(130.dp, 64.dp).clip(RoundedCornerShape(14.dp))
                            .border(2.dp, colors.accent, RoundedCornerShape(14.dp)).background(Color.White)
                            .clickable(role = Role.Button) { place(Placed(sig, null, 0.55f, 0.82f, 0.32f)) }
                            .padding(8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(sig.asImageBitmap(), contentDescription = stringResource(R.string.sign), modifier = Modifier.fillMaxSize())
                    }
                }
                Box(
                    Modifier.size(130.dp, 64.dp).clip(RoundedCornerShape(14.dp))
                        .border(1.5.dp, colors.line, RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { drawing = true },
                    contentAlignment = Alignment.Center,
                ) { Text(stringResource(R.string.draw_new), style = MaterialTheme.typography.labelMedium, color = colors.ink) }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill(stringResource(R.string.add_date), false, {
                    val today = SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date())
                    place(Placed(null, today, 0.1f, 0.85f, 0.25f))
                })
                Pill(stringResource(R.string.add_text), false, { addingText = true })
            }
        }
    }

    if (drawing) {
        SignaturePad(
            onDismiss = { drawing = false },
            onSave = { bitmap ->
                SignatureStore.save(context, bitmap)
                signature = bitmap
                drawing = false
                place(Placed(bitmap, null, 0.55f, 0.82f, 0.32f))
            },
        )
    }

    if (addingText) {
        TextInputDialog(stringResource(R.string.enter_text), "", onDismiss = { addingText = false }) {
            place(Placed(null, it, 0.1f, 0.75f, 0.3f))
            addingText = false
        }
    }
}

@Composable
private fun PlacedView(item: Placed, pageSize: IntSize, selected: Boolean, onSelect: () -> Unit) {
    if (pageSize.width == 0) return
    val density = LocalDensity.current
    val colors = Varq.colors
    val widthPx = item.width * pageSize.width
    val widthDp = with(density) { widthPx.toDp() }
    Box(
        Modifier
            .offset { IntOffset((item.x * pageSize.width).roundToInt(), (item.y * pageSize.height).roundToInt()) }
            .width(widthDp)
            .border(if (selected) 1.5.dp else 0.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(4.dp))
            .pointerInput(item) {
                detectDragGestures(onDragStart = { onSelect() }) { change, drag ->
                    change.consume()
                    item.x = (item.x + drag.x / pageSize.width).coerceIn(0f, 1f - item.width)
                    item.y = (item.y + drag.y / pageSize.height).coerceIn(0f, 0.97f)
                }
            }
            .clickable(onClick = onSelect),
    ) {
        if (item.signature != null) {
            Image(item.signature.asImageBitmap(), contentDescription = null, modifier = Modifier.fillMaxWidth())
        } else {
            val fontSize = with(density) { (widthPx / ((item.text?.length ?: 1).coerceAtLeast(4) * 0.55f)).toSp() }
            Text(item.text.orEmpty(), color = Color(INK), fontSize = fontSize, maxLines = 1, softWrap = false)
        }
    }
}

/** Draws the placed items onto a copy of the page at full resolution. */
private fun stamp(page: Bitmap, items: List<Placed>): Bitmap {
    val out = page.copy(Bitmap.Config.ARGB_8888, true)
    val canvas = Canvas(out)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    items.forEach { item ->
        val left = item.x * out.width
        val top = item.y * out.height
        val width = item.width * out.width
        val sig = item.signature
        if (sig != null) {
            val height = width * sig.height / sig.width
            canvas.drawBitmap(sig, null, RectF(left, top, left + width, top + height), paint)
        } else {
            val text = item.text.orEmpty()
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = INK
                textSize = width / (text.length.coerceAtLeast(4) * 0.55f)
            }
            canvas.drawText(text, left, top + textPaint.textSize, textPaint)
        }
    }
    return out
}

@Composable
private fun SignaturePad(onDismiss: () -> Unit, onSave: (Bitmap) -> Unit) {
    val colors = Varq.colors
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var padSize by remember { mutableStateOf(IntSize.Zero) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.draw_here)) },
        text = {
            Box(
                Modifier.fillMaxWidth().height(200.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                    .border(1.dp, colors.line, RoundedCornerShape(12.dp))
                    .onSizeChanged { padSize = it }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragStart = { current = listOf(it) },
                            onDragEnd = { strokes.add(current); current = emptyList() },
                        ) { change, _ ->
                            change.consume()
                            current = current + change.position
                        }
                    },
            ) {
                androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                    (strokes + listOf(current)).forEach { points ->
                        if (points.size < 2) return@forEach
                        val path = androidx.compose.ui.graphics.Path().apply {
                            moveTo(points[0].x, points[0].y)
                            points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, Color(INK), style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = strokes.isNotEmpty(), onClick = {
                renderSignature(strokes, padSize, 5f * 3)?.let(onSave)
            }) { Text(stringResource(R.string.save), color = colors.accent) }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { strokes.clear() }) { Text(stringResource(R.string.clear)) }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
            }
        },
    )
}

/** Turns finger strokes into a tight, transparent signature image. */
private fun renderSignature(strokes: List<List<Offset>>, size: IntSize, strokeWidth: Float): Bitmap? {
    if (size.width == 0 || strokes.isEmpty()) return null
    val all = strokes.flatten()
    val pad = strokeWidth * 2
    val left = (all.minOf { it.x } - pad).coerceAtLeast(0f)
    val top = (all.minOf { it.y } - pad).coerceAtLeast(0f)
    val right = (all.maxOf { it.x } + pad).coerceAtMost(size.width.toFloat())
    val bottom = (all.maxOf { it.y } + pad).coerceAtMost(size.height.toFloat())
    val w = (right - left).roundToInt().coerceAtLeast(1)
    val h = (bottom - top).roundToInt().coerceAtLeast(1)
    val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = INK
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    strokes.filter { it.size >= 2 }.forEach { points ->
        val path = Path().apply {
            moveTo(points[0].x - left, points[0].y - top)
            points.drop(1).forEach { lineTo(it.x - left, it.y - top) }
        }
        canvas.drawPath(path, paint)
    }
    return bitmap
}

/** The user's saved signature, kept as a PNG inside the app only. */
private object SignatureStore {
    private fun file(context: Context) = File(context.filesDir, "signature.png")

    fun load(context: Context): Bitmap? = file(context).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }

    fun save(context: Context, bitmap: Bitmap) {
        file(context).outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}
