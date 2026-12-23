package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.ui.geometry.Rect

/** Share of [full]'s area that [visible] covers, or 0 when [full] has no area. */
internal fun visibleFraction(
    visible: Rect,
    full: Rect,
): Float {
    val area = full.width * full.height
    return if (area > 0f) visible.width * visible.height / area else 0f
}

/** True when an attached element shows at least [minimum] of its area. A fully hidden one never counts. */
internal fun isVisible(
    visible: Boolean,
    fraction: Float,
    minimum: Float,
): Boolean = visible && fraction > 0f && fraction >= minimum

/** The threshold to pass to a strictly-greater comparison so that exactly [minimum] is included. */
internal fun exclusiveThreshold(minimum: Float): Float = if (minimum > 0f && minimum < 1f) Math.nextDown(minimum) else minimum
