package dev.ragnarok.fenrir.view

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.annotation.AttrRes
import androidx.annotation.StyleRes
import dev.ragnarok.fenrir.R
import dev.ragnarok.fenrir.settings.CurrentTheme.getColorPrimary
import dev.ragnarok.fenrir.settings.CurrentTheme.getColorSecondary
import dev.ragnarok.fenrir.toColor
import dev.ragnarok.fenrir.util.Utils
import kotlin.math.ceil

/**
 * Material 3 slider used for music playback position.
 *
 * A single active track, a quiet track underneath and a small M3 handle. The previous legacy
 * line and the overlaid "wave" are intentionally gone.
 */
class CustomSeekBar @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    @AttrRes defStyleAttr: Int = 0,
    @StyleRes defStyleRes: Int = 0
) : View(context, attrs, defStyleAttr, defStyleRes) {

    interface CustomSeekBarListener {
        fun onSeekBarDrag(position: Long)
        fun onSeekBarMoving(position: Long)
    }

    private var thumbX = 0
    private var draggingThumbX = 0
    private var thumbDX = 0
    private var isDragging = false
    private var delegate: CustomSeekBarListener? = null
    private var lineColor: Int
    private var activeColor: Int
    private var handleColor: Int
    private var noCircle: Boolean
    private val rect = RectF()
    private var trackHeight: Float
    private var bufferedPosition: Long = 0
    private var currentPosition: Long = -1
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var duration: Long = -1

    private var layoutWidth: Int = 0
    private var layoutHeight: Int = 0

    fun setCustomSeekBarListener(seekBarListener: CustomSeekBarListener?) {
        delegate = seekBarListener
    }

    /** Kept for API compatibility; the M3 slider never draws the old wave. */
    fun setWaveAnimating(animating: Boolean) {
        invalidate()
    }

    /** Kept for API compatibility; the M3 slider never draws the old wave. */
    fun setWaveEnabled(enabled: Boolean) {
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (duration <= 0) {
            return false
        }
        if (event.action == MotionEvent.ACTION_DOWN) {
            val additionWidth = (layoutHeight - handleSize) / 2
            if (event.x >= -additionWidth && event.x <= layoutWidth + additionWidth && event.y >= 0 && event.y <= layoutHeight) {
                thumbX = (event.x - handleSize / 2f).toInt().coerceIn(0, layoutWidth - handleSize)
                parent?.requestDisallowInterceptTouchEvent(true)
                isDragging = true
                draggingThumbX = thumbX
                thumbDX = (event.x - thumbX).toInt()
                invalidate()
                return true
            }
        } else if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            if (isDragging) {
                parent?.requestDisallowInterceptTouchEvent(false)
                if (event.action == MotionEvent.ACTION_UP && delegate != null) {
                    currentPosition = positionForX(draggingThumbX)
                    delegate?.onSeekBarDrag(currentPosition)
                }
                isDragging = false
                invalidate()
                return true
            }
        } else if (event.action == MotionEvent.ACTION_MOVE) {
            if (isDragging) {
                draggingThumbX = (event.x - thumbDX).toInt().coerceIn(0, layoutWidth - handleSize)
                delegate?.onSeekBarMoving(positionForX(draggingThumbX))
                invalidate()
                return true
            }
        }
        return false
    }

    private fun positionForX(x: Int): Long {
        val usable = (layoutWidth - handleSize).coerceAtLeast(1)
        return (duration * (x.toDouble() / usable)).toLong().coerceIn(0L, duration)
    }

    fun setDuration(value: Long) {
        duration = value
        invalidate()
    }

    private fun setBufferedPosition(value: Long) {
        if (duration <= 0) return
        bufferedPosition = value
        invalidate()
    }

    fun updateFullState(duration: Long, pos: Long, buffered: Long) {
        var inv = false
        if (this.duration != duration) {
            this.duration = duration
            inv = true
        }
        if (bufferedPosition != buffered) {
            bufferedPosition = buffered
            inv = true
        }
        if (currentPosition != pos) {
            currentPosition = if (duration < 0) -1L else pos
            inv = true
        }
        if (inv) invalidate()
    }

    var position: Long
        get() = if (duration <= 0L) -1L else currentPosition
        set(value) {
            if (duration <= 0L) {
                currentPosition = -1L
                return
            }
            currentPosition = value
            invalidate()
        }

    private val handleSize: Int
        get() = Utils.dp(if (isDragging) 16f else 12f)

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        if (layoutWidth <= 0) return

        val cy = layoutHeight / 2f
        val half = trackHeight / 2f
        val start = Utils.dp(2f).toFloat()
        val end = layoutWidth - start
        val fraction = if (duration > 0 && currentPosition >= 0) {
            (currentPosition.toFloat() / duration).coerceIn(0f, 1f)
        } else 0f
        val dragFraction = if (isDragging && duration > 0) {
            (draggingThumbX.toFloat() / (layoutWidth - handleSize).coerceAtLeast(1)).coerceIn(0f, 1f)
        } else fraction

        if (currentPosition >= 0 && duration > 0 && !isDragging) {
            thumbX = (ceil((layoutWidth - handleSize) * fraction)).toInt()
                .coerceIn(0, layoutWidth - handleSize)
        }

        // Quiet full-length track.
        rect.set(start, cy - half, end, cy + half)
        paint.color = lineColor
        paint.alpha = 255
        canvas.drawRoundRect(rect, half, half, paint)

        // Buffered range, deliberately subtle.
        if (bufferedPosition > 0 && duration > 0) {
            val bufferedEnd = (start + (end - start) * (bufferedPosition.toFloat() / duration))
                .coerceAtMost(end)
            if (bufferedEnd > start) {
                rect.set(start, cy - half, bufferedEnd, cy + half)
                paint.color = activeColor
                paint.alpha = 60
                canvas.drawRoundRect(rect, half, half, paint)
                paint.alpha = 255
            }
        }

        // Active Material 3 track.
        val progressEnd = (start + (end - start) * dragFraction).coerceAtLeast(start)
        if (progressEnd > start) {
            rect.set(start, cy - half, progressEnd, cy + half)
            paint.color = activeColor
            canvas.drawRoundRect(rect, half, half, paint)
        }

        if (duration <= 0L || noCircle) return

        val hx = start + (end - start) * dragFraction
        val radius = Utils.dp(if (isDragging) 8f else 6f).toFloat()
        if (isDragging) {
            paint.color = activeColor
            paint.alpha = 38
            canvas.drawCircle(hx, cy, radius + Utils.dp(4f).toFloat(), paint)
            paint.alpha = 255
        }
        paint.color = handleColor
        canvas.drawCircle(hx, cy, radius, paint)
        paint.alpha = 255
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), Utils.dp(28f))
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        layoutWidth = right - left
        layoutHeight = bottom - top
    }

    init {
        val a = context.obtainStyledAttributes(
            attrs, R.styleable.CustomSeekBar, defStyleAttr, defStyleRes
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            saveAttributeDataForStyleable(
                context, R.styleable.CustomSeekBar, attrs, a, defStyleAttr, defStyleRes
            )
        }
        activeColor = a.getColor(R.styleable.CustomSeekBar_progressColor, getColorPrimary(context))
        lineColor = a.getColor(R.styleable.CustomSeekBar_lineColor, "#aa666666".toColor())
        handleColor = a.getColor(R.styleable.CustomSeekBar_pressedCircleColor, getColorSecondary(context))
        trackHeight = a.getDimension(R.styleable.CustomSeekBar_lineHeight, Utils.dpf2(4f))
            .coerceIn(Utils.dpf2(3f), Utils.dpf2(6f))
        noCircle = a.getBoolean(R.styleable.CustomSeekBar_noCircle, false)
        a.recycle()
    }
}
