package com.pocketlock.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import kotlin.math.min

/**
 * Centered hold-to-unlock feedback: track + progress arc + whole-second countdown.
 */
class UnlockHaloView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val arcRect = RectF()
    private val leafColor = ContextCompat.getColor(context, R.color.leaf)
    private val mossColor = ContextCompat.getColor(context, R.color.moss)

    private val discPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = 0x33000000
    }
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 8f * density
        color = 0x55FFFFFF
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 10f * density
        color = leafColor
    }
    private val secondsPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textSize = 56f * density
    }

    /** 0f..1f */
    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    /** Whole seconds remaining (no fractional display). */
    var remainingSeconds: Int = 0
        set(value) {
            val next = value.coerceAtLeast(0)
            if (field != next) {
                field = next
                invalidate()
            }
        }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val maxR = min(cx, cy)
        val arcR = maxR - progressPaint.strokeWidth

        canvas.drawCircle(cx, cy, arcR * 0.88f, discPaint)
        canvas.drawCircle(cx, cy, arcR, trackPaint)
        if (progress > 0f) {
            progressPaint.color = if (progress > 0.66f) leafColor else mossColor
            arcRect.set(cx - arcR, cy - arcR, cx + arcR, cy + arcR)
            canvas.drawArc(arcRect, -90f, 360f * progress, false, progressPaint)
        }

        if (remainingSeconds > 0) {
            val label = remainingSeconds.toString()
            val textY = cy - (secondsPaint.descent() + secondsPaint.ascent()) / 2f
            canvas.drawText(label, cx, textY, secondsPaint)
        }
    }
}
