package com.navigine.locationview.settings

import androidx.compose.runtime.Immutable
import com.navigine.idl.java.ScaleBarHorizontalAlignment
import com.navigine.idl.java.ScaleBarVerticalAlignment

/**
 * Screen position of the metric scale bar, see [LocationUiSettings.scaleBarPlacement].
 *
 * Use one of the predefined positions, or combine alignments directly:
 * ```kotlin
 * ScaleBarPlacement.BottomCenter
 * ScaleBarPlacement(ScaleBarHorizontalAlignment.RIGHT, ScaleBarVerticalAlignment.TOP)
 * ```
 *
 * Alignment is physical (left/right), not layout-direction aware.
 *
 * @since 2.30.0
 */
@Immutable
public data class ScaleBarPlacement(
    val horizontal: ScaleBarHorizontalAlignment,
    val vertical: ScaleBarVerticalAlignment,
) {
    public companion object {
        public val TopLeft: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.LEFT, ScaleBarVerticalAlignment.TOP)
        public val TopCenter: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.CENTER, ScaleBarVerticalAlignment.TOP)
        public val TopRight: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.RIGHT, ScaleBarVerticalAlignment.TOP)
        public val BottomLeft: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.LEFT, ScaleBarVerticalAlignment.BOTTOM)
        public val BottomCenter: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.CENTER, ScaleBarVerticalAlignment.BOTTOM)
        public val BottomRight: ScaleBarPlacement =
            ScaleBarPlacement(ScaleBarHorizontalAlignment.RIGHT, ScaleBarVerticalAlignment.BOTTOM)

        public val Default: ScaleBarPlacement = BottomLeft
    }
}