package dev.ragnarok.fenrir.picasso.transforms

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import androidx.annotation.ColorInt
import androidx.core.graphics.createBitmap
import com.squareup.picasso3.RequestHandler
import com.squareup.picasso3.Transformation
import dev.ragnarok.fenrir.vistak.VistaCookie

/** Masks avatars with the VistaK Material 3 sided-cookie shape. */
class CookieTransformation(
    private val sides: Int = VistaCookie.DEFAULT_SIDES,
    private val innerRadius: Float = VistaCookie.DEFAULT_INNER_RADIUS,
    private val rounding: Float = VistaCookie.DEFAULT_ROUNDING
) : Transformation {
    override fun key(): String = "$TAG($sides,$innerRadius,$rounding)"

    override fun localTransform(source: Bitmap?): Bitmap? =
        source?.let { CookieBitmapHelper.transform(it, sides, innerRadius, rounding) }

    override fun transform(source: RequestHandler.Result.Bitmap): RequestHandler.Result.Bitmap =
        RequestHandler.Result.Bitmap(
            CookieBitmapHelper.transform(source.bitmap, sides, innerRadius, rounding),
            source.loadedFrom,
            source.exifRotation
        )

    companion object {
        private val TAG = CookieTransformation::class.simpleName.orEmpty()
    }
}

/** Cookie mask with an ArchiveTune-style story ring. */
class CookieStrokeTransformation(
    @param:ColorInt private val strokeColor: Int,
    private val sides: Int = VistaCookie.DEFAULT_SIDES,
    private val innerRadius: Float = VistaCookie.DEFAULT_INNER_RADIUS,
    private val rounding: Float = VistaCookie.DEFAULT_ROUNDING
) : Transformation {
    override fun key(): String = "$TAG($strokeColor,$sides,$innerRadius,$rounding)"

    override fun localTransform(source: Bitmap?): Bitmap? =
        source?.let { CookieBitmapHelper.transform(it, sides, innerRadius, rounding, strokeColor) }

    override fun transform(source: RequestHandler.Result.Bitmap): RequestHandler.Result.Bitmap =
        RequestHandler.Result.Bitmap(
            CookieBitmapHelper.transform(
                source.bitmap,
                sides,
                innerRadius,
                rounding,
                strokeColor
            ),
            source.loadedFrom,
            source.exifRotation
        )

    companion object {
        private val TAG = CookieStrokeTransformation::class.simpleName.orEmpty()
    }
}

private object CookieBitmapHelper {
    fun transform(
        source: Bitmap,
        sides: Int,
        innerRadius: Float,
        rounding: Float,
        @ColorInt strokeColor: Int? = null
    ): Bitmap {
        val size = minOf(source.width, source.height).coerceAtLeast(1)
        val output = createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val drawableSource = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: source
        } else {
            source
        }
        val srcRect = Rect(
            (drawableSource.width - size) / 2,
            (drawableSource.height - size) / 2,
            (drawableSource.width + size) / 2,
            (drawableSource.height + size) / 2
        )
        val dstRect = RectF(0f, 0f, size.toFloat(), size.toFloat())

        val strokeWidth = if (strokeColor != null) size * 0.045f else 0f
        val inset = strokeWidth / 2f + size * 0.012f
        val cookieRect = RectF(inset, inset, size - inset, size - inset)
        val path: Path = VistaCookie.pathFor(cookieRect, sides, innerRadius, rounding)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        val save = canvas.save()
        canvas.clipPath(path)
        canvas.drawBitmap(drawableSource, srcRect, dstRect, paint)
        canvas.restoreToCount(save)

        if (strokeColor != null && strokeWidth > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = strokeWidth
            paint.color = strokeColor
            paint.shader = null
            canvas.drawPath(path, paint)
        }
        return output
    }
}
