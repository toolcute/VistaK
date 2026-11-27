package dev.ragnarok.fenrir.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.appcompat.R
import com.google.android.material.color.MaterialColors
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Wavy M3 playback ring drawn around the mini-player cover.
 * The faint full circle is the track; the animated sine wave is the played portion.
 */
class VistaCoverProgressView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val amplitude = 2.2f * density
    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
        color = Color.argb(75, 255, 255, 255)
    }
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 5f * density
        color = MaterialColors.getColor(context, R.attr.colorPrimary, Color.WHITE)
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = wavePaint.color
    }
    private val path = Path()
    private var progress = 0f
    private var phase = 0f
    private var animator: ValueAnimator? = null

    fun setProgress(value: Float) {
        val next = value.coerceIn(0f, 1f)
        if (next == progress) return
        progress = next
        invalidate()
    }

    private fun startWave() {
        if (animator?.isRunning == true) return
        animator = ValueAnimator.ofFloat(0f, (Math.PI * 2).toFloat()).apply {
            duration = 1800
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startWave()
    }

    override fun onDetachedFromWindow() {
        animator?.cancel()
        animator = null
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val radius = min(width, height) / 2f - wavePaint.strokeWidth / 2f - amplitude - 1f
        if (radius <= 0f) return

        canvas.drawCircle(cx, cy, radius, trackPaint)
        if (progress <= 0f) return

        val sweep = 360f * progress
        val steps = max(3, (sweep / 2f).toInt())
        path.reset()
        var endX = cx
        var endY = cy - radius
        for (i in 0..steps) {
            val deg = -90f + sweep * i / steps
            val radians = Math.toRadians(deg.toDouble()).toFloat()
            val wobble = amplitude * sin(radians * 9f + phase)
            val r = radius + wobble
            val x = cx + cos(radians) * r
            val y = cy + sin(radians) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            endX = x
            endY = y
        }
        canvas.drawPath(path, wavePaint)
        canvas.drawCircle(endX, endY, 4.2f * density, dotPaint)
    }
}
