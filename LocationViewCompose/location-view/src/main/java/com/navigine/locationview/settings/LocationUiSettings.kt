package com.navigine.locationview.settings

import androidx.compose.runtime.Immutable
import java.util.Objects

/**
 * UI-related settings for the Navigine map.
 *
 * Mirrors Navigine's gesture toggles:
 * - [rotateGesturesEnabled] -> LocationWindow.setRotateGestureEnabled(...)
 * - [tiltGesturesEnabled] -> LocationWindow.setTiltGesturesEnabled(...)
 * - [scrollGesturesEnabled] -> LocationWindow.setScrollGesturesEnabled(...)
 * - [zoomGesturesEnabled] -> LocationWindow.setZoomGesturesEnabled(...)
 *
 * Rendering toggles:
 * - [is3dEnabled] -> LocationWindow.applyLayerFilter("barrier", ...)
 *
 * Note: This is intentionally a class (not a data class) to keep binary
 * compatibility flexibility for future changes.
 *
 * @param is3dEnabled Renders barriers (walls) as 3D geometry.
 * @param isScaleBarEnabled Shows a metric scale bar (50 m, 100 m, 1 km, …). Off by default.
 * @param scaleBarPlacement Screen position of the scale bar. Has no visible effect while
 * [isScaleBarEnabled] is `false`. In [com.navigine.locationview.DefaultNavigineLocation],
 * the bottom-right corner is taken by the follow-me button.
 */

@Immutable
public class LocationUiSettings(
    public val rotateGesturesEnabled : Boolean = true,
    public val tiltGesturesEnabled : Boolean = true,
    public val scrollGesturesEnabled : Boolean = true,
    public val zoomGesturesEnabled : Boolean = true,
    public val is3dEnabled: Boolean = false,
    public val isScaleBarEnabled: Boolean = false,
    public val scaleBarPlacement: ScaleBarPlacement = ScaleBarPlacement.Default,
) {

    override fun equals(other: Any?): Boolean = other is LocationUiSettings &&
            rotateGesturesEnabled == other.rotateGesturesEnabled &&
            tiltGesturesEnabled == other.tiltGesturesEnabled &&
            scrollGesturesEnabled == other.scrollGesturesEnabled &&
            zoomGesturesEnabled == other.zoomGesturesEnabled &&
            is3dEnabled == other.is3dEnabled &&
            isScaleBarEnabled == other.isScaleBarEnabled &&
            scaleBarPlacement == other.scaleBarPlacement

    override fun hashCode(): Int = Objects.hash(
        rotateGesturesEnabled,
        tiltGesturesEnabled,
        scrollGesturesEnabled,
        zoomGesturesEnabled,
        is3dEnabled,
        isScaleBarEnabled,
        scaleBarPlacement,
    )

    override fun toString(): String = "LocationUiSettings(" +
            "rotateGesturesEnabled=$rotateGesturesEnabled, " +
            "tiltGesturesEnabled=$tiltGesturesEnabled, " +
            "scrollGesturesEnabled=$scrollGesturesEnabled, " +
            "zoomGesturesEnabled=$zoomGesturesEnabled, " +
            "is3dEnabled=$is3dEnabled, " +
            "isScaleBarEnabled=$isScaleBarEnabled, " +
            "scaleBarPlacement=$scaleBarPlacement)"

    public fun copy(
        rotateGesturesEnabled: Boolean = this.rotateGesturesEnabled,
        tiltGesturesEnabled: Boolean = this.tiltGesturesEnabled,
        scrollGesturesEnabled: Boolean = this.scrollGesturesEnabled,
        zoomGesturesEnabled: Boolean = this.zoomGesturesEnabled,
        is3dEnabled: Boolean = this.is3dEnabled,
        isScaleBarEnabled: Boolean = this.isScaleBarEnabled,
        scaleBarPlacement: ScaleBarPlacement = this.scaleBarPlacement,
    ): LocationUiSettings = LocationUiSettings(
        rotateGesturesEnabled = rotateGesturesEnabled,
        tiltGesturesEnabled = tiltGesturesEnabled,
        scrollGesturesEnabled = scrollGesturesEnabled,
        zoomGesturesEnabled = zoomGesturesEnabled,
        is3dEnabled = is3dEnabled,
        isScaleBarEnabled = isScaleBarEnabled,
        scaleBarPlacement = scaleBarPlacement,
    )
}

public val DefaultLocationUiSettings : LocationUiSettings = LocationUiSettings()