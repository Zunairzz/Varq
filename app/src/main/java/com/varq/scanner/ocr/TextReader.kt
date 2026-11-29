package com.varq.scanner.ocr

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.tasks.await

/**
 * Reads printed text on a page with ML Kit (on the phone, no internet).
 * ML Kit reads Latin script only, so Urdu text is not recognised yet.
 */
object TextReader {

    private val recognizer by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    suspend fun read(bitmap: Bitmap): Text = recognizer.process(InputImage.fromBitmap(bitmap, 0)).await()

    /**
     * Picks a short, readable file name from the first lines of a page,
     * e.g. "Electricity Bill" or "Rent Agreement". Returns null when nothing fits.
     */
    fun suggestName(pageText: String): String? {
        val lines = pageText.lines().map { it.trim() }.filter { it.length in 4..48 }
        val keyword = lines.firstOrNull { line -> NAME_WORDS.any { line.contains(it, ignoreCase = true) } }
        val firstWords = lines.firstOrNull { line -> line.count { it.isLetter() } >= line.length * 0.6 }
        val chosen = keyword ?: firstWords ?: return null
        return chosen.lowercase().split(" ").filter { it.isNotBlank() }
            .joinToString(" ") { word -> word.replaceFirstChar { it.uppercase() } }
            .take(40)
    }

    /**
     * Finds the boxes of card numbers on an ID card page (CNIC style 12345-1234567-1
     * or long digit runs) so they can be covered, leaving the last 4 digits visible.
     * Each result is the area to cover, in the bitmap's pixels.
     */
    fun numberBoxesToHide(text: Text): List<Rect> {
        val result = mutableListOf<Rect>()
        for (block in text.textBlocks) for (line in block.lines) for (element in line.elements) {
            val raw = element.text
            val digits = raw.count { it.isDigit() }
            val box = element.boundingBox ?: continue
            if (digits >= 8 && raw.all { it.isDigit() || it == '-' || it == ' ' }) {
                // Keep roughly the last four digits visible.
                val visibleFraction = 4f / raw.length
                val coverWidth = (box.width() * (1f - visibleFraction)).toInt()
                result.add(Rect(box.left, box.top, box.left + coverWidth, box.bottom))
            }
        }
        return result
    }

    private val NAME_WORDS = listOf(
        "bill", "invoice", "receipt", "agreement", "certificate", "statement",
        "report", "letter", "form", "application", "contract", "result", "challan",
    )
}
