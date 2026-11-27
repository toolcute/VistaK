package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Animatable
import android.graphics.drawable.Drawable
import android.os.SystemClock
import com.google.android.material.color.MaterialColors
import kotlin.math.min

/**
 * VistaK refresh indicator: a Material 3 rotating arc with a rotating sided cookie in the middle.
 * The same drawable is used in the toolbar and in pull-to-refresh, so the motion is identical
 * everywhere.
 */
class VistaRefreshDrawable(
    private val context: Context,
    private val sides: Int = 7
) : Drawable(), Animatable {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val cookiePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val boundsF = RectF()
    private val cookieBounds = RectF()
    private var cookiePath: Path = Path()
    private var pathBoundsKey = 0f

    private val primary = MaterialColors.getColor(
        context,
        androidx.appcompat.R.attr.colorPrimary,
        Color.WHITE
    )

    private var running = false
    private var startedAt = 0L
    private var alphaLevel = 0f
    private var lastFrame = 0L
    private var rotation = 0f

    /** Toolbar icons stay visible when idle; pull-to-refresh fades away after a refresh. */
    var persistent = false
        set(value) {
            field = value
            if (value) alphaLevel = 1f
            invalidateSelf()
        }

    var refreshing: Boolean = false
        set(value) {
            if (field == value) return
            field = value
            if (value) {
                startedAt = SystemClock.uptimeMillis()
                alphaLevel = maxOf(alphaLevel, 0.35f)
                start()
            } else {
                stop()
                if (persistent) alphaLevel = 1f
            }
            invalidateSelf()
        }

    init {
        val stroke = dp(2.5f)
        trackPaint.strokeWidth = stroke
        arcPaint.strokeWidth = stroke
        trackPaint.color = primary
        arcPaint.color = primary
        cookiePaint.color = primary
    }

    override fun isRunning(): Boolean = running

    override fun start() {
        if (running) {
            invalidateSelf()
            return
        }
        running = true
        if (startedAt == 0L) startedAt = SystemClock.uptimeMillis()
        invalidateSelf()
    }

    override fun stop() {
        running = false
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val now = SystemClock.uptimeMillis()
        val dt = if (lastFrame == 0L) 16L else (now - lastFrame)
        lastFrame = now

        if (running) {
            // Continuous, frame-rate independent rotation: one turn per 1200 ms.
            rotation = ((now - startedAt) % 1200L) / 1200f * 360f
            alphaLevel = (alphaLevel + dt / 140f).coerceAtMost(1f)
            invalidateSelf()
        } else if (persistent) {
            alphaLevel = 1f
        } else if (alphaLevel > 0f) {
            alphaLevel = (alphaLevel - dt / 220f).coerceAtLeast(0f)
            invalidateSelf()
        }

        if (alphaLevel <= 0f || bounds.isEmpty) return

        boundsF.set(bounds)
        val size = min(boundsF.width(), boundsF.height())
        val radius = size / 2f - arcPaint.strokeWidth
        val cx = boundsF.centerX()
        val cy = boundsF.centerY()
        val a = (alphaLevel * 255).toInt()

        val circle = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        if (running) {
            trackPaint.alpha = (a * 0.22f).toInt()
            canvas.drawCircle(cx, cy, radius, trackPaint)
            // Only while actually refreshing: a bright arc rotates around the ring.
            val save = canvas.save()
            canvas.rotate(rotation, cx, cy)
            arcPaint.alpha = a
            canvas.drawArc(circle, -90f, 105f, false, arcPaint)
            canvas.restoreToCount(save)
        } else {
            // Idle: one complete, solid ring. No segment, so it never looks like loading.
            trackPaint.alpha = a
            canvas.drawCircle(cx, cy, radius, trackPaint)
        }

        val cookieRadius = radius * 0.55f
        cookieBounds.set(cx - cookieRadius, cy - cookieRadius, cx + cookieRadius, cy + cookieRadius)
        rebuildCookie(cookieRadius)
        val cookieSave = canvas.save()
        canvas.rotate(rotation, cx, cy)
        cookiePaint.alpha = a
        canvas.drawPath(cookiePath, cookiePaint)
        canvas.restoreToCount(cookieSave)
    }

    private fun rebuildCookie(radius: Float) {
        val key = radius * 1000f
        if (key == pathBoundsKey) return
        pathBoundsKey = key
        cookiePath = VistaCookie.pathFor(
            cookieBounds,
            sides,
            VistaCookie.DEFAULT_INNER_RADIUS,
            VistaCookie.DEFAULT_ROUNDING,
            -90f
        )
    }

    override fun setAlpha(alpha: Int) {
        alphaLevel = alpha / 255f
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        trackPaint.colorFilter = colorFilter
        arcPaint.colorFilter = colorFilter
        cookiePaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        pathBoundsKey = 0f
    }

    override fun getIntrinsicWidth(): Int = dp(36f).toInt()

    override fun getIntrinsicHeight(): Int = dp(36f).toInt()

    private fun dp(value: Float): Float = value * context.resources.displayMetrics.density
}
