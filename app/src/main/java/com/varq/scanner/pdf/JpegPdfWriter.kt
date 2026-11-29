package com.varq.scanner.pdf

import java.io.ByteArrayOutputStream
import java.io.OutputStream

/**
 * Writes a PDF where every page is one JPEG image.
 *
 * Android's own PdfDocument stores pictures without JPEG compression, which makes
 * a one-page scan several megabytes. Embedding the JPEG bytes directly (DCTDecode)
 * keeps a page at a few hundred kilobytes, which is what "WhatsApp ready" needs.
 */
object JpegPdfWriter {

    /** A4 width in PDF points. Page height follows the image's shape. */
    private const val PAGE_WIDTH_PT = 595.0

    fun write(jpegs: List<ByteArray>, out: OutputStream, title: String) {
        require(jpegs.isNotEmpty()) { "A PDF needs at least one page" }
        val buffer = ByteArrayOutputStream()
        val offsets = mutableListOf<Int>()

        fun ascii(text: String) = buffer.write(text.toByteArray(Charsets.ISO_8859_1))
        fun beginObject(number: Int) {
            while (offsets.size < number) offsets.add(0)
            offsets[number - 1] = buffer.size()
            ascii("$number 0 obj\n")
        }

        // Object numbers: 1 catalog, 2 page tree, 3 info, then 3 objects per page.
        val pageCount = jpegs.size
        val firstPageObject = 4
        val pageObjectNumbers = List(pageCount) { firstPageObject + it * 3 }

        ascii("%PDF-1.4\n%âãÏÓ\n")

        beginObject(1)
        ascii("<< /Type /Catalog /Pages 2 0 R >>\nendobj\n")

        beginObject(2)
        ascii("<< /Type /Pages /Count $pageCount /Kids [")
        ascii(pageObjectNumbers.joinToString(" ") { "$it 0 R" })
        ascii("] >>\nendobj\n")

        beginObject(3)
        ascii("<< /Title ${pdfString(title)} /Producer (Varq) >>\nendobj\n")

        jpegs.forEachIndexed { index, jpeg ->
            val (widthPx, heightPx) = Images.sizeOf(jpeg)
            val pageWidth = PAGE_WIDTH_PT
            val pageHeight = PAGE_WIDTH_PT * heightPx / widthPx
            val pageObj = pageObjectNumbers[index]
            val contentObj = pageObj + 1
            val imageObj = pageObj + 2
            val w = format(pageWidth)
            val h = format(pageHeight)

            beginObject(pageObj)
            ascii(
                "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 $w $h] " +
                    "/Resources << /XObject << /Im0 $imageObj 0 R >> >> /Contents $contentObj 0 R >>\nendobj\n",
            )

            val content = "q $w 0 0 $h 0 0 cm /Im0 Do Q\n".toByteArray(Charsets.ISO_8859_1)
            beginObject(contentObj)
            ascii("<< /Length ${content.size} >>\nstream\n")
            buffer.write(content)
            ascii("endstream\nendobj\n")

            beginObject(imageObj)
            ascii(
                "<< /Type /XObject /Subtype /Image /Width $widthPx /Height $heightPx " +
                    "/ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode /Length ${jpeg.size} >>\nstream\n",
            )
            buffer.write(jpeg)
            ascii("\nendstream\nendobj\n")
        }

        val xrefStart = buffer.size()
        val objectCount = offsets.size + 1
        ascii("xref\n0 $objectCount\n0000000000 65535 f \n")
        offsets.forEach { ascii(String.format(java.util.Locale.US, "%010d 00000 n \n", it)) }
        ascii("trailer\n<< /Size $objectCount /Root 1 0 R /Info 3 0 R >>\nstartxref\n$xrefStart\n%%EOF\n")

        buffer.writeTo(out)
    }

    private fun format(value: Double) = String.format(java.util.Locale.US, "%.2f", value)

    /** PDF literal string; non-Latin titles fall back to plain ASCII so the file stays valid. */
    private fun pdfString(text: String): String {
        val safe = text.map { c -> if (c.code in 32..126) c else '_' }.joinToString("")
            .replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)")
        return "($safe)"
    }
}
