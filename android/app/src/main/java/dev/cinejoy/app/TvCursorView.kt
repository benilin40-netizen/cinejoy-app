package dev.cinejoy.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View

/**
 * Translucent glowing pointer overlay used on Android TV so users can navigate
 * CineJoy and embedded video player controls smoothly with a standard D-pad remote.
 */
class TvCursorView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var cursorX: Float = 0f
        private set
    var cursorY: Float = 0f
        private set

    private var initialized = false

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(90, 255, 45, 111)
        style = Paint.Style.FILL
    }

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.argb(235, 255, 255, 255)
        style = Paint.Style.FILL
    }

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.rgb(255, 45, 111)
        style = Paint.Style.STROKE
        strokeWidth = 3f * resources.displayMetrics.density
    }

    private val radiusPx = 11f * resources.displayMetrics.density
    private val glowRadiusPx = 18f * resources.displayMetrics.density

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (!initialized && w > 0 && h > 0) {
            cursorX = w / 2f
            cursorY = h / 2f
            initialized = true
        } else if (w > 0 && h > 0) {
            cursorX = cursorX.coerceIn(0f, w.toFloat())
            cursorY = cursorY.coerceIn(0f, h.toFloat())
        }
    }

    fun moveBy(dx: Float, dy: Float) {
        if (width <= 0 || height <= 0) return
        cursorX = (cursorX + dx).coerceIn(0f, width.toFloat() - 1f)
        cursorY = (cursorY + dy).coerceIn(0f, height.toFloat() - 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!initialized) return
        canvas.drawCircle(cursorX, cursorY, glowRadiusPx, glowPaint)
        canvas.drawCircle(cursorX, cursorY, radiusPx, fillPaint)
        canvas.drawCircle(cursorX, cursorY, radiusPx, strokePaint)
    }
}
