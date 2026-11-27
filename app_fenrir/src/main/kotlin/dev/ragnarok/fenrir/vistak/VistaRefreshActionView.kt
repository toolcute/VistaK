package dev.ragnarok.fenrir.vistak

import android.content.Context
import android.util.AttributeSet
import androidx.appcompat.widget.AppCompatImageButton
import androidx.core.content.ContextCompat
import dev.ragnarok.fenrir.R

/**
 * Toolbar refresh control used by the feed. The menu item is replaced with this view so the
 * rotating cookie is visible in the app bar as well as in swipe-to-refresh.
 */
class VistaRefreshActionView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : AppCompatImageButton(context, attrs) {

    private val indicator = VistaRefreshDrawable(context)

    init {
        background = ContextCompat.getDrawable(context, R.drawable.vista_icon_button_background)
        setImageDrawable(indicator)
        contentDescription = context.getString(R.string.refresh)
        scaleType = ScaleType.FIT_CENTER
        setPadding(dp(12f), dp(12f), dp(12f), dp(12f))
        indicator.persistent = true
        indicator.setAlpha(255)
    }

    var refreshing: Boolean
        get() = indicator.refreshing
        set(value) {
            indicator.refreshing = value
            invalidate()
        }

    fun pulse() {
        indicator.refreshing = true
        postDelayed({ indicator.refreshing = false }, 900L)
    }

    override fun onDetachedFromWindow() {
        indicator.stop()
        super.onDetachedFromWindow()
    }

    private fun dp(value: Float): Int = (value * resources.displayMetrics.density).toInt()
}
