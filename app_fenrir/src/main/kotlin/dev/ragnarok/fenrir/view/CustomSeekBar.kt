package dev.ragnarok.fenrir.view

import android.animation.ArgbEvaluator
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import android.os.SystemClock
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
import kotlin.math.max
import kotlin.math.sin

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
    private var cacheColor: Int
    private var circleColor: Int
    private var progressColor: Int
    private var pressedCircleColor: Int
    private var noCircle: Boolean
    private val rect = RectF()
    private var lineHeight: Float
    private var bufferedPosition: Long = 0
    private var currentPosition: Long = -1
    private var currentRadius: Float = Utils.dp(6f).toFloat()
    private var lastUpdateTime: Long = 0
    private var paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var thumbWidth: Int = Utils.dp(24f)
    private var duration: Long = -1

    private var waveEnabled = false
    private var waveAnimating = true
    private var waveTarget = 1f
    private var waveLevel = 1f
    private var waveAmplitude = Utils.dpf2(3.25f)
    private var waveLength = Utils.dpf2(19f)
    private var lastWaveFrame = 0L
    private val wavePath = Path()
    private val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private var layoutWidth: Int = 0
    private var layoutHeight: Int = 0

    fun setCustomSeekBarListener(seekBarListener: CustomSeekBarListener?) {
        delegate = seekBarListener
    }

    /**
     * Enables the VistaK wavy progress / seek line. The wave settles into a calm line while
     * playback is paused and becomes liquid again when playback resumes.
     */
    fun setWaveAnimating(animating: Boolean) {
        if (!waveEnabled) {
            return
        }
        waveAnimating = animating
        waveTarget = if (animating) 1f else 0f
        lastWaveFrame = 0L
        invalidate()
    }

    fun setWaveEnabled(enabled: Boolean) {
        waveEnabled = enabled
        invalidate()
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (duration <= 0) {
            return false
        }
        if (event.action == MotionEvent.ACTION_DOWN) {
            val additionWidth = (layoutHeight - thumbWidth) / 2
            if (event.x >= -additionWidth && event.x <= layoutWidth + additionWidth && event.y >= 0 && event.y <= layoutHeight) {
                if (!(thumbX - additionWidth <= event.x && event.x <= thumbX + thumbWidth + additionWidth)) {
                    thumbX = event.x.toInt() - thumbWidth / 2
                    if (thumbX < 0) {
                        thumbX = 0
                    } else if (thumbX > layoutWidth - thumbWidth) {
                        thumbX = layoutWidth - thumbWidth
                    }
                }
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
                    currentPosition =
                        (duration * (draggingThumbX.toDouble() / (layoutWidth - thumbWidth).toDouble())).toLong()
                    delegate?.onSeekBarDrag(currentPosition)
                }
                isDragging = false
                invalidate()
                return true
            }
        } else if (event.action == MotionEvent.ACTION_MOVE) {
            if (isDragging) {
                draggingThumbX = (event.x - thumbDX).toInt()
                if (draggingThumbX < 0) {
                    draggingThumbX = 0
                } else if (draggingThumbX > layoutWidth - thumbWidth) {
                    draggingThumbX = layoutWidth - thumbWidth
                }
                delegate?.onSeekBarMoving((duration * draggingThumbX.toDouble() / (layoutWidth - thumbWidth).toDouble()).toLong())
                invalidate()
                return true
            }
        }
        return false
    }

    fun setDuration(value: Long) {
        duration = value
        invalidate()
    }

    private fun setBufferedPosition(value: Long) {
        if (duration <= 0) {
            return
        }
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
            currentPosition = if (duration < 0) {
                -1L
            } else {
                pos
            }
            inv = true
        }
        if (inv) {
            invalidate()
        }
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

    private fun clamp(value: Float, min: Float, max: Float): Float {
        if (value > max) {
            return max
        } else if (value < min) {
            return min
        }
        return value
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        val halfLayoutHeight = layoutHeight / 2
        val halfLineHeight = lineHeight / 2
        val halfThumbWidth = thumbWidth / 2
        if (currentPosition >= 0 && layoutWidth > 0) {
            thumbX =
                ceil(((layoutWidth - thumbWidth) * (currentPosition.toDouble() / duration))).toInt()
            if (thumbX < 0) {
                thumbX = 0
            } else if (thumbX > layoutWidth - thumbWidth) {
                thumbX = layoutWidth - thumbWidth
            }
        } else {
            thumbX = 0
        }
        rect[halfThumbWidth.toFloat(), (halfLayoutHeight - halfLineHeight), (layoutWidth - halfThumbWidth).toFloat()] =
            (halfLayoutHeight + halfLineHeight)
        paint.color = lineColor
        canvas.drawRoundRect(rect, halfThumbWidth.toFloat(), halfThumbWidth.toFloat(), paint)
        if (bufferedPosition > 0L && duration > 0L) {
            paint.color = cacheColor
            rect[halfThumbWidth.toFloat(), (halfLayoutHeight - halfLineHeight), (halfThumbWidth + bufferedPosition.toDouble() / duration * (layoutWidth - thumbWidth)).toFloat()] =
                (halfLayoutHeight + halfLineHeight)
            canvas.drawRoundRect(
                rect,
                halfThumbWidth.toFloat(),
                halfThumbWidth.toFloat(),
                paint
            )
        }
        val progressEndX =
            (halfThumbWidth + if (isDragging) draggingThumbX else thumbX).toFloat()
        animateWaveIfNeeded()
        if (waveEnabled && waveLevel > 0.01f && progressEndX > halfThumbWidth + 1f) {
            drawWavyProgress(
                canvas,
                halfThumbWidth.toFloat(),
                progressEndX,
                halfLayoutHeight.toFloat()
            )
        } else {
            rect[halfThumbWidth.toFloat(), (halfLayoutHeight - halfLineHeight), progressEndX] =
                (halfLayoutHeight + halfLineHeight)
            paint.color = progressColor
            canvas.drawRoundRect(rect, halfThumbWidth.toFloat(), halfThumbWidth.toFloat(), paint)
        }

        if (duration <= 0L) {
            return
        }
        val newRad = Utils.dp(if (isDragging) 9f else 7.5f)
        if (currentRadius != newRad.toFloat()) {
            val tmpColor = ArgbEvaluator().evaluate(
                clamp((currentRadius - Utils.dp(6f)) / 2, 0f, 1f),
                circleColor,
                pressedCircleColor
            ) as Int
            paint.color = tmpColor

            val newUpdateTime = SystemClock.elapsedRealtime()
            var dt = newUpdateTime - lastUpdateTime
            if (dt > 18) {
                dt = 16
            }
            lastUpdateTime = newUpdateTime
            if (currentRadius < newRad) {
                currentRadius += Utils.dp(1f) * (dt / 60.0f)
                if (currentRadius > newRad) {
                    currentRadius = newRad.toFloat()
                }
            } else {
                currentRadius -= Utils.dp(1f) * (dt / 60.0f)
                if (currentRadius < newRad) {
                    currentRadius = newRad.toFloat()
                }
            }
            paint.color = Color.argb(
                140,
                Color.red(tmpColor),
                Color.green(tmpColor),
                Color.blue(tmpColor)
            )
            canvas.drawCircle(
                ((if (isDragging) draggingThumbX else thumbX) + halfThumbWidth).toFloat(),
                halfLayoutHeight.toFloat(),
                currentRadius + Utils.dp(4f),
                paint
            )
            invalidate()
        } else {
            paint.color = if (isDragging) pressedCircleColor else circleColor
        }

        if (!noCircle) {
            canvas.drawCircle(
                ((if (isDragging) draggingThumbX else thumbX) + halfThumbWidth).toFloat(),
                halfLayoutHeight.toFloat(),
                currentRadius,
                paint
            )
        }
        if (isDragging) {
            if (noCircle) {
                canvas.drawCircle(
                    (draggingThumbX + halfThumbWidth).toFloat(),
                    halfLayoutHeight.toFloat(),
                    currentRadius,
                    paint
                )
            }
            paint.color = Color.argb(
                140,
                Color.red(pressedCircleColor),
                Color.green(pressedCircleColor),
                Color.blue(pressedCircleColor)
            )
            canvas.drawCircle(
                (draggingThumbX + halfThumbWidth).toFloat(),
                halfLayoutHeight.toFloat(),
                currentRadius + Utils.dp(4f),
                paint
            )
        }
    }

    private fun animateWaveIfNeeded() {
        if (!waveEnabled) {
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (lastWaveFrame == 0L) {
            lastWaveFrame = now
            return
        }
        if (waveLevel == waveTarget) {
            lastWaveFrame = now
            return
        }
        val dt = (now - lastWaveFrame).coerceIn(8L, 40L)
        lastWaveFrame = now
        val delta = dt / 180f
        waveLevel = if (waveLevel < waveTarget) {
            (waveLevel + delta).coerceAtMost(waveTarget)
        } else {
            (waveLevel - delta).coerceAtLeast(waveTarget)
        }
        postInvalidateOnAnimation()
    }

    private fun drawWavyProgress(canvas: Canvas, startX: Float, endX: Float, centerY: Float) {
        val amplitude = waveAmplitude * waveLevel
        if (endX - startX < 2f || amplitude <= 0.1f) {
            rect[startX, (centerY - lineHeight / 2f), endX] = (centerY + lineHeight / 2f)
            paint.color = progressColor
            canvas.drawRoundRect(rect, lineHeight, lineHeight, paint)
            return
        }
        wavePaint.color = progressColor
        wavePaint.strokeWidth = max(lineHeight * 1.8f, Utils.dpf2(2.6f))
        val phase = ((currentPosition.coerceAtLeast(0L) % 5000L) / 5000.0) * (Math.PI * 4.0)
        val step = Utils.dpf2(2f).coerceAtLeast(1f)
        wavePath.reset()
        var x = startX
        var first = true
        while (x < endX) {
            val y = centerY + (
                sin((x - startX) / waveLength * (Math.PI * 2.0) + phase) * amplitude
                ).toFloat()
            if (first) {
                wavePath.moveTo(x, y)
                first = false
            } else {
                wavePath.lineTo(x, y)
            }
            x += step
        }
        val endY = centerY + (
            sin((endX - startX) / waveLength * (Math.PI * 2.0) + phase) * amplitude
            ).toFloat()
        wavePath.lineTo(endX, endY)
        canvas.drawPath(wavePath, wavePaint)
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), Utils.dp(26f + lineHeight))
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
                context, R.styleable.CustomSeekBar,
                attrs, a, defStyleAttr, defStyleRes
            )
        }
        progressColor =
            a.getColor(R.styleable.CustomSeekBar_progressColor, getColorPrimary(context))
        cacheColor = a.getColor(R.styleable.CustomSeekBar_bufferedColor, Color.RED)
        lineColor = a.getColor(R.styleable.CustomSeekBar_lineColor, "#aa666666".toColor())
        circleColor = a.getColor(R.styleable.CustomSeekBar_progressColor, getColorPrimary(context))
        pressedCircleColor =
            a.getColor(R.styleable.CustomSeekBar_pressedCircleColor, getColorSecondary(context))
        lineHeight = a.getDimension(R.styleable.CustomSeekBar_lineHeight, Utils.dpf2(2f))
        val isAlpha = a.getBoolean(R.styleable.CustomSeekBar_applyAlpha, false)
        noCircle = a.getBoolean(R.styleable.CustomSeekBar_noCircle, false)
        waveEnabled = a.getBoolean(R.styleable.CustomSeekBar_vistaWaveEnabled, false)
        waveAmplitude = a.getDimension(
            R.styleable.CustomSeekBar_vistaWaveAmplitude,
            Utils.dpf2(3.25f)
        )
        waveLength = a.getDimension(
            R.styleable.CustomSeekBar_vistaWaveLength,
            Utils.dpf2(19f)
        ).coerceAtLeast(Utils.dpf2(8f))
        waveAnimating = a.getBoolean(R.styleable.CustomSeekBar_vistaWaveAnimated, true)
        waveTarget = if (waveAnimating) 1f else 0f
        waveLevel = waveTarget
        a.recycle()

        if (isAlpha) {
            lineColor = Color.argb(
                51,
                Color.red(lineColor),
                Color.green(lineColor),
                Color.blue(lineColor)
            )

            cacheColor = Color.argb(
                120,
                Color.red(cacheColor),
                Color.green(cacheColor),
                Color.blue(cacheColor)
            )
        }
        if (isInEditMode) {
            setDuration(20)
            setBufferedPosition(18)
            position = 8
        }
    }
}
