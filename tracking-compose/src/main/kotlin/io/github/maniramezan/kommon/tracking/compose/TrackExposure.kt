package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onVisibilityChanged
import io.github.maniramezan.kommon.foundation.KommonLogger
import io.github.maniramezan.kommon.tracking.TrackedElement
import io.github.maniramezan.kommon.tracking.TrackingEvent
import io.github.maniramezan.kommon.tracking.TrackingSink

/**
 * Emits once per appearance after continuous visibility. Supply an identity with stable equality;
 * changing it in a reused slot restarts dwell. Outside a screen this modifier is a no-op.
 */
public fun Modifier.trackExposure(
    element: TrackedElement,
    identity: Any,
): Modifier =
    composed {
        val context = LocalExposureContext.current
        val sink = LocalTrackingSink.current
        val logger = LocalTrackingLogger.current
        var visible by remember { mutableStateOf(false) }
        var clippedFraction by remember { mutableStateOf(0f) }
        val sufficientlyVisible = context?.let { isVisible(visible, clippedFraction, it.policy.minVisibleFraction) } ?: false
        exposureEffect(context, sufficientlyVisible, element, identity, sink, logger)

        if (context == null) {
            Modifier
        } else {
            // Compose's comparison is strictly greater than the threshold; include equality.
            val fraction = context.policy.minVisibleFraction
            val threshold = if (fraction > 0f && fraction < 1f) Math.nextDown(fraction) else fraction
            Modifier
                // Dwell is separate so lifecycle and identity changes can restart it.
                .onVisibilityChanged(minDurationMs = 0, minFractionVisible = threshold) { visible = it }
                .onGloballyPositioned { coordinates ->
                    val bounds = coordinates.boundsInWindow()
                    val fullBounds = coordinates.boundsInWindow(clipBounds = false)
                    val area = fullBounds.width * fullBounds.height
                    clippedFraction = if (area > 0f) bounds.width * bounds.height / area else 0f
                }
        }
    }

@Composable
private fun exposureEffect(
    context: ExposureContext?,
    visible: Boolean,
    element: TrackedElement,
    identity: Any,
    sink: TrackingSink,
    logger: KommonLogger,
) {
    val latestElement by rememberUpdatedState(element)
    val latestSink by rememberUpdatedState(sink)
    val latestLogger by rememberUpdatedState(logger)
    val dwell = LocalExposureDwell.current
    val location =
        remember(element.screen, element.containers, element.component) {
            Triple(element.screen, element.containers.toList(), element.component)
        }
    LaunchedEffect(context?.ledger, context?.active, context?.policy, visible, identity, location, dwell) {
        if (context != null && !element.isValid) {
            emit(latestSink, latestLogger, TrackingEvent.Viewed(element))
        } else if (context != null && context.active && visible) {
            dwell(context.policy.minDurationMs)
            if (context.isResumed() && context.ledger.markExposed(latestElement, identity)) {
                emit(latestSink, latestLogger, TrackingEvent.Viewed(latestElement))
            }
        }
    }
}

private fun isVisible(
    visible: Boolean,
    fraction: Float,
    minimum: Float,
): Boolean = visible && fraction > 0f && fraction >= minimum
