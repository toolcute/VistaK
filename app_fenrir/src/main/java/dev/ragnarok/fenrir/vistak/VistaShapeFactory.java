package dev.ragnarok.fenrir.vistak;

import android.graphics.Matrix;
import android.graphics.Path;
import androidx.annotation.NonNull;
import androidx.graphics.shapes.CornerRounding;
import androidx.graphics.shapes.RoundedPolygon;
import androidx.graphics.shapes.ShapesKt;
import androidx.graphics.shapes.Shapes_androidKt;

/**
 * Java bridge for the graphics-shapes APIs. Some Kotlin declarations in the shapes artifact are
 * marked internal for Kotlin consumers, but remain public bytecode and are safe to use here.
 */
public final class VistaShapeFactory {
    private VistaShapeFactory() {
    }

    @NonNull
    public static RoundedPolygon polygon(
            int sides,
            float innerRadius,
            float rounding,
            float rotation
    ) {
        CornerRounding round = new CornerRounding(rounding, 0f);
        RoundedPolygon base = ShapesKt.star(
                RoundedPolygon.Companion,
                sides,
                1f,
                innerRadius,
                round,
                round
        );
        if (rotation == 0f) {
            return base;
        }
        Matrix matrix = new Matrix();
        matrix.postRotate(rotation);
        return Shapes_androidKt.transformed(base, matrix);
    }

    @NonNull
    public static Path path(@NonNull RoundedPolygon polygon) {
        return Shapes_androidKt.toPath(polygon);
    }
}
