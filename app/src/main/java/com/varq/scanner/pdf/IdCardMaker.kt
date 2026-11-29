package com.varq.scanner.pdf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface

/**
 * Puts the front and back of an ID card on one A4 page at real card size,
 * with optional covered card numbers and a "copy for" stamp across each side.
 */
object IdCardMaker {

    // A4 at 200 dpi.
    private const val PAGE_W = 1654
    private const val PAGE_H = 2339
    private const val DPI = 200f

    // ID-1 card size (CNIC, bank cards): 85.6 mm × 54 mm.
    private val CARD_W = (85.6f / 25.4f * DPI).toInt()
    private val CARD_H = (54f / 25.4f * DPI).toInt()

    class Side(val image: Bitmap, val hideBoxes: List<Rect>)

    fun compose(front: Side, back: Side, hideNumber: Boolean, stamp: String?): Bitmap {
        val page = Bitmap.createBitmap(PAGE_W, PAGE_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(page)
        canvas.drawColor(Color.WHITE)

        val left = (PAGE_W - CARD_W) / 2
        val gap = (CARD_H * 0.35f).toInt()
        val top = (PAGE_H - (CARD_H * 2 + gap)) / 3
        drawSide(canvas, front, RectF(left.toFloat(), top.toFloat(), (left + CARD_W).toFloat(), (top + CARD_H).toFloat()), hideNumber, stamp)
        val backTop = top + CARD_H + gap
        drawSide(canvas, back, RectF(left.toFloat(), backTop.toFloat(), (left + CARD_W).toFloat(), (backTop + CARD_H).toFloat()), hideNumber, stamp)
        return page
    }

    private fun drawSide(canvas: Canvas, side: Side, target: RectF, hideNumber: Boolean, stamp: String?) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(side.image, null, target, paint)

        if (hideNumber) {
            val sx = target.width() / side.image.width
            val sy = target.height() / side.image.height
            val cover = Paint().apply { color = Color.rgb(22, 24, 29) }
            side.hideBoxes.forEach { box ->
                canvas.drawRect(
                    target.left + box.left * sx - 2,
                    target.top + box.top * sy - 2,
                    target.left + box.right * sx + 2,
                    target.top + box.bottom * sy + 2,
                    cover,
                )
            }
        }

        if (!stamp.isNullOrBlank()) {
            val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(150, 61, 59, 243)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
                textSize = target.height() * 0.11f
            }
            // Shrink long stamps so they stay inside the card.
            while (text.measureText(stamp) > target.width() * 1.05f && text.textSize > 10f) text.textSize -= 2f
            canvas.save()
            canvas.rotate(-14f, target.centerX(), target.centerY())
            canvas.drawText(stamp, target.centerX(), target.centerY() + text.textSize / 3, text)
            canvas.restore()
        }

        val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.rgb(200, 198, 190)
        }
        canvas.drawRect(target, outline)
    }
}
