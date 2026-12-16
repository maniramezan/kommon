package io.github.maniramezan.kommon.tracking.compose

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.maniramezan.kommon.foundation.KommonLogger
import io.github.maniramezan.kommon.tracking.TrackedElement
import io.github.maniramezan.kommon.tracking.TrackingEvent
import io.github.maniramezan.kommon.tracking.TrackingID
import io.github.maniramezan.kommon.tracking.TrackingScope
import io.github.maniramezan.kommon.tracking.TrackingSink
import io.github.maniramezan.kommon.tracking.TrackingValue
import java.util.concurrent.CancellationException

/** Value-style scope builder and tap emitter. */
public class Tracker internal constructor(
    private val scope: TrackingScope?,
    private val sink: TrackingSink,
    private val logger: KommonLogger,
) {
    /** Returns a tracker for a nested container without changing this tracker. */
    public fun container(
        id: TrackingID,
        position: Int? = null,
        attributes: Map<String, TrackingValue> = emptyMap(),
    ): Tracker = Tracker(scope?.container(id, position, attributes), sink, logger)

    /** Creates a component snapshot; outside a screen the result is invalid. */
    public fun component(
        id: TrackingID,
        position: Int? = null,
        attributes: Map<String, TrackingValue> = emptyMap(),
    ): TrackedElement =
        scope?.component(id, position, attributes)
            ?: TrackedElement("", emptyList(), null, id.value, position, attributes.toMap())

    /** Current container snapshot, or null when no container was entered. */
    public val containerElement: TrackedElement?
        get() = scope?.containerElement

    /** Emits one tap if the element is valid. */
    public fun tapped(element: TrackedElement): Unit = emit(sink, logger, TrackingEvent.Tapped(element))
}

/** Returns a tracker bound to the current scope and sink. */
@Composable
public fun rememberTracker(): Tracker {
    val scope = LocalTrackingScope.current
    val sink = LocalTrackingSink.current
    val logger = LocalTrackingLogger.current
    return remember(scope, sink, logger) { Tracker(scope, sink, logger) }
}

internal fun emit(
    sink: TrackingSink,
    logger: KommonLogger,
    event: TrackingEvent,
) {
    try {
        if (event.element.isValid) {
            sink.track(event)
        } else {
            logger.warning("Tracking", "Invalid tracking element was skipped")
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        try {
            logger.warning("Tracking", "Tracking sink failed", failure)
        } catch (_: Exception) {
            // Logging is observational.
        }
    }
}
