package dev.ragnarok.fenrir.vistak

import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Path
import android.graphics.RectF
import android.os.Build
import androidx.graphics.shapes.RoundedPolygon
import kotlin.math.min

/**
 * Material 3 "sided cookie" geometry used by VistaK.
 *
 * The path is generated with androidx.graphics.shapes (the same library that powers
 * MaterialShapes) so every cookie is a real rounded polygon rather than a bitmap mask.
 */
object VistaCookie {
    const val DEFAULT_SIDES = 7
    const val DEFAULT_INNER_RADIUS = 0.78f
    const val DEFAULT_ROUNDING = 0.62f

    @JvmOverloads
    fun polygon(
        sides: Int = DEFAULT_SIDES,
        innerRadius: Float = DEFAULT_INNER_RADIUS,
        rounding: Float = DEFAULT_ROUNDING,
        rotation: Float = -90f
    ): RoundedPolygon {
        return VistaShapeFactory.polygon(
            sides.coerceIn(3, 20),
            innerRadius.coerceIn(0.45f, 0.95f),
            rounding.coerceIn(0f, 1f),
            rotation
        )
    }

    @JvmOverloads
    fun pathFor(
        rect: RectF,
        sides: Int = DEFAULT_SIDES,
        innerRadius: Float = DEFAULT_INNER_RADIUS,
        rounding: Float = DEFAULT_ROUNDING,
        rotation: Float = -90f
    ): Path {
        val source = VistaShapeFactory.path(polygon(sides, innerRadius, rounding, rotation))
        val bounds = RectF()
        source.computeBounds(bounds, true)
        val result = Path()
        if (bounds.isEmpty || rect.isEmpty) {
            return result
        }
        val scale = min(rect.width() / bounds.width(), rect.height() / bounds.height())
        val matrix = Matrix()
        matrix.postTranslate(-bounds.centerX(), -bounds.centerY())
        matrix.postScale(scale, scale)
        matrix.postTranslate(rect.centerX(), rect.centerY())
        source.transform(matrix, result)
        return result
    }

    @JvmOverloads
    fun pathFor(
        width: Float,
        height: Float,
        sides: Int = DEFAULT_SIDES,
        innerRadius: Float = DEFAULT_INNER_RADIUS,
        rounding: Float = DEFAULT_ROUNDING,
        rotation: Float = -90f
    ): Path = pathFor(RectF(0f, 0f, width, height), sides, innerRadius, rounding, rotation)
}

/**
 * Cached cookie path helper, useful for clipping and custom outline providers.
 *
 * Note: Android's Outline supports only convex paths before API 30, so consumers that require
 * an outline below R should use a rectangular fallback.
 */
class VistaCookieShape @JvmOverloads constructor(
    private val sides: Int = VistaCookie.DEFAULT_SIDES,
    private val innerRadius: Float = VistaCookie.DEFAULT_INNER_RADIUS,
    private val rounding: Float = VistaCookie.DEFAULT_ROUNDING,
    private val rotation: Float = -90f
) {
    private var cachedPath: Path? = null
    private var cachedRect: RectF? = null

    fun applyToOutline(width: Int, height: Int, outline: Outline) {
        val path = pathFor(RectF(0f, 0f, width.toFloat(), height.toFloat()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            outline.setPath(path)
        } else {
            // Cookie shapes are concave; the rectangular fallback keeps pre-R devices safe.
            outline.setRect(0, 0, width, height)
        }
    }

    fun pathFor(rect: RectF): Path {
        val previous = cachedRect
        if (previous == rect && cachedPath != null) {
            return cachedPath!!
        }
        val path = VistaCookie.pathFor(rect, sides, innerRadius, rounding, rotation)
        cachedRect = RectF(rect)
        cachedPath = path
        return path
    }

    fun pathFor(width: Int, height: Int): Path =
        pathFor(RectF(0f, 0f, width.toFloat(), height.toFloat()))
}
