package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout

/**
 * SwipeRefreshLayout without the stock spinner.
 *
 * The VistaK indicator is attached to the view OVERLAY, which Android paints after the view and
 * all of its children. It is therefore guaranteed to be above posts, lists, text and every other
 * child, no matter their elevation or drawing order.
 */
class VistaSwipeRefreshLayout @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SwipeRefreshLayout(context, attrs) {

    private val vistaIndicator = VistaRefreshDrawable(context)

    init {
        setProgressBackgroundColorSchemeColor(android.graphics.Color.TRANSPARENT)
        setColorSchemeColors(android.graphics.Color.TRANSPARENT)
        setDistanceToTriggerSync((72f * resources.displayMetrics.density).toInt())
        vistaIndicator.callback = this
        overlay.add(vistaIndicator)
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
                if (!isRefreshing) vistaIndicator.refreshing = false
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
            val child = getChildAt(i) ?: continue
            if (child::class.java.name.contains("CircleImageView")) {
                child.alpha = 0f
                child.visibility = View.INVISIBLE
            }
        }
    }

    private fun updateIndicatorBounds() {
        val size = (40f * resources.displayMetrics.density).toInt()
        val centerX = width / 2
        val top = paddingTop + (10f * resources.displayMetrics.density).toInt()
        vistaIndicator.setBounds(centerX - size / 2, top, centerX + size / 2, top + size)
        invalidate()
    }

    override fun onDetachedFromWindow() {
        vistaIndicator.callback = null
        vistaIndicator.stop()
        super.onDetachedFromWindow()
    }
}
