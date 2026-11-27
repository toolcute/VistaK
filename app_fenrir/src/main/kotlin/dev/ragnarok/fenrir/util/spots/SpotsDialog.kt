package dev.ragnarok.fenrir.util.spots

import android.content.Context
import android.content.DialogInterface
import android.os.Bundle
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import com.google.android.material.textview.MaterialTextView
import dev.ragnarok.fenrir.R
import dev.ragnarok.fenrir.nonNullNoEmpty

/**
 * VistaK Material 3 progress dialog.
 *
 * Replaces the legacy animated "spots" dialog everywhere in the app (loading, saving video,
 * refreshing content, etc.) with a single clean M3 circular indicator and a title.
 */
class SpotsDialog internal constructor(
    context: Context,
    private var message: String?,
    cancelable: Boolean,
    cancelListener: DialogInterface.OnCancelListener?
) : AlertDialog(context) {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            window?.setBackgroundDrawableResource(android.R.color.transparent)
        } catch (_: Exception) {
        }
        setContentView(R.layout.dialog_progress_m3)
        setCanceledOnTouchOutside(false)
        initMessage()
    }

    override fun setMessage(message: CharSequence?) {
        this.message = message?.toString()
        if (isShowing) {
            initMessage()
        }
    }

    private fun initMessage() {
        if (message.nonNullNoEmpty()) {
            findViewById<MaterialTextView>(R.id.dmax_spots_title)?.text = message
        }
    }

    class Builder {
        private lateinit var context: Context
        private var message: String? = null

        @StringRes
        private var messageRes = 0
        private var cancelable = true
        private var cancelListener: DialogInterface.OnCancelListener? = null

        fun setContext(context: Context): Builder {
            this.context = context
            return this
        }

        fun setMessage(message: String?): Builder {
            this.message = message
            return this
        }

        fun setMessage(@StringRes messageRes: Int): Builder {
            this.messageRes = messageRes
            return this
        }

        fun setCancelable(cancelable: Boolean): Builder {
            this.cancelable = cancelable
            return this
        }

        fun setCancelListener(cancelListener: DialogInterface.OnCancelListener?): Builder {
            this.cancelListener = cancelListener
            return this
        }

        fun build(): AlertDialog {
            return SpotsDialog(
                context,
                if (messageRes != 0) context.getString(messageRes) else message,
                cancelable,
                cancelListener
            )
        }
    }

    init {
        setCancelable(cancelable)
        cancelListener?.let { setOnCancelListener(it) }
    }
}
