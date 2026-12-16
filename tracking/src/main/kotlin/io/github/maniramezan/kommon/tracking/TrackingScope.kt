package io.github.maniramezan.kommon.tracking

import io.github.maniramezan.kommon.foundation.KommonLogger
import io.github.maniramezan.kommon.foundation.NoOpLogger

/** Immutable location builder. Children inherit data; inner values override outer ones. */
public class TrackingScope private constructor(
    private val screen: String,
    private val containers: List<String>,
    private val containerPosition: Int?,
    private val attributes: Map<String, TrackingValue>,
    private val logger: KommonLogger,
) {
    /** Starts a screen scope. Invalid identifiers are logged and produce invalid elements. */
    public constructor(screen: TrackingID, logger: KommonLogger = NoOpLogger) : this(
        screen.value,
        emptyList(),
        null,
        emptyMap(),
        logger,
    ) {
        checkId(screen.value, logger)
    }

    /** Returns a child scope, replacing the innermost container position. */
    public fun container(
        id: TrackingID,
        position: Int? = null,
        attributes: Map<String, TrackingValue> = emptyMap(),
    ): TrackingScope {
        checkId(id.value, logger)
        if (containers.size >= TrackingIDRules.MAX_CONTAINERS) {
            warn(logger, "Tracking location has more than three container segments")
        }
        return TrackingScope(screen, containers + id.value, position, this.attributes + attributes, logger)
    }

    /** Creates a component snapshot without changing this scope. */
    public fun component(
        id: TrackingID,
        position: Int? = null,
        attributes: Map<String, TrackingValue> = emptyMap(),
    ): TrackedElement {
        checkId(id.value, logger)
        return element(id.value, position, this.attributes + attributes)
    }

    /** Snapshot of the innermost container, or null at screen level. */
    public val containerElement: TrackedElement?
        get() = if (containers.isEmpty()) null else element(null, null, attributes)

    private fun element(
        component: String?,
        position: Int?,
        attributes: Map<String, TrackingValue>,
    ): TrackedElement = TrackedElement(screen, containers.toList(), containerPosition, component, position, attributes.toMap())
}

private fun checkId(
    id: String,
    logger: KommonLogger,
) {
    if (!TrackingIDRules.isValid(id)) warn(logger, "Invalid tracking identifier")
}

private fun warn(
    logger: KommonLogger,
    message: String,
) {
    try {
        logger.warning("Tracking", message)
    } catch (_: Exception) {
        // Logging is observational and must not break the caller.
    }
}
