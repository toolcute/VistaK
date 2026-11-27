package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * Drop-in SwipeRefreshLayout replacement that suppresses the stock circular spinner and paints
 * the VistaK indicator instead: an outer ring with a rotating sided cookie in the middle.
 */
class VistaSwipeRefreshLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SwipeRefreshLayout(context, attrs) {

    private val vistaIndicator = VistaRefreshDrawable(context)

    init {
        setColorSchemeColors(Color.TRANSPARENT)
        setProgressBackgroundColorSchemeColor(Color.TRANSPARENT)
        setDistanceToTriggerSync(dp(72f).toInt())
    }

    override fun setRefreshing(refreshing: Boolean) {
        super.setRefreshing(refreshing)
        vistaIndicator.refreshing = refreshing
        invalidate()
    }

    override fun onInterceptTouchEvent(ev: MotionEvent): Boolean {
        val intercepted = super.onInterceptTouchEvent(ev)
        if (intercepted && !isRefreshing && ev.action == MotionEvent.ACTION_MOVE) {
            vistaIndicator.refreshing = true
        }
        return intercepted
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        val handled = super.onTouchEvent(ev)
        if (ev.action == MotionEvent.ACTION_UP || ev.action == MotionEvent.ACTION_CANCEL) {
            post {
                if (!isRefreshing) {
                    vistaIndicator.refreshing = false
                }
            }
        }
        return handled
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        updateIndicatorBounds()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        updateIndicatorBounds()
    }

    private fun updateIndicatorBounds() {
        val size = dp(34f).toInt()
        val centerX = width / 2
        val top = paddingTop + dp(14f).toInt()
        vistaIndicator.setBounds(
            centerX - size / 2,
            top,
            centerX + size / 2,
            top + size
        )
    }

    override fun draw(canvas: Canvas) {
        super.draw(canvas)
        vistaIndicator.draw(canvas)
    }

    override fun onDetachedFromWindow() {
        vistaIndicator.stop()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
