package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageView
import com.google.android.material.color.MaterialColors
import dev.ragnarok.fenrir.R

/**
 * Image view masked by a Material 3 sided-cookie path.
 *
 * The cookie is generated from androidx.graphics.shapes, not from a static bitmap, so the
 * silhouette stays crisp at every density. A border can be drawn on top for ArchiveTune-style
 * avatars and small icon containers.
 */
class VistaCookieImageView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : AppCompatImageView(context, attrs, defStyleAttr) {

    private var sides = VistaCookie.DEFAULT_SIDES
    private var innerRadius = VistaCookie.DEFAULT_INNER_RADIUS
    private var rounding = VistaCookie.DEFAULT_ROUNDING
    private var rotation = -90f
    private var strokeWidth = 0f
    private var strokeColor = MaterialColors.getColor(
        this,
        com.google.android.material.R.attr.colorOutline,
        0
    )
    private var clipEnabled = true

    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val boundsF = RectF()
    private val path = Path()
    private var pathDirty = true

    init {
        attrs?.let {
            val a = context.obtainStyledAttributes(it, R.styleable.VistaCookieImageView)
            sides = a.getInt(R.styleable.VistaCookieImageView_vistaCookieSides, sides)
            innerRadius = a.getFloat(
                R.styleable.VistaCookieImageView_vistaCookieInnerRadius,
                innerRadius
            )
            rounding = a.getFloat(R.styleable.VistaCookieImageView_vistaCookieRounding, rounding)
            rotation = a.getFloat(R.styleable.VistaCookieImageView_vistaCookieRotation, rotation)
            strokeWidth = a.getDimension(R.styleable.VistaCookieImageView_vistaCookieStrokeWidth, 0f)
            strokeColor = a.getColor(
                R.styleable.VistaCookieImageView_vistaCookieStrokeColor,
                strokeColor
            )
            clipEnabled = a.getBoolean(
                R.styleable.VistaCookieImageView_vistaCookieClipEnabled,
                true
            )
            a.recycle()
        }
        strokePaint.strokeWidth = strokeWidth
        strokePaint.color = strokeColor
    }

    fun setCookie(sides: Int, innerRadius: Float = this.innerRadius, rounding: Float = this.rounding) {
        this.sides = sides
        this.innerRadius = innerRadius
        this.rounding = rounding
        rebuildPath()
        invalidate()
    }

    fun setCookieStroke(width: Float, color: Int) {
        strokeWidth = width
        strokeColor = color
        strokePaint.strokeWidth = width
        strokePaint.color = color
        rebuildPath()
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildPath()
    }

    private fun rebuildPath() {
        val inset = if (strokeWidth > 0f) strokeWidth / 2f + dp(0.5f) else 0f
        boundsF.set(
            inset + paddingLeft,
            inset + paddingTop,
            width.toFloat() - inset - paddingRight,
            height.toFloat() - inset - paddingBottom
        )
        path.reset()
        path.set(
            VistaCookie.pathFor(
                boundsF,
                sides,
                innerRadius,
                rounding,
                rotation
            )
        )
        pathDirty = false
    }

    override fun onDraw(canvas: Canvas) {
        if (width <= 0 || height <= 0) {
            return
        }
        if (pathDirty) {
            rebuildPath()
        }
        val save = canvas.save()
        if (clipEnabled) {
            canvas.clipPath(path)
        }
        super.onDraw(canvas)
        canvas.restoreToCount(save)
        if (strokeWidth > 0f) {
            canvas.drawPath(path, strokePaint)
        }
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
