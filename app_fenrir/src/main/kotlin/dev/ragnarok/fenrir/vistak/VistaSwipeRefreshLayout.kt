package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * Drop-in SwipeRefreshLayout replacement that fully removes the stock spinner and paints the
 * VistaK indicator instead: an outer ring with a rotating sided cookie in the middle.
 *
 * The indicator is drawn in [draw] after the view and all of its children, so it always renders
 * above list content (posts, messages, etc.).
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
        vistaIndicator.callback = this
    }

    override fun setRefreshing(refreshing: Boolean) {
        super.setRefreshing(refreshing)
        hideStockSpinner()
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
        hideStockSpinner()
        updateIndicatorBounds()
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        hideStockSpinner()
        updateIndicatorBounds()
    }

    private fun hideStockSpinner() {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child != null && child::class.java.name.contains("CircleImageView")) {
                child.visibility = View.GONE
                child.alpha = 0f
            }
        }
    }

    private fun updateIndicatorBounds() {
        val size = dp(36f).toInt()
        val centerX = width / 2
        val top = paddingTop + dp(12f).toInt()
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
        vistaIndicator.callback = null
        vistaIndicator.stop()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Float = value * resources.displayMetrics.density
}
