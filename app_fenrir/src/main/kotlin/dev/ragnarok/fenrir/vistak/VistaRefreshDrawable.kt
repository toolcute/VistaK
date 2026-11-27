package dev.ragnarok.fenrir.vistak

import android.animation.ValueAnimator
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
import android.view.animation.LinearInterpolator
import com.google.android.material.color.MaterialColors
import dev.ragnarok.fenrir.R
import kotlin.math.min

/**
 * VistaK refresh indicator: a circular ring with a rotating Material 3 sided cookie inside.
 *
 * It is used both by [VistaSwipeRefreshLayout] and by the feed toolbar action view, so the
 * refresh animation is consistent everywhere.
 */
class VistaRefreshDrawable(
    private val context: android.content.Context,
    private val sides: Int = 7
) : Drawable(), Animatable {

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val cookiePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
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
    private val primaryContainer = MaterialColors.getColor(
        context,
        com.google.android.material.R.attr.colorPrimaryContainer,
        primary
    )

    private var running = false
    private var startedAt = 0L
    private var alphaLevel = 0f
    private var lastFrame = 0L
    private var rotation = 0f

    /**
     * Toolbar icons stay visible when idle; pull-to-refresh indicators fade away after a refresh.
     */
    var persistent = false
        set(value) {
            field = value
            if (value) {
                alphaLevel = 1f
            }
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
                if (persistent) {
                    alphaLevel = 1f
                }
            }
            invalidateSelf()
        }

    init {
        ringPaint.strokeWidth = dp(2f)
        ringPaint.color = primary
        cookiePaint.color = primary
        glowPaint.color = Color.argb(38, Color.red(primary), Color.green(primary), Color.blue(primary))
    }

    override fun isRunning(): Boolean = running

    override fun start() {
        if (running) {
            invalidateSelf()
            return
        }
        running = true
        if (startedAt == 0L) {
            startedAt = SystemClock.uptimeMillis()
        }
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
            rotation = ((now - startedAt) % 1400L) / 1400f * 360f
            alphaLevel = (alphaLevel + dt / 140f).coerceAtMost(1f)
            invalidateSelf()
        } else if (persistent) {
            alphaLevel = 1f
        } else if (alphaLevel > 0f) {
            alphaLevel = (alphaLevel - dt / 220f).coerceAtLeast(0f)
            invalidateSelf()
        }

        if (alphaLevel <= 0f || bounds.isEmpty) {
            return
        }

        boundsF.set(bounds)
        val size = min(boundsF.width(), boundsF.height())
        val radius = size / 2f - ringPaint.strokeWidth
        val cx = boundsF.centerX()
        val cy = boundsF.centerY()
        val a = (alphaLevel * 255).toInt()

        ringPaint.alpha = (a * 0.42f).toInt()
        canvas.drawCircle(cx, cy, radius, ringPaint)

        val cookieRadius = radius * 0.62f
        cookieBounds.set(cx - cookieRadius, cy - cookieRadius, cx + cookieRadius, cy + cookieRadius)
        rebuildCookie(cookieRadius)
        val save = canvas.save()
        canvas.rotate(rotation, cx, cy)
        glowPaint.alpha = (a * 0.20f).toInt()
        canvas.drawPath(cookiePath, glowPaint)
        cookiePaint.alpha = a
        canvas.drawPath(cookiePath, cookiePaint)
        canvas.restoreToCount(save)
    }

    private fun rebuildCookie(radius: Float) {
        val key = radius * 1000f
        if (key == pathBoundsKey) {
            return
        }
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
        ringPaint.colorFilter = colorFilter
        cookiePaint.colorFilter = colorFilter
        glowPaint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    override fun onBoundsChange(bounds: Rect) {
        super.onBoundsChange(bounds)
        pathBoundsKey = 0f
    }

    override fun getIntrinsicWidth(): Int = dp(32f).toInt()

    override fun getIntrinsicHeight(): Int = dp(32f).toInt()

    private fun dp(value: Float): Float = value * context.resources.displayMetrics.density
}
